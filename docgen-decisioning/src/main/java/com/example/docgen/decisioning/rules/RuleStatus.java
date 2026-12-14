package com.example.docgen.decisioning.rules;

/** Lifecycle of a published rule version. Published versions are never edited; a change is a new version. */
public enum RuleStatus {
    /** Edited by business / developers; usable only when pinned and only where drafts are allowed (DEV/UAT). */
    DRAFT,
    /** Reviewed and signed off; used for requests whose reference date is on or after its effective date. */
    APPROVED,
    /** Kept for audit and regeneration of old packages when pinned; never chosen automatically. */
    RETIRED
}
