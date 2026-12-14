package com.example.docgen.decisioning.preview;

import com.example.docgen.decisioning.config.DecisioningProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Builds the docgen-service request for a selected document from the application payload.
 * Which fields each DocGen document type needs is configuration ({@code docgen.preview.types}), not code.
 */
@Component
public class PreviewRequestBuilder {

    private final DecisioningProperties.Preview config;
    private final ObjectMapper mapper;

    public PreviewRequestBuilder(DecisioningProperties props, ObjectMapper mapper) {
        this.config = props.preview();
        this.mapper = mapper;
    }

    public boolean supports(String docgenType) {
        return docgenType != null && config.types().containsKey(docgenType);
    }

    /** @param party the party a PARTY-scoped document is generated for, or null for DEAL scope */
    public PreviewRequest build(String docgenType, String documentCode, JsonNode application, JsonNode party,
                                String requestId, String decisionId) {
        DecisioningProperties.PreviewType type = config.types().get(docgenType);
        ObjectNode body = mapper.createObjectNode();
        body.put("documentType", docgenType);
        body.put("requestId", requestId);
        // Which variant the rules chose (e.g. ..._DAILY_SIMPLE vs ..._DAILY_COMPOUND). docgen-service ignores it
        // today (one template per type); it lets DocGen pick a template variant later without changing this contract.
        body.put("documentCode", documentCode);
        for (String field : type.fields()) {
            if (application.has(field)) body.set(field, application.get(field).deepCopy());
        }
        if (party != null) {
            type.partyFields().forEach((target, source) -> {
                if (party.has(source)) body.set(target, party.get(source).deepCopy());
            });
        }
        String url = config.baseUrl() + config.path().replace("{type}", docgenType)
                + (config.query() == null || config.query().isBlank() ? "" : "?" + config.query());
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("X-Request-Id", requestId);
        headers.put("X-Decision-Id", decisionId);
        return new PreviewRequest("POST", url, headers, body);
    }
}
