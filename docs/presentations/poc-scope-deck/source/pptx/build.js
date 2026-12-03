// Builds the Lending Legal Document micro app deck (4 slides) as a native .pptx.
//   npm install pptxgenjs jszip && node build.js out.pptx
const path = require("path");
const pptxgen = require("pptxgenjs");
const { applyTheme } = require(process.env.APPLY_THEME || "./apply_theme.js");
const NOTES = require(path.join(__dirname, "notes.json"));

const THEME = {
  name: "Lending Legal Document",
  headFontFace: "Arial",
  bodyFontFace: "Arial",
  colors: {
    dk1: "14213D", lt1: "FFFFFF", dk2: "3D4A5C", lt2: "F5F6F8",
    accent1: "1F5FD1", accent2: "F2A65A", accent3: "1F2F57", accent4: "26396A",
    accent5: "C3CDE3", accent6: "E3E8F0", hlink: "1F5FD1", folHlink: "5A6E9C",
  },
};
// Extra tints used on the architecture slide (not theme colours)
const X = { extFill: "FCEFE2", extLine: "E9B47F", extText: "5C3A12", appFill: "E8EEF9", boxLine: "D5DCE6", tech: "6F9BEA", dashed: "8A96AA" };

const OUT = process.argv[2] || "poc-scope-deck.pptx";
const pres = new pptxgen();
pres.layout = "LAYOUT_WIDE"; // 13.333 x 7.5 in
pres.title = "Lending Legal Document micro app — POC, architecture, plan";
pres.theme = { headFontFace: THEME.headFontFace, bodyFontFace: THEME.bodyFontFace };
const C = pres.SchemeColor;
const L = 0.89, W = 13.333 - 2 * L, R = L + W;

function layout(name, bg, eyebrowColor, titleColor, ledeColor, withLede) {
  const objects = [
    { placeholder: { options: { name: "eyebrow", type: "body", x: L, y: 0.5, w: W, h: 0.3, fontSize: 13, bold: true,
        charSpacing: 1.5, color: eyebrowColor, margin: 0, valign: "top" }, text: "" } },
    { placeholder: { options: { name: "title", type: "title", x: L, y: 0.82, w: W, h: 0.62, fontSize: 32, bold: true,
        align: "left", color: titleColor, margin: 0, valign: "top" }, text: "" } },
  ];
  if (withLede) objects.push({ placeholder: { options: { name: "lede", type: "body", x: L, y: 1.45, w: W, h: 0.55,
      fontSize: 15, color: ledeColor, margin: 0, valign: "top" }, text: "" } });
  pres.defineSlideMaster({ title: name, background: { color: bg }, objects });
}
layout("CONTENT_LIGHT", THEME.colors.lt2, C.accent1, C.text1, C.text2, true);
layout("TITLE_ONLY_LIGHT", THEME.colors.lt2, C.accent1, C.text1, C.text2, false);
layout("CONTENT_DARK", THEME.colors.dk1, C.accent2, C.background1, C.accent5, true);

const T = (slide, text, o) => slide.addText(text, Object.assign({ isTextBox: true, margin: 0, valign: "top" }, o));
const pill = (slide, name, text, x, y, w, fill, color, o = {}) =>
  slide.addText(text, Object.assign({ objectName: name, isTextBox: true, shape: pres.ShapeType.roundRect, rectRadius: 0.17,
    x, y, w, h: 0.36, fill: { color: fill }, color, fontSize: 12.5, align: "center", valign: "middle", margin: 0 }, o));
const bullets = (items, o = {}) => items.map((t, i) => ({ text: t, options: Object.assign({ bullet: { indent: 12 }, breakLine: i < items.length - 1 }, o) }));

// ============ Slide 1: POC scope ============
pres.addSection({ title: "POC scope" });
const s1 = pres.addSlide({ masterName: "CONTENT_LIGHT", sectionTitle: "POC scope" });
s1.addText("DOCUMENT GENERATION · POC SCOPE", { placeholder: "eyebrow" });
s1.addText("POC: two rendering paths, one micro app", { placeholder: "title" });
s1.addText("A standalone document micro app on the modern stack, with better document viewing; built to be reused, embedded in CP later and carried into the target state.", { placeholder: "lede" });
{
  const cardY = 2.15, cardH = 3.45, gap = 0.35, cardW = (W - gap) / 2;
  const cards = [
    { x: L, tag: "Path A · existing API", tagFill: C.accent2, tagColor: C.text1, name: "Tungsten (CWLP APIs)",
      flow: [["Micro app viewer", 1.75, false], ["CWLP API", 1.1, true], ["PDF", 0.7, false]], ef: C.accent2, ec: C.text1,
      points: ["Call the existing CWLP APIs (Tungsten)", "Show the returned PDF in the micro app’s doc viewer"] },
    { x: L + cardW + gap, tag: "Path B · our new API", tagFill: C.accent1, tagColor: C.background1, name: "Aspose (our DocGen API)",
      flow: [["Micro app viewer", 1.75, false], ["Aspose API", 1.25, true], ["PDF/UA", 0.95, false]], ef: C.accent1, ec: C.background1,
      points: ["Turn a typical existing PDF into a Word template, with Aspose notation for fields, repeating rows and conditions",
               "Our Spring Boot API fills it from a JSON payload; Aspose renders an accessible PDF",
               "Shown in the same micro app viewer as Path A"] },
  ];
  for (const c of cards) {
    const ix = c.x + 0.3, iw = cardW - 0.6;
    s1.addShape(pres.ShapeType.roundRect, { objectName: c.name + " card", x: c.x, y: cardY, w: cardW, h: cardH, rectRadius: 0.15,
      fill: { color: C.background1 }, line: { color: C.accent6, width: 1 } });
    pill(s1, c.name + " tag", c.tag, ix, cardY + 0.25, 2.2, c.tagFill, c.tagColor, { bold: true, fontSize: 12, h: 0.32 });
    T(s1, c.name, { objectName: c.name + " title", x: ix, y: cardY + 0.65, w: iw, h: 0.42, fontSize: 20, bold: true, color: C.text1, valign: "middle" });
    let fx = ix;
    c.flow.forEach(([t, w, engine], i) => {
      pill(s1, c.name + " flow " + (i + 1), t, fx, cardY + 1.15, w, engine ? c.ef : C.background2, engine ? c.ec : C.text1,
        engine ? {} : { line: { color: C.accent6, width: 1 } });
      fx += w;
      if (i < c.flow.length - 1) { T(s1, "→", { objectName: "Flow arrow", x: fx + 0.03, y: cardY + 1.15, w: 0.3, h: 0.36, fontSize: 14, color: C.text2, align: "center", valign: "middle" }); fx += 0.36; }
    });
    T(s1, bullets(c.points), { objectName: c.name + " points", x: ix, y: cardY + 1.7, w: iw, h: cardH - 1.85, fontSize: 14, color: C.text2, paraSpaceAfter: 6 });
  }
  T(s1, [{ text: "Compared on: ", options: { bold: true, color: C.text1 } },
         { text: "authoring effort · dynamic rows and conditions · accessibility (PDF/UA) · ease of integration · licence and hosting", options: { color: C.text2 } }],
    { objectName: "Compared on", x: L, y: 5.75, w: W, h: 0.35, fontSize: 14, valign: "middle" });
  s1.addText([{ text: "POC outcome: ", options: { bold: true, color: C.background1 } },
              { text: "both paths demoed in the standalone micro app, a side-by-side scorecard, and an engine recommendation", options: { color: C.background1, breakLine: true } },
              { text: "Not in the POC: embedding in CP, e-signature, archive, bulk upload and packages (part of the build)", options: { color: C.accent5 } }],
    { objectName: "POC outcome", isTextBox: true, shape: pres.ShapeType.roundRect, rectRadius: 0.12, x: L, y: 6.25, w: W, h: 0.8,
      fill: { color: C.text1 }, fontSize: 14, margin: [18, 18, 6, 6], valign: "middle", paraSpaceAfter: 4 });
  s1.addNotes(NOTES["poc-scope"]);
}

// ============ Slide 2: Architecture ============
pres.addSection({ title: "Architecture" });
const s2 = pres.addSlide({ masterName: "TITLE_ONLY_LIGHT", sectionTitle: "Architecture" });
s2.addText("ARCHITECTURE · ALL PROPOSALS IN ONE VIEW", { placeholder: "eyebrow" });
s2.addText("Lending Legal Document micro app: architecture", { placeholder: "title" });
{
  const lblY = 1.55, top = 1.92, c1w = 2.36, aw = 0.39, g = 0.19;
  const c2x = L + c1w + g + aw + g, c2w = 5.28, c3x = c2x + c2w + g + aw + g;
  const label = (t, x, w) => T(s2, t, { objectName: t + " label", x, y: lblY, w, h: 0.3, fontSize: 13, bold: true, color: C.accent1, valign: "middle" });
  label("Who uses it", L, c1w); label("Doc micro app (modern stack, reusable)", c2x, c2w); label("Connects to", c3x, c1w);
  const box = (title, sub, x, y, w, h, ext) => s2.addText([
      { text: title, options: { bold: true, fontSize: 13.5, color: ext ? X.extText : C.text1, breakLine: true } },
      { text: sub, options: { fontSize: 12, color: ext ? X.extText : C.text2 } }],
    { objectName: title, isTextBox: true, shape: pres.ShapeType.roundRect, rectRadius: 0.1, x, y, w, h,
      fill: { color: ext ? X.extFill : C.background1 }, line: { color: ext ? X.extLine : X.boxLine, width: 1 },
      margin: [8, 10, 6, 6], valign: "top", paraSpaceAfter: 2 });
  const bh = 0.97, bg = 0.12;
  [["Credit Platform (CP)", "Embeds the micro app (after the POC)"], ["Other lending apps", "Same API and same viewer"],
   ["Bulk upload", "Batch jobs, retries, no duplicates"]].forEach(([t, s], i) => box(t, s, L, top + i * (bh + bg), c1w, bh));
  [["DocuSign", "Envelopes from template signature positions"], ["DocHub archive", "Issued documents and certificate of completion"],
   ["Callers", "Status events: signed, archived, failed"]].forEach(([t, s], i) => box(t, s, c3x, top + i * (bh + bg), c1w, bh, true));
  const colH = 3 * bh + 2 * bg;
  s2.addShape(pres.ShapeType.roundRect, { objectName: "Doc micro app container", x: c2x, y: top, w: c2w, h: colH, rectRadius: 0.13,
    fill: { color: X.appFill }, line: { color: C.accent1, width: 2 } });
  box("Micro front end", "Angular / React viewer: preview, print, download", c2x + 0.16, top + 0.45, 1.85, 1.15);
  s2.addShape(pres.ShapeType.rightArrow, { objectName: "Arrow front end to service", x: c2x + 2.07, y: top + 0.88, w: 0.3, h: 0.24, fill: { color: C.accent1 }, line: { color: C.accent1, width: 0 } });
  s2.addText([{ text: "DocGen microservice", options: { bold: true, fontSize: 13.5, color: C.text1, breakLine: true } },
              ...bullets(["Spring Boot, JSON Schema validation", "Template registry by template ID", "Packages, audit trail in MongoDB", "Aspose render to PDF/UA"],
                { fontSize: 12, color: C.text2 })],
    { objectName: "DocGen microservice", isTextBox: true, shape: pres.ShapeType.roundRect, rectRadius: 0.1, x: c2x + 2.43, y: top + 0.14,
      w: c2w - 2.59, h: 1.95, fill: { color: C.background1 }, line: { color: X.boxLine, width: 1 }, margin: [8, 10, 6, 6], valign: "top", paraSpaceAfter: 2 });
  T(s2, [{ text: "Engine options: ", options: { bold: true, color: C.text1 } },
         { text: "Aspose (proposed) · CWLP APIs / Tungsten (POC comparison) · Jasper (option to explore)", options: { color: C.text2 } }],
    { objectName: "Engine options", x: c2x + 0.16, y: top + 2.2, w: c2w - 0.32, h: 0.6, fontSize: 12 });
  [L + c1w + g, c2x + c2w + g].forEach((x, i) => s2.addShape(pres.ShapeType.rightArrow, { objectName: "Arrow " + (i + 1),
    x, y: top + colH / 2 - 0.14, w: aw, h: 0.28, fill: { color: C.accent1 }, line: { color: C.accent1, width: 0 } }));

  const by = top + colH + 0.2, bH = 1.62, gw = 0.22, w1 = 3.61, w2 = 4.86, w3 = W - w1 - w2 - 2 * gw;
  const block = (title, x, w) => {
    s2.addShape(pres.ShapeType.roundRect, { objectName: title + " block", x, y: by, w, h: bH, rectRadius: 0.1, fill: { color: C.background1 }, line: { color: X.boxLine, width: 1 } });
    T(s2, title, { objectName: title + " title", x: x + 0.17, y: by + 0.12, w: w - 0.34, h: 0.3, fontSize: 13.5, bold: true, color: C.text1, valign: "middle" });
  };
  block("Template management", L, w1);
  T(s2, bullets(["Owned by business and legal", "Word templates and clause library", "Maker-checker approval", "Approved ones go to DocGen"]),
    { objectName: "Template management points", x: L + 0.17, y: by + 0.47, w: w1 - 0.34, h: bH - 0.55, fontSize: 12, color: C.text2 });
  const x2 = L + w1 + gw;
  block("Document domains (one service first, split later)", x2, w2);
  [[["Securities-based lending", 2.15], ["Rules-based lending", 1.7]], [["Credit memos and term sheets", 2.8], ["Other (TBD)", 1.15]]].forEach((row, r) => {
    let cx = x2 + 0.17;
    row.forEach(([t, cw]) => {
      const tbd = t.startsWith("Other");
      pill(s2, "Domain: " + t, t, cx, by + 0.52 + r * 0.46, cw, tbd ? C.background1 : X.appFill, tbd ? C.text2 : C.text1,
        tbd ? { line: { color: X.dashed, width: 1, dashType: "dash" } } : {});
      cx += cw + 0.1;
    });
  });
  const x3 = x2 + w2 + gw;
  block("Tech stack", x3, w3);
  T(s2, bullets(["Angular / React UI", "Spring Boot + Aspose", "MongoDB data store", "OpenShift, on premises"]),
    { objectName: "Tech stack points", x: x3 + 0.17, y: by + 0.47, w: w3 - 0.34, h: bH - 0.55, fontSize: 12, color: C.text2 });
  s2.addNotes(NOTES["architecture"]);
}

// ============ Slide 3: Plan ============
pres.addSection({ title: "Plan" });
const s3 = pres.addSlide({ masterName: "TITLE_ONLY_LIGHT", sectionTitle: "Plan" });
s3.addText("PLAN · TENTATIVE, TO BE CONFIRMED", { placeholder: "eyebrow" });
s3.addText("Timeline, Devin ACUs and manpower", { placeholder: "title" });
{
  const labelW = 4.17, mx = L + labelW, mw = (R - mx) / 8, hy = 1.6;
  T(s3, "Phase", { objectName: "Phase header", x: L, y: hy, w: labelW, h: 0.3, fontSize: 13, bold: true, color: C.accent1, valign: "middle" });
  ["Dec", "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul"].forEach((m, i) =>
    T(s3, m, { objectName: "Month " + m, x: mx + i * mw, y: hy, w: mw, h: 0.3, fontSize: 13, bold: true, color: C.text2, align: "center", valign: "middle" }));
  const phases = [
    ["0", "POC demo and engine decision", 0, 1, "POC", C.accent2, C.text1],
    ["1", "MVP: micro app, first domain, OpenShift SIT", 1, 3, "8 weeks", C.accent1, C.background1],
    ["2", "CP embedding, DocuSign, DocHub archive", 3, 5, "8 weeks", C.accent1, C.background1],
    ["3", "Bulk upload, packages, more domains", 5, 7, "8 weeks", C.accent1, C.background1],
    ["4", "UAT, accessibility sign-off, go-live", 7, 8, "4 wks", C.text1, C.background1],
  ];
  phases.forEach(([n, label, a, b, bar, fill, color], i) => {
    const y = 2.0 + i * 0.42;
    T(s3, [{ text: n, options: { bold: true, color: C.accent1 } }, { text: " · " + label, options: { color: C.text1 } }],
      { objectName: "Phase " + n, x: L, y, w: labelW, h: 0.34, fontSize: 13, valign: "middle" });
    pill(s3, "Phase " + n + " bar", bar, mx + a * mw + 0.03, y, (b - a) * mw - 0.06, fill, color, { h: 0.34, rectRadius: 0.08, fontSize: 12.5 });
  });

  const cy = 4.25, ch = 2.75, cg = 0.28, cw = (W - cg) / 2;
  const card = (title, x) => {
    s3.addShape(pres.ShapeType.roundRect, { objectName: title + " card", x, y: cy, w: cw, h: ch, rectRadius: 0.1, fill: { color: C.background1 }, line: { color: X.boxLine, width: 1 } });
    T(s3, title, { objectName: title, x: x + 0.2, y: cy + 0.15, w: cw - 0.4, h: 0.35, fontSize: 15, bold: true, color: C.text1, valign: "middle" });
  };
  const th = (t, right) => ({ text: t, options: { bold: true, color: C.text1, align: right ? "right" : "left", border: [null, null, { pt: 1.5, color: X.boxLine }, null] } });
  const td = (t, right) => ({ text: t, options: { color: C.text2, align: right ? "right" : "left", border: [null, null, { pt: 0.75, color: THEME.colors.accent6 }, null] } });
  card("Manpower (about 6 FTE)", L);
  s3.addTable([[th("Role"), th("FTE", true)],
    ...[["Front-end developer (micro app)", "1"], ["API developers (DocGen, integrations)", "2"], ["Template author / BA (Word templates)", "1"],
        ["QA, including accessibility", "1"], ["Tech lead and OpenShift / DevOps", "1"]].map(([r, f]) => [td(r), td(f, true)])],
    { objectName: "Manpower table", x: L + 0.2, y: cy + 0.55, w: cw - 0.4, colW: [cw - 1.2, 0.8], fontSize: 12, rowH: 0.29, margin: [2, 4, 2, 4] });
  T(s3, "Plus business and legal SMEs, part time, for template sign-off", { objectName: "Manpower note", x: L + 0.2, y: cy + 2.35, w: cw - 0.4, h: 0.3, fontSize: 12, color: C.text2, valign: "middle" });
  const x2 = L + cw + cg;
  card("Devin ACUs (about 1,100)", x2);
  s3.addTable([[th("Phase"), th("Devin used for"), th("ACUs", true)],
    ...[["1 · MVP", "Schemas, payloads, tests, UI parts", "350"], ["2 · Integrations", "DocuSign, DocHub, CP embedding", "300"],
        ["3 · Scale-out", "Bulk jobs, packages, new domains", "350"], ["4 · Go-live", "Regression tests, fixes, runbooks", "100"]]
      .map(([p, u, a]) => [td(p), td(u), td(a, true)])],
    { objectName: "Devin ACU table", x: x2 + 0.2, y: cy + 0.55, w: cw - 0.4, colW: [1.3, cw - 2.3, 0.6], fontSize: 12, rowH: 0.29, margin: [2, 4, 2, 4] });
  T(s3, "1 ACU ≈ 15 min of Devin work; cost at our contracted rate", { objectName: "Devin note", x: x2 + 0.2, y: cy + 2.35, w: cw - 0.4, h: 0.3, fontSize: 12, color: C.text2, valign: "middle" });
  s3.addNotes(NOTES["plan"]);
}

// ============ Slide 4: What the build delivers ============
pres.addSection({ title: "What the build delivers" });
const s4 = pres.addSlide({ masterName: "CONTENT_DARK", sectionTitle: "What the build delivers" });
s4.addText("BUILD · WHAT IT DELIVERS", { placeholder: "eyebrow" });
s4.addText("Build: Lending Legal Document micro app", { placeholder: "title" });
s4.addText("Six capabilities for the business and for technology, built as shown on slide 2 and delivered on the plan on slide 3.", { placeholder: "lede" });
{
  const gw = 0.22, cw = (W - 2 * gw) / 3, ch = 1.95, ys = [2.15, 2.15 + ch + 0.25];
  const caps = [
    ["biz", "Accessible documents", "Tagged PDF/UA output that screen readers can follow, for ADA and WCAG"],
    ["biz", "Templates owned by business and legal", "Word templates and a clause library; wording changes need no code release"],
    ["biz", "Sign and archive end to end", "DocuSign envelopes, then DocHub archive with the certificate of completion"],
    ["tech", "One reusable micro app", "Embedded in Credit Platform, reused by other lending apps and the target state"],
    ["tech", "Packages and bulk", "Document sets generated and signed together; batch runs with retries"],
    ["tech", "Validation and audit", "Strict payload checks with clear errors; every document traceable"],
  ];
  caps.forEach(([kind, title, text], i) => {
    const x = L + (i % 3) * (cw + gw), y = ys[Math.floor(i / 3)], biz = kind === "biz";
    s4.addShape(pres.ShapeType.roundRect, { objectName: title + " card", x, y, w: cw, h: ch, rectRadius: 0.12,
      fill: { color: C.accent3 }, line: { color: biz ? C.accent2 : X.tech, width: 2 } });
    pill(s4, title + " tag", biz ? "Business value" : "Technology value", x + 0.22, y + 0.2, biz ? 1.55 : 1.75,
      biz ? C.accent2 : X.tech, C.text1, { bold: true, fontSize: 12, h: 0.3 });
    T(s4, title, { objectName: title, x: x + 0.22, y: y + 0.62, w: cw - 0.44, h: 0.6, fontSize: 16, bold: true, color: C.background1, valign: "top" });
    T(s4, text, { objectName: title + " text", x: x + 0.22, y: y + 1.22, w: cw - 0.44, h: 0.62, fontSize: 12.5, color: C.accent5, valign: "top" });
  });
  s4.addNotes(NOTES["extended-scope"]);
}

(async () => {
  await pres.writeFile({ fileName: OUT });
  await applyTheme(OUT, THEME);
  console.log("wrote", OUT);
})();
