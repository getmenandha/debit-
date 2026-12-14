package com.example.docgen.decisioning.rules;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.kie.dmn.api.core.DMNModel;
import org.kie.dmn.api.core.DMNRuntime;

import java.time.LocalDate;

/** One loaded, validated version of a rule set. Immutable. */
public record RuleVersion(
        String ruleSet,
        String version,
        RuleStatus status,
        LocalDate effectiveFrom,
        String sha256,
        int ruleCount,
        String approvedBy,
        String notes,
        @JsonIgnore DMNRuntime runtime,
        @JsonIgnore DMNModel model) {
}
