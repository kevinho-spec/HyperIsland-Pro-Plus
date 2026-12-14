#!/usr/bin/env python3
"""Previsualiza los iconos de IslandIcons.kt en un PNG, sin compilar ni usar el emulador.

Parsea el propio Kotlin: cada `polygon(listOf(x to y, ...))` y cada bloque
`stroke(w) { moveTo(...); lineTo(...) }` se rasteriza con Pillow, de modo que lo que se ve aquí es
literalmente lo que dibujará la app. Sirve para iterar el diseño de los glifos en segundos.

    python3 tools/branding/preview-icons.py salida.png
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "app/src/main/java/com/hyperisland/redminote13proplus/ui/icons/IslandIcons.kt"
SS = 6  # supermuestreo
ICON = 24 * SS
CELL = ICON + 24


def bodies(text: str):
    """Devuelve (nombre, cuerpo) emparejando llaves, para no tragarse declaraciones de una linea."""
    out = []
    for m in re.finditer(r"val (\w+): ImageVector = vector \{", text):
        start = m.end() - 1
        depth, i = 0, start
        while i < len(text):
            if text[i] == "{":
                depth += 1
            elif text[i] == "}":
                depth -= 1
                if depth == 0:
                    break
            i += 1
        out.append((m.group(1), text[start + 1 : i]))
    return out


def parse(text: str):
    icons = []
    for name, body in bodies(text):
        polys, strokes = [], []

        for pm in re.finditer(r"polygon\(\s*listOf\((.*?)\),?\s*\)", body, re.S):
            pts = [
                (float(x), float(y))
                for x, y in re.findall(r"([\d.]+)f to ([\d.]+)f", pm.group(1))
            ]
            if pts:
                polys.append(pts)

        for sm in re.finditer(r"stroke\(([\d.]+)f\) \{(.*?)\n        \}", body, re.S):
            width = float(sm.group(1))
            segs, cur = [], []
            for tok in re.finditer(
                r"moveTo\(([\d.]+)f, ([\d.]+)f\)|lineTo\(([\d.]+)f, ([\d.]+)f\)|close\(\)",
                sm.group(2),
            ):
                if tok.group(0).startswith("close"):
                    if cur:
                        cur.append(cur[0])
                        segs.append(cur)
                        cur = []
                elif tok.group(1):
                    if cur:
                        segs.append(cur)
                    cur = [(float(tok.group(1)), float(tok.group(2)))]
                else:
                    cur.append((float(tok.group(3)), float(tok.group(4))))
            if cur:
                segs.append(cur)
            strokes.append((width, segs))

        icons.append((name, polys, strokes))
    return icons


def render(icons) -> Image.Image:
    cols = 4
    rows = (len(icons) + cols - 1) // cols
    canvas = Image.new("RGB", (cols * CELL, rows * CELL), (14, 16, 20))
    draw = ImageDraw.Draw(canvas)

    for index, (name, polys, strokes) in enumerate(icons):
        ox = (index % cols) * CELL + 12
        oy = (index // cols) * CELL + 12
        draw.rounded_rectangle(
            (ox - 4, oy - 4, ox + ICON + 4, oy + ICON + 4), radius=8, fill=(24, 27, 33)
        )
        white = (245, 247, 250)

        for pts in polys:
            draw.polygon([(ox + x * SS, oy + y * SS) for x, y in pts], fill=white)

        for width, segs in strokes:
            for seg in segs:
                path = [(ox + x * SS, oy + y * SS) for x, y in seg]
                draw.line(path, fill=white, width=int(round(width * SS)), joint="curve")
                for point in (path[0], path[-1]):
                    r = width * SS / 2
                    draw.ellipse(
                        (point[0] - r, point[1] - r, point[0] + r, point[1] + r), fill=white
                    )

    return canvas


def main() -> None:
    out = Path(sys.argv[1] if len(sys.argv) > 1 else "icon-preview.png")
    icons = parse(SRC.read_text(encoding="utf-8"))
    print(f"iconos encontrados: {len(icons)}")
    print(", ".join(n for n, _, _ in icons))
    render(icons).resize(
        (render(icons).width // 2, render(icons).height // 2), Image.LANCZOS
    ).save(out)
    print("previsualizacion:", out)


if __name__ == "__main__":
    main()
