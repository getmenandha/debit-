package com.example.docgen.decisioning.decision;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the application payload into the facts the decision table reads, one set per party.
 *
 * Keep this class to reading and simple derivation (counts, defaults). Any "if this then that document"
 * logic belongs in the DMN table, so business can see and change it. If a new rule needs a new fact,
 * add it here and as an input column in the table.
 */
@Component
public class FactExtractor {

    public List<Map<String, Object>> extract(JsonNode application) {
        List<String> errors = new ArrayList<>();
        JsonNode deal = application.path("deal");
        String lineType = text(deal, "lineType");
        String interestRate = text(deal, "interestRate");
        if (lineType == null) errors.add("/deal/lineType is required");
        if ("NEW_FACILITY".equals(lineType) && interestRate == null) {
            errors.add("/deal/interestRate is required for a NEW_FACILITY");
        }
        String language = text(deal, "preferredLanguage");
        BigDecimal facilityCount = BigDecimal.valueOf(application.path("facilities").size());

        JsonNode parties = application.path("parties");
        if (!parties.isArray() || parties.isEmpty()) errors.add("/parties must list at least one party");

        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 0; i < parties.size(); i++) {
            JsonNode p = parties.get(i);
            String partyId = text(p, "partyId");
            String role = text(p, "role");
            String type = text(p, "type");
            if (partyId == null) errors.add("/parties/" + i + "/partyId is required");
            if (role == null) errors.add("/parties/" + i + "/role is required");
            if (type == null) errors.add("/parties/" + i + "/type is required");

            Map<String, Object> facts = new LinkedHashMap<>();
            facts.put("partyId", partyId);                 // not a rule input; identifies the evaluation
            facts.put("partyRole", role);
            facts.put("partyType", type);
            facts.put("lineType", lineType);
            facts.put("interestRate", interestRate);
            facts.put("facilityCount", facilityCount);
            facts.put("preferredLanguage", language == null ? "en" : language);
            facts.put("spousalConsentRequired", p.path("spousalConsentRequired").asBoolean(false));
            facts.put("taxFormOnFile", p.path("taxFormOnFile").asBoolean(false));
            result.add(facts);
        }
        if (!errors.isEmpty()) throw new InvalidApplicationException(errors);
        return result;
    }

    private static String text(JsonNode node, String field) {
        JsonNode v = node.path(field);
        return v.isTextual() && !v.asText().isBlank() ? v.asText() : null;
    }
}
