package com.example.docgen.decisioning.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "docgen")
public record DecisioningProperties(Rules rules, Preview preview) {

    /**
     * @param location   folder holding {ruleSet}/versions.json and the versioned .dmn files
     * @param ruleSet    rule set to load, e.g. document-selection
     * @param allowDraft whether a pinned DRAFT version may be used (DEV/UAT only)
     */
    public record Rules(String location, String ruleSet, boolean allowDraft) {}

    /**
     * @param baseUrl docgen-service base URL
     * @param path    path template, {type} is replaced by the DocGen document type
     * @param query   query string added to every preview request
     * @param types   which application fields each DocGen document type needs
     */
    public record Preview(String baseUrl, String path, String query, Map<String, PreviewType> types) {}

    /**
     * @param fields      top-level fields copied from the application payload
     * @param partyFields for PARTY-scoped documents: target field -> field of the party it is generated for
     */
    public record PreviewType(List<String> fields, Map<String, String> partyFields) {
        public PreviewType {
            fields = fields == null ? List.of() : fields;
            partyFields = partyFields == null ? Map.of() : partyFields;
        }
    }
}
