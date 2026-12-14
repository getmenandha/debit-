package com.example.docgen.decisioning.decision;

import java.util.List;
import java.util.Map;

/** What the rules saw for one party and which rows matched: the "why" behind each document. */
public record PartyEvaluation(String partyId, Map<String, Object> facts, List<String> matchedRules) {
}
