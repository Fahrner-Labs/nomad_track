#!/usr/bin/env python3
"""Regenerates androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/ui/components/NomadIcons.kt
from the Lucide SVG sources checked in under androidApp/src/main/icons/lucide.

The SVGs are lucide-static 1.92.0 (ISC; Feather-derived icons MIT, see LICENSE.txt and
THIRD_PARTY_NOTICES.md). The conversion follows the Valkyrie CLI (Apache-2.0) settings checked on
five icons first: stroke currentColor -> SolidColor(Color.Black), stroke width in one constant,
round caps and round joins, 24 x 24 viewport.
"""
from __future__ import annotations

import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SVG_DIR = ROOT / "androidApp/src/main/icons/lucide"
OUT = ROOT / "androidApp/src/main/kotlin/com/fahrnerlabs/nomadtrack/ui/components/NomadIcons.kt"


def num(value: str) -> str:
    v = float(value)
    if v == int(v):
        return str(int(v))
    return f"{v:g}"


def element_path(el: ET.Element) -> tuple[str, bool]:
    tag = el.tag.split("}")[-1]
    if tag == "path":
        return el.attrib["d"], el.attrib.get("fill") == "currentColor"
    if tag == "line":
        x1, y1, x2, y2 = (num(el.attrib[k]) for k in ("x1", "y1", "x2", "y2"))
        return f"M {x1} {y1} L {x2} {y2}", False
    if tag == "circle":
        cx, cy, r = (num(el.attrib[k]) for k in ("cx", "cy", "r"))
        d = (
            f"M {cx} {cy} m -{r} 0 a {r} {r} 0 1 1 {num(str(2 * float(r)))} 0 "
            f"a {r} {r} 0 1 1 -{num(str(2 * float(r)))} 0"
        )
        return d, el.attrib.get("fill") == "currentColor"
    if tag == "ellipse":
        cx, cy = num(el.attrib["cx"]), num(el.attrib["cy"])
        rx, ry = num(el.attrib["rx"]), num(el.attrib["ry"])
        d = (
            f"M {num(str(float(cx) + float(rx)))} {cy} "
            f"A {rx} {ry} 0 1 1 {num(str(float(cx) - float(rx)))} {cy} "
            f"A {rx} {ry} 0 1 1 {num(str(float(cx) + float(rx)))} {cy} Z"
        )
        return d, el.attrib.get("fill") == "currentColor"
    if tag == "rect":
        x, y = float(el.attrib["x"]), float(el.attrib["y"])
        w, h = float(el.attrib["width"]), float(el.attrib["height"])
        rx = float(el.attrib.get("rx", el.attrib.get("ry", 0)))
        ry = float(el.attrib.get("ry", el.attrib.get("rx", 0)))
        if rx == 0 or ry == 0:
            d = (
                f"M {num(str(x))} {num(str(y))} H {num(str(x + w))} "
                f"V {num(str(y + h))} H {num(str(x))} Z"
            )
        else:
            d = (
                f"M {num(str(x + rx))} {num(str(y))} "
                f"L {num(str(x + w - rx))} {num(str(y))} "
                f"A {num(str(rx))} {num(str(ry))} 0 0 1 {num(str(x + w))} {num(str(y + ry))} "
                f"L {num(str(x + w))} {num(str(y + h - ry))} "
                f"A {num(str(rx))} {num(str(ry))} 0 0 1 {num(str(x + w - rx))} {num(str(y + h))} "
                f"L {num(str(x + rx))} {num(str(y + h))} "
                f"A {num(str(rx))} {num(str(ry))} 0 0 1 {num(str(x))} {num(str(y + h - ry))} "
                f"L {num(str(x))} {num(str(y + ry))} "
                f"A {num(str(rx))} {num(str(ry))} 0 0 1 {num(str(x + rx))} {num(str(y))} Z"
            )
        return d, el.attrib.get("fill") == "currentColor"
    raise ValueError(f"unsupported SVG element: {tag}")


def pascal(name: str) -> str:
    return "".join(part[:1].upper() + part[1:] for part in name.split("-"))


def paths_for(svg: Path) -> list[tuple[str, bool]]:
    root = ET.parse(svg).getroot()
    return [element_path(el) for el in root]


def emit_path(d: str, fill: bool) -> str:
    fill_line = "            fill = SolidColor(Color.Black),\n" if fill else ""
    return (
        "        addPath(\n"
        f"{fill_line}"
        "            stroke = SolidColor(Color.Black),\n"
        "            strokeLineWidth = strokeWidth,\n"
        "            strokeLineCap = StrokeCap.Round,\n"
        "            strokeLineJoin = StrokeJoin.Round,\n"
        f'            pathData = addPathNodes("{d}"),\n'
        "        )\n"
    )


def emit_status(name: str, paths: list[tuple[str, float, bool]]) -> str:
    out = [
        f"    private fun build{name}(): ImageVector =\n",
        "        ImageVector.Builder(\n",
        f'            name = "{name}",\n',
        "            defaultWidth = 24.dp,\n",
        "            defaultHeight = 24.dp,\n",
        "            viewportWidth = 24f,\n",
        "            viewportHeight = 24f,\n",
        "        ).apply {\n",
    ]
    for d, width, fill in paths:
        fill_line = "            fill = SolidColor(Color.Black),\n" if fill else ""
        out.append(
            "            addPath(\n"
            f"{fill_line}"
            "                stroke = SolidColor(Color.Black),\n"
            f"                strokeLineWidth = {width}f,\n"
            "                strokeLineCap = StrokeCap.Round,\n"
            "                strokeLineJoin = StrokeJoin.Round,\n"
            f'                pathData = addPathNodes("{d}"),\n'
            "            )\n"
        )
    out.append("        }.build()\n")
    return "".join(out)


def main() -> None:
    files = sorted(SVG_DIR.glob("*.svg"))
    icons = [(p.stem, pascal(p.stem), paths_for(p)) for p in files]
    status_marks = [
        (
            "StatusGood",
            "status-good",
            [
                (
                    "M 12 12 m -10 0 a 10 10 0 1 1 20 0 a 10 10 0 1 1 -20 0",
                    2.0,
                    False,
                ),
                ("M 7.5 12.5 l 3 3 l 6 -6.5", 2.2, False),
            ],
        ),
        (
            "StatusWarn",
            "status-warn",
            [
                ("M 12 3 L 22 20 H 2 Z", 2.0, False),
                ("M 12 10 v 4.5 M 12 17.2 v 0.3", 2.2, False),
            ],
        ),
        (
            "StatusDanger",
            "status-danger",
            [
                ("M 8.2 2.5 h 7.6 l 5.7 5.7 v 7.6 l -5.7 5.7 H 8.2 l -5.7 -5.7 V 8.2 Z", 2.0, False),
                ("M 12 7.5 v 6 M 12 16.2 v 0.3", 2.2, False),
            ],
        ),
    ]

    out: list[str] = []
    out.append(
        "@file:Suppress(\"LargeClass\", \"MaxLineLength\")\n\n"
        "package com.fahrnerlabs.nomadtrack.ui.components\n\n"
        "import androidx.compose.ui.graphics.Color\n"
        "import androidx.compose.ui.graphics.SolidColor\n"
        "import androidx.compose.ui.graphics.StrokeCap\n"
        "import androidx.compose.ui.graphics.StrokeJoin\n"
        "import androidx.compose.ui.graphics.vector.ImageVector\n"
        "import androidx.compose.ui.graphics.vector.addPathNodes\n"
        "import androidx.compose.ui.unit.dp\n\n"
        "/**\n"
        " * Generated by scripts/generate_nomad_icons.py from the Lucide 1.92.0 SVGs in\n"
        " * androidApp/src/main/icons/lucide (Valkyrie CLI 1.2.1, Apache-2.0, for the conversion\n"
        " * settings checked on five icons first). Do not edit by hand.\n"
        " *\n"
        " * Lucide is ISC licensed; the Feather-derived icons are MIT (see THIRD_PARTY_NOTICES.md).\n"
        " * The three status marks are the Dive Hub shapes and stay at their own stroke widths.\n"
        " */\n"
        "object NomadIcons {\n"
        "    /** The one stroke width for every Lucide icon: 2 (Lucide default) or 1.75. */\n"
        "    const val StrokeWidth: Float = 2f\n\n"
    )
    for name, prop, _ in icons:
        out.append(
            f"    val {prop}: ImageVector by lazy {{ build{prop}(StrokeWidth) }}\n"
        )
    for prop, _, _ in status_marks:
        out.append(f"    val {prop}: ImageVector by lazy {{ build{prop}() }}\n")
    out.append(
        "\n    /** Every Lucide icon, keyed by its Lucide name, in source order. */\n"
        "    val lucideNames: List<String> = listOf(\n"
    )
    for i, (name, _, _) in enumerate(icons):
        comma = "," if i < len(icons) - 1 else ""
        out.append(f'        "{name}"{comma}\n')
    out.append(
        "    )\n\n"
        "    /** Every Lucide icon plus the three status marks, built at the default stroke. */\n"
        "    val all: List<Pair<String, ImageVector>> by lazy {\n"
        "        lucideNames.map { it to build(it, StrokeWidth) } + statusMarks\n"
        "    }\n\n"
        "    /** Every icon at an explicit stroke width; used by the icon sheet. */\n"
        "    internal fun allAtStroke(strokeWidth: Float): List<Pair<String, ImageVector>> =\n"
        "        lucideNames.map { it to build(it, strokeWidth) } + statusMarks\n\n"
        "    private val statusMarks: List<Pair<String, ImageVector>>\n"
        "        get() = listOf(\n"
        '            "status-good" to StatusGood,\n'
        '            "status-warn" to StatusWarn,\n'
        '            "status-danger" to StatusDanger,\n'
        "        )\n\n"
        "    private fun build(name: String, strokeWidth: Float): ImageVector =\n"
        "        builders.getValue(name)(strokeWidth)\n\n"
        "    private val builders: Map<String, (Float) -> ImageVector> = linkedMapOf(\n"
    )
    for i, (name, prop, _) in enumerate(icons):
        comma = "," if i < len(icons) - 1 else ""
        out.append(f'        "{name}" to ::build{prop}{comma}\n')
    out.append("    )\n\n")
    for _, prop, paths in icons:
        out.append(
            f"    private fun build{prop}(strokeWidth: Float): ImageVector =\n"
            "        ImageVector.Builder(\n"
            f'            name = "{prop}",\n'
            "            defaultWidth = 24.dp,\n"
            "            defaultHeight = 24.dp,\n"
            "            viewportWidth = 24f,\n"
            "            viewportHeight = 24f,\n"
            "        ).apply {\n"
        )
        for d, fill in paths:
            out.append(emit_path(d, fill))
        out.append("        }.build()\n\n")
    for prop, _, paths in status_marks:
        out.append(emit_status(prop, paths))
        out.append("\n")
    out.append("}\n")

    OUT.write_text("".join(out), encoding="utf-8")
    print(f"Wrote {OUT} with {len(icons)} Lucide icons and {len(status_marks)} status marks")


if __name__ == "__main__":
    main()
