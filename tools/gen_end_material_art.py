"""
エンドの新しい素材の絵（16×16）：虚銀の鉱石・虚ろ石・虚晶の結晶、虚銀の原石・インゴット・虚晶のかけら。
    python3 tools/gen_end_material_art.py アセットのフォルダ
"""
import os, sys, random
from PIL import Image

def hx(h): h = h.lstrip("#"); return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)

END = [hx("#c8cb8a"), hx("#d6d99a"), hx("#dfe2a8"), hx("#e8ebb8")]
PUR = [hx("#3a2458"), hx("#5a3a8a"), hx("#8a6ac8"), hx("#c8b0f8"), hx("#f4ecff")]

def noise_base(pal, seed):
    r = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = r.random()
            im.putpixel((x, y), pal[0] if v < 0.12 else pal[1] if v < 0.45 else pal[2] if v < 0.85 else pal[3])
    return im

def ore():
    im = noise_base(END, 3)
    for (cx, cy) in ((4, 4), (11, 6), (6, 11), (12, 12)):
        for dx, dy, c in ((0, 0, 3), (1, 0, 2), (0, 1, 2), (1, 1, 1), (-1, 0, 2), (0, -1, 4)):
            x, y = cx + dx, cy + dy
            if 0 <= x < 16 and 0 <= y < 16: im.putpixel((x, y), PUR[c])
        if cx + 1 < 16 and cy - 1 >= 0: im.putpixel((cx + 1, cy - 1), PUR[0])
    return im

def stone():
    im = noise_base([hx("#2a1a40"), hx("#3a2458"), hx("#46306a"), hx("#523a78")], 7)
    veins = [(0, 5), (1, 5), (2, 6), (3, 6), (4, 7), (5, 7), (6, 6), (7, 6), (8, 7), (9, 8), (10, 8), (11, 9), (12, 9), (13, 8), (14, 8), (15, 9),
             (6, 0), (6, 1), (7, 2), (7, 3), (8, 4), (8, 5), (3, 10), (3, 11), (4, 12), (4, 13), (5, 14), (5, 15), (12, 10), (12, 11), (13, 12), (13, 13)]
    for x, y in veins: im.putpixel((x, y), PUR[3])
    for x, y in veins[::4]: im.putpixel((x, y), PUR[4])
    return im

def cluster():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    def spike(x0, base, h, w):
        for i in range(h):
            y = base - i
            half = max(0, int(w * (1 - i / h) + 0.5))
            for x in range(x0 - half, x0 + half + 1):
                c = PUR[2] if x < x0 else PUR[3] if x == x0 else PUR[1]
                if i == h - 1: c = PUR[4]
                if 0 <= x < 16 and 0 <= y < 16: im.putpixel((x, y), c)
    spike(4, 15, 8, 1.6); spike(11, 15, 9, 1.6); spike(8, 15, 14, 2.2)
    for x, y in ((8, 2), (7, 5), (11, 8), (4, 9)): im.putpixel((x, y), PUR[4])
    return im

def raw():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    shape = ["................", "................", ".....######.....", "...##########...", "..############..", "..#############.",
             ".##############.", ".##############.", ".##############.", "..#############.", "..############..", "...##########...",
             ".....#######....", "................", "................", "................"]
    r = random.Random(5)
    pal = [hx("#4a3a60"), hx("#6a5a88"), hx("#9a8ab8"), hx("#c8b8e8")]
    for y, row in enumerate(shape):
        for x, ch in enumerate(row):
            if ch == "#":
                v = r.random()
                c = pal[1] if v < 0.5 else pal[2] if v < 0.85 else pal[3]
                if y > 9 or x > 13: c = pal[0]
                im.putpixel((x, y), c)
    for x, y in ((5, 5), (9, 4), (7, 8), (11, 7)): im.putpixel((x, y), PUR[3])
    return im

def ingot():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    dark, mid, light, white, lav = hx("#5a5a78"), hx("#a8a8c8"), hx("#d8d8f0"), hx("#ffffff"), hx("#c0a8f0")
    for y in range(5, 12):
        for x in range(1, 15):
            top = y - 5
            if x < 1 + (6 - top) // 2 or x > 14 - (top // 2): continue
            c = mid
            if y == 5 or y == 6: c = light
            if y >= 10: c = dark
            if x in (2, 3) and y in (6, 7): c = white
            if (x + y) % 5 == 0 and 6 < y < 10: c = lav
            im.putpixel((x, y), c)
    return im

def shard():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    pts = {(9, 2): 4, (8, 3): 3, (9, 3): 3, (10, 3): 2, (7, 4): 3, (8, 4): 3, (9, 4): 2, (10, 4): 2, (6, 5): 3, (7, 5): 3, (8, 5): 2, (9, 5): 2, (10, 5): 1,
           (6, 6): 3, (7, 6): 2, (8, 6): 2, (9, 6): 1, (5, 7): 3, (6, 7): 2, (7, 7): 2, (8, 7): 1, (5, 8): 2, (6, 8): 2, (7, 8): 1, (8, 8): 1,
           (4, 9): 2, (5, 9): 2, (6, 9): 1, (7, 9): 0, (4, 10): 2, (5, 10): 1, (6, 10): 0, (3, 11): 1, (4, 11): 1, (5, 11): 0, (3, 12): 0, (4, 12): 0,
           (11, 6): 3, (12, 7): 2, (11, 8): 1, (12, 8): 1, (12, 9): 0}
    for (x, y), c in pts.items(): im.putpixel((x, y), PUR[c])
    return im

def tear():
    """虚ろの涙：紫に光るしずく"""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(2, 15):
        for x in range(2, 14):
            if y < 8:
                w = (y - 2) * 0.75
                if abs(x - 7.5) > w: continue
            else:
                if (x - 7.5) ** 2 + (y - 9.5) ** 2 > 4.6 ** 2: continue
            d = ((x - 6) ** 2 + (y - 9) ** 2) ** 0.5
            c = 4 if d < 1.2 else 3 if d < 2.6 else 2 if d < 3.8 else 1
            if x >= 10 and y >= 11: c = max(0, c - 1)
            im.putpixel((x, y), PUR[c])
    for x, y in ((6, 7), (6, 8)): im.putpixel((x, y), PUR[4])
    for x, y in ((12, 2), (13, 3), (2, 5)): im.putpixel((x, y), PUR[3])
    return im

def feather():
    """常世の羽根：白と金の羽根、ふちが淡い紫"""
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    W = [hx("#8a7ab8"), hx("#c8c0e8"), hx("#eeeaff"), hx("#ffffff")]
    G = [hx("#a07820"), hx("#e0b840"), hx("#fff0a0")]
    for t in range(13):
        sx, sy = 3 + t * 0.78, 13 - t * 0.9
        wid = 2.6 if 2 <= t <= 10 else 1.5
        for k in range(-4, 5):
            fx, fy = sx + k * 0.55, sy + k * 0.55
            if abs(k * 0.55) > wid: continue
            x, y = int(round(fx)), int(round(fy))
            if 0 <= x < 16 and 0 <= y < 16:
                c = 0 if abs(k * 0.55) > wid - 0.7 else (3 if k < 0 else 2)
                im.putpixel((x, y), W[c])
    for t in range(14):
        x, y = int(round(2 + t * 0.85)), int(round(14 - t * 0.95))
        if 0 <= x < 16 and 0 <= y < 16: im.putpixel((x, y), G[1] if t > 1 else G[0])
    im.putpixel((12, 2), G[2]); im.putpixel((8, 6), G[2])
    return im

def seal():
    """封印：虚ろ石に金の円と紫の印"""
    im = stone()
    G = [hx("#a07820"), hx("#e0b840"), hx("#fff0a0")]
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 5.6 <= d <= 6.6: im.putpixel((x, y), G[1] if (x + y) % 3 else G[2])
            elif d < 1.6: im.putpixel((x, y), PUR[4])
            elif d < 3.0 and (x == 7 or x == 8 or y == 7 or y == 8): im.putpixel((x, y), PUR[3])
    for x in range(16): im.putpixel((x, 0), G[0]); im.putpixel((x, 15), G[0])
    for y in range(16): im.putpixel((0, y), G[0]); im.putpixel((15, y), G[0])
    return im

if __name__ == "__main__":
    root = sys.argv[1]
    b, i = os.path.join(root, "textures/block"), os.path.join(root, "textures/item")
    os.makedirs(b, exist_ok=True); os.makedirs(i, exist_ok=True)
    ore().save(f"{b}/utsuro_ore.png"); stone().save(f"{b}/utsuro_stone.png"); cluster().save(f"{b}/utsuro_cluster.png")
    raw().save(f"{i}/raw_utsuro.png"); ingot().save(f"{i}/utsuro_silver_ingot.png"); shard().save(f"{i}/utsuro_shard.png")
    tear().save(f"{i}/utsuro_tear.png"); feather().save(f"{i}/tokoyo_feather.png"); seal().save(f"{b}/end_seal.png")
    if "--preview" in sys.argv:
        ims = [ore(), stone(), cluster(), raw(), ingot(), shard(), tear(), feather(), seal()]
        sh = Image.new("RGBA", (len(ims) * 136, 136), (40, 44, 52, 255))
        for k, im in enumerate(ims): sh.alpha_composite(im.resize((128, 128), Image.NEAREST), (k * 136 + 4, 4))
        sh.save(sys.argv[sys.argv.index("--preview") + 1])
