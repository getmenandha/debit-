package com.example.docgen.decisioning.decision;

/** The DMN engine reported an error while evaluating the decision. */
public class RuleEvaluationException extends RuntimeException {
    public RuleEvaluationException(String message) { super(message); }
}
