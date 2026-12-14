package com.example.docgen.decisioning.preview;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Map;

/** The exact HTTP request to send to docgen-service to preview / generate one document. */
public record PreviewRequest(String method, String url, Map<String, String> headers, JsonNode body) {
}
