package com.example.docgen.decisioning.decision;

import com.example.docgen.decisioning.preview.PreviewRequest;
import com.example.docgen.decisioning.preview.PreviewRequestBuilder;
import com.example.docgen.decisioning.rules.RuleRepository;
import com.example.docgen.decisioning.rules.RuleVersion;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Decides which documents to generate for a loan application.
 *
 * <ol>
 *   <li>Pick the rule version (pinned, or the approved version effective on the reference date).</li>
 *   <li>Extract facts per party and evaluate the DMN decision table for each party.</li>
 *   <li>Merge results: DEAL-scoped documents once, PARTY-scoped documents once per party; sort by sequence.</li>
 *   <li>Build the docgen-service preview request for each document that has a DocGen type.</li>
 *   <li>Write an audit line: rule version + hash, facts, matched rule codes, documents.</li>
 * </ol>
 */
@Service
public class DocumentDecisionService {

    private static final Logger audit = LoggerFactory.getLogger("docgen.decisioning.audit");

    private final RuleRepository rules;
    private final FactExtractor facts;
    private final DocumentSelectionEngine engine;
    private final PreviewRequestBuilder previews;
    private final ObjectMapper mapper;

    public DocumentDecisionService(RuleRepository rules, FactExtractor facts, DocumentSelectionEngine engine,
                                   PreviewRequestBuilder previews, ObjectMapper mapper) {
        this.rules = rules;
        this.facts = facts;
        this.engine = engine;
        this.previews = previews;
        this.mapper = mapper;
    }

    public DecisionResponse decide(JsonNode application, String pinnedVersion) {
        String decisionId = UUID.randomUUID().toString();
        String requestId = application.path("requestId").asText(decisionId);
        String applicationId = application.path("applicationId").asText(null);
        LocalDate referenceDate = application.hasNonNull("applicationDate")
                ? LocalDate.parse(application.get("applicationDate").asText())
                : LocalDate.now();

        List<Map<String, Object>> partyFacts = facts.extract(application);
        RuleVersion version = rules.resolve(referenceDate, pinnedVersion);
        String selection = pinnedVersion == null || pinnedVersion.isBlank() ? "EFFECTIVE_DATE" : "PINNED";

        Map<String, Draft> selected = new LinkedHashMap<>();
        List<PartyEvaluation> evaluations = new ArrayList<>();
        for (Map<String, Object> f : partyFacts) {
            String partyId = (String) f.get("partyId");
            List<Map<String, Object>> rows = engine.evaluate(version, rules.decisionName(), f);
            List<String> matched = new ArrayList<>();
            for (Map<String, Object> row : rows) {
                String ruleCode = (String) row.get("ruleCode");
                matched.add(ruleCode);
                String scope = Objects.toString(row.get("scope"), "DEAL");
                String documentCode = (String) row.get("documentCode");
                String key = "PARTY".equals(scope) ? documentCode + "|" + partyId : documentCode;
                Draft d = selected.computeIfAbsent(key, k -> new Draft(
                        ((Number) row.get("sequence")).intValue(), documentCode, (String) row.get("docgenType"),
                        scope, "PARTY".equals(scope) ? partyId : null, (String) row.get("mergeUnder")));
                if (!d.ruleCodes.contains(ruleCode)) d.ruleCodes.add(ruleCode);
            }
            evaluations.add(new PartyEvaluation(partyId, ruleInputs(f), matched));
        }
        if (selected.isEmpty()) throw new NoDocumentsSelectedException(version.version(), evaluations);

        List<String> warnings = new ArrayList<>();
        List<SelectedDocument> documents = selected.values().stream()
                .sorted(Comparator.comparingInt((Draft d) -> d.sequence)
                        .thenComparing(d -> d.partyId == null ? "" : d.partyId))
                .map(d -> {
                    PreviewRequest preview = null;
                    if (previews.supports(d.docgenType)) {
                        preview = previews.build(d.docgenType, d.documentCode, application, party(application, d.partyId), requestId, decisionId);
                    } else {
                        warnings.add(d.documentCode + (d.partyId == null ? "" : " for " + d.partyId)
                                + " (rule " + String.join(",", d.ruleCodes) + ") has no DocGen template yet; no preview request built");
                    }
                    return new SelectedDocument(d.sequence, d.documentCode, d.docgenType, d.scope, d.partyId,
                            d.mergeUnder, List.copyOf(d.ruleCodes), preview);
                })
                .toList();

        DecisionResponse response = new DecisionResponse(decisionId, requestId, applicationId, referenceDate,
                new DecisionResponse.RuleRef(version.ruleSet(), version.version(), version.sha256(), selection),
                documents, evaluations, warnings, Instant.now());
        writeAudit(response);
        return response;
    }

    private static Map<String, Object> ruleInputs(Map<String, Object> f) {
        Map<String, Object> copy = new LinkedHashMap<>(f);
        copy.remove("partyId");
        return copy;
    }

    private static JsonNode party(JsonNode application, String partyId) {
        if (partyId == null) return null;
        for (JsonNode p : application.path("parties")) {
            if (partyId.equals(p.path("partyId").asText())) return p;
        }
        return null;
    }

    private void writeAudit(DecisionResponse r) {
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("decisionId", r.decisionId());
        line.put("requestId", r.requestId());
        line.put("applicationId", r.applicationId());
        line.put("referenceDate", r.referenceDate().toString());
        line.put("ruleSet", r.rules().ruleSet());
        line.put("ruleVersion", r.rules().version());
        line.put("ruleSha256", r.rules().sha256());
        line.put("selection", r.rules().selection());
        line.put("evaluations", r.evaluations());
        line.put("documents", r.documents().stream()
                .map(d -> d.documentCode() + (d.partyId() == null ? "" : "@" + d.partyId())).toList());
        try {
            audit.info(mapper.writeValueAsString(line));
        } catch (JsonProcessingException e) {
            audit.info(line.toString());
        }
    }

    private static final class Draft {
        final int sequence;
        final String documentCode;
        final String docgenType;
        final String scope;
        final String partyId;
        final String mergeUnder;
        final List<String> ruleCodes = new ArrayList<>();

        Draft(int sequence, String documentCode, String docgenType, String scope, String partyId, String mergeUnder) {
            this.sequence = sequence;
            this.documentCode = documentCode;
            this.docgenType = docgenType;
            this.scope = scope;
            this.partyId = partyId;
            this.mergeUnder = mergeUnder;
        }
    }
}
