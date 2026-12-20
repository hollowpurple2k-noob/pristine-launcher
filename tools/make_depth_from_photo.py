#!/usr/bin/env python3
"""
Turns ONE photo into a depth wallpaper (background + transparent foreground cutout) and adds it
to app/src/main/assets/wallpapers/index.json.

  pip install pillow numpy scipy "rembg[cpu]"
  python3 tools/make_depth_from_photo.py photo.jpg --id calm_watch --name "Still Watch" --theme Objects

Options:
  --rotate 90|-90   fix a sideways photo (degrees counter-clockwise)
  --y0 PIXELS       top of the 16:9 crop when the photo is taller than 16:9 (default: centre)
  --mode object     rembg subject cutout (watches, shoes, stones...)        [default]
  --mode sky        everything below the sky line (mountains, skylines, flowers)
  --mode none       no cutout (plain wallpaper)
  --sky-thr N       edge threshold for --mode sky (default 8; lower = more sensitive)
"""
import argparse, json, os
import numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage as ndi

OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "wallpapers")
W, H = 1280, 720


def sky_mask(img, thr, sigma=2.0, run=6, smooth=15):
    a = np.asarray(img).astype(float)
    g = ndi.gaussian_filter(a.mean(axis=2), sigma)
    e = np.hypot(ndi.sobel(g, axis=1), ndi.sobel(g, axis=0)) / 8.0
    h, w = e.shape
    ok = ndi.convolve1d((e > thr).astype(float), np.ones(run), axis=0, mode="constant") >= run
    top = np.full(w, h, dtype=float)
    for x in range(w):
        ys = np.nonzero(ok[:, x])[0]
        if len(ys):
            top[x] = ys[0]
    top = ndi.median_filter(top, size=smooth, mode="nearest")
    top = ndi.minimum_filter1d(top, 41, mode="nearest")   # opening removes narrow gaps
    top = ndi.maximum_filter1d(top, 41, mode="nearest")
    top = ndi.gaussian_filter1d(top, 2)
    m = (np.arange(h)[:, None] >= top[None, :] - 2).astype(float)
    return Image.fromarray((ndi.gaussian_filter(m, 1.2) * 255).astype("uint8"), "L")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("photo")
    ap.add_argument("--id", required=True)
    ap.add_argument("--name", required=True)
    ap.add_argument("--theme", default="Photos")
    ap.add_argument("--rotate", type=int, default=0)
    ap.add_argument("--y0", type=int)
    ap.add_argument("--mode", choices=["object", "sky", "none"], default="object")
    ap.add_argument("--sky-thr", type=float, default=8)
    a = ap.parse_args()

    im = Image.open(a.photo).convert("RGB")
    if a.rotate:
        im = im.rotate(a.rotate, expand=True)
    w, h = im.size
    ch = round(w * 9 / 16)
    if ch > h:
        cw = round(h * 16 / 9); x0 = (w - cw) // 2
        im = im.crop((x0, 0, x0 + cw, h))
    else:
        top = (h - ch) // 2 if a.y0 is None else min(a.y0, h - ch)
        im = im.crop((0, top, w, top + ch))
    bg = im.resize((W, H), Image.LANCZOS).filter(ImageFilter.UnsharpMask(radius=1.2, percent=45, threshold=2))

    os.makedirs(OUT, exist_ok=True)
    bg.save(os.path.join(OUT, f"{a.id}_bg.webp"), "WEBP", quality=88, method=6)
    entry = {"id": a.id, "name": a.name, "theme": a.theme, "bg": f"wallpapers/{a.id}_bg.webp"}

    if a.mode != "none":
        if a.mode == "object":
            from rembg import remove, new_session
            mask = remove(im, session=new_session("isnet-general-use"), only_mask=True).resize((W, H), Image.LANCZOS)
        else:
            mask = sky_mask(bg, a.sky_thr)
        fg = bg.convert("RGBA"); fg.putalpha(mask)
        fg.save(os.path.join(OUT, f"{a.id}_fg.webp"), "WEBP", quality=90, method=6)
        entry["fg"] = f"wallpapers/{a.id}_fg.webp"
        chk = Image.new("RGB", (W, H), (255, 0, 255)); chk.paste(bg, (0, 0), mask)
        chk.resize((640, 360)).save(f"/tmp/{a.id}_cutout_check.png")
        print("cutout preview: /tmp/%s_cutout_check.png" % a.id)

    idx_path = os.path.join(OUT, "index.json")
    idx = json.load(open(idx_path)) if os.path.exists(idx_path) else []
    idx = [x for x in idx if x["id"] != a.id] + [entry]
    json.dump(idx, open(idx_path, "w"), indent=2)
    print("added", a.id, "- total", len(idx))


if __name__ == "__main__":
    main()
