package com.example.docgen.decisioning.api;

import com.example.docgen.decisioning.decision.InvalidApplicationException;
import com.example.docgen.decisioning.decision.NoDocumentsSelectedException;
import com.example.docgen.decisioning.decision.RuleEvaluationException;
import com.example.docgen.decisioning.rules.RuleSetException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

/** Errors as RFC 9457 application/problem+json. */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(InvalidApplicationException.class)
    ProblemDetail invalid(InvalidApplicationException e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        p.setTitle("Invalid application payload");
        p.setProperty("errors", e.errors());
        return p;
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, DateTimeParseException.class})
    ProblemDetail unreadable(Exception e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        p.setTitle("Invalid application payload");
        p.setProperty("errors", List.of(e.getMessage()));
        return p;
    }

    @ExceptionHandler(NoDocumentsSelectedException.class)
    ProblemDetail none(NoDocumentsSelectedException e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
        p.setTitle("No documents selected");
        p.setProperty("ruleVersion", e.ruleVersion());
        p.setProperty("evaluations", e.evaluations());
        return p;
    }

    @ExceptionHandler(RuleSetException.class)
    ProblemDetail ruleSet(RuleSetException e) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
        p.setTitle("Rule version problem");
        return p;
    }

    @ExceptionHandler(RuleEvaluationException.class)
    ProblemDetail evaluation(RuleEvaluationException e) {
        String errorId = UUID.randomUUID().toString();
        log.error("Rule evaluation failed errorId={}: {}", errorId, e.getMessage());
        ProblemDetail p = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Rule evaluation failed");
        p.setProperty("errorId", errorId);
        return p;
    }
}
