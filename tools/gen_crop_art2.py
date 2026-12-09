"""
2026/12 に増やした作物・採取の食材の絵（gen_crop_art.py の続き）。
    python3 tools/gen_crop_art2.py [--preview 出力.png]
"""
import os, sys, random, math
sys.path.insert(0, os.path.dirname(__file__))
from gen_crop_art import C, hx, mix, dark, light, stalks, leaves, it, grains, seeds_of, sapling_of, G, GD, GL, BR, ITEM, BLOCK
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BTEX = os.path.join(ROOT, "src/main/resources/assets/jsn_craft/textures/block")

def stage(name, s):
    c = C(); h = [3, 6, 10, 14][s]
    if name == "ginger":
        leaves(c, h, xs=(3, 7, 11), col=hx("#5aa040"))
        if s >= 2:
            for x in (4, 10): c.ellipse(x + 1, 14.5, 2.4 if s == 3 else 1.6, 1.3, hx("#d8b878"))
    elif name == "garlic":
        stalks(c, h, hx("#8ac070"), xs=(3, 7, 11))
        if s >= 2:
            for x in (3, 9): c.ellipse(x + 1.5, 14, 2.2 if s == 3 else 1.5, 1.8 if s == 3 else 1.2, hx("#f0ece0"))
    elif name == "green_onion":
        for i, x in enumerate((2, 5, 8, 11, 14)):
            hh = h - (i % 2)
            for k in range(hh):
                c.set(x, 15 - k, hx("#f4f4e8") if k < 3 and s >= 2 else (GL if k % 3 else G))
    elif name == "eggplant":
        leaves(c, h, col=hx("#4a8a40"))
        if s >= 2:
            for x, y in ((5, 7), (11, 6)): c.set(x, y, hx("#b080e0"))
        if s == 3:
            for x, y in ((3, 8), (11, 7), (7, 11)):
                c.ellipse(x + 1, y + 2, 1.5, 2.6, hx("#5a2a7a")); c.set(x + 1, y - 1, G)
    elif name == "corn":
        stalks(c, h + (1 if s == 3 else 0), hx("#6aa840"), xs=(3, 8, 12))
        for x in (3, 8, 12):
            for k in range(2, h, 3): c.set(x + 1, 15 - k, GL); c.set(x - 1, 14 - k, GL)
        if s == 3:
            for x in (4, 9): c.rect(x, 6, x + 1, 9, hx("#f0d040")); c.set(x, 5, hx("#c8a060")); c.set(x - 1, 8, hx("#8ac060"))
    elif name == "sweet_potato":
        for x in range(1, 15, 3):
            hh = min(h, [2, 3, 5, 6][s])
            for k in range(hh): c.set(x + (k % 2), 15 - k, hx("#4a8a3a"))
            c.ellipse(x + 1, 15 - hh, 1.6, 1.2, hx("#5a9a40"))
        if s == 3:
            for x in (3, 9): c.ellipse(x + 1.5, 15, 2.2, 1.2, hx("#b03a5a"))
    elif name == "daikon":
        r = [2, 3.5, 5, 6][s]
        for x in (4, 8, 12):
            for k in range(int(h * 0.8)): c.set(x + (k % 3 == 0) * (1 if x > 8 else -1), 13 - k, G if k % 2 else GL)
        if s >= 2: c.ellipse(8, 14.5, 2.2 if s == 3 else 1.6, 1.8, hx("#f4f4f0"))
    elif name == "strawberry":
        r = [2, 3.5, 5, 6][s]
        c.ellipse(8, 15 - r * 0.45, r, r * 0.6, hx("#3a8a30"))
        if s == 2:
            for x, y in ((5, 11), (10, 10)): c.set(x, y, hx("#ffffff")); c.set(x, y + 1, hx("#f0e060"))
        if s == 3:
            for x, y in ((3, 12), (8, 10), (12, 12), (6, 13)):
                c.ellipse(x + .5, y + .5, 1.3, 1.5, hx("#e02a3a")); c.set(x, y - 1, G)
    elif name == "inferno_cap":
        stem_h = [1, 3, 5, 7][s]
        for x, sc in ((5, 1.0), (11, 0.7)):
            hh = max(1, int(stem_h * sc))
            for k in range(hh): c.set(x, 15 - k, hx("#f0c8a0"))
            rr = [1.2, 2.2, 3.2, 4.2][s] * sc
            c.ellipse(x + .5, 15 - hh - rr * 0.3, rr, rr * 0.6, hx("#e03010"))
            if s >= 2: c.set(x, int(15 - hh - rr * 0.5), hx("#ffd040")); c.set(x - 1, int(15 - hh), hx("#ff8020"))
    elif name == "star_fruit":
        trunk_h = [1, 2, 4, 5][s]
        for k in range(trunk_h): c.set(7, 15 - k, hx("#5a3a6a")); c.set(8, 15 - k, hx("#4a2a5a"))
        if s >= 1:
            r = [0, 3, 5, 6][s]
            c.ellipse(7.5, 15 - trunk_h - r * 0.5, r, r * 0.75, hx("#8a5ab0"))
            c.ellipse(6.5, 14 - trunk_h - r * 0.6, r * 0.5, r * 0.35, hx("#b080d8"))
        if s == 3:
            for x, y in ((4, 6), (11, 5), (7, 3), (9, 9)):
                c.set(x, y, hx("#ffe060")); c.set(x - 1, y, hx("#ffd030")); c.set(x + 1, y, hx("#ffd030")); c.set(x, y - 1, hx("#fff0a0")); c.set(x, y + 1, hx("#ffd030"))
    elif name == "matsutake":
        stem_h = [1, 2, 4, 6][s]
        for x, sc in ((6, 1.0), (10, 0.7)):
            hh = max(1, int(stem_h * sc))
            for k in range(hh): c.set(x, 15 - k, hx("#f0e8d8")); c.set(x + 1, 15 - k, hx("#e0d0b8"))
            rr = [1.0, 1.6, 2.4, 3.0][s] * sc
            c.ellipse(x + 1, 15 - hh - rr * 0.4, rr, rr * 0.7, hx("#7a4a28"))
    return c.im


def star(c, cx, cy, r, col):
    pts = []
    for i in range(10):
        a = -math.pi / 2 + i * math.pi / 5
        rr = r if i % 2 == 0 else r * 0.45
        pts.append((cx + math.cos(a) * rr, cy + math.sin(a) * rr))
    from PIL import ImageDraw
    ImageDraw.Draw(c.im).polygon(pts, fill=col)


ITEMS = {
    "ginger": lambda c: ([c.ellipse(x, y, 2.4, 1.8, hx("#d8b070")) for x, y in ((5, 10), (9, 9), (11, 12), (7, 12))], c.set(9, 8, hx("#f0d8a0")), c.set(5, 9, hx("#f0d8a0"))),
    "garlic": lambda c: (c.ellipse(8, 10, 5, 4.5, hx("#f0ece0")), [c.set(x, y, hx("#d8d0c0")) for x, y in ((6, 8), (6, 9), (8, 7), (8, 8), (10, 8), (10, 9))], c.rect(7, 3, 8, 5, hx("#c8c0a0"))),
    "green_onion": lambda c: ([c.set(3 + k, 14 - k, hx("#f4f4e8") if k < 4 else (GL if k % 2 else G)) for k in range(12)], [c.set(4 + k, 14 - k, hx("#e8e8d8") if k < 4 else G) for k in range(11)]),
    "green_onion_seeds": seeds_of("#2a2a2a"),
    "eggplant": lambda c: (c.ellipse(9, 10, 4.5, 5, hx("#5a2a7a")), c.ellipse(7.5, 8.5, 1.5, 2, hx("#8a5aaa")), c.rect(8, 3, 11, 5, G), c.set(10, 2, GD)),
    "eggplant_seeds": seeds_of("#e0d0a0"),
    "corn": lambda c: (c.ellipse(8, 8, 3.2, 6.5, hx("#f0d040")), [c.set(x, y, hx("#d8b020")) for x in (7, 9) for y in range(3, 14, 2)],
                       [c.set(4 + k // 3, 15 - k, hx("#8ac060")) for k in range(10)], [c.set(12 - k // 3, 15 - k, hx("#6aa840")) for k in range(10)]),
    "sweet_potato": lambda c: (c.ellipse(8, 9, 6, 3.6, hx("#b03a5a")), c.ellipse(6, 8, 2.5, 1.2, hx("#d06080")), c.set(2, 9, hx("#7a2a40")), c.set(14, 10, hx("#7a2a40"))),
    "daikon": lambda c: (c.ellipse(8, 10, 3, 5.5, hx("#f4f4f0")), c.ellipse(7, 9, 1, 3, hx("#ffffff")), c.set(8, 15, hx("#d8d8d0")),
                         [c.set(6 + (k % 2), 4 - k // 2, G) for k in range(6)], [c.set(9 + (k % 2), 4 - k // 2, GL) for k in range(6)]),
    "daikon_seeds": seeds_of("#8a5a30"),
    "strawberry": lambda c: (c.ellipse(8, 10, 5, 5, hx("#e02a3a")), [c.set(x, y, hx("#f8e070")) for x, y in ((6, 9), (9, 8), (8, 11), (10, 11), (6, 12))], c.rect(5, 4, 11, 5, G), c.set(8, 3, GD)),
    "strawberry_seeds": seeds_of("#f0d040"),
    "inferno_cap": lambda c: (c.rect(7, 9, 8, 14, hx("#f0c8a0")), c.ellipse(8, 7, 6, 3.6, hx("#e03010")), [c.set(x, y, hx("#ffd040")) for x, y in ((5, 6), (9, 5), (11, 7))], c.set(8, 3, hx("#ff8020")), c.set(7, 2, hx("#ffd040"))),
    "inferno_spores": lambda c: grains(c, hx("#ff6020"), n=10, seed=5, r=5),
    "star_fruit": lambda c: (star(c, 8, 8.5, 6.5, hx("#ffd030")), star(c, 8, 8.5, 3.5, hx("#fff0a0")), c.set(8, 1, hx("#8a5ab0"))),
    "star_fruit_sapling": sapling_of("#ffe060"),
    "matsutake": lambda c: (c.rect(6, 6, 9, 14, hx("#f0e8d8")), c.rect(9, 7, 9, 14, hx("#d8c8b0")), c.ellipse(7.5, 5, 4, 2.6, hx("#7a4a28")), c.ellipse(6.5, 4.5, 1.5, 1, hx("#9a6a40"))),
    "chestnut": lambda c: (c.ellipse(8, 10, 5, 4.5, hx("#7a4020")), c.ellipse(8, 6, 3, 2, hx("#7a4020")), c.ellipse(6.5, 9, 1.5, 2, hx("#a06030")), c.rect(5, 13, 11, 13, hx("#d8b890")), c.set(8, 3, hx("#5a2a10"))),
    "walnut": lambda c: (c.ellipse(8, 9, 5.5, 5, hx("#b08858")), [c.set(x, y, hx("#7a5a30")) for x, y in ((8, 5), (8, 7), (8, 9), (8, 11), (8, 13), (6, 8), (10, 10), (5, 11), (11, 7))]),
    "bamboo_shoot": lambda c: ([c.ellipse(8, 14 - k * 1.6, 4.5 - k * 0.5, 1.4, hx("#c8a060") if k % 2 else hx("#a07a40")) for k in range(7)], c.set(8, 2, hx("#8ac060")), c.rect(5, 14, 11, 14, hx("#f0e8c8"))),
    "clam": lambda c: (c.ellipse(8, 10, 6, 4, hx("#c8b8a0")), [c.set(8 + dx, 7 + abs(dx) // 2, hx("#7a6a5a")) for dx in range(-5, 6, 2)], c.ellipse(8, 12, 5, 1.2, hx("#a89880")), c.set(6, 9, hx("#4a6a8a"))),
    "kombu": lambda c: ([c.set(3 + k, 13 - k + (k % 3 == 0), hx("#2a4a30")) for k in range(11)], [c.set(4 + k, 13 - k, hx("#3a5a3a")) for k in range(10)], [c.set(5 + k, 13 - k, hx("#4a6a4a")) for k in range(9)]),
    "shiitake": lambda c: (c.rect(7, 10, 8, 14, hx("#e8dcc8")), c.ellipse(8, 8, 6, 3.4, hx("#6a3a1a")), [c.set(x, y, hx("#e8d8c0")) for x, y in ((5, 7), (9, 6), (11, 8), (7, 9))]),
    "shiitake_spawn": lambda c: (c.rect(3, 6, 12, 12, hx("#7a5a38")), c.rect(3, 6, 12, 7, hx("#9a7a50")), c.ellipse(12.5, 9, 1.4, 3, hx("#c8a878")),
                                 [c.set(x, y, hx("#f8f4e8")) for x, y in ((5, 9), (8, 8), (10, 10), (6, 11))]),
    "muskmelon_slice": lambda c: ([c.rect(3 + k, 13 - k, 13 - k, 13 - k, hx("#f0a050") if k > 1 else hx("#d8e8a0")) for k in range(6)], c.rect(2, 14, 14, 14, hx("#a8c080")), [c.set(x, 11, hx("#f8f0d0")) for x in (6, 8, 10)]),
    "muskmelon_seeds": seeds_of("#f8f0d0"),
    "himono": lambda c: (c.ellipse(8, 9, 6, 3.4, hx("#b8804a")), c.ellipse(8, 9, 4, 2, hx("#e8c088")), [c.set(x, 9, hx("#f0d8a8")) for x in range(4, 13, 2)], c.rect(13, 7, 15, 11, hx("#9a6a3a"))),
    "niboshi": lambda c: ([c.ellipse(5 + k * 3, 6 + (k % 2) * 4, 2.6, 1.0, hx("#a8b0b8")) for k in range(3)], [c.set(3 + k * 3, 6 + (k % 2) * 4, hx("#303030")) for k in range(3)],
                          c.ellipse(9, 13, 3, 1, hx("#98a0a8")), c.set(7, 13, hx("#303030"))),
    "fish_sauce": lambda c: (c.rect(5, 5, 10, 14, hx("#9a5a1a")), c.rect(6, 6, 9, 13, hx("#c88030")), c.rect(6, 2, 9, 4, hx("#e8e8e8")), c.rect(6, 9, 9, 11, hx("#f0e8d0")), c.set(7, 10, hx("#3a6aa0"))),
    "panko": lambda c: (c.rect(3, 8, 12, 13, hx("#c8a070")), c.ellipse(7.5, 8, 4.5, 2, hx("#f0d090")), grains(c, hx("#e0b060"), n=10, seed=9, cy=8, r=4)),
}

CROPS = ["ginger", "garlic", "green_onion", "eggplant", "corn", "sweet_potato", "daikon", "strawberry", "inferno_cap", "star_fruit", "matsutake"]


def shiitake_tex(s):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); px = im.load()
    size = [4, 6, 7][s]
    cap, capl, stem = hx("#6a3a1a"), hx("#8a5a30"), hx("#e8dcc8")
    for x in range(size):
        for y in range(size):
            px[x, y] = capl if (x + y) % 5 == 0 else cap
    x0 = 15 - [4, 6, 8][s]; h = [5, 7, 9][s]
    for x in range(x0, 16):
        for y in range(4, 4 + h):
            px[x, y] = cap if y < 4 + h * 0.55 else stem
    for x in range(12, 16):
        for y in range(0, 4): px[x, y] = stem if x in (13, 14) else (0, 0, 0, 0)
    return im


def melon_tex(top):
    im = Image.new("RGBA", (16, 16)); px = im.load(); r = random.Random(7 if top else 9)
    base = hx("#c8d088")
    for x in range(16):
        for y in range(16):
            v = r.randint(-8, 8)
            px[x, y] = (base[0] + v, base[1] + v, base[2] + v // 2, 255)
    for i in range(0, 16, 4):                   # 網目
        for t in range(16):
            for (x, y) in (((i + t) % 16, t), ((i - t) % 16, t)):
                px[x, y] = hx("#f0ecd0")
    if top:
        for x, y in ((7, 7), (8, 7), (7, 8), (8, 8)): px[x, y] = hx("#6a8a40")
    else:
        for y in range(16):
            for x in (0, 15): px[x, y] = dark(px[x, y], 0.15)
    return im


if __name__ == "__main__":
    os.makedirs(ITEM, exist_ok=True); os.makedirs(BLOCK, exist_ok=True)
    imgs = []
    for name in CROPS:
        for s in range(4):
            im = stage(name, s); im.save(os.path.join(BLOCK, f"{name}_stage{s}.png")); imgs.append(im)
    for name, f in ITEMS.items():
        im = it(f); im.save(os.path.join(ITEM, name + ".png")); imgs.append(im)
    for s in range(3):
        im = shiitake_tex(s); im.save(os.path.join(BLOCK, f"shiitake_stage{s}.png")); imgs.append(im)
    for top in (False, True):
        im = melon_tex(top); im.save(os.path.join(BTEX, "muskmelon_top.png" if top else "muskmelon_side.png")); imgs.append(im)
    if "--preview" in sys.argv:
        cols = 12; rows = (len(imgs) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * 56, rows * 56), (90, 110, 80, 255))
        for i, im in enumerate(imgs):
            big = im.resize((48, 48), Image.NEAREST); sheet.paste(big, ((i % cols) * 56 + 4, (i // cols) * 56 + 4), big)
        sheet.save(sys.argv[-1])
    print(len(imgs))
