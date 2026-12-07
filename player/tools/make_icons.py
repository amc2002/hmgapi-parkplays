"""Make the tile pictures for ParkPlay in the stock Gen5W style.

Our own glyph (a rounded screen with a play triangle; no Plex artwork), drawn here in code.
The look follows HMG-API's tools/mkicon.sh (AGPL-3.0, Open-HMG): the shape sized to 58 px and centred
on a 99x99 transparent tile, filled with the stock gradient across the shape's own box (cyan top left
to purple bottom right, darker at night), and the stock "disabled" look (flat grey, faint). The colour
values are the ones mkicon.sh lists as measured from the US EV6 launcher. ImageMagick is not needed.

Usage: python make_icons.py <out dir>     Prints each file written and a done line.
       python make_icons.py --splash <file>   The start image: the same glyph, 240 px, night colours, no margin.
"""
import sys
from pathlib import Path
from PIL import Image, ImageDraw

TILE, GLYPH, SS = 99, 58, 8  # tile size, glyph box, supersampling factor

DAY = ("#23e4c5", "#32b6ba", "#758cd7", "#8763cc")    # top left, top right, bottom left, bottom right
NIGHT = ("#2ab8aa", "#2d9aa3", "#4c61b4", "#4d3fae")
GREY = "#62797f"


def rgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def glyph_mask(tile_size=TILE, glyph=GLYPH):
    """A rounded screen outline with a play triangle inside; returns an L-mode tile_size square mask."""
    n = glyph * SS
    im = Image.new("L", (n, n), 0)
    d = ImageDraw.Draw(im)
    line = int(n * 0.08)
    top, bot = n * 0.18, n * 0.82
    d.rounded_rectangle([n * 0.04, top, n * 0.96, bot], radius=int(n * 0.10), outline=255, width=line)
    cx, cy, h = n * 0.52, n * 0.50, n * 0.30
    d.polygon([(cx - h * 0.45, cy - h / 2), (cx - h * 0.45, cy + h / 2), (cx + h * 0.55, cy)], fill=255)
    small = im.resize((glyph, glyph), Image.LANCZOS)
    tile = Image.new("L", (tile_size, tile_size), 0)
    off = (tile_size - glyph) // 2
    tile.paste(small, (off, off))
    return tile


def gradient_tile(mask, corners):
    box = mask.point(lambda v: 255 if v >= 128 else 0).getbbox()
    x0, y0, x1, y1 = box[0], box[1], box[2] - 1, box[3] - 1
    tl, tr, bl, br = (rgb(c) for c in corners)
    size = mask.size[0]
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = out.load()
    m = mask.load()
    for y in range(size):
        v = min(1.0, max(0.0, (y - y0) / max(1, y1 - y0)))
        for x in range(size):
            u = min(1.0, max(0.0, (x - x0) / max(1, x1 - x0)))
            c = [round((1 - u) * (1 - v) * a + u * (1 - v) * b + (1 - u) * v * cc + u * v * dd)
                 for a, b, cc, dd in zip(tl, tr, bl, br)]
            px[x, y] = (c[0], c[1], c[2], m[x, y])
    return out


def flat_tile(mask, opacity):
    g = rgb(GREY)
    out = Image.new("RGBA", (TILE, TILE), (0, 0, 0, 0))
    px = out.load()
    m = mask.load()
    for y in range(TILE):
        for x in range(TILE):
            px[x, y] = (g[0], g[1], g[2], round(m[x, y] * opacity))
    return out


def main():
    if len(sys.argv) > 2 and sys.argv[1] == "--splash":
        f = Path(sys.argv[2])
        gradient_tile(glyph_mask(240, 240), NIGHT).save(f, optimize=True)
        print(f"1/1 {f} ({f.stat().st_size} bytes)")
        print(f"done: {f}")
        return
    out = Path(sys.argv[1] if len(sys.argv) > 1 else ".")
    out.mkdir(parents=True, exist_ok=True)
    mask = glyph_mask()
    files = {
        "icon.png": gradient_tile(mask, DAY),
        "icon_night.png": gradient_tile(mask, NIGHT),
        "icon_disabled.png": flat_tile(mask, 0.2),
        "icon_disabled_night.png": flat_tile(mask, 0.4),
    }
    for i, (name, im) in enumerate(files.items(), 1):
        im.save(out / name, optimize=True)
        print(f"{i}/{len(files)} {out / name} ({(out / name).stat().st_size} bytes)")
    print(f"done: {out}")


if __name__ == "__main__":
    main()
