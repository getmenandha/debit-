package com.example.docgen.decisioning.decision;

import com.example.docgen.decisioning.preview.PreviewRequest;

import java.util.List;

/**
 * One document to generate.
 *
 * @param scope       DEAL: once per application; PARTY: once per party it matched for
 * @param partyId     set for PARTY-scoped documents
 * @param docgenType  DocGen document type to call, or null when no DocGen template exists yet
 * @param mergeUnder  documentCode of the document this one is signed / packaged with, if any
 * @param ruleCodes   rule rows that selected it
 * @param preview     ready-to-send request for docgen-service, or null (see warnings)
 */
public record SelectedDocument(
        int sequence,
        String documentCode,
        String docgenType,
        String scope,
        String partyId,
        String mergeUnder,
        List<String> ruleCodes,
        PreviewRequest preview) {
}
