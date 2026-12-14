package com.example.docgen.decisioning;

import com.example.docgen.decisioning.decision.DocumentSelectionEngine;
import com.example.docgen.decisioning.rules.RuleRepository;
import com.example.docgen.decisioning.rules.RuleVersion;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Business test cases for the decision table: facts in, expected rule codes out.
 * Product owners can add cases to golden/document-selection-cases.json; CI runs them on every rule change.
 */
@SpringBootTest
class DocumentSelectionGoldenTest {

    @Autowired RuleRepository rules;
    @Autowired DocumentSelectionEngine engine;
    @Autowired ObjectMapper mapper;

    @TestFactory
    Stream<DynamicTest> goldenCases() throws Exception {
        JsonNode cases;
        try (InputStream in = getClass().getResourceAsStream("/golden/document-selection-cases.json")) {
            cases = mapper.readTree(in);
        }
        List<DynamicTest> tests = new ArrayList<>();
        for (JsonNode c : cases) {
            tests.add(DynamicTest.dynamicTest("v" + c.get("version").asText() + ": " + c.get("name").asText(), () -> {
                RuleVersion version = rules.resolve(null, c.get("version").asText());
                Map<String, Object> facts = new LinkedHashMap<>();
                c.get("facts").fields().forEachRemaining(e -> facts.put(e.getKey(), toJava(e.getValue())));
                List<String> matched = engine.evaluate(version, rules.decisionName(), facts).stream()
                        .map(row -> (String) row.get("ruleCode")).toList();
                List<String> expected = new ArrayList<>();
                c.get("expectedRules").forEach(n -> expected.add(n.asText()));
                assertThat(matched).containsExactlyInAnyOrderElementsOf(expected);
            }));
        }
        return tests.stream();
    }

    private static Object toJava(JsonNode v) {
        if (v.isNull()) return null;
        if (v.isBoolean()) return v.asBoolean();
        if (v.isNumber()) return new BigDecimal(v.asText());
        return v.asText();
    }
}
