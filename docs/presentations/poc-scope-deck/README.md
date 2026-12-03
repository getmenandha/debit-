# Lending Legal Document micro app: POC, architecture and plan (4 slides)

| File | What it is |
|---|---|
| `lending-legal-document-deck.pptx` | **PowerPoint**: editable text and shapes, speaker notes, 16:9 |
| `lending-legal-document-deck.pdf` | All four slides, for sharing |
| `slide-1-poc-scope.png` … `slide-4-what-it-delivers.png` | One image per slide |
| `lending-legal-document-deck.html` | All slides as one web page |
| `source/` | Editable source of the web deck: `deck.json`, `deck.css`, `slides/*.html` (speaker notes in `<aside>`) |
| `source/pptx/` | Script that builds the .pptx: `npm install pptxgenjs jszip && node build.js out.pptx` |

The live, editable deck is in Claude: https://claude.ai/artifact/WeWegbSuRVBhqZuezVRJaf
(private to its owner until shared). This folder is a snapshot taken 3 Dec 2026.

1. **POC scope:** two rendering paths in one standalone micro app: the CWLP APIs (Tungsten) and
   our Aspose-based `docgen-service` (in this repo). Embedding in Credit Platform comes after the POC.
2. **Architecture:** who calls the micro app, the micro front end and DocGen microservice, engine
   options (Aspose proposed, CWLP/Tungsten for comparison, Jasper to explore), DocuSign and DocHub,
   template management, document domains, and the tech stack (Angular/React, Spring Boot + Aspose,
   MongoDB, OpenShift on premises).
3. **Plan (tentative):** timeline Dec–Jul, about 6 FTE, about 1,100 Devin ACUs.
4. **What the build delivers:** six capabilities, business and technology.
