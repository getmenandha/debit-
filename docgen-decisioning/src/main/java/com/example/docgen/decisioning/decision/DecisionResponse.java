package com.example.docgen.decisioning.decision;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Response of the decisioning API: which documents, decided by which rule version, and why. */
public record DecisionResponse(
        String decisionId,
        String requestId,
        String applicationId,
        LocalDate referenceDate,
        RuleRef rules,
        List<SelectedDocument> documents,
        List<PartyEvaluation> evaluations,
        List<String> warnings,
        Instant decidedAt) {

    /**
     * @param selection EFFECTIVE_DATE (latest approved version effective on the reference date) or PINNED
     */
    public record RuleRef(String ruleSet, String version, String sha256, String selection) {}
}
