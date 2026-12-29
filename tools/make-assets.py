#!/usr/bin/env python3
"""Generate Sahaj marketing assets programmatically (PIL):
banner/social preview, phone UI mockups (labelled previews, not device
screenshots), and an animated demo GIF. Premium minimal: charcoal,
champagne gold, warm off-white, thin type, generous whitespace.
"""
import math
import os
from PIL import Image, ImageDraw, ImageFont, ImageFilter

ROOT = os.path.join(os.path.dirname(__file__), "..", "docs", "assets")
os.makedirs(ROOT, exist_ok=True)
FONT_DIR = "/usr/share/fonts/truetype/noto"

BG = (11, 11, 13)
BG2 = (23, 23, 27)
TEXT = (242, 237, 228)
DIM = (154, 149, 140)
GOLD = (201, 168, 106)
VIOLET = (139, 123, 199)


def font(name, size):
    return ImageFont.truetype(os.path.join(FONT_DIR, name), size)


def light(size):
    return font("NotoSans-Light.ttf", size)


def xlight(size):
    return font("NotoSans-ExtraLight.ttf", size)


def regular(size):
    return font("NotoSans-Regular.ttf", size)


def medium(size):
    return font("NotoSans-Medium.ttf", size)


def spaced(draw, xy, text, fnt, fill, spacing=6, anchor="la"):
    """Letter-spaced text (small-caps labels)."""
    x, y = xy
    if anchor == "ma":
        total = sum(draw.textlength(c, font=fnt) + spacing for c in text) - spacing
        x -= total / 2
    for c in text:
        draw.text((x, y), c, font=fnt, fill=fill)
        x += draw.textlength(c, font=fnt) + spacing
    return x


def gradient(w, h, top, bottom):
    img = Image.new("RGB", (w, h))
    d = ImageDraw.Draw(img)
    for y in range(h):
        t = y / max(h - 1, 1)
        d.line([(0, y), (w, y)], fill=tuple(
            int(top[i] + (bottom[i] - top[i]) * t) for i in range(3)))
    return img


def glow(img, cx, cy, radius, color, alpha=70):
    overlay = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)
    d.ellipse([cx - radius, cy - radius, cx + radius, cy + radius],
              fill=color + (alpha,))
    overlay = overlay.filter(ImageFilter.GaussianBlur(radius // 2))
    img.paste(Image.alpha_composite(img.convert("RGBA"), overlay).convert("RGB"), (0, 0))
    return img


def rounded(draw, box, radius, **kw):
    draw.rounded_rectangle(box, radius=radius, **kw)


def glass(draw, box, radius=24):
    rounded(draw, box, radius, fill=(28, 28, 33), outline=(58, 58, 66), width=1)


def logo_mark(draw, cx, cy, r, width=4):
    draw.ellipse([cx - r, cy - r, cx + r, cy + r], outline=GOLD, width=width)
    draw.ellipse([cx - r * 0.22, cy - r * 0.22, cx + r * 0.22, cy + r * 0.22], fill=TEXT)


# ---------- phone mockup ----------

PW, PH = 540, 1080


def phone_base(accent=GOLD, top=(23, 23, 27), bottom=(5, 5, 6)):
    img = gradient(PW, PH, top, bottom)
    img = glow(img, int(PW * 0.78), int(PH * 0.16), 260, accent, 46)
    d = ImageDraw.Draw(img)
    # punch-hole camera
    d.ellipse([PW // 2 - 7, 22, PW // 2 + 7, 36], fill=(0, 0, 0), outline=(40, 40, 46))
    return img, d


def phone_header(d, accent=GOLD):
    d.text((44, 84), "9:41", font=xlight(96), fill=TEXT)
    d.ellipse([46, 212, 58, 224], fill=accent)
    spaced(d, (72, 204), "TUESDAY · 29 DEC", medium(17), DIM, spacing=4)
    spaced(d, (330, 204), "BATTERY 86%", medium(17), DIM, spacing=4)


def search_bar(d, text="Search apps"):
    glass(d, [44, 258, PW - 44, 322], 20)
    d.text((68, 276), text, font=light(21), fill=DIM)


def app_icon(d, cx, cy, r, color, glyph):
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=color)
    f = medium(int(r * (0.95 if len(glyph) == 1 else 0.68)))
    tw = d.textlength(glyph, font=f)
    d.text((cx - tw / 2, cy - r * 0.62), glyph, font=f, fill=(18, 18, 20))


APPS = [
    ("Phone", (127, 168, 143), "P"), ("WhatsApp", (90, 160, 110), "W"),
    ("Chrome", (143, 163, 184), "Ch"), ("Camera", (201, 168, 106), "Ca"),
    ("Messages", (139, 123, 199), "M"), ("Settings", (154, 149, 140), "S"),
    ("Gallery", (192, 138, 154), "G"), ("Maps", (79, 163, 163), "Ma"),
    ("Music", (217, 164, 65), "Mu"), ("Clock", (200, 204, 212), "Cl"),
]


def dock(d, accent=GOLD):
    glass(d, [36, PH - 118, PW - 36, PH - 36], 30)
    labels = ["VELVET", "THEMES", "PRO", "SETTINGS"]
    step = (PW - 72) / 4
    for i, label in enumerate(labels):
        cx = 36 + step * i + step / 2
        f = medium(16)
        total = sum(d.textlength(c, font=f) + 3 for c in label) - 3
        spaced(d, (cx - total / 2, PH - 92), label, f,
               accent if i == 0 else TEXT, spacing=3)


def rail(d, active="A", accent=GOLD):
    letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ#"
    x = PW - 30
    top, bottom = 350, PH - 150
    step = (bottom - top) / len(letters)
    for i, ch in enumerate(letters):
        f = medium(15) if ch == active else regular(13)
        d.text((x, top + i * step), ch, font=f,
               fill=accent if ch == active else (110, 106, 98))


def mockup_home():
    """v0.5 Clean Home preview: Signature mesh wallpaper, live weather
    scene (stars + crescent moon + drifting clouds around the clock),
    flip-tile clock, greeting label, 5 favourite apps dock, clean
    search pill with NO Google label. Preview, not a device screenshot."""
    img = gradient(PW, PH, (16, 24, 46), (3, 4, 10))
    # Signature gradient-mesh orbs
    img = glow(img, int(PW * 0.8), int(PH * 0.15), 300, (90, 123, 214), 74)
    img = glow(img, int(PW * 0.12), int(PH * 0.52), 240, (150, 100, 200), 44)
    img = glow(img, int(PW * 0.65), int(PH * 0.9), 280, (30, 50, 110), 60)
    d = ImageDraw.Draw(img, "RGBA")
    # stars
    import random as _r
    rnd = _r.Random(7)
    for _ in range(70):
        x, y = rnd.uniform(10, PW - 10), rnd.uniform(40, PH * 0.55)
        r = rnd.uniform(0.8, 2.2)
        d.ellipse([x - r, y - r, x + r, y + r], fill=(245, 246, 255, rnd.randint(90, 230)))
    # crescent moon with halo, top-right near clock
    mx, my, mr = PW - 86, 128, 34
    img2 = glow(img, mx, my, 120, (220, 228, 255), 66)
    img.paste(img2, (0, 0))
    d = ImageDraw.Draw(img, "RGBA")
    d.ellipse([mx - mr, my - mr, mx + mr, my + mr], fill=(240, 242, 248, 255))
    d.ellipse([mx - mr - 18, my - mr - 4, mx + mr - 18, my + mr - 4],
              fill=(14, 20, 40, 235))
    # drifting clouds around the clock
    for (cx, cy, cr, alpha) in [(90, 210, 46, 54), (150, 196, 36, 46),
                                (452, 300, 42, 50), (60, 330, 34, 40)]:
        for (dx, dy, rs) in [(0, 0, 1), (0.55, 0.12, 0.78), (-0.55, 0.14, 0.72)]:
            rr = cr * rs
            d.ellipse([cx + dx * cr - rr, cy + dy * cr - rr,
                       cx + dx * cr + rr, cy + dy * cr + rr],
                      fill=(205, 212, 228, alpha))
    d.ellipse([PW // 2 - 7, 22, PW // 2 + 7, 36], fill=(0, 0, 0), outline=(40, 40, 46))
    # date + greeting label, centered
    date = "Tuesday, 29 December"
    f = regular(26)
    d.text(((PW - d.textlength(date, font=f)) / 2, 118), date, font=f, fill=TEXT)
    greet = "Good evening, Pratik"
    f = light(22)
    d.text(((PW - d.textlength(greet, font=f)) / 2, 152), greet, font=f, fill=(150, 175, 235))
    # flip clock tiles HH | MM with split-flap line
    tile_w, tile_h, gap, top = 196, 190, 16, 196
    left = (PW - (tile_w * 2 + gap)) / 2
    for i, digits in enumerate(["09", "41"]):
        x0 = left + i * (tile_w + gap)
        rounded(d, [x0, top + 6, x0 + tile_w, top + tile_h + 6], 26, fill=(0, 0, 0))
        rounded(d, [x0, top, x0 + tile_w, top + tile_h], 26,
                fill=(24, 24, 29), outline=(70, 70, 78), width=1)
        d.rectangle([x0 + 1, top + tile_h / 2, x0 + tile_w - 1, top + tile_h - 26],
                    fill=(16, 16, 20))
        f = medium(118)
        tw = d.textlength(digits, font=f)
        d.text((x0 + (tile_w - tw) / 2, top + 26), digits, font=f, fill=TEXT)
        mid = top + tile_h / 2
        d.line([(x0, mid), (x0 + tile_w, mid)], fill=(0, 0, 0), width=3)
        d.line([(x0, mid + 3), (x0 + tile_w, mid + 3)], fill=(70, 70, 78), width=1)
    weather = "18\u00b0C \u00b7 Clear night \u00b7 Waxing Crescent \u00b7 Noida"
    f = light(23)
    d.text(((PW - d.textlength(weather, font=f)) / 2, 414), weather, font=f, fill=TEXT)
    # built-in widget card
    glass(d, [44, 478, PW - 44, 556], 24)
    d.text((72, 498), "Battery 86% \u00b7 42.1 GB free", font=light(22), fill=TEXT)
    d.text((72, 526), "Tap for safety tip", font=light(18), fill=DIM)
    # 5 favourite apps glass dock with labels
    dock_y = PH - 332
    rounded(d, [36, dock_y, PW - 36, dock_y + 118], 30,
            fill=(255, 255, 255, 26), outline=(255, 255, 255, 44), width=1)
    favs = [("P", (90, 160, 110), "Phone"), ("M", (90, 130, 220), "Messages"),
            ("C", (200, 170, 90), "Camera"), ("W", (60, 190, 120), "WhatsApp"),
            ("V", (150, 120, 210), "Velvet")]
    for i, (glyph, col, name) in enumerate(favs):
        cx = 36 + (PW - 72) * (i + 0.5) / 5
        app_icon(d, cx, dock_y + 44, 27, col, glyph)
        f = light(17)
        d.text((cx - d.textlength(name, font=f) / 2, dock_y + 80), name, font=f, fill=TEXT)
    # clean search pill — search glyph + Search + mic, NO Google label
    rounded(d, [44, PH - 192, PW - 44, PH - 112], 40, fill=(246, 246, 248))
    d.ellipse([72, PH - 168, 96, PH - 144], outline=(95, 99, 104), width=4)
    d.line([(92, PH - 148), (104, PH - 136)], fill=(95, 99, 104), width=4)
    d.text((118, PH - 166), "Search", font=regular(26), fill=(95, 99, 104))
    d.ellipse([PW - 104, PH - 172, PW - 84, PH - 140], outline=(95, 99, 104), width=3)
    d.line([(PW - 94, PH - 140), (PW - 94, PH - 130)], fill=(95, 99, 104), width=3)
    hint = "Swipe up for apps"
    f = light(20)
    d.text(((PW - d.textlength(hint, font=f)) / 2, PH - 80), hint, font=f, fill=DIM)
    return img


def mockup_grid():
    img, d = phone_base(accent=VIOLET, top=(27, 22, 38), bottom=(7, 5, 13))
    phone_header(d, accent=VIOLET)
    search_bar(d)
    spaced(d, (44, 356), "GRID MODE", medium(16), VIOLET, spacing=5)
    cols, x0, y0, dx, dy = 4, 92, 440, 118, 150
    for i, (name, color, glyph) in enumerate(APPS + APPS[:2]):
        cx = x0 + (i % cols) * dx
        cy = y0 + (i // cols) * dy
        # squircle-ish rounded square
        rounded(d, [cx - 34, cy - 34, cx + 34, cy + 34], 24, fill=color)
        f = medium(30)
        tw = d.textlength(glyph, font=f)
        d.text((cx - tw / 2, cy - 20), glyph, font=f, fill=(18, 18, 20))
        tw = d.textlength(name, font=light(17))
        d.text((cx - tw / 2, cy + 46), name, font=light(17), fill=TEXT)
    dock(d, accent=VIOLET)
    return img


def mockup_themes():
    img, d = phone_base()
    spaced(d, (44, 70), "SAHAJ", medium(17), GOLD, spacing=6)
    d.text((44, 104), "Themes", font=xlight(54), fill=TEXT)
    d.text((44, 176), "100 themes · 100 wallpapers", font=light(21), fill=DIM)
    d.text((44, 206), "100 icon styles", font=light(21), fill=DIM)
    palettes = [
        ("Charcoal Gold", (23, 23, 27), (5, 5, 6), GOLD),
        ("Soft Violet", (27, 22, 38), (7, 5, 13), VIOLET),
        ("Midnight Aurora", (11, 26, 30), (4, 9, 11), (62, 124, 107)),
        ("Rose Dusk", (42, 23, 32), (16, 6, 11), (176, 118, 138)),
        ("Deep Ocean", (10, 30, 51), (3, 10, 20), (62, 111, 163)),
        ("Espresso", (33, 24, 18), (11, 7, 5), (176, 137, 104)),
    ]
    x0, y0, w, h, gap = 44, 268, 216, 300, 20
    for i, (name, top, bottom, acc) in enumerate(palettes):
        x = x0 + (i % 2) * (w + gap)
        y = y0 + (i // 2) * (h + 64)
        card = gradient(w, h, top, bottom)
        card = glow(card, int(w * 0.75), int(h * 0.2), 90, acc, 60)
        mask = Image.new("L", (w, h), 0)
        ImageDraw.Draw(mask).rounded_rectangle([0, 0, w, h], radius=22, fill=255)
        img.paste(card, (x, y), mask)
        d.rounded_rectangle([x, y, x + w, y + h], radius=22, outline=(58, 58, 66))
        if i == 0:
            d.ellipse([x + 16, y + 16, x + 30, y + 30], fill=GOLD)
        d.text((x + 4, y + h + 12), name, font=light(20), fill=TEXT)
    return img


def mockup_velvet():
    img, d = phone_base()
    glass(d, [36, 64, PW - 36, 138], 22)
    d.text((58, 88), "‹  ›", font=light(30), fill=TEXT)
    glass(d, [140, 78, PW - 140, 124], 16)
    d.text((160, 90), "duckduckgo.com", font=light(20), fill=TEXT)
    d.text((PW - 118, 88), "↻  ⋯", font=light(28), fill=TEXT)
    # page content card
    rounded(d, [36, 170, PW - 36, PH - 170], 24, fill=(244, 239, 230))
    logo_mark(d, PW // 2, 320, 44, width=5)
    d.text((PW // 2 - d.textlength("Velvet", font=xlight(52)) / 2, 392),
           "Velvet", font=xlight(52), fill=(24, 24, 28))
    spaced(d, (PW // 2, 462), "PRIVATE BY DEFAULT", medium(16), (120, 110, 90),
           spacing=5, anchor="ma")
    glass(d, [86, 530, PW - 86, 596], 18)
    d.text((112, 550), "Search privately…", font=light(22), fill=DIM)
    for i, line in enumerate([
        "No history kept after exit",
        "Tracker blocking built in",
        "Full Tor via your own",
        "Velvet Onion server",
    ]):
        d.ellipse([110, 660 + i * 56, 120, 670 + i * 56], fill=GOLD)
        d.text((140, 646 + i * 56), line, font=light(23), fill=(52, 50, 46))
    spaced(d, (PW // 2, PH - 128), "VELVET LITE · PRIVATE · NOT TOR",
           medium(15), GOLD, spacing=4, anchor="ma")
    dock(d)
    return img


def mockup_pro():
    img, d = phone_base()
    spaced(d, (44, 70), "SAHAJ PRO", medium(17), GOLD, spacing=6)
    d.text((44, 104), "Pro modules", font=xlight(50), fill=TEXT)
    modules = [
        ("Ruko Shield", "RUKOCHECK INDIA", "Scam check, Hindi verdict"),
        ("Train Widget", "TRAINKAHAHAI", "Train status on home"),
        ("FormReady Tools", "FORMREADY INDIA", "Exact-KB exam photo resize"),
        ("BharatBox", "BHARATBOX", "Family photos widget"),
        ("Seller Mode", "DUKAANDOST", "Orders + udhaar reminders"),
    ]
    y = 210
    for name, tag, desc in modules:
        glass(d, [44, y, PW - 44, y + 128], 22)
        d.text((72, y + 22), name, font=regular(27), fill=TEXT)
        spaced(d, (PW - 120, y + 28), "PRO", medium(16), GOLD, spacing=4)
        spaced(d, (72, y + 62), tag, medium(14), DIM, spacing=4)
        d.text((72, y + 88), desc, font=light(20), fill=DIM)
        y += 148
    dock(d)
    return img


# ---------- banner ----------

def banner():
    W, H = 1280, 640
    img = gradient(W, H, BG2, (5, 5, 6))
    img = glow(img, 1020, 110, 380, GOLD, 52)
    img = glow(img, 180, 560, 300, VIOLET, 34)
    d = ImageDraw.Draw(img)
    logo_mark(d, 110, 118, 34, width=4)
    spaced(d, (168, 102), "SAHAJ LAUNCHER", medium(24), GOLD, spacing=8)
    d.text((104, 186), "Simple phone.", font=xlight(76), fill=TEXT)
    d.text((104, 274), "Sukoon wala", font=xlight(76), fill=TEXT)
    d.text((104, 362), "home screen.", font=xlight(76), fill=TEXT)
    d.text((108, 472),
           "Minimal Android launcher · 100 themes · 100 wallpapers",
           font=light(26), fill=DIM)
    d.text((108, 510), "Velvet Browser built in", font=light(26), fill=DIM)
    spaced(d, (108, 566), "NO ADS · NO TRACKING · LOCAL-ONLY · ANDROID 8.0+",
           medium(19), DIM, spacing=5)
    # phone on the right
    phone = mockup_home().resize((300, 600), Image.LANCZOS)
    mask = Image.new("L", phone.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, 300, 600], radius=36, fill=255)
    img.paste(phone, (916, 40), mask)
    d.rounded_rectangle([916, 40, 1216, 640], radius=36, outline=(70, 70, 80), width=2)
    return img


# ---------- demo GIF ----------

def gif_frame(draw_fn, scale=0.5):
    img = draw_fn()
    return img.resize((int(PW * scale), int(PH * scale)), Image.LANCZOS)


def demo_gif():
    frames = []
    # 1) home, alphabet rail scrub A -> M -> W with bubble
    for letter in ["A", "D", "G", "K", "M", "P", "S", "W"]:
        def make(letter=letter):
            img, d = phone_base()
            phone_header(d)
            search_bar(d)
            spaced(d, (44, 356), "ALL APPS", medium(16), GOLD, spacing=5)
            names = [a for a in APPS if a[0][0] >= letter] or APPS[-3:]
            y = 402
            for name, color, glyph in (names + APPS)[:6]:
                app_icon(d, 76, y + 26, 27, color, glyph)
                d.text((128, y + 8), name, font=light(30), fill=TEXT)
                y += 78
            rail(d, letter)
            # bubble
            glass(d, [PW // 2 - 52, 470, PW // 2 + 52, 574], 30)
            f = xlight(62)
            d.text((PW // 2 - d.textlength(letter, font=f) / 2, 486),
                   letter, font=f, fill=TEXT)
            dock(d)
            return img
        frames.append(gif_frame(make))
    # 2) search "photo wala" -> Gallery
    for text, show in [("photo", False), ("photo wala", True)]:
        def make(text=text, show=show):
            img, d = phone_base()
            phone_header(d)
            search_bar(d, text)
            if show:
                app_icon(d, 76, 428, 27, (192, 138, 154), "G")
                d.text((128, 410), "Gallery", font=light(30), fill=TEXT)
                app_icon(d, 76, 506, 27, GOLD, "Ca")
                d.text((128, 488), "Camera", font=light(30), fill=TEXT)
            rail(d, "G")
            dock(d)
            return img
        frames.append(gif_frame(make))
    # 3) theme change: gold -> violet grid
    frames.append(gif_frame(mockup_home))
    frames.append(gif_frame(mockup_grid))
    frames.append(gif_frame(mockup_themes))
    # 4) Velvet
    frames.append(gif_frame(mockup_velvet))
    frames.append(gif_frame(mockup_home))

    durations = [420] * 8 + [650, 900, 700, 900, 900, 1100, 900]
    frames[0].save(
        os.path.join(ROOT, "demo.gif"),
        save_all=True, append_images=frames[1:],
        duration=durations, loop=0, optimize=True,
    )


# ---------- logo + favicon (v0.6) ----------
# App logo mark: champagne ring + centre dot on charcoal.
LOGO_BG = (16, 16, 19)        # #101013
LOGO_RING = (201, 168, 106)   # #C9A86A
LOGO_DOT = (242, 237, 228)    # #F2EDE4


def logo_image(size):
    """Ring + centre dot on charcoal, supersampled for clean edges."""
    ss = 4
    s = size * ss
    img = Image.new("RGB", (s, s), LOGO_BG)
    d = ImageDraw.Draw(img)
    cx = cy = s / 2
    r = s * 0.315
    d.ellipse([cx - r, cy - r, cx + r, cy + r],
              outline=LOGO_RING, width=max(2, round(s * 0.042)))
    dr = s * 0.072
    d.ellipse([cx - dr, cy - dr, cx + dr, cy + dr], fill=LOGO_DOT)
    return img.resize((size, size), Image.LANCZOS)


def make_logo():
    logo_image(512).save(os.path.join(ROOT, "logo.png"))
    logo_image(64).save(os.path.join(ROOT, "favicon.png"))


# ---------- icon styles sprite (v0.6): 10 treatments x 10 shapes ----------
# index = treatment * 10 + shape. Rows = treatments, cols = shapes.
# First row (Original treatment, all 10 shapes) is Free; the rest is Pro.
ICON_TREATMENTS = ["Original", "Mono Accent", "Grayscale", "Pastel",
                   "Neon Edge", "Glass", "Dark", "Light", "Duotone", "Dot"]
ICON_SHAPES = ["Circle", "Rounded", "Squircle", "Square", "Teardrop",
               "Hexagon", "Diamond", "Pill", "Arch", "Original"]
ICON_CELL = 160  # sprite is 1600x1600


def _shape_points(shape, box):
    """Polygon points for shapes PIL has no primitive for."""
    x0, y0, x1, y1 = box
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    rx, ry = (x1 - x0) / 2, (y1 - y0) / 2
    if shape == "Squircle":  # superellipse |x|^4 + |y|^4 = 1
        pts = []
        for i in range(120):
            t = 2 * math.pi * i / 120
            c, s = math.cos(t), math.sin(t)
            pts.append((cx + rx * math.copysign(abs(c) ** 0.5, c),
                        cy + ry * math.copysign(abs(s) ** 0.5, s)))
        return pts
    if shape == "Hexagon":  # flat top/bottom
        return [(cx + rx * math.cos(math.radians(60 * i)),
                 cy + ry * math.sin(math.radians(60 * i))) for i in range(6)]
    if shape == "Diamond":
        return [(cx, y0), (x1, cy), (cx, y1), (x0, cy)]
    if shape == "Teardrop":  # three round corners, pointed top-right
        w = x1 - x0
        radii = [w * 0.5, w * 0.10, w * 0.5, w * 0.5]  # TL TR BR BL
        corners = [(x0 + radii[0], y0 + radii[0], 180),
                   (x1 - radii[1], y0 + radii[1], 270),
                   (x1 - radii[2], y1 - radii[2], 0),
                   (x0 + radii[3], y1 - radii[3], 90)]
        pts = []
        for (ccx, ccy, start), r in zip(corners, radii):
            for i in range(25):
                t = math.radians(start + 90 * i / 24)
                pts.append((ccx + r * math.cos(t), ccy + r * math.sin(t)))
        return pts
    return None


def draw_shape(d, shape, box, **kw):
    """Draw one icon shape (fill and/or outline) inside box."""
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    pts = _shape_points(shape, box)
    if pts is not None:
        d.polygon(pts, **kw)
    elif shape == "Circle":
        d.ellipse(box, **kw)
    elif shape == "Rounded":
        d.rounded_rectangle(box, radius=w * 0.30, **kw)
    elif shape == "Square":
        d.rounded_rectangle(box, radius=w * 0.07, **kw)
    elif shape == "Pill":
        inset = h * 0.14
        d.rounded_rectangle([x0, y0 + inset, x1, y1 - inset],
                            radius=(h - 2 * inset) / 2, **kw)
    elif shape == "Arch":
        r = w / 2
        if "fill" in kw:
            d.pieslice([x0, y0, x1, y0 + 2 * r], 180, 360, fill=kw["fill"])
            d.rectangle([x0, y0 + r, x1, y1], fill=kw["fill"])
        if "outline" in kw:
            wd = kw.get("width", 1)
            d.arc([x0, y0, x1, y0 + 2 * r], 180, 360,
                  fill=kw["outline"], width=wd)
            d.line([(x0, y0 + r), (x0, y1), (x1, y1), (x1, y0 + r)],
                   fill=kw["outline"], width=wd, joint="curve")
    else:  # Original: the sample app's own rounded tile
        d.rounded_rectangle(box, radius=w * 0.22, **kw)


def _sample_tile(s):
    """Colourful gradient tile + white 'S' glyph (the sample app icon)."""
    top, bottom = (109, 91, 208), (46, 166, 160)  # violet -> teal
    img = Image.new("RGB", (s, s))
    px = img.load()
    for y in range(s):
        for x in range(s):
            t = (x + y) / (2 * (s - 1))
            px[x, y] = tuple(int(top[i] + (bottom[i] - top[i]) * t)
                             for i in range(3))
    d = ImageDraw.Draw(img)
    f = font("NotoSans-Bold.ttf", int(s * 0.58))
    bbox = d.textbbox((0, 0), "S", font=f)
    d.text(((s - (bbox[2] - bbox[0])) / 2 - bbox[0],
            (s - (bbox[3] - bbox[1])) / 2 - bbox[1]),
           "S", font=f, fill=(255, 255, 255))
    return img


def _lum_map(img, shadow, highlight, gamma=1.0):
    """Map luminance between two colours (mono / duotone treatments)."""
    lum = img.convert("L")
    lut = []
    for i in range(256):
        t = (i / 255) ** gamma
        lut.append(tuple(int(shadow[c] + (highlight[c] - shadow[c]) * t)
                         for c in range(3)))
    out = Image.new("RGB", img.size)
    out.putdata([lut[v] for v in lum.getdata()])
    return out


def _treat(tile, treatment):
    """Approximate one icon treatment on the sample tile (RGB -> RGB)."""
    from PIL import ImageEnhance
    if treatment == "Original":
        return tile
    if treatment == "Mono Accent":  # charcoal -> champagne gold
        return _lum_map(tile, (20, 18, 14), (248, 218, 152), gamma=2.2)
    if treatment == "Grayscale":
        return tile.convert("L").convert("RGB")
    if treatment == "Pastel":
        soft = ImageEnhance.Color(tile).enhance(0.45)
        return Image.blend(soft, Image.new("RGB", tile.size, (252, 248, 244)), 0.34)
    if treatment == "Neon Edge":  # near-black tile, neon glyph; edge added later
        return _lum_map(tile, (6, 8, 14), (53, 240, 208), gamma=2.4)
    if treatment == "Glass":
        soft = ImageEnhance.Color(tile).enhance(0.55)
        return Image.blend(soft, Image.new("RGB", tile.size, (210, 218, 232)), 0.30)
    if treatment == "Dark":
        return _lum_map(tile, (10, 11, 16), (178, 188, 198), gamma=1.7)
    if treatment == "Light":
        return _lum_map(tile, (240, 242, 246), (42, 44, 52), gamma=3.0)
    if treatment == "Duotone":  # deep violet shadow -> gold highlight
        return _lum_map(tile, (30, 20, 72), (252, 218, 142), gamma=2.1)
    return tile  # Dot is drawn separately


def _icon_cell(shape, treatment, cell=ICON_CELL):
    """One gallery cell: treated sample icon clipped to the shape."""
    ss = 2
    s = cell * ss
    canvas = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    pad = int(s * 0.11)
    box = [pad, pad, s - pad, s - pad]
    d = ImageDraw.Draw(canvas)
    if treatment == "Dot":  # accent dot only, no tile
        cx = cy = s / 2
        r = s * 0.085
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=LOGO_RING + (255,))
        return canvas.resize((cell, cell), Image.LANCZOS)
    tile = _treat(_sample_tile(box[2] - box[0]), treatment).convert("RGBA")
    if treatment == "Glass":
        tile.putalpha(215)
    mask = Image.new("L", (s, s), 0)
    draw_shape(ImageDraw.Draw(mask), shape, box, fill=255)
    canvas.paste(tile, (box[0], box[1]), mask.crop(
        (box[0], box[1], box[2], box[3])))
    d = ImageDraw.Draw(canvas)
    if treatment == "Neon Edge":
        draw_shape(d, shape, box, outline=(53, 240, 208, 255),
                   width=max(3, s // 64))
    elif treatment == "Glass":
        # diagonal sheen clipped to the shape + bright rim
        sheen = Image.new("RGBA", (s, s), (0, 0, 0, 0))
        sd = ImageDraw.Draw(sheen)
        sd.polygon([(box[0], box[3]), (box[0] + (box[2] - box[0]) * 0.55, box[1]),
                    (box[2], box[1]), (box[0] + (box[2] - box[0]) * 0.45, box[3])],
                   fill=(255, 255, 255, 52))
        sheen.putalpha(Image.composite(sheen.split()[3],
                                       Image.new("L", (s, s), 0), mask))
        canvas.alpha_composite(sheen)
        d = ImageDraw.Draw(canvas)
        draw_shape(d, shape, box, outline=(255, 255, 255, 170),
                   width=max(2, s // 110))
    return canvas.resize((cell, cell), Image.LANCZOS)


def make_icon_styles():
    """docs/assets/icon-styles.png: 10x10 sprite, transparent background."""
    sprite = Image.new("RGBA", (ICON_CELL * 10, ICON_CELL * 10), (0, 0, 0, 0))
    for t, treatment in enumerate(ICON_TREATMENTS):
        for s, shape in enumerate(ICON_SHAPES):
            sprite.paste(_icon_cell(shape, treatment),
                         (s * ICON_CELL, t * ICON_CELL))
    sprite.save(os.path.join(ROOT, "icon-styles.png"), optimize=True)


def main():
    banner().save(os.path.join(ROOT, "banner.png"))
    mockup_home().save(os.path.join(ROOT, "preview-home.png"))
    mockup_grid().save(os.path.join(ROOT, "preview-grid.png"))
    mockup_themes().save(os.path.join(ROOT, "preview-themes.png"))
    mockup_velvet().save(os.path.join(ROOT, "preview-velvet.png"))
    mockup_pro().save(os.path.join(ROOT, "preview-pro.png"))
    demo_gif()
    make_logo()
    make_icon_styles()
    for name in sorted(os.listdir(ROOT)):
        size = os.path.getsize(os.path.join(ROOT, name))
        print(f"{name}: {size / 1024:.0f} KB")


if __name__ == "__main__":
    main()
