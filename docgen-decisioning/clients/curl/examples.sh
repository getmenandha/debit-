#!/usr/bin/env bash
# Decide documents with docgen-decisioning, then send each preview request to docgen-service.
# Needs curl and jq. Start both services first (decisioning on 8081, docgen-service on 8080).
set -euo pipefail
DECIDE=${DECIDE:-http://localhost:8081}
SAMPLES=${SAMPLES:-../../src/main/resources/samples}
OUT=${OUT:-out}
mkdir -p "$OUT"

echo "== Rule versions loaded"
curl -s "$DECIDE/api/v1/rules" | jq -r '.[] | "\(.version)  \(.status)  effective \(.effectiveFrom)  rules=\(.ruleCount)  sha256=\(.sha256[0:12])"'

for app in application-new-facility application-individual-spanish application-line-increase; do
  echo
  echo "== $app"
  curl -s -X POST "$DECIDE/api/v1/decisions/documents" -H 'Content-Type: application/json' \
       --data @"$SAMPLES/$app.json" > "$OUT/$app.decision.json"
  jq -r '"rule version \(.rules.version) (\(.rules.selection))", (.documents[] | "  \(.sequence)  \(.documentCode)\(if .partyId then " @"+.partyId else "" end)  rules=\(.ruleCodes|join(","))"), (.warnings[] | "  warning: \(.)")' \
     "$OUT/$app.decision.json"

  # Preview: send each ready-made request to docgen-service as-is
  jq -c '.documents[] | select(.preview != null) | .preview' "$OUT/$app.decision.json" | while read -r p; do
    url=$(jq -r '.url' <<<"$p")
    file="$OUT/$app-$(jq -r '.body.documentType' <<<"$p" | tr 'A-Z_' 'a-z-').pdf"
    code=$(curl -s -o "$file" -w '%{http_code}' -X POST "$url" \
                -H 'Content-Type: application/json' \
                -H "X-Request-Id: $(jq -r '.headers["X-Request-Id"]' <<<"$p")" \
                --data "$(jq -c '.body' <<<"$p")") || code=000
    echo "  preview $url -> HTTP $code ${file}"
  done
done

echo
echo "== Same Spanish application, pinned to rule version 1.0.0 (regeneration)"
curl -s -X POST "$DECIDE/api/v1/decisions/documents?ruleVersion=1.0.0" -H 'Content-Type: application/json' \
     --data @"$SAMPLES/application-individual-spanish.json" | jq -r '"rule version \(.rules.version) (\(.rules.selection))", (.documents[] | "  \(.documentCode)")'
