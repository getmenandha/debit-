package com.example.docgen.decisioning.api;

import com.example.docgen.decisioning.rules.RuleRepository;
import com.example.docgen.decisioning.rules.RuleVersion;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/rules")
public class RulesController {

    private final RuleRepository rules;

    public RulesController(RuleRepository rules) {
        this.rules = rules;
    }

    @Operation(summary = "Loaded rule versions with status, effective date and hash")
    @GetMapping
    public List<RuleVersion> versions() {
        return rules.versions();
    }

    @Operation(summary = "Reload rule versions from the rule store",
            description = "Called after a new version is published. If any version fails validation, "
                    + "the versions already loaded stay in use and the error is returned. "
                    + "Protect this endpoint (admin role / internal network only).")
    @PostMapping("/reload")
    public List<RuleVersion> reload() {
        return rules.reload();
    }
}
