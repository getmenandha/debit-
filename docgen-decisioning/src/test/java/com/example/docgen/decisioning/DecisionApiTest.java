package com.example.docgen.decisioning;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DecisionApiTest {

    /** docgen-service sits next to this project in the repo; its schemas check our preview payloads. */
    private static final Path DOCGEN_SCHEMAS = Path.of("../docgen-service/src/main/resources/schemas");

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test
    void newFacilityEntityBorrowerWithIndividualCollateralProvider() throws Exception {
        JsonNode r = decide("application-new-facility.json", null);

        assertThat(r.at("/rules/version").asText()).isEqualTo("1.0.0");
        assertThat(r.at("/rules/selection").asText()).isEqualTo("EFFECTIVE_DATE");
        assertThat(codes(r)).containsExactly(
                "TERM_LOAN_AGREEMENT_DAILY_SIMPLE", "FACILITY_SCHEDULE", "SPOUSAL_CONSENT@P-002");
        assertThat(r.at("/documents/0/ruleCodes/0").asText()).isEqualTo("AGR-001");
        assertThat(r.at("/documents/0/preview/url").asText())
                .isEqualTo("http://localhost:8080/api/v1/documents/TERM_LOAN_AGREEMENT?format=pdf");
        assertThat(r.at("/documents/0/preview/body/documentCode").asText()).isEqualTo("TERM_LOAN_AGREEMENT_DAILY_SIMPLE");
        assertThat(r.at("/documents/2/preview").isNull()).isTrue();
        assertThat(r.at("/documents/2/mergeUnder").asText()).isEqualTo("TERM_LOAN_AGREEMENT");
        assertThat(r.at("/warnings/0").asText()).contains("SPOUSAL_CONSENT for P-002");
        assertPreviewsMatchDocgenSchemas(r);
    }

    @Test
    void januaryApplicationUsesVersion110AndDeduplicatesDealDocuments() throws Exception {
        JsonNode r = decide("application-individual-spanish.json", null);

        assertThat(r.at("/rules/version").asText()).isEqualTo("1.1.0");
        // Two borrowers both match AGR-002 and ES-001; DEAL documents appear once, TAXPAYER_FORM only for P-101
        assertThat(codes(r)).containsExactly(
                "TERM_LOAN_AGREEMENT_DAILY_COMPOUND", "LOAN_SUMMARY_ES", "TAXPAYER_FORM@P-101");
        assertThat(r.at("/documents/2/preview/body/taxpayer/name").asText()).isEqualTo("José Muñoz Ibáñez");
        assertThat(r.at("/warnings").isEmpty()).isTrue();
        assertPreviewsMatchDocgenSchemas(r);
    }

    @Test
    void pinnedVersionRegeneratesTheOriginalDocumentSet() throws Exception {
        JsonNode r = decide("application-individual-spanish.json", "1.0.0");

        assertThat(r.at("/rules/version").asText()).isEqualTo("1.0.0");
        assertThat(r.at("/rules/selection").asText()).isEqualTo("PINNED");
        assertThat(codes(r)).containsExactly("TERM_LOAN_AGREEMENT_DAILY_COMPOUND", "TAXPAYER_FORM@P-101");
    }

    @Test
    void lineIncreaseReturnsAmendmentWithWarningAndSchedule() throws Exception {
        JsonNode r = decide("application-line-increase.json", null);

        assertThat(codes(r)).containsExactly("AMENDMENT_AGREEMENT", "FACILITY_SCHEDULE");
        assertThat(r.at("/warnings/0").asText()).contains("AMENDMENT_AGREEMENT").contains("AMD-001");
        assertThat(r.at("/evaluations/0/matchedRules").toString()).isEqualTo("[\"AMD-001\",\"SCH-001\"]");
    }

    @Test
    void missingFactsAreA400WithEveryError() throws Exception {
        String body = """
                { "requestId": "R1", "deal": { "lineType": "NEW_FACILITY" }, "parties": [ { "role": "BORROWER" } ] }""";
        String json = mvc.perform(post("/api/v1/decisions/documents").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString();
        JsonNode p = mapper.readTree(json);
        assertThat(p.get("errors").toString())
                .contains("/deal/interestRate").contains("/parties/0/partyId").contains("/parties/0/type");
    }

    @Test
    void noMatchingRuleIsA422ShowingWhatTheRulesSaw() throws Exception {
        String body = """
                { "requestId": "R2", "applicationDate": "2026-12-14", "deal": { "lineType": "FACILITY_REPAPER" },
                  "parties": [ { "partyId": "P-1", "role": "GUARANTOR", "type": "Entity" } ] }""";
        String json = mvc.perform(post("/api/v1/decisions/documents").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnprocessableEntity()).andReturn().getResponse().getContentAsString();
        JsonNode p = mapper.readTree(json);
        assertThat(p.at("/evaluations/0/facts/partyRole").asText()).isEqualTo("GUARANTOR");
    }

    @Test
    void draftOrUnknownPinnedVersionIsRejected() throws Exception {
        mvc.perform(post("/api/v1/decisions/documents").param("ruleVersion", "2.0.0")
                        .contentType(MediaType.APPLICATION_JSON).content(sample("application-new-facility.json")))
                .andExpect(status().isUnprocessableEntity());
    }

    private JsonNode decide(String sample, String ruleVersion) throws Exception {
        var req = post("/api/v1/decisions/documents").contentType(MediaType.APPLICATION_JSON).content(sample(sample));
        if (ruleVersion != null) req = req.param("ruleVersion", ruleVersion);
        String json = mvc.perform(req).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(json);
    }

    private String sample(String name) throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/samples/" + name)) {
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private static List<String> codes(JsonNode r) {
        List<String> out = new ArrayList<>();
        r.get("documents").forEach(d -> out.add(d.get("documentCode").asText()
                + (d.get("partyId").isNull() ? "" : "@" + d.get("partyId").asText())));
        return out;
    }

    private void assertPreviewsMatchDocgenSchemas(JsonNode r) throws Exception {
        assumeTrue(Files.isDirectory(DOCGEN_SCHEMAS), "docgen-service schemas not found next to this project");
        JsonSchemaFactory factory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012);
        for (JsonNode d : r.get("documents")) {
            if (d.get("preview").isNull()) continue;
            String type = d.get("docgenType").asText();
            Path schemaFile = DOCGEN_SCHEMAS.resolve(type.toLowerCase().replace('_', '-') + ".schema.json");
            JsonSchema schema = factory.getSchema(Files.readString(schemaFile));
            Set<ValidationMessage> errors = schema.validate(d.at("/preview/body"));
            assertThat(errors).as("preview body for %s must satisfy %s", type, schemaFile.getFileName()).isEmpty();
        }
    }
}
