#!/usr/bin/env python3
"""Genera los iconos de iOSKK a partir del logotipo oficial (branding/ioskk-logo.png).

No redibuja nada: extrae el símbolo del PNG original y lo escala respetando la proporción.
  - alfa = luminancia  → sobre negro el resultado es idéntico al original (conserva brillos)
  - RGB  = blanco puro → el degradado plateado vive en el alfa
Se ejecuta una sola vez (o cada vez que cambie el logo):  python3 tools/branding/make-icons.py
Requiere Pillow y numpy (solo herramienta de escritorio; NUNCA entra en el APK).
"""
from __future__ import annotations

import os
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[2]
SRC = ROOT / "branding" / "ioskk-logo.png"
RES = ROOT / "app" / "src" / "main" / "res"

# Zona segura del icono adaptativo: lienzo 108dp, el sistema puede recortar hasta 72dp y
# garantiza ver el círculo central de 66dp → el símbolo no debe pasar del 60 % del lienzo.
ADAPTIVE_RATIO = 0.60
LEGACY_RATIO = 0.78
ROUND_RATIO = 0.70

DENSITIES = {  # densidad: (factor sobre 48dp del icono, factor sobre 108dp del primer plano)
    "mdpi": (48, 108),
    "hdpi": (72, 162),
    "xhdpi": (96, 216),
    "xxhdpi": (144, 324),
    "xxxhdpi": (192, 432),
}


def load_mark() -> Image.Image:
    """Devuelve el símbolo como RGBA blanco con alfa = luminancia, recortado al contenido."""
    rgb = Image.open(SRC).convert("RGB")
    a = np.asarray(rgb).astype(np.float32)
    lum = 0.2126 * a[:, :, 0] + 0.7152 * a[:, :, 1] + 0.0722 * a[:, :, 2]
    alpha = np.clip(lum, 0, 255).astype(np.uint8)

    ys, xs = np.where(alpha > 10)
    x0, y0, x1, y1 = xs.min(), ys.min(), xs.max(), ys.max()
    pad = int(max(x1 - x0, y1 - y0) * 0.02)
    x0, y0 = max(0, x0 - pad), max(0, y0 - pad)
    x1, y1 = min(alpha.shape[1] - 1, x1 + pad), min(alpha.shape[0] - 1, y1 + pad)

    alpha = alpha[y0 : y1 + 1, x0 : x1 + 1]
    white = np.full((*alpha.shape, 3), 255, dtype=np.uint8)
    mark = Image.fromarray(np.dstack([white, alpha]), mode="RGBA")
    print(f"simbolo: {mark.width}x{mark.height} px (recorte {x0},{y0} -> {x1},{y1})")
    return mark


def place(mark: Image.Image, canvas: int, ratio: float) -> Image.Image:
    """Copia el símbolo centrado en un lienzo cuadrado transparente, sin deformarlo."""
    longest = max(mark.width, mark.height)
    scale = (canvas * ratio) / longest
    size = (max(1, round(mark.width * scale)), max(1, round(mark.height * scale)))
    small = mark.resize(size, Image.LANCZOS)
    out = Image.new("RGBA", (canvas, canvas), (0, 0, 0, 0))
    out.paste(small, ((canvas - size[0]) // 2, (canvas - size[1]) // 2), small)
    return out


def monochrome(foreground: Image.Image) -> Image.Image:
    """Capa monochrome (iconos temáticos de Android 13+): silueta blanca con el mismo alfa."""
    arr = np.asarray(foreground).copy()
    arr[:, :, 0:3] = 255
    return Image.fromarray(arr, mode="RGBA")


def legacy(mark: Image.Image, size: int, circular: bool) -> Image.Image:
    """Icono clásico: fondo negro (cuadrado o círculo) con el símbolo encima."""
    out = Image.new("RGBA", (size, size), (0, 0, 0, 255))
    if circular:
        draw = ImageDraw.Draw(out)
        draw.ellipse((0, 0, size - 1, size - 1), fill=(0, 0, 0, 255))
        mask = Image.new("L", (size, size), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, size - 1, size - 1), fill=255)
        symbol = place(mark, size, ROUND_RATIO)
        out.paste(symbol, (0, 0), Image.composite(symbol.getchannel("A"), Image.new("L", (size, size), 0), mask))
    else:
        symbol = place(mark, size, LEGACY_RATIO)
        out.paste(symbol, (0, 0), symbol)
    return out


def over_black(foreground: Image.Image, size: int) -> Image.Image:
    """Composición final (fondo negro + símbolo) para el icono del launcher."""
    black = Image.new("RGBA", (size, size), (0, 0, 0, 255))
    black.paste(foreground, (0, 0), foreground)
    return black


def main() -> None:
    mark = load_mark()

    for density, (icon_px, fg_px) in DENSITIES.items():
        folder = RES / f"mipmap-{density}"
        folder.mkdir(parents=True, exist_ok=True)

        fg = place(mark, fg_px, ADAPTIVE_RATIO)
        fg.save(folder / "ic_launcher_foreground.png")
        monochrome(fg).save(folder / "ic_launcher_monochrome.png")

        legacy(mark, icon_px, circular=False).save(folder / "ic_launcher.png")
        legacy(mark, icon_px, circular=True).save(folder / "ic_launcher_round.png")
        print(f"{density}: icono {icon_px}px, primer plano {fg_px}px")

    nodpi = RES / "drawable-nodpi"
    nodpi.mkdir(parents=True, exist_ok=True)

    # Marca para splash y pantalla "Acerca de" (transparente, sin recortes)
    place(mark, 1024, 0.92).save(nodpi / "ioskk_mark.png")

    # Composición completa con fondo negro, tal como la entregó el propietario
    logo = Image.new("RGBA", (1024, 1024), (0, 0, 0, 255))
    symbol = place(mark, 1024, 0.86)
    logo.paste(symbol, (0, 0), symbol)
    logo.save(nodpi / "ioskk_logo.png")

    # Icono "clásico" como recurso propio: el XML adaptativo no se puede pintar en Compose,
    # así que la vista previa y la pantalla Acerca de usan este PNG directamente.
    legacy(mark, 512, circular=False).save(nodpi / "ioskk_legacy_icon.png")

    print("marca y logotipo generados en drawable-nodpi")


if __name__ == "__main__":
    main()
