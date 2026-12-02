# Document generation POC: scope and extended scope (2 slides)

| File | What it is |
|---|---|
| `poc-scope-deck.pptx` | **PowerPoint version**: editable text and shapes, speaker notes, 16:9 |
| `poc-scope-deck.pdf` | Both slides, 16:9, for sharing or presenting |
| `poc-scope.png`, `extended-scope.png` | One image per slide |
| `poc-scope-deck.html` | Both slides as one web page (open in a browser) |
| `source/pptx/` | Script that builds the .pptx (`npm install pptxgenjs jszip && node build.js out.pptx`) |
| `source/` | Editable source: `deck.json` (order, title, fonts), `deck.css` (shared styles), `slides/*.html` (one file per slide, speaker notes in `<aside>`) |

The live, editable deck is in Claude: https://claude.ai/artifact/WeWegbSuRVBhqZuezVRJaf
(private to its owner until shared). This folder is a snapshot of it, taken 3 Dec 2026.

- **Slide 1, POC scope:** two rendering paths in one standalone micro app. Path A calls the CWLP
  APIs (Tungsten); path B is the Aspose-based `docgen-service` in this repo. Embedding in Credit
  Platform comes after the POC.
- **Slide 2, extended scope:** the lending document micro app (micro front end and DocGen
  microservice), DocuSign, DocHub archive, bulk upload, packages and document domains; Jasper
  noted as an option to explore.
