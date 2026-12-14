#!/usr/bin/env python3
"""Generates the generated regions of docs/design/styleguide.html from Color.kt.

  python3 scripts/styleguide.py           rewrite the regions in place
  python3 scripts/styleguide.py --check   exit 1 if the file is out of date

Only the usage text (meaning, never-use) below is written by hand. Values, names and
contrast ratios come from Color.kt. StyleguideTest (androidApp, part of `./gradlew gate`)
checks the same file against the compiled NomadTrackColors, so a stale page fails the gate.
"""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
COLOR_KT = ROOT / "androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/ui/theme/Color.kt"
HTML = ROOT / "docs/design/styleguide.html"

# token: (group, role name, meaning, never use for, [(foreground, background) contrast pairs])
DOCS = {
    "page": ("Neutral", "Page", "The one background per screen (rule 1).",
             "A second background or a gradient on the same screen. Not a card colour.", [("ink", "page")]),
    "card": ("Neutral", "Card", "Surface of every card, row group and sheet.",
             "Page background. Not for a status tint.", [("ink", "card")]),
    "ink": ("Neutral", "Text", "Primary text and figures.",
            "Large fills. Never pure black or white instead of it.", [("ink", "card")]),
    "muted": ("Neutral", "Muted text", "Labels, units, supporting lines, Normal status text and bars.",
              "Text on a loud fill (fails there): use supporting text. Not for a disabled look.", [("muted", "card"), ("muted", "track")]),
    "accent": ("Action", "Accent", "Actions only: buttons, links, the ruler marker, focus.",
               "Navigation, icons, status, category or decoration (anti-reference: accent on arrows and tabs).", [("accent", "card")]),
    "onAccent": ("Action", "Text on accent", "Text and icons on an accent button.",
                 "Any surface that is not an accent fill.", [("onAccent", "accent")]),
    "line": ("Neutral", "Hairline", "Dividers between rows, 1 dp card outline in light.",
             "Borders on displays (rule 5): borders are for things you tap.", [("line", "card")]),
    "track": ("Neutral", "Track", "The empty part of a bar, skeleton blocks, a switch off.",
              "Card fill. Not for text backgrounds below 4.5:1 for muted.", [("track", "card")]),
    "badge": ("Neutral", "Badge", "Neutral code badge, chips and an inner tile.",
              "A per-country colour (rejected). Not for status.", [("ink", "badge"), ("muted", "badge")]),
    "bottomBar": ("Neutral", "Bottom bar", "The solid navigation bar. Fixed at the bottom edge, overlays nothing.",
                  "Frosted or translucent bars (rejected). Not a card colour.", [("ink", "bottomBar")]),
    "warning": ("Status", "Warning", "Warning text, icon, bar and level line. The one loud figure when it is the loud element.",
                "Destructive actions, category colour, brand. Never red.", [("warning", "card"), ("warning", "warningLoudFill")]),
    "warningCalmTint": ("Status", "Warning, calm tint", "Quiet warning row or chip fill. Not the loud card.",
                        "The loud card, or more than one tinted card per screen.", [("warning", "warningCalmTint")]),
    "warningLoudFill": ("Status", "Warning, loud fill", "The one loud card's fill. At most one per screen.",
                        "A second card, a button, a row. Do not darken: warning text has 4.68:1 on it.", [("warning", "warningLoudFill")]),
    "danger": ("Status", "Danger", "Danger text, icon, bar and level line: Overstay, expired, delete.",
               "Warnings, 183-day limits (capped at Warning), brand or category.", [("danger", "card"), ("danger", "dangerLoudFill")]),
    "dangerCalmTint": ("Status", "Danger, calm tint", "Quiet danger row or chip fill.",
                       "The loud card, or more than one tinted card per screen.", [("danger", "dangerCalmTint")]),
    "dangerLoudFill": ("Status", "Danger, loud fill", "The one loud card's fill when the level is Danger.",
                       "A second card. Do not darken: danger text has 4.51:1 on it in light.", [("danger", "dangerLoudFill")]),
    "good": ("Status", "Good", "A check the user may doubt came out fine: valid visa, all-clear row.",
             "Today lists, or any state while loading. Not decoration.", [("good", "card"), ("good", "goodTint")]),
    "goodTint": ("Status", "Good, tint", "Fill behind a Good icon or chip.",
                 "Any non-Good state.", [("good", "goodTint")]),
    "supportingOnLoudFill": ("Status", "Supporting text on loud fill", "The supporting sentence inside the loud card.",
                             "Anywhere else: muted is for plain surfaces.", [("supportingOnLoudFill", "warningLoudFill"), ("supportingOnLoudFill", "dangerLoudFill")]),
}


def parse_palettes():
    src = COLOR_KT.read_text()
    out = {}
    for name, key in (("LightNomadColors", "light"), ("DarkNomadColors", "dark")):
        m = re.search(name + r" = NomadTrackColors\((.*?)\n\)", src, re.S)
        out[key] = {k: "#" + v.upper() for k, v in
                    ((k, h[2:]) for k, h in re.findall(r"(\w+) = Color\(0x([0-9A-Fa-f]{8})\)", m.group(1)))}
    return out


def lum(hexc):
    c = [int(hexc[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    c = [x / 12.92 if x <= 0.03928 else ((x + 0.055) / 1.055) ** 2.4 for x in c]
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]


def ratio(a, b):
    la, lb = sorted((lum(a), lum(b)), reverse=True)
    return (la + 0.05) / (lb + 0.05)


def css_vars(pal):
    lines = []
    for theme, sel in (("light", ":root,:root[data-theme=light]"), ("dark", ":root[data-theme=dark]")):
        body = ";".join(f"--{k}:{v}" for k, v in pal[theme].items())
        lines.append(f"{sel}{{{body}}}")
    return "\n".join(lines)


def table(pal):
    assert set(DOCS) == set(pal["light"]) == set(pal["dark"]), \
        f"Color.kt and DOCS differ: {set(DOCS) ^ set(pal['light'])}"
    rows = []
    for tok in pal["light"]:  # Color.kt order
        group, role, meaning, never, pairs = DOCS[tok]
        cells = []
        for fg, bg in pairs:
            l, d = ratio(pal["light"][fg], pal["light"][bg]), ratio(pal["dark"][fg], pal["dark"][bg])
            cells.append(f'<span class="cr" data-fg="{fg}" data-bg="{bg}" data-light="{l:.2f}" data-dark="{d:.2f}">'
                         f'{fg} on {bg}: <b>{l:.2f}</b> / <b>{d:.2f}</b></span>')
        rows.append(
            f'<tr data-token="{tok}" data-light="{pal["light"][tok]}" data-dark="{pal["dark"][tok]}">'
            f'<td><span class="sw" style="background:{pal["light"][tok]}" title="light"></span><span class="sw" style="background:{pal["dark"][tok]}" title="dark"></span></td>'
            f'<td><b>{role}</b><br><code>{tok}</code><br><span class="g">{group}</span></td>'
            f'<td><code>{pal["light"][tok]}</code><br><code>{pal["dark"][tok]}</code></td>'
            f'<td>{meaning}</td><td>{"<br>".join(cells)}</td><td>{never}</td></tr>')
    return "\n".join(rows)


def region(text, name, body):
    pat = re.compile(rf"(/\* BEGIN GENERATED {name}[^\n]*\*/|<!-- BEGIN GENERATED {name}[^\n]*-->)\n(?:.*?\n)?(/\* END GENERATED {name} \*/|<!-- END GENERATED {name} -->)", re.S)
    if not pat.search(text):
        sys.exit(f"region {name} missing in {HTML}")
    return pat.sub(lambda m: f"{m.group(1)}\n{body}\n{m.group(2)}", text)


def main():
    pal = parse_palettes()
    old = HTML.read_text()
    new = region(old, "vars", css_vars(pal))
    new = region(new, "colours", table(pal))
    if "--check" in sys.argv:
        if new != old:
            sys.exit("docs/design/styleguide.html is out of date: run python3 scripts/styleguide.py")
        print("styleguide.html matches Color.kt")
    else:
        HTML.write_text(new)
        print("styleguide.html regenerated" if new != old else "styleguide.html already current")


if __name__ == "__main__":
    main()
