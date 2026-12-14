package com.example.docgen.decisioning.api;

import com.example.docgen.decisioning.decision.DecisionResponse;
import com.example.docgen.decisioning.decision.DocumentDecisionService;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/decisions")
public class DecisionController {

    private final DocumentDecisionService service;

    public DecisionController(DocumentDecisionService service) {
        this.service = service;
    }

    @Operation(summary = "Decide which documents to generate",
            description = "Evaluates the document-selection rules for each party and returns the documents, "
                    + "the rule version used, why each was chosen, and the ready-made docgen-service request for each.")
    @PostMapping(path = "/documents", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public DecisionResponse decide(
            @RequestBody JsonNode application,
            @Parameter(description = "Pin a rule version, e.g. when regenerating a package decided earlier")
            @RequestParam(name = "ruleVersion", required = false) String ruleVersion) {
        return service.decide(application, ruleVersion);
    }
}
