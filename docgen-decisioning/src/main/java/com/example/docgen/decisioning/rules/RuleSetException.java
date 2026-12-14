package com.example.docgen.decisioning.rules;

/** A rule set could not be loaded, or no usable version exists for a request. */
public class RuleSetException extends RuntimeException {
    public RuleSetException(String message) { super(message); }
    public RuleSetException(String message, Throwable cause) { super(message, cause); }
}
