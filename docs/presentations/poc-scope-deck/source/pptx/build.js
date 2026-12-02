const pptxgen = require("pptxgenjs");
const { applyTheme } = require("./apply_theme.js");

const THEME = {
  name: "DocGen POC",
  headFontFace: "Arial",
  bodyFontFace: "Arial",
  colors: {
    dk1: "14213D", lt1: "FFFFFF", dk2: "3D4A5C", lt2: "F5F6F8",
    accent1: "1F5FD1", accent2: "F2A65A", accent3: "1F2F57", accent4: "26396A",
    accent5: "C3CDE3", accent6: "E3E8F0", hlink: "1F5FD1", folHlink: "5A6E9C",
  },
};

const OUT = process.argv[2] || "poc-scope-deck.pptx";
const pres = new pptxgen();
pres.layout = "LAYOUT_WIDE"; // 13.333 x 7.5 in
pres.title = "Document Generation POC — Scope and Extended Scope";
pres.theme = { headFontFace: THEME.headFontFace, bodyFontFace: THEME.bodyFontFace };
const C = pres.SchemeColor;

const L = 0.8, W = 13.333 - 2 * L;

function layout(name, bg, eyebrowColor, titleColor, ledeColor) {
  pres.defineSlideMaster({
    title: name,
    background: { color: bg },
    objects: [
      { placeholder: { options: { name: "eyebrow", type: "body", x: L, y: 0.45, w: W, h: 0.32, fontSize: 13, bold: true,
          charSpacing: 1.5, color: eyebrowColor, margin: 0, valign: "top" }, text: "" } },
      { placeholder: { options: { name: "title", type: "title", x: L, y: 0.8, w: W, h: 0.62, fontSize: 34, bold: true, align: "left",
          color: titleColor, margin: 0, valign: "top" }, text: "" } },
      { placeholder: { options: { name: "lede", type: "body", x: L, y: 1.45, w: W, h: 0.55, fontSize: 15,
          color: ledeColor, margin: 0, valign: "top" }, text: "" } },
    ],
  });
}
layout("CONTENT_LIGHT", THEME.colors.lt2, C.accent1, C.text1, C.text2);
layout("CONTENT_DARK", THEME.colors.dk1, C.accent2, C.background1, C.accent5);

const chip = (slide, name, text, x, y, w, fill, color, line) =>
  slide.addText(text, { objectName: name, isTextBox: true, shape: pres.ShapeType.roundRect, rectRadius: 0.19,
    x, y, w, h: 0.38, fill: { color: fill }, line: line ? { color: line, width: 1 } : undefined,
    color, fontSize: 13, align: "center", valign: "middle", margin: 0 });
const arrowTxt = (slide, x, y, color) =>
  slide.addText("→", { objectName: "Flow arrow", isTextBox: true, x, y, w: 0.3, h: 0.38, fontSize: 14,
    color, align: "center", valign: "middle", margin: 0 });

// ---------------- Slide 1: POC scope ----------------
pres.addSection({ title: "POC scope" });
const s1 = pres.addSlide({ masterName: "CONTENT_LIGHT", sectionTitle: "POC scope" });
s1.addText("DOCUMENT GENERATION · POC SCOPE", { placeholder: "eyebrow" });
s1.addText("POC: two rendering paths, one micro app", { placeholder: "title" });
s1.addText("A standalone document micro app on the modern stack, with better document viewing; built to be reused, embedded in CP later and carried into the target state.", { placeholder: "lede" });

const cardY = 2.15, cardH = 3.45, gap = 0.35, cardW = (W - gap) / 2;
const cards = [
  { x: L, tag: "Path A · existing API", tagFill: C.accent2, tagColor: C.text1,
    name: "Tungsten (CWLP APIs)",
    flow: [["Micro app viewer", 1.75, false], ["CWLP API", 1.1, true], ["PDF", 0.7, false]],
    engineFill: C.accent2, engineColor: C.text1,
    points: ["Call the existing CWLP APIs (Tungsten)", "Show the returned PDF in the micro app’s doc viewer"] },
  { x: L + cardW + gap, tag: "Path B · our new API", tagFill: C.accent1, tagColor: C.background1,
    name: "Aspose (our DocGen API)",
    flow: [["Micro app viewer", 1.75, false], ["Aspose API", 1.25, true], ["PDF/UA", 0.95, false]],
    engineFill: C.accent1, engineColor: C.background1,
    points: ["Turn a typical existing PDF into a Word template, with Aspose notation for fields, repeating rows and conditions",
             "Our Spring Boot API fills it from a JSON payload; Aspose renders an accessible PDF",
             "Shown in the same micro app viewer as Path A"] },
];
for (const c of cards) {
  const pad = 0.3, ix = c.x + pad, iw = cardW - 2 * pad;
  s1.addShape(pres.ShapeType.roundRect, { objectName: c.name + " card", x: c.x, y: cardY, w: cardW, h: cardH,
    rectRadius: 0.15, fill: { color: C.background1 }, line: { color: C.accent6, width: 1 } });
  s1.addText(c.tag, { objectName: c.name + " tag", isTextBox: true, shape: pres.ShapeType.roundRect, rectRadius: 0.16,
    x: ix, y: cardY + 0.25, w: 2.2, h: 0.32, fill: { color: c.tagFill }, color: c.tagColor, fontSize: 12, bold: true,
    align: "center", valign: "middle", margin: 0 });
  s1.addText(c.name, { objectName: c.name + " title", isTextBox: true, x: ix, y: cardY + 0.65, w: iw, h: 0.42,
    fontSize: 20, bold: true, color: C.text1, margin: 0, valign: "middle", fontFace: THEME.headFontFace });
  let fx = ix;
  c.flow.forEach(([t, w, engine], i) => {
    chip(s1, c.name + " flow " + (i + 1), t, fx, cardY + 1.15, w,
      engine ? c.engineFill : C.background2, engine ? c.engineColor : C.text1, engine ? undefined : C.accent6);
    fx += w;
    if (i < c.flow.length - 1) { arrowTxt(s1, fx + 0.03, cardY + 1.15, C.text2); fx += 0.36; }
  });
  s1.addText(c.points.map((p, i) => ({ text: p, options: { bullet: true, breakLine: i < c.points.length - 1 } })),
    { objectName: c.name + " points", isTextBox: true, x: ix, y: cardY + 1.7, w: iw, h: cardH - 1.85,
      fontSize: 14, color: C.text2, paraSpaceAfter: 6, margin: 0, valign: "top" });
}

s1.addText([
  { text: "Compared on: ", options: { bold: true, color: C.text1 } },
  { text: "authoring effort · dynamic rows and conditions · accessibility (PDF/UA) · ease of integration · licence and hosting", options: { color: C.text2 } },
], { objectName: "Compared on", isTextBox: true, x: L, y: 5.75, w: W, h: 0.35, fontSize: 14, margin: 0, valign: "middle" });

s1.addText([
  { text: "POC outcome: ", options: { bold: true, color: C.background1 } },
  { text: "both paths demoed in the standalone micro app, a side-by-side scorecard, and an engine recommendation", options: { color: C.background1, breakLine: true } },
  { text: "Not in the POC: embedding in CP, e-signature, archive, bulk upload and packages (next slide)", options: { color: C.accent5 } },
], { objectName: "POC outcome", isTextBox: true, shape: pres.ShapeType.roundRect, rectRadius: 0.12,
  x: L, y: 6.25, w: W, h: 0.8, fill: { color: C.text1 }, fontSize: 14, margin: [18, 18, 6, 6], valign: "middle", paraSpaceAfter: 4 });

s1.addNotes("The POC is a standalone document micro app on the modern tech stack. It is not yet embedded in Credit Platform; that comes after the POC. The idea is a reusable app with better document viewing that we can embed in CP and carry into the target state. Inside the same micro app we run two paths that differ only in the engine. Path A calls the existing CWLP APIs (Tungsten) and shows the returned PDF in the viewer. Path B uses our own Spring Boot API with Aspose behind it: we take a typical existing PDF, rebuild it as a Word template with the Aspose notation for fields, repeating rows and conditions, and render an accessible PDF from a JSON payload. We compare the two on the five points shown. Embedding in CP, signing, archive, bulk and packages are on the next slide.");

// ---------------- Slide 2: extended scope ----------------
pres.addSection({ title: "Extended scope" });
const s2 = pres.addSlide({ masterName: "CONTENT_DARK", sectionTitle: "Extended scope" });
s2.addText("AFTER THE POC · EXTENDED SCOPE", { placeholder: "eyebrow" });
s2.addText("Extended scope: lending document micro app", { placeholder: "title" });
s2.addText("One micro app that any lending application can reuse, with Aspose as the rendering engine.", { placeholder: "lede" });

const colY = 1.95, boxY = 2.32;
const box = (slide, title, sub, x, y, w, h, fill) =>
  slide.addText([
    { text: title, options: { bold: true, fontSize: 14, color: C.background1, breakLine: true } },
    { text: sub, options: { fontSize: 12.5, color: C.accent5 } },
  ], { objectName: title, isTextBox: true, shape: pres.ShapeType.roundRect, rectRadius: 0.1, x, y, w, h,
    fill: { color: fill }, margin: [8, 12, 8, 12], valign: "top", paraSpaceAfter: 3 });
const label = (slide, t, x, w) => slide.addText(t, { objectName: t + " label", isTextBox: true, x, y: colY, w, h: 0.3,
  fontSize: 14, bold: true, color: C.accent2, margin: 0, valign: "middle" });

const c1x = L, c1w = 3.3, a1x = 4.22, c2x = 4.74, c2w = 3.85, a2x = 8.71, c3x = 9.23, c3w = 3.3;
label(s2, "Who uses it", c1x, c1w);
label(s2, "Doc micro app", c2x, c2w);
label(s2, "Connects to", c3x, c3w);

const left = [["Credit Platform (CP)", "Micro app embedded in CP (first step after the POC)"],
              ["Other lending apps", "Same API and same micro front end"],
              ["Bulk upload", "Batch jobs with retries and no duplicates"]];
const right = [["DocuSign", "Envelopes from template signature positions; status back to callers"],
               ["DocHub archive", "Issued documents with certificate of completion"],
               ["Packages", "Ordered document sets, generated and signed together"]];
const bh = 1.06, bg = 0.12;
left.forEach(([t, s], i) => box(s2, t, s, c1x, boxY + i * (bh + bg), c1w, bh, C.accent3));
right.forEach(([t, s], i) => box(s2, t, s, c3x, boxY + i * (bh + bg), c3w, bh, C.accent3));

const colH = 3 * bh + 2 * bg;
s2.addShape(pres.ShapeType.roundRect, { objectName: "Doc micro app container", x: c2x, y: boxY, w: c2w, h: colH,
  rectRadius: 0.15, fill: { color: "182850" }, line: { color: C.accent2, width: 2.25 } });
const ip = 0.16, ih = (colH - 3 * ip) / 2;
box(s2, "Micro front end", "Doc viewer: preview, review a package, print, download", c2x + ip, boxY + ip, c2w - 2 * ip, ih, C.accent4);
box(s2, "Microservice · DocGen API", "Templates, validation, packages and audit; Aspose.Words and Aspose.PDF render",
  c2x + ip, boxY + 2 * ip + ih, c2w - 2 * ip, ih, C.accent4);

const arrowY = boxY + colH / 2 - 0.15;
[a1x, a2x].forEach((x, i) => s2.addShape(pres.ShapeType.rightArrow, { objectName: "Arrow " + (i + 1),
  x, y: arrowY, w: 0.4, h: 0.3, fill: { color: C.accent2 }, line: { color: C.accent2, width: 0 } }));

s2.addText("Document domains: one service first, split by line of business later", { objectName: "Domains label",
  isTextBox: true, x: L, y: 5.92, w: W, h: 0.3, fontSize: 14, bold: true, color: C.background1, margin: 0, valign: "middle" });
let dx = L;
[["Securities-based lending", 2.5], ["Real estate lending", 2.05], ["Official and tax forms", 2.3], ["Credit memos and term sheets", 2.85]]
  .forEach(([t, w]) => { chip(s2, "Domain: " + t, t, dx, 6.3, w, C.accent4, C.background1); dx += w + 0.15; });

s2.addText([
  { text: "Option to explore: ", options: { bold: true, color: C.accent2 } },
  { text: "Jasper as an alternative engine, if we want to walk through it", options: { color: C.accent5 } },
], { objectName: "Option to explore", isTextBox: true, x: L, y: 6.85, w: W, h: 0.3, fontSize: 14, margin: 0, valign: "middle" });

s2.addNotes("After the POC, the same building blocks grow into one reusable micro app: a micro front end for the doc viewer and a microservice for generation, with Aspose as the rendering engine. Jasper stays an option we can walk through if needed. The first step after the POC is embedding the micro app in Credit Platform; other lending applications use the same API and front end; bulk upload runs as batch jobs with retries and no duplicates. Outbound, documents go to DocuSign using the signature positions taken from the template, issued documents and the certificate of completion go to the DocHub archive, and packages let a set of documents be generated and signed together. Document domains start in one service and split by line of business when volume or release cadence calls for it.");

(async () => {
  await pres.writeFile({ fileName: OUT });
  await applyTheme(OUT, THEME);
  console.log("wrote", OUT);
})();
