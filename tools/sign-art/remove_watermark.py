#!/usr/bin/env python3
from __future__ import annotations

import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))

from palette import SIGN_BLUE, SIGN_RED, WHITE, local_range


def remove_lk_watermark(image: Image.Image) -> Image.Image:
    return remove_grey_residue(remove_grey_lk_watermark(remove_blue_lk_watermark(image)))


def remove_blue_lk_watermark(image: Image.Image) -> Image.Image:
    arr = np.array(image.convert("RGB"))
    h, w = arr.shape[:2]
    r = arr[:, :, 0].astype(np.int16)
    g = arr[:, :, 1].astype(np.int16)
    b = arr[:, :, 2].astype(np.int16)
    lum = 0.299 * r + 0.587 * g + 0.114 * b
    white = (r >= 215) & (g >= 215) & (b >= 215)
    blue = (b > r + 16) & (b > g + 6) & (b >= 65) & (r < 145)
    black = (r <= 45) & (g <= 45) & (b <= 45)
    blue_frac = blue.mean(axis=1)
    if blue_frac.max() < 0.05:
        return Image.fromarray(arr, mode="RGB")
    blue_top = int(np.argmax(blue_frac > 0.12))
    y0 = max(0, blue_top - 2)
    y1 = min(h, blue_top + 20)
    side = max(3, int(round(0.03 * w)))
    x1 = min(w, max(side + 24, int(round(0.52 * w))))
    white_frac = white.mean(axis=1)
    blue_lum = float(np.median(lum[blue])) if blue.any() else 80.0
    wm = np.zeros((h, w), dtype=bool)
    for y in range(y0, y1):
        row_white = float(white_frac[y])
        for x in range(side, x1):
            if black[y, x]:
                continue
            if row_white >= 0.45:
                if not white[y, x] and not blue[y, x]:
                    wm[y, x] = True
                elif blue[y, x] and lum[y, x] > blue_lum + 16:
                    wm[y, x] = True
                continue
            if white[y, x] or (not blue[y, x]) or (lum[y, x] > blue_lum + 16):
                wm[y, x] = True
    if wm.sum() < 6:
        return Image.fromarray(arr, mode="RGB")
    ys, xs = np.where(wm)
    by0 = max(y0, int(ys.min()) - 1)
    by1 = min(y1, max(int(ys.max()) + 3, int(ys.min()) + 14))
    bx0 = max(side, int(xs.min()) - 1)
    bx1 = min(x1, max(int(xs.max()) + 4, int(xs.min()) + 60))
    near_blue = np.zeros((h, w), dtype=bool)
    pad = 3
    for dy in range(-pad, pad + 1):
        for dx in range(-pad, pad + 1):
            sy0, sy1 = max(0, dy), h + min(0, dy)
            sx0, sx1 = max(0, dx), w + min(0, dx)
            near_blue[sy0:sy1, sx0:sx1] |= blue[sy0 - dy : sy1 - dy, sx0 - dx : sx1 - dx]
    out = arr.copy()
    for y in range(by0, by1):
        row_white = float(white_frac[y])
        for x in range(bx0, bx1):
            if black[y, x]:
                continue
            if near_blue[y, x] and row_white < 0.45 and (white[y, x] or lum[y, x] > blue_lum + 12):
                out[y, x] = SIGN_BLUE
            elif (not white[y, x]) and (not blue[y, x]) and (not near_blue[y, x]):
                out[y, x] = WHITE
            elif (not white[y, x]) and (not blue[y, x]) and row_white >= 0.45:
                out[y, x] = WHITE
    return Image.fromarray(out, mode="RGB")


def remove_grey_lk_watermark(image: Image.Image) -> Image.Image:
    alpha = image.getchannel("A") if "A" in image.getbands() else None
    arr = np.array(image.convert("RGB"))
    h, w = arr.shape[:2]
    r = arr[:, :, 0].astype(np.int16)
    g = arr[:, :, 1].astype(np.int16)
    b = arr[:, :, 2].astype(np.int16)
    chroma = np.maximum(np.maximum(r, g), b) - np.minimum(np.minimum(r, g), b)
    lum = 0.299 * r + 0.587 * g + 0.114 * b
    if float((chroma < 24).mean()) < 0.62:
        return image
    y_lim = min(h, max(28, int(round(h * 0.36))))
    x_lim = min(w, max(40, int(round(w * 0.70))))
    grey = chroma <= 8
    if int(grey[:y_lim, :x_lim].sum()) < 30:
        return image
    bg = np.median(arr[:y_lim, :x_lim][grey[:y_lim, :x_lim]], axis=0)
    bg_lum = float(0.299 * bg[0] + 0.587 * bg[1] + 0.114 * bg[2])
    white = lum >= 205
    yellow = (r > 165) & (g > 130) & (b < 150) & ((r + g) > (b * 2))
    black = lum < 40
    fringe = (b >= r + 12) & (chroma >= 10) & (chroma <= 70) & (lum > bg_lum + 8) & (lum < 215)
    fringe[y_lim:] = False
    fringe[:, x_lim:] = False
    fringe &= ~white & ~yellow & ~black
    if int(fringe.sum()) < 10:
        return image
    ys, xs = np.where(fringe)
    y0 = max(0, int(ys.min()) - 2)
    y1 = min(y_lim, int(ys.max()) + 3)
    x0 = max(0, int(xs.min()) - 2)
    x1 = min(x_lim, int(xs.max()) + 3)
    if (y1 - y0) * (x1 - x0) > 0.18 * h * w:
        return image
    box = np.zeros((h, w), dtype=bool)
    box[y0:y1, x0:x1] = True
    ghost = box & (((b >= r + 6) & (chroma >= 6)) | ((lum > bg_lum + 14) & (chroma < 30)))
    ghost &= ~white & ~yellow & ~black
    if int(ghost.sum()) < 10:
        return image
    out = arr.copy()
    out[ghost] = np.clip(bg, 0, 255).astype(np.uint8)
    cleaned = Image.fromarray(out, mode="RGB")
    if alpha is not None:
        cleaned.putalpha(alpha)
    return cleaned


def remove_grey_residue(image: Image.Image) -> Image.Image:
    arr = np.array(image.convert("RGBA"))
    rgb = arr[:, :, :3]
    height, width = rgb.shape[:2]
    red = rgb[:, :, 0].astype(np.int16)
    green = rgb[:, :, 1].astype(np.int16)
    blue = rgb[:, :, 2].astype(np.int16)
    luma = 0.299 * red + 0.587 * green + 0.114 * blue
    chroma = np.maximum(np.maximum(red, green), blue) - np.minimum(np.minimum(red, green), blue)
    if float((chroma < 24).mean()) < 0.62:
        return image
    white = luma >= 205
    yellow = (red > 160) & (green > 140) & (blue < 170) & ((red + green) > blue * 2) & (chroma >= 12)
    black = luma < 45
    protected = white | yellow | black
    grey = (chroma <= 14) & (luma > 40) & (luma < 200) & ~protected
    top = max(8, int(round(height * 0.5)))
    sample = grey[:top]
    if int(sample.sum()) < 40:
        return image
    background = np.median(rgb[:top][sample], axis=0)
    background_luma = float(0.299 * background[0] + 0.587 * background[1] + 0.114 * background[2])
    pale = (luma >= background_luma + 40) & (luma < 200) & (chroma <= 8)
    tinted = (blue >= red + 8) & (chroma >= 6) & (chroma <= 50) & (luma > background_luma + 4) & (luma < 200)
    dirt = (pale | tinted) & ~protected
    dirt[top:] = False
    count = int(dirt.sum())
    if count < 8 or count > 0.02 * height * width:
        return image
    if float(luma[dirt].std()) > 35:
        return image
    arr = arr.copy()
    arr[dirt, :3] = np.clip(background, 0, 255).astype(np.uint8)
    return Image.fromarray(arr, mode="RGBA")


def snap_raster_photo(image: Image.Image) -> Image.Image:
    arr = np.array(image.convert("RGBA"))
    rgb = arr[:, :, :3]
    r = rgb[:, :, 0].astype(np.int16)
    g = rgb[:, :, 1].astype(np.int16)
    b = rgb[:, :, 2].astype(np.int16)
    mx = np.maximum(np.maximum(r, g), b)
    mn = np.minimum(np.minimum(r, g), b)
    chroma = mx - mn
    from palette import rgb_to_hsv_arrays

    hue, sat, val = rgb_to_hsv_arrays(rgb)
    base = (mx >= 22) & (mn <= 242) & (chroma >= 28) & (sat >= 0.28) & (val >= 0.16)
    yellow = (hue >= 38) & (hue <= 72)
    green = (hue > 72) & (hue <= 175)
    red = base & ~yellow & ~green & ((hue <= 16) | (hue >= 348))
    blue_hue = (hue >= 185) & (hue <= 262)
    blue = base & ~yellow & ~green & blue_hue & ~((val >= 0.72) & (sat <= 0.88))
    flat = local_range(rgb) < 36
    arr[flat & red, 0:3] = SIGN_RED
    arr[flat & blue, 0:3] = SIGN_BLUE
    return Image.fromarray(arr, mode="RGBA")
