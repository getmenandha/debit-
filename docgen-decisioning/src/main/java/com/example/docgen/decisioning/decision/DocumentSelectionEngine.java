package com.example.docgen.decisioning.decision;

import com.example.docgen.decisioning.rules.RuleVersion;
import org.kie.dmn.api.core.DMNContext;
import org.kie.dmn.api.core.DMNResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** Runs the "Document Selection" DMN decision for one set of facts. Stateless and thread-safe. */
@Component
public class DocumentSelectionEngine {

    /** @return one map per matched row: ruleCode, documentCode, docgenType, scope, sequence, mergeUnder */
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> evaluate(RuleVersion rules, String decisionName, Map<String, Object> facts) {
        DMNContext ctx = rules.runtime().newContext();
        facts.forEach(ctx::set);
        DMNResult result = rules.runtime().evaluateDecisionByName(rules.model(), decisionName, ctx);
        if (result.hasErrors()) {
            throw new RuleEvaluationException("Rule version " + rules.version() + ": " + result.getMessages());
        }
        Object out = result.getDecisionResultByName(decisionName).getResult();
        return out == null ? List.of() : (List<Map<String, Object>>) out;
    }
}
