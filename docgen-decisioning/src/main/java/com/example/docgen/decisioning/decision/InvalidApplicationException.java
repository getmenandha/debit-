package com.example.docgen.decisioning.decision;

import java.util.List;

/** The application payload is missing facts the rules need. */
public class InvalidApplicationException extends RuntimeException {
    private final List<String> errors;

    public InvalidApplicationException(List<String> errors) {
        super("Application payload is missing facts the rules need");
        this.errors = List.copyOf(errors);
    }

    public List<String> errors() { return errors; }
}
