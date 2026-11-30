"""Build the Starship Dispatch GDD PDFs: the main document plus one PDF per appendix.

Usage:  python3 build/build_pdf.py [v1.5|v1.4|v1.3|v1.2|v1.1|v1.0]   (default: v1.5)
Input:  source/starship-dispatch-gdd-<version>.md
Output: final-<version>/*.pdf  (HTML intermediates go to build/html/ for v1.0, build/html-<version>/ otherwise)
"""
import re
import subprocess
import sys
from pathlib import Path

import markdown

ROOT = Path(__file__).resolve().parent.parent
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"

# Cover text and dates for each version. v1.0 keeps the settings it was built with.
VERSIONS = {
    "v1.0": {
        "date": "October 2026",
        "meta": "Version 1.0 · Final capstone version",
        "note": "Revises v0.1 using an agent stress test and instructor feedback (Section 5).",
        "html_dir": "html",
    },
    "v1.1": {
        "date": "November 2026",
        "meta": "Version 1.1",
        "note": "Adds World and Tone (2.14) and the content tools (4.9), and brings the agents and the minimum shippable build into Section 1 (Section 5).",
        "html_dir": "html-v1.1",
    },
    "v1.2": {
        "date": "November 2026",
        "meta": "Version 1.2",
        "note": "Adds four World and Tone rules (2.14 W8, W10, G5, G6) that answer questions from the content pipeline's agents (Section 5).",
        "html_dir": "html-v1.2",
    },
    "v1.3": {
        "date": "November 2026",
        "meta": "Version 1.3",
        "note": "Adds the feature checklist the Builder works from (Appendix F) and settles how cargo bonuses round (Section 5).",
        "html_dir": "html-v1.3",
    },
    "v1.4": {
        "date": "November 2026",
        "meta": "Version 1.4",
        "note": "Settles three World and Tone questions from the style-guide agent (2.14 W8, G3) and adds it to the content tools in 4.9 (Section 5).",
        "html_dir": "html-v1.4",
    },
    "v1.5": {
        "date": "November 2026",
        "meta": "Version 1.5",
        "note": "Adds the splash screen and the first-launch onboarding, with its text (2.2, 2.3, F36; Section 5).",
        "html_dir": "html-v1.5",
    },
}
VERSION = sys.argv[1] if len(sys.argv) > 1 else "v1.5"
if VERSION not in VERSIONS:
    sys.exit(f"unknown version {VERSION!r}; choose one of {', '.join(VERSIONS)}")
CONFIG = VERSIONS[VERSION]
SRC = ROOT / "source" / f"starship-dispatch-gdd-{VERSION}.md"
OUT = ROOT / f"final-{VERSION}"
HTML_DIR = ROOT / "build" / CONFIG["html_dir"]
DATE = CONFIG["date"]
DOC_LABEL = f"Starship Dispatch · Game Design Document {VERSION}"

CORE_LOOP_SVG = """<div class="figure">
<svg viewBox="0 0 680 340" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="Core loop: Scan, Dispatch, Wait, Collect, Upgrade, then Jump to the next sector, while the void storm advances with ship time.">
<defs><marker id="arr" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0,0 L10,5 L0,10 z" fill="#3b4a63"/></marker></defs>
<g font-family="Helvetica Neue, Helvetica, Arial, sans-serif" text-anchor="middle">
<g fill="#eef3fb" stroke="#2f5d9f" stroke-width="1.5">
<rect x="20" y="30" width="130" height="58" rx="10"/><rect x="190" y="30" width="130" height="58" rx="10"/><rect x="360" y="30" width="130" height="58" rx="10"/><rect x="530" y="30" width="130" height="58" rx="10"/><rect x="530" y="132" width="130" height="58" rx="10"/>
</g>
<rect x="530" y="234" width="130" height="58" rx="10" fill="#2f5d9f" stroke="#2f5d9f" stroke-width="1.5"/>
<g font-size="15" font-weight="700" fill="#1c2a44">
<text x="85" y="56">Scan</text><text x="255" y="56">Dispatch</text><text x="425" y="56">Wait</text><text x="595" y="56">Collect</text><text x="595" y="158">Upgrade</text>
</g>
<text x="595" y="260" font-size="15" font-weight="700" fill="#ffffff">Jump</text>
<g font-size="11.5" fill="#4a5770">
<text x="85" y="75">4 planets + Deep Scan</text><text x="255" y="75">crew, leader, order</text><text x="425" y="75">10–90 min</text><text x="595" y="75">report + cargo</text><text x="595" y="177">spend ore</text>
</g>
<text x="595" y="279" font-size="11.5" fill="#dbe6f7">spend fuel</text>
<g stroke="#3b4a63" stroke-width="1.6" fill="none" marker-end="url(#arr)">
<line x1="150" y1="59" x2="188" y2="59"/><line x1="320" y1="59" x2="358" y2="59"/><line x1="490" y1="59" x2="528" y2="59"/>
<line x1="595" y1="88" x2="595" y2="130"/><line x1="595" y1="190" x2="595" y2="232"/>
<path d="M530,161 H255 V90"/><path d="M530,263 H85 V90"/>
</g>
<g font-size="11.5" fill="#3b4a63" font-style="italic">
<text x="392" y="153">not enough fuel yet</text><text x="585" y="215" text-anchor="end">enough fuel, all shuttles home</text><text x="300" y="255">next sector</text>
</g>
<rect x="20" y="304" width="640" height="30" rx="8" fill="#fdecec" stroke="#c0392b" stroke-width="1.2"/>
<text x="340" y="324" font-size="12" fill="#8e2a20">Void storm: 1 sector per 4 hours of ship time · ship time runs only while shuttles are out</text>
</g>
</svg>
</div>
"""

CSS = """
@page {
  size: A4;
  margin: 20mm 18mm 22mm 18mm;
  @bottom-left { content: "%(label)s"; font: 8pt "Helvetica Neue", Helvetica, Arial, sans-serif; color: #7a8599; }
  @bottom-right { content: counter(page) " / " counter(pages); font: 8pt "Helvetica Neue", Helvetica, Arial, sans-serif; color: #7a8599; }
}
@page :first { @bottom-left { content: none; } @bottom-right { content: none; } }
:root { --accent: #2f5d9f; --ink: #1f2430; --muted: #5b6577; --line: #d5dbe5; --soft: #f5f7fb; }
html { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
body { font-family: "Helvetica Neue", Helvetica, Arial, sans-serif; font-size: 10pt; line-height: 1.45; color: var(--ink); background: #fff; margin: 0; }
h1, h2, h3, h4 { color: #16233b; line-height: 1.25; break-after: avoid; page-break-after: avoid; }
h2 { font-size: 19pt; color: var(--accent); border-bottom: 2px solid var(--accent); padding-bottom: 4pt; margin: 0 0 12pt; break-before: page; page-break-before: always; }
h3 { font-size: 12.5pt; margin: 18pt 0 6pt; }
p { margin: 0 0 7pt; }
p:has(+ table), p:has(+ ul), p:has(+ ol), p:has(+ pre), p:has(+ blockquote), p:has(+ .figure) { break-after: avoid; page-break-after: avoid; }
ul, ol { margin: 0 0 8pt; padding-left: 18pt; }
li { margin: 2pt 0; }
ul, ol { break-inside: avoid; page-break-inside: avoid; }
li > ul, li > ol { margin: 2pt 0; }
strong { color: #111a2e; }
hr { display: none; }
table { width: 100%%; border-collapse: collapse; break-inside: avoid; page-break-inside: avoid; margin: 6pt 0 11pt; font-size: 8.4pt; line-height: 1.36; }
th, td { border: 1px solid var(--line); padding: 4.5pt 6pt; text-align: left; vertical-align: top; }
th { background: #eaf0f8; color: #16233b; font-weight: 700; }
tr { break-inside: avoid; page-break-inside: avoid; }
table.long { break-inside: auto; page-break-inside: auto; }
thead { display: table-header-group; }
table:not(:has(thead)) th, table:not(:has(thead)) td { padding: 3pt 6pt; }
table:not(:has(thead)) td:first-child { width: 22%%; }
blockquote { margin: 8pt 0 10pt; padding: 7pt 11pt; background: var(--soft); border-left: 3px solid var(--accent); color: #27324a; break-inside: avoid; }
blockquote p:last-child { margin-bottom: 0; }
code { font-family: "SF Mono", Menlo, Consolas, monospace; font-size: 8.4pt; background: #f1f3f7; padding: 0 1.5pt; border-radius: 3px; }
pre { background: #f6f8fb; border: 1px solid var(--line); border-radius: 6px; padding: 7pt 10pt; font-size: 7.6pt; line-height: 1.32; white-space: pre-wrap; break-inside: avoid; page-break-inside: avoid; margin: 6pt 0 10pt; }
pre code { background: none; padding: 0; font-size: inherit; }
.figure { margin: 8pt 0 10pt; break-inside: avoid; }
.figure svg { width: 100%%; height: auto; display: block; }

.cover { height: 247mm; display: flex; flex-direction: column; justify-content: space-between; break-after: page; page-break-after: always; }
.cover .eyebrow { font-size: 10pt; letter-spacing: 0.14em; text-transform: uppercase; color: var(--accent); font-weight: 700; margin-top: 30mm; }
.cover h1 { font-size: 40pt; margin: 6pt 0 4pt; color: #101a2f; border: none; }
.cover .subtitle { font-size: 16pt; color: var(--muted); margin-bottom: 14pt; }
.cover .meta { font-size: 10.5pt; color: var(--ink); border-top: 2px solid var(--accent); padding-top: 9pt; display: inline-block; }
.cover .note { font-size: 10pt; color: var(--muted); margin-top: 8pt; }
.cover .contents h4 { font-size: 10pt; text-transform: uppercase; letter-spacing: 0.1em; color: var(--accent); margin: 0 0 6pt; }
.cover .contents ol, .cover .contents ul { font-size: 10.5pt; margin-bottom: 10pt; }
.cover .contents .small { font-size: 9pt; color: var(--muted); }

.appx-head { border-bottom: 2px solid var(--accent); padding-bottom: 8pt; margin-bottom: 14pt; }
.appx-head .eyebrow { font-size: 9pt; letter-spacing: 0.12em; text-transform: uppercase; color: var(--accent); font-weight: 700; }
.appx-head h1 { font-size: 22pt; margin: 4pt 0 0; }
.appx-head .meta { font-size: 9pt; color: var(--muted); margin-top: 4pt; }
"""


def fix_lists(md: str) -> str:
    """Python-Markdown needs a blank line before a list and 4-space nesting."""
    item = re.compile(r"^\s*([-*]|\d+\.)\s")
    out, fence = [], False
    for line in md.split("\n"):
        if line.startswith("```"):
            fence = not fence
        if not fence:
            if re.match(r"^ {2}([-*]|\d+\.) ", line):
                line = "  " + line
            if item.match(line) and out and out[-1].strip() and not item.match(out[-1]) and not out[-1].startswith("|"):
                out.append("")
        out.append(line)
    return "\n".join(out)


def drop_empty_headers(html: str) -> str:
    """Key-value tables written as '| | |' get an empty header row; remove it."""
    return re.sub(r"<thead>\s*<tr>\s*(<th>\s*</th>\s*)+</tr>\s*</thead>", "", html)


def allow_long_tables_to_split(html: str) -> str:
    """Short tables stay in one piece; tables with 10+ rows may continue on the next page (header repeats)."""
    def mark(m):
        table = m.group(0)
        return table.replace("<table>", '<table class="long">', 1) if table.count("<tr>") >= 10 else table
    return re.sub(r"<table>.*?</table>", mark, html, flags=re.S)


def to_html(md: str) -> str:
    html = markdown.markdown(fix_lists(md), extensions=["tables", "fenced_code", "sane_lists", "nl2br"])
    return allow_long_tables_to_split(drop_empty_headers(html))


def page(title: str, body: str) -> str:
    return (f'<!doctype html>\n<html lang="en"><head><meta charset="utf-8"><title>{title}</title>'
            f"<style>{CSS % {'label': DOC_LABEL}}</style></head><body>\n{body}\n</body></html>")


def render_pdf(html_path: Path, pdf_path: Path) -> None:
    subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                    f"--print-to-pdf={pdf_path}", html_path.as_uri()],
                   check=True, capture_output=True, timeout=120)


def main() -> None:
    src = SRC.read_text(encoding="utf-8")
    main_md, appx_md = src.split("## Appendix A", 1)
    appx_md = "## Appendix A" + appx_md
    main_md = main_md[main_md.index("## 1. Executive Summary"):]

    # Core loop as a diagram in the PDF.
    loop_start = main_md.index("### 2.1 Core Loop")
    loop_end = main_md.index("\n### ", loop_start + 1) + 1
    main_md = (main_md[:loop_start] + "### 2.1 Core Loop\n\n" + CORE_LOOP_SVG + "\n"
               + "Dispatch, Wait, Collect and Upgrade repeat until the player has enough fuel to jump and every shuttle is home. "
               + "**The void storm advances 1 sector for every 4 hours of ship time**, and ship time only runs while shuttles are out (2.10).\n\n"
               + main_md[loop_end:])

    appendices = []
    for part in re.split(r"(?m)^## (?=Appendix [A-Z] )", appx_md):
        part = part.strip().rstrip("-").strip()
        if part:
            heading, body = part.split("\n", 1)
            appendices.append((heading.split()[1], heading.strip(), body.strip()))

    main_sections = re.findall(r"(?m)^## (\d+\. .+)$", main_md)
    cover = f"""<section class="cover">
<div>
  <div class="eyebrow">Game Design Document</div>
  <h1>Starship Dispatch</h1>
  <div class="subtitle">A mobile idle crew-management RPG</div>
  <div class="meta">{CONFIG["meta"]} · {DATE}</div>
  <p class="note">{CONFIG["note"]}</p>
</div>
<div class="contents">
  <h4>Contents</h4>
  <ol>{''.join(f'<li>{re.sub(r"^\d+\. ", "", s)}</li>' for s in main_sections)}</ol>
  <h4>Appendices (separate documents)</h4>
  <ul>{''.join(f'<li>{h}</li>' for _, h, _ in appendices)}</ul>
  <p class="small">Each appendix is provided as its own PDF. Section references such as “A.6” point to them.</p>
</div>
</section>"""

    html = page(f"Starship Dispatch — GDD {VERSION}", cover + to_html(main_md))
    html = html.replace("<h2>1. Executive Summary</h2>",
                        '<h2 style="break-before:auto;page-break-before:auto">1. Executive Summary</h2>', 1)

    OUT.mkdir(exist_ok=True)
    HTML_DIR.mkdir(parents=True, exist_ok=True)
    outputs = []
    html_path = HTML_DIR / "main.html"
    html_path.write_text(html, encoding="utf-8")
    pdf_path = OUT / f"Starship-Dispatch-GDD-{VERSION}.pdf"
    render_pdf(html_path, pdf_path)
    outputs.append(pdf_path)

    for letter, heading, body in appendices:
        head = f"""<header class="appx-head">
  <div class="eyebrow">{DOC_LABEL}</div>
  <h1>{heading}</h1>
  <div class="meta">Appendix to the Starship Dispatch Game Design Document · {DATE}</div>
</header>"""
        html = page(f"Starship Dispatch — GDD {VERSION} — {heading}", head + to_html(body))
        slug = re.sub(r"[^A-Za-z0-9]+", "-", heading.split("—", 1)[1]).strip("-")
        html_path = HTML_DIR / f"appendix-{letter}.html"
        html_path.write_text(html, encoding="utf-8")
        pdf_path = OUT / f"Starship-Dispatch-GDD-{VERSION}-Appendix-{letter}-{slug}.pdf"
        render_pdf(html_path, pdf_path)
        outputs.append(pdf_path)

    for p in outputs:
        print(p.name, f"{p.stat().st_size / 1024:.0f} KB")


if __name__ == "__main__":
    sys.exit(main())
