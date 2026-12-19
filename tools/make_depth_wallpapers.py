#!/usr/bin/env python3
"""
Generates the built-in two-layer ("depth") wallpapers: <id>_bg.webp (sky + far layers, goes
BEHIND the clock) and <id>_fg.webp (transparent near layer, goes IN FRONT of the clock),
plus assets/wallpapers/index.json.

Needs: pip install pillow numpy
Run:   python3 tools/make_depth_wallpapers.py
"""
import json, math, os, random
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

W, H = 1920, 1080
S = 2  # supersample for clean edges
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "wallpapers")
os.makedirs(OUT, exist_ok=True)


def hexc(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def gradient(stops, w=W * S, h=H * S):
    """Vertical gradient from [(pos, '#hex'), ...]."""
    ys = np.linspace(0, 1, h)
    pos = [p for p, _ in stops]
    cols = np.array([hexc(c) for _, c in stops], dtype=float)
    img = np.stack([np.interp(ys, pos, cols[:, k]) for k in range(3)], axis=1)
    img = np.repeat(img[:, None, :], w, axis=1)
    return Image.fromarray(img.astype("uint8"), "RGB").convert("RGBA")


def glow(img, cx, cy, r, color, strength=0.9):
    w, h = img.size
    yy, xx = np.mgrid[0:h, 0:w]
    d = np.sqrt((xx - cx * w) ** 2 + (yy - cy * h) ** 2) / (r * w)
    a = np.clip(1 - d, 0, 1) ** 2.2 * strength
    layer = np.zeros((h, w, 4), dtype="uint8")
    layer[..., :3] = hexc(color)
    layer[..., 3] = (a * 255).astype("uint8")
    return Image.alpha_composite(img, Image.fromarray(layer, "RGBA"))


def noise1d(n, octaves, rough, seed):
    rnd = np.random.default_rng(seed)
    out = np.zeros(n)
    amp, total = 1.0, 0.0
    for o in range(octaves):
        pts = max(2, int(3 * (2 ** o)))
        ctrl = rnd.random(pts + 1)
        x = np.linspace(0, pts, n)
        i = np.floor(x).astype(int).clip(0, pts - 1)
        t = x - i
        t = t * t * (3 - 2 * t)
        out += amp * (ctrl[i] * (1 - t) + ctrl[i + 1] * t)
        total += amp
        amp *= rough
    return out / total


def ridge_layer(color, base, amp, rough, seed, alpha=255, snow=None, sharp=False):
    """Mountain/dune silhouette as RGBA layer. base/amp are fractions of height."""
    w, h = W * S, H * S
    prof = noise1d(w, 7, rough, seed)
    if sharp:
        prof = 1 - np.abs(2 * prof - 1)
    top = (base - amp * (prof - 0.5)) * h
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    pts = [(0, h)] + [(x, float(top[x])) for x in range(0, w, 2)] + [(w, h)]
    d.polygon(pts, fill=hexc(color) + (alpha,))
    if snow:
        # lighter cap on the highest parts
        cap = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        cd = ImageDraw.Draw(cap)
        thresh = np.percentile(top, 38)
        for x in range(0, w - 2, 2):
            if top[x] < thresh:
                depth = (thresh - top[x]) * 0.55 + 6
                cd.polygon(
                    [(x, float(top[x])), (x + 2, float(top[x + 1])), (x + 2, float(top[x + 1]) + depth), (x, float(top[x]) + depth)],
                    fill=hexc(snow) + (alpha,),
                )
        cap = cap.filter(ImageFilter.GaussianBlur(5))
        mask = layer.split()[3]
        cap.putalpha(Image.fromarray(np.minimum(np.array(cap.split()[3]), np.array(mask))))
        layer = Image.alpha_composite(layer, cap)
    return layer


def fog(img, y, height, color, strength, seed):
    w, h = img.size
    rnd = np.random.default_rng(seed)
    band = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(band)
    for _ in range(14):
        cx, cy = rnd.random() * w, (y + (rnd.random() - 0.5) * height) * h
        rx, ry = (0.15 + rnd.random() * 0.25) * w, (0.02 + rnd.random() * 0.04) * h
        d.ellipse([cx - rx, cy - ry, cx + rx, cy + ry], fill=hexc(color) + (int(255 * strength),))
    band = band.filter(ImageFilter.GaussianBlur(60 * S))
    return Image.alpha_composite(img, band)


def stars(img, n, seed, maxy=0.55):
    rnd = random.Random(seed)
    d = ImageDraw.Draw(img)
    w, h = img.size
    for _ in range(n):
        x, y = rnd.random() * w, rnd.random() * h * maxy
        r = rnd.choice([1, 1, 1, 2]) * S * 0.6
        a = rnd.randint(110, 230)
        d.ellipse([x - r, y - r, x + r, y + r], fill=(255, 255, 255, a))
    return img


def skyline(color, base, seed, hmin, hmax, windows=None, alpha=255):
    w, h = W * S, H * S
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    rnd = random.Random(seed)
    x = -20
    while x < w:
        bw = rnd.randint(70, 190) * S
        bh = rnd.randint(int(hmin * h), int(hmax * h))
        top = int(base * h - bh)
        d.rectangle([x, top, x + bw, h], fill=hexc(color) + (alpha,))
        if rnd.random() < 0.25:  # antenna / stepped roof
            d.rectangle([x + bw * 0.4, top - 40 * S, x + bw * 0.45, top], fill=hexc(color) + (alpha,))
        if windows:
            for wy in range(top + 18 * S, int(base * h), 26 * S):
                for wx in range(x + 12 * S, x + bw - 12 * S, 22 * S):
                    if rnd.random() < 0.16:
                        d.rectangle([wx, wy, wx + 8 * S, wy + 11 * S], fill=hexc(rnd.choice(windows)) + (230,))
        x += bw + rnd.randint(0, 14) * S
    return layer


def trees(color, base, seed, size=(180, 420), alpha=255, density=0.9):
    w, h = W * S, H * S
    layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    rnd = random.Random(seed)
    x = -40
    while x < w + 40:
        th = rnd.randint(*size) * S
        tw = int(th * rnd.uniform(0.28, 0.4))
        y0 = int(base * h)
        for k in range(5):  # stacked tiers
            f = 1 - k / 5
            tier_h = th * 0.34
            top = y0 - th + k * th * 0.17
            d.polygon([(x, top + tier_h), (x - tw * (0.45 + 0.55 * (1 - f) + 0.2), top + tier_h * 1.25), (x + tw * (0.45 + 0.55 * (1 - f) + 0.2), top + tier_h * 1.25)], fill=hexc(color) + (alpha,))
            d.polygon([(x, top), (x - tw * (0.3 + 0.6 * (1 - f)), top + tier_h), (x + tw * (0.3 + 0.6 * (1 - f)), top + tier_h)], fill=hexc(color) + (alpha,))
        d.rectangle([x - 5 * S, y0 - 20 * S, x + 5 * S, h], fill=hexc(color) + (alpha,))
        x += int(rnd.randint(40, 120) * S / density)
    d.rectangle([0, int(base * h), w, h], fill=hexc(color) + (alpha,))
    return layer


def compose(*layers):
    out = layers[0]
    for l in layers[1:]:
        out = Image.alpha_composite(out, l)
    return out


def save(img, name, alpha=False):
    img = img.resize((W, H), Image.LANCZOS)
    path = os.path.join(OUT, name)
    if alpha:
        img.save(path, "WEBP", quality=88, method=6)
    else:
        img.convert("RGB").save(path, "WEBP", quality=84, method=6)
    print(name, os.path.getsize(path) // 1024, "KB")


entries = []


def add(id_, name, theme, bg, fg):
    save(bg, f"{id_}_bg.webp")
    save(fg, f"{id_}_fg.webp", alpha=True)
    entries.append({"id": id_, "name": name, "theme": theme, "bg": f"wallpapers/{id_}_bg.webp", "fg": f"wallpapers/{id_}_fg.webp"})


def empty():
    return Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0))


# ---------------------------------------------------------------- Snow peaks
def snow(id_, name, sky, sun, sunc, far, mid, cap, near, seed):
    bg = gradient(sky)
    bg = glow(bg, sun[0], sun[1], 0.55, sunc, 0.85)
    bg = stars(bg, 140, seed, 0.4)
    bg = compose(bg, ridge_layer(far, 0.55, 0.30, 0.62, seed, 255, snow=cap, sharp=True))
    bg = fog(bg, 0.62, 0.10, "#ffffff", 0.18, seed)
    bg = compose(bg, ridge_layer(mid, 0.68, 0.26, 0.60, seed + 1, 255, snow=cap, sharp=True))
    bg = fog(bg, 0.74, 0.08, "#ffffff", 0.22, seed + 2)
    fg = compose(empty(), ridge_layer(near, 0.90, 0.20, 0.55, seed + 3, 255))
    fg = compose(fg, trees(near, 0.96, seed + 4, (150, 300)))
    add(id_, name, "Snow Peaks", bg, fg)


snow("snow_dusk", "Dusk Summit", [(0, "#0b1026"), (0.45, "#3a3f7a"), (0.75, "#c77d8e"), (1, "#f6b48a")],
     (0.68, 0.52), "#ffb27a", "#5d6aa0", "#3c4678", "#e9eefc", "#0c1020", 11)
snow("snow_dawn", "Glacier Dawn", [(0, "#102a43"), (0.5, "#2f7a8c"), (0.8, "#f2c987"), (1, "#fbe6b6")],
     (0.3, 0.55), "#ffe3a0", "#6fa3b5", "#427a90", "#ffffff", "#0a1c26", 21)


# ---------------------------------------------------------------- Misty forest
def forest(id_, name, sky, glowc, far, mid, near, fogc, seed):
    bg = gradient(sky)
    bg = glow(bg, 0.5, 0.45, 0.6, glowc, 0.7)
    bg = compose(bg, trees(far, 0.66, seed, (120, 240), 255, 1.3))
    bg = fog(bg, 0.62, 0.14, fogc, 0.35, seed)
    bg = compose(bg, trees(mid, 0.78, seed + 1, (200, 360), 255, 1.1))
    bg = fog(bg, 0.76, 0.12, fogc, 0.32, seed + 2)
    fg = compose(empty(), trees(near, 0.99, seed + 3, (420, 760), 255, 0.55))
    add(id_, name, "Misty Forest", bg, fg)


forest("forest_emerald", "Emerald Mist", [(0, "#0d2b2a"), (0.6, "#2c6b5f"), (1, "#a9d1b0")],
       "#d8f5c8", "#1d4a43", "#12342f", "#06161a", "#dff7ea", 31)
forest("forest_amber", "Amber Morning", [(0, "#1f2a2e"), (0.55, "#6a7a58"), (1, "#f0c77a")],
       "#ffe2a0", "#3d4d3a", "#2a3a2c", "#0b140f", "#fff0cf", 41)


# ---------------------------------------------------------------- City night
def city(id_, name, sky, glowc, far, mid, near, wins, seed):
    bg = gradient(sky)
    bg = glow(bg, 0.5, 0.72, 0.6, glowc, 0.75)
    bg = stars(bg, 200, seed, 0.45)
    bg = compose(bg, skyline(far, 0.74, seed, 0.10, 0.34, wins, 255))
    bg = fog(bg, 0.72, 0.10, glowc, 0.18, seed)
    bg = compose(bg, skyline(mid, 0.86, seed + 1, 0.10, 0.40, wins, 255))
    fg = compose(empty(), skyline(near, 1.0, seed + 2, 0.12, 0.34, None, 255))
    add(id_, name, "City Night", bg, fg)


city("city_neon", "Neon Skyline", [(0, "#07071a"), (0.6, "#26124d"), (1, "#8a2f7c")],
     "#ff5fb0", "#1b1040", "#120a2c", "#05030f", ["#ffd36e", "#ff8fd1", "#7de3ff"], 51)
city("city_blue", "Blue Hour", [(0, "#050b1c"), (0.6, "#10305e"), (1, "#3b7bb8")],
     "#6fb8ff", "#122a4e", "#0c1c38", "#03070f", ["#ffe29a", "#ffffff", "#8fd0ff"], 61)


# ---------------------------------------------------------------- Dunes
def dunes(id_, name, sky, sun, sunc, far, mid, near, seed):
    bg = gradient(sky)
    bg = glow(bg, sun[0], sun[1], 0.5, sunc, 0.9)
    bg = compose(bg, ridge_layer(far, 0.66, 0.14, 0.45, seed, 255))
    bg = fog(bg, 0.68, 0.07, sunc, 0.25, seed)
    bg = compose(bg, ridge_layer(mid, 0.78, 0.16, 0.42, seed + 1, 255))
    fg = compose(empty(), ridge_layer(near, 0.93, 0.18, 0.40, seed + 2, 255))
    add(id_, name, "Desert Dunes", bg, fg)


dunes("dunes_sunset", "Golden Dunes", [(0, "#3a1c52"), (0.5, "#c6506a"), (0.85, "#ffb36b"), (1, "#ffd59a")],
      (0.5, 0.6), "#ffe0a0", "#b8485e", "#8a3150", "#2a0f2c", 71)
dunes("dunes_night", "Midnight Dunes", [(0, "#050816"), (0.6, "#1a2250"), (1, "#4a5a98")],
      (0.78, 0.4), "#cfd8ff", "#27336a", "#1a2150", "#070a1c", 81)

with open(os.path.join(OUT, "index.json"), "w") as f:
    json.dump(entries, f, indent=2)
print("wrote", len(entries), "wallpapers")
