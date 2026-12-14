package com.example.docgen.decisioning.decision;

import java.util.List;

/** No rule matched any party: usually a missing rule. Returned as an error so the gap is visible. */
public class NoDocumentsSelectedException extends RuntimeException {
    private final String ruleVersion;
    private final List<PartyEvaluation> evaluations;

    public NoDocumentsSelectedException(String ruleVersion, List<PartyEvaluation> evaluations) {
        super("No rule in version " + ruleVersion + " matched this application");
        this.ruleVersion = ruleVersion;
        this.evaluations = evaluations;
    }

    public String ruleVersion() { return ruleVersion; }
    public List<PartyEvaluation> evaluations() { return evaluations; }
}
