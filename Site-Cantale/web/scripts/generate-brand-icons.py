#!/usr/bin/env python3
"""Rasterise le C Cantale de src/app/icon.svg vers les icônes crawlables.

Google Search lit surtout /favicon.ico et les PNG carrés multiples de 48 px.
Le SVG reste la source vectorielle ; ce script régénère les dérivés raster.
"""

from __future__ import annotations

import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
APP = ROOT / "src" / "app"
PUBLIC_ICONS = ROOT / "public" / "icons"

BG = (0x15, 0x13, 0x0F, 255)
STROKE = (0x3A, 0x34, 0x2C, 255)
EMBER_A = (0xE8, 0x70, 0x3C)
EMBER_B = (0xC6, 0x49, 0x1F)

# Même tracé que src/app/icon.svg (viewBox 0 0 64 64).
C_PATH = (
    (14.0, 18.0),
    (46.0, 18.0),
    (46.0, 27.0),
    (27.0, 27.0),
    (23.0, 31.0),
    (23.0, 33.0),
    (27.0, 37.0),
    (46.0, 37.0),
    (46.0, 46.0),
    (14.0, 46.0),
)


def lerp(a: float, b: float, t: float) -> float:
    return a + (b - a) * t


def ember_color(x: float, y: float) -> tuple[int, int, int, int]:
    t = max(0.0, min(1.0, (x + y) / 128.0))
    return (
        int(round(lerp(EMBER_A[0], EMBER_B[0], t))),
        int(round(lerp(EMBER_A[1], EMBER_B[1], t))),
        int(round(lerp(EMBER_A[2], EMBER_B[2], t))),
        255,
    )


def in_rounded_rect(
    x: float, y: float, left: float, top: float, right: float, bottom: float, radius: float
) -> bool:
    if x < left or x > right or y < top or y > bottom:
        return False
    cx = left + radius if x < left + radius else right - radius if x > right - radius else x
    cy = top + radius if y < top + radius else bottom - radius if y > bottom - radius else y
    dx = x - cx
    dy = y - cy
    return dx * dx + dy * dy <= radius * radius


def in_polygon(x: float, y: float, points: tuple[tuple[float, float], ...]) -> bool:
    inside = False
    j = len(points) - 1
    for i, (xi, yi) in enumerate(points):
        xj, yj = points[j]
        if (yi > y) != (yj > y) and x < (xj - xi) * (y - yi) / ((yj - yi) or 1e-12) + xi:
            inside = not inside
        j = i
    return inside


def sample(x: float, y: float) -> tuple[int, int, int, int]:
    if not in_rounded_rect(x, y, 0.0, 0.0, 64.0, 64.0, 14.0):
        return (0, 0, 0, 0)
    if 14.0 <= x <= 46.0 and 18.0 <= y <= 46.0 and in_polygon(x, y, C_PATH):
        return ember_color(x, y)
    if in_rounded_rect(x, y, 1.0, 1.0, 63.0, 63.0, 13.0) and not in_rounded_rect(
        x, y, 2.5, 2.5, 61.5, 61.5, 11.5
    ):
        return STROKE
    return BG


def render(size: int, samples: int = 4) -> bytes:
    pixels = bytearray(size * size * 4)
    scale = 64.0 / size
    inv = 1.0 / (samples * samples)
    offsets = [(i + 0.5) / samples for i in range(samples)]
    for py in range(size):
        row = py * size * 4
        for px in range(size):
            acc_r = acc_g = acc_b = acc_a = 0.0
            for oy in offsets:
                y = (py + oy) * scale
                for ox in offsets:
                    r, g, b, a = sample((px + ox) * scale, y)
                    acc_r += r * a
                    acc_g += g * a
                    acc_b += b * a
                    acc_a += a
            i = row + px * 4
            if acc_a <= 0:
                continue
            pixels[i] = int(round(acc_r / acc_a))
            pixels[i + 1] = int(round(acc_g / acc_a))
            pixels[i + 2] = int(round(acc_b / acc_a))
            pixels[i + 3] = int(round(acc_a * inv))
    return bytes(pixels)


def downscale(src: bytes, src_size: int, dst_size: int) -> bytes:
    if src_size == dst_size:
        return src
    out = bytearray(dst_size * dst_size * 4)
    scale = src_size / dst_size
    for y in range(dst_size):
        y0 = int(y * scale)
        y1 = max(y0 + 1, int((y + 1) * scale))
        for x in range(dst_size):
            x0 = int(x * scale)
            x1 = max(x0 + 1, int((x + 1) * scale))
            acc_r = acc_g = acc_b = acc_a = 0
            count = 0
            for sy in range(y0, min(y1, src_size)):
                for sx in range(x0, min(x1, src_size)):
                    i = (sy * src_size + sx) * 4
                    a = src[i + 3]
                    acc_r += src[i] * a
                    acc_g += src[i + 1] * a
                    acc_b += src[i + 2] * a
                    acc_a += a
                    count += 1
            o = (y * dst_size + x) * 4
            if acc_a == 0 or count == 0:
                continue
            out[o] = acc_r // acc_a
            out[o + 1] = acc_g // acc_a
            out[o + 2] = acc_b // acc_a
            out[o + 3] = acc_a // count
    return bytes(out)


def png_chunk(tag: bytes, data: bytes) -> bytes:
    return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)


def encode_png(size: int, rgba: bytes) -> bytes:
    raw = bytearray()
    stride = size * 4
    for y in range(size):
        raw.append(0)
        raw.extend(rgba[y * stride : (y + 1) * stride])
    ihdr = struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0)
    return b"".join(
        (
            b"\x89PNG\r\n\x1a\n",
            png_chunk(b"IHDR", ihdr),
            png_chunk(b"IDAT", zlib.compress(bytes(raw), 9)),
            png_chunk(b"IEND", b""),
        )
    )


def encode_ico(images: list[tuple[int, bytes]]) -> bytes:
    count = len(images)
    offset = 6 + 16 * count
    entries = bytearray()
    payload = bytearray()
    for size, png in images:
        entries.extend(
            struct.pack(
                "<BBBBHHII",
                0 if size >= 256 else size,
                0 if size >= 256 else size,
                0,
                0,
                1,
                32,
                len(png),
                offset,
            )
        )
        payload.extend(png)
        offset += len(png)
    return struct.pack("<HHH", 0, 1, count) + bytes(entries) + bytes(payload)


def write_bytes(path: Path, data: bytes) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(data)


def main() -> None:
    master = render(512, samples=4)
    sizes = {
        16: downscale(master, 512, 16),
        32: downscale(master, 512, 32),
        48: downscale(master, 512, 48),
        96: downscale(master, 512, 96),
        180: downscale(master, 512, 180),
        192: downscale(master, 512, 192),
        512: master,
    }
    png = {size: encode_png(size, rgba) for size, rgba in sizes.items()}

    write_bytes(APP / "icon1.png", png[48])
    write_bytes(APP / "icon2.png", png[96])
    write_bytes(APP / "icon3.png", png[192])
    write_bytes(APP / "apple-icon.png", png[180])
    write_bytes(PUBLIC_ICONS / "cantale-48.png", png[48])
    write_bytes(PUBLIC_ICONS / "cantale-96.png", png[96])
    write_bytes(PUBLIC_ICONS / "cantale-192.png", png[192])
    write_bytes(PUBLIC_ICONS / "cantale-512.png", png[512])
    write_bytes(ROOT / "public" / "apple-touch-icon.png", png[180])
    write_bytes(
        APP / "favicon.ico",
        encode_ico(((16, png[16]), (32, png[32]), (48, png[48]), (192, png[192]))),
    )
    print("Wrote Cantale C favicon.ico, apple-icon.png, icon1-3.png, public/icons/*.png")


if __name__ == "__main__":
    main()
