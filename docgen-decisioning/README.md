# docgen-decisioning

Spring Boot service that decides **which documents to generate** for a loan application, using a
**DMN decision table** run by the embedded **Apache KIE DMN engine**. It replaces the YAML + Java
"decision tree" approach: the rules live in a versioned `.dmn` file that product owners can read and edit
in the KIE DMN editor, and the service loads them at runtime, so a rule change does not need a code release.

The response lists the selected documents, the rule version used, why each document was chosen, and the
**ready-made request for docgen-service** (the Aspose service next to this folder), so the caller sends it as-is to preview or generate the document.

```
caller ──POST application JSON──▶ docgen-decisioning  /api/v1/decisions/documents
                                     1. pick rule version (approved + effective on the application date, or pinned)
                                     2. extract facts per party (role, type, line type, rate, facility count, ...)
                                     3. evaluate the DMN decision table for each party (hit policy COLLECT)
                                     4. merge: DEAL documents once, PARTY documents once per party; sort by sequence
                                     5. build the docgen-service request for each document; audit log line
       ◀── documents + rule version/hash + matched rules + preview requests
caller ──POST preview.body to preview.url──▶ docgen-service /api/v1/documents/{type}  ──▶ PDF
```

## The rules

![Decision table in the KIE DMN editor](docs/decision-table-in-kie-editor.png)

`src/main/resources/rules/document-selection/1.1.0/document-selection.dmn`, opened in the KIE DMN editor.
Each row is one rule. In a cell, `"A","B"` means either value, `-` means any value, and `> 1` is a number test.
Every matching row adds its document (hit policy **C** = collect).

| Rule | When | Document | DocGen type | Scope |
|---|---|---|---|---|
| AGR-001 | borrower, new facility, daily simple interest | TERM_LOAN_AGREEMENT_DAILY_SIMPLE | TERM_LOAN_AGREEMENT | DEAL |
| AGR-002 | borrower, new facility, daily compound interest | TERM_LOAN_AGREEMENT_DAILY_COMPOUND | TERM_LOAN_AGREEMENT | DEAL |
| AMD-001 | borrower, line increase or amendment | AMENDMENT_AGREEMENT | *(no template yet)* | DEAL |
| SCH-001 | borrower, new facility or increase, more than 1 facility | FACILITY_SCHEDULE | FACILITY_SCHEDULE | DEAL |
| TAX-001 | individual/joint borrower, no tax form on file | TAXPAYER_FORM | TAXPAYER_FORM | PARTY |
| PSA-001 | individual/joint collateral provider, spousal consent required | SPOUSAL_CONSENT | *(no template yet)* | PARTY |
| ES-001 *(1.1.0 only)* | borrower prefers Spanish, new facility | LOAN_SUMMARY_ES | LOAN_SUMMARY_ES | DEAL |

How the YAML decision tree maps to the table:

| YAML decision tree | DMN decision table |
|---|---|
| `conditions` (all must match; a list means any value) | input columns; `"A","B"` = any of, `-` = any |
| `docTypes` | `documentCode` / `docgenType` output columns |
| `sequence` | `sequence` output column |
| `mergeUnder` | `mergeUnder` output column |
| `repeatPerParty` | `scope` = `PARTY` (once per party) or `DEAL` (once per application) |
| `enable: false` | delete the row in a new version (the old version keeps it for audit) |
| rule logic in Java (e.g. derived flags) | input facts derived in `FactExtractor`; every if-then lives in the table |

## Rule versions and which one is used

`src/main/resources/rules/document-selection/versions.json` is the registry:

| Version | Status | Effective from | Change |
|---|---|---|---|
| 1.0.0 | APPROVED | 2026-01-01 | initial rules |
| 1.1.0 | APPROVED | 2027-01-01 | adds ES-001 (Spanish loan summary) |

- **New request:** the APPROVED version with the latest `effectiveFrom` on or before the application's
  `applicationDate`. So a version can be published before the date it takes effect.
- **Regenerating a package:** pass `?ruleVersion=1.0.0` to get the same document set as the first time.
- **DRAFT** versions are used only when pinned, and only where `DOCGEN_RULES_ALLOW_DRAFT=true` (DEV/UAT).
- A published version is never edited: a change is a new version. Rolling back means approving the previous
  version again with a new effective date, or pinning.
- Every response and audit log line carries the rule set, version, SHA-256 of the `.dmn` file, the facts per party
  and the matched rule codes, so "why did this customer get this document?" can be answered later.

## API

| Method | Path | What it does |
|---|---|---|
| POST | `/api/v1/decisions/documents` | Decide documents for an application. `?ruleVersion=` pins a version |
| GET | `/api/v1/rules` | Loaded versions: status, effective date, rule count, SHA-256 |
| POST | `/api/v1/rules/reload` | Reload from the rule store after a publish. If any version is invalid, the loaded versions stay in use. Protect it (admin only) |
| GET | `/swagger-ui.html` | OpenAPI UI |

Response for `samples/application-new-facility.json` (trimmed):

```json
{
  "decisionId": "1725eaef-…",
  "requestId": "REQ-2026-12-14-0001",
  "referenceDate": "2026-12-14",
  "rules": { "ruleSet": "document-selection", "version": "1.0.0", "sha256": "27d2be27…", "selection": "EFFECTIVE_DATE" },
  "documents": [
    { "sequence": 10, "documentCode": "TERM_LOAN_AGREEMENT_DAILY_SIMPLE", "docgenType": "TERM_LOAN_AGREEMENT",
      "scope": "DEAL", "partyId": null, "mergeUnder": null, "ruleCodes": ["AGR-001"],
      "preview": { "method": "POST", "url": "http://localhost:8080/api/v1/documents/TERM_LOAN_AGREEMENT?format=pdf",
                   "headers": { "Content-Type": "application/json", "X-Request-Id": "REQ-2026-12-14-0001", "X-Decision-Id": "1725eaef-…" },
                   "body": { "documentType": "TERM_LOAN_AGREEMENT", "requestId": "…", "documentCode": "TERM_LOAN_AGREEMENT_DAILY_SIMPLE",
                             "agreement": {…}, "lender": {…}, "borrower": {…}, "facilities": […], "collateral": […], "covenants": […], "signers": […] } } },
    { "sequence": 20, "documentCode": "FACILITY_SCHEDULE", "ruleCodes": ["SCH-001"], "preview": { … } },
    { "sequence": 50, "documentCode": "SPOUSAL_CONSENT", "scope": "PARTY", "partyId": "P-002",
      "mergeUnder": "TERM_LOAN_AGREEMENT", "ruleCodes": ["PSA-001"], "preview": null }
  ],
  "evaluations": [
    { "partyId": "P-001", "facts": { "partyRole": "BORROWER", "partyType": "Entity", "lineType": "NEW_FACILITY",
        "interestRate": "DAILY_SIMPLE", "facilityCount": 3, "preferredLanguage": "en",
        "spousalConsentRequired": false, "taxFormOnFile": true }, "matchedRules": ["AGR-001", "SCH-001"] },
    { "partyId": "P-002", "facts": { "partyRole": "COLLATERAL_PROVIDER", "…": "…" }, "matchedRules": ["PSA-001"] }
  ],
  "warnings": [ "SPOUSAL_CONSENT for P-002 (rule PSA-001) has no DocGen template yet; no preview request built" ]
}
```

Errors are RFC 9457 `application/problem+json`: **400** when facts are missing (every error listed), **422** when no
rule matched (the response shows the facts the rules saw, so the missing rule is easy to spot) or the pinned
version is unknown / a draft, **500** if the engine fails (with an `errorId`).

Which application fields go into each DocGen request is configuration, in `application.yml` under
`docgen.preview.types`. PARTY-scoped documents take party fields as well (e.g. `taxpayer` for TAXPAYER_FORM).

## Run it

```bash
mvn test                                     # 22 tests: rule loading, 10 business test cases, API
mvn package -DskipTests
java -jar target/docgen-decisioning.jar      # http://localhost:8081/swagger-ui.html

# end to end with docgen-service (Aspose) on 8080:
cd ../docgen-service && java -jar target/docgen-service.jar &
cd ../docgen-decisioning/clients/curl && ./examples.sh     # decides, then posts each preview request; PDFs in out/
```

The 22 tests include `DecisionApiTest`, which checks every preview body against the docgen-service JSON Schemas
in `../docgen-service/src/main/resources/schemas`, so a mapping change that would break DocGen fails the build.

| Variable | Default | Purpose |
|---|---|---|
| `DOCGEN_RULES_LOCATION` | `classpath:/rules/` | Rule store. In DEV/UAT/PROD use e.g. `file:/opt/docgen/rules/` (volume synced from the rules repo) |
| `DOCGEN_RULES_ALLOW_DRAFT` | `false` | Allow pinned DRAFT versions (DEV/UAT only) |
| `DOCGEN_PREVIEW_BASE_URL` | `http://localhost:8080` | docgen-service address used in the preview requests |

## Changing a rule (the business path)

1. Open the `.dmn` file in the KIE DMN editor: VS Code extension "DMN Editor", or KIE Sandbox. For example,
   change a row, or right-click a row number to add one.
2. Save it as a new version folder (e.g. `1.2.0/`) and add a `DRAFT` entry to `versions.json`.
3. Add or update test cases in `src/test/resources/golden/document-selection-cases.json` (facts in, expected rule codes out).
4. Pull request → CI runs `mvn test`: the model must compile, every test case must pass, and every preview body must still match the DocGen schemas.
5. After sign-off, set the status to `APPROVED` with an `effectiveFrom` date, publish the rule files to the rule store, and call `POST /api/v1/rules/reload`.
   The same files go to PROD; nobody edits in PROD.

Adding a new fact (a new input column) is a developer change: add it in `FactExtractor` and as an input in the table.

## Dependencies

Only one rules dependency is needed: `org.kie:kie-dmn-core`, with versions managed by `org.drools:drools-bom` (`drools.version`
in `pom.xml`, 10.2.0 here). Set `drools.version` to the version your organization already approves. Not needed:
`drools-decisiontables`, `drools-mvel`, `drools-xml-support`, `kmodule.xml` or `kie-maven-plugin`, because rules are
loaded at runtime rather than compiled into the jar.

## Project layout

```
src/main/java/com/example/docgen/decisioning/
  api/        DecisionController, RulesController, ApiExceptionHandler
  decision/   FactExtractor (payload -> facts per party), DocumentSelectionEngine (runs DMN),
              DocumentDecisionService (version pick, merge, sort, previews, audit)
  preview/    PreviewRequestBuilder (docgen-service request per document, from config)
  rules/      RuleRepository (load + validate + hash versions, pick version), RuleVersion, RuleStatus
src/main/resources/
  rules/document-selection/versions.json, 1.0.0/…dmn, 1.1.0/…dmn
  samples/    application-new-facility.json, application-individual-spanish.json, application-line-increase.json
src/test/resources/golden/document-selection-cases.json   business test cases
clients/curl/examples.sh                                  decide + preview, end to end
```

## Not in this sample

- The rule store and publish pipeline (Git repo for rules, CI, versioned artifact, promotion between environments): here the rule files sit on the classpath.
- Security on `/api/v1/rules/reload` and on the decision API.
- Template variants in docgen-service: `TERM_LOAN_AGREEMENT_DAILY_SIMPLE` and `…_DAILY_COMPOUND` both call
  `TERM_LOAN_AGREEMENT` today. `documentCode` is passed in the body so DocGen can choose a variant later.
- Persisting the decision (the audit line is logged; a real service would also store it with the generated documents).
