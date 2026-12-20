"""
進化台の長弓・杖・魔導書・聖杖（分岐ツリー）の絵（64×64）。5段目からは動く絵。
  長弓：剛（大弓）は太くよくしなる弓、迅（短弓）は細身。4段目から属性の矢、引いた絵も3枚
  杖  ：剛（長杖）は輪の中の大きな宝玉、迅（短杖）は短い柄に星形の飾り。宝玉のまわりを光が回る
  魔導書：剛（禁書）は鎖でしばった厚い本、迅（写本）はしおりの紐と羽根ペン
  聖杖：剛（錫杖）は頭に金の輪、迅（御幣）は白い紙垂（しで）。5段目から翼
  極は「星」：金の星の飾り
    python3 tools/gen_evo_magic_art.py 出力フォルダ [--preview 出力.png] [--only jbow|jstaff|jgrim|jholy]
"""
import math, os, sys, json
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from gen_staff_art import Art, hx, mix, NETH, MOON, GOLD, IRON, NIGHT, WOOD
from gen_evo_katana_art import BLADE, ACCENT, DEEP, BLACK, AZ, END, FRAMES, TAU, table as katana_table
import gen_bow_art as B
import gen_grimoire_art as G
import gen_holy_art as H

STAR_GEM = (hx("#8a5a10"), hx("#ffe040"), hx("#fffbe0"))


def tier_cols(tier):
    return {2: IRON, 3: GOLD, 4: NETH, 5: END, 6: MOON, 7: GOLD}[tier]


def gem_of(elem):
    if elem == "kiwami": return STAR_GEM
    if elem == "none": return (hx("#3a4a8a"), hx("#9ab0ff"), hx("#ffffff"))
    return (DEEP[elem], ACCENT[elem], hx("#ffffff"))


def sparkle(a, x, y, r=1.4, col=None):
    a.star(x, y, r, r * 0.32, 4, col or hx("#ffffff"), rot=0)


def orbit(a, cx, cy, R, elem, tier, ph, n=3):
    """宝玉のまわりを回る光（5段目から）"""
    acc = ACCENT[elem] if elem != "kiwami" else hx("#ffe040")
    for k in range(n):
        ang = TAU * (ph + k / n)
        x, y = cx + R * math.cos(ang), cy + R * 0.55 * math.sin(ang)
        if elem == "kiwami":
            a.star(x, y, 1.8, 0.7, 5, hx("#ffe040"))
        else:
            sparkle(a, x, y, 1.5 if tier < 7 else 1.9, acc)


# ================= 長弓 =================

def bow(elem, tier, gou, pull, ph=0.0):
    limb = BLADE[elem][0] if tier >= 3 else (B.BONE if gou else WOOD)
    if elem == "none" and tier >= 3: limb = (hx("#3a3a44"), hx("#a8a8b8"), hx("#e8e8f0")) if gou else (hx("#3a2414"), hx("#8a5a32"), hx("#c08a50"))
    if elem == "kiwami": limb = NIGHT
    grip = tier_cols(tier) if tier >= 3 else B.LEATHER
    acc, deep = ACCENT[elem], DEEP[elem]
    string = hx("#fff4c0") if tier == 7 else acc if tier >= 5 else hx("#e8e8e8")
    arrow = None
    if tier >= 4:
        arrow = ((deep, acc), acc if elem != "none" else hx("#e0e0ea"), hx("#ffffff"))

    def deco(a, b):
        if tier >= 3:   # 両端の飾り
            for t in (0.03, 0.97):
                x, y = B.bez(t, b)
                a.ball(x, y, 2.0 if tier < 6 else 2.4, *tier_cols(tier))
        if tier >= 4:   # 持ち手の宝玉
            x, y = B.bez(0.5, b)
            a.ball(x, y, 2.2, *gem_of(elem))
            if elem == "kiwami":
                a.star(x, y, 3.6, 1.4, 5, hx("#ffe040"))
        if tier >= 5:   # 弓にそって流れる光
            k = int(ph * 16) - 2
            if 0 <= k <= 10:
                for side in (k / 22, 1 - k / 22):
                    x, y = B.bez(side, b)
                    sparkle(a, x, y, 1.5 if tier < 7 else 1.9, acc if elem != "kiwami" else hx("#ffe040"))
        if tier >= 6:   # 弓の背の羽根飾り
            for t in (0.25, 0.75):
                x, y = B.bez(t, b)
                wob = 0.8 + 0.3 * math.sin(TAU * (ph + t))
                a.poly([(x, y), (x + B.N[0] * 5 * wob + 1.5, y + B.N[1] * 5 * wob + 1.5), (x + B.N[0] * 3 - 1, y + B.N[1] * 3 - 1)], acc)
        if tier == 7:
            for t in (0.12, 0.88):
                x, y = B.bez(t, b)
                a.star(x, y, 2.6, 1.0, 4, hx("#fff4c0"), rot=0)

    return B.bow(limb, grip, string, pull, tips=None, deco=deco, arrow=arrow, bulge=21 if gou else 16)


# ================= 杖 =================

def staff(elem, tier, gou, ph=0.0):
    a = Art()
    acc, deep = ACCENT[elem], DEEP[elem]
    gem = gem_of(elem)
    shaft = WOOD if tier == 2 else AZ if tier == 3 else NETH if tier == 4 else BLACK if tier == 5 else MOON if tier == 6 else NIGHT
    metal = tier_cols(tier)
    if gou:
        s0, s1 = (7, 58), (40, 25)
        cx, cy, R = 47, 17, 9.0 + (tier - 2) * 0.4
    else:
        s0, s1 = (14, 51), (40, 25)
        cx, cy, R = 45, 19, 6.0 + (tier - 2) * 0.3
    a.shaft(*s0, *s1, 3.6 if gou else 3.0, *shaft)
    if tier == 7:   # 光の輪（明るくなったり暗くなったり）
        a.ring(cx, cy, R + 3.2, 1.4, mix(deep, acc, 0.5 + 0.5 * math.sin(TAU * ph)))
    for t in ((0.3,) if tier < 5 else (0.2, 0.45) if tier < 7 else (0.15, 0.3, 0.5)):
        x, y = s0[0] + (s1[0] - s0[0]) * t, s0[1] + (s1[1] - s0[1]) * t
        a.shaft(x - 1.4, y + 1.4, x + 1.4, y - 1.4, 4.6, *metal)
    if gou:   # 輪の中の大きな宝玉
        a.ring(cx, cy, R, 2.2, metal[1])
        a.arc(cx, cy, R, 200, 290, 1.1, metal[2])
        if tier >= 4:   # 輪の爪
            for ang in (45, 135, 225, 315):
                r = math.radians(ang)
                a.poly([(cx + math.cos(r) * (R - 1), cy + math.sin(r) * (R - 1)), (cx + math.cos(r + 0.25) * (R + 3), cy + math.sin(r + 0.25) * (R + 3)),
                        (cx + math.cos(r - 0.25) * (R + 3), cy + math.sin(r - 0.25) * (R + 3))], metal[1])
        a.ball(cx, cy, R * 0.6, *gem)
    else:   # 短杖：星形の飾り
        a.star(cx, cy, R + 1.5, R * 0.55, 6 if tier < 5 else 8, metal[1], rot=0)
        a.star(cx, cy, R, R * 0.45, 6 if tier < 5 else 8, metal[2], rot=0)
        a.ball(cx, cy, R * 0.55, *gem)
    a.poly([(s1[0] - 3, s1[1] + 3), (s1[0] + 2, s1[1] - 2), (s1[0] + 4, s1[1]), (s1[0] - 1, s1[1] + 5)], metal[0])
    if elem == "kiwami":
        a.star(cx, cy, R * 0.7, R * 0.28, 5, hx("#ffe040"))
    if tier >= 6:   # 宝玉の上の冠
        a.star(cx, cy - R - 2.5, 2.6 if tier == 6 else 3.4, 1.0, 5 if elem == "kiwami" else 4, hx("#fff4c0"), rot=-90)
    if tier >= 5:
        orbit(a, cx, cy, R + 3.5, elem, tier, ph, 3 if tier < 7 else 4)
    a.ball(*s0, 2.4, *metal)
    return a.finish(glow=(cx, cy, int(R + 6), acc) if tier >= 6 else None)


# ================= 魔導書 =================

def cover_of(elem, tier):
    if elem == "kiwami": return NIGHT
    if elem == "none": return G.BROWN if tier < 5 else (hx("#1a2a4a"), hx("#2a4a7a"), hx("#4a6aa0"))
    return BLADE[elem][0]


def grimoire(elem, tier, gou, ph=0.0):
    acc, deep = ACCENT[elem], DEEP[elem]
    trim = tier_cols(tier) if tier >= 3 else G.IRONT

    def deco(a):
        if gou and tier >= 3:   # 鎖
            for k in range(7):
                x, y = 15 + k * 5.6, 38 - k * 0.6
                a.ring(x, y, 1.6, 0.8, (IRON if tier < 6 else tier_cols(tier))[1])
            a.poly([(45, 32), (50, 31), (50, 37), (45, 38)], tier_cols(tier)[1])   # 錠前
        if not gou and tier >= 3:   # しおりの紐と羽根ペン
            a.d.line([a.P(30, 52), a.P(28, 60), a.P(31, 63)], fill=deep + (255,) if elem != "none" else hx("#c02020") + (255,), width=int(1.2 * 8))
            a.poly([(52, 4), (58, 1), (54, 8), (49, 13)], hx("#f8f8ff"))
            a.d.line([a.P(49, 13), a.P(46, 17)], fill=hx("#3a3a44") + (255,), width=int(0.8 * 8))
        if tier >= 5:   # 表紙のまわりを流れる光
            pts = [(19, 16), (47, 13), (48, 46), (21, 51)]
            t = (ph * 4) % 4
            i = int(t); f = t - i
            p1, p2 = pts[i], pts[(i + 1) % 4]
            sparkle(a, p1[0] + (p2[0] - p1[0]) * f, p1[1] + (p2[1] - p1[1]) * f, 1.6 if tier < 7 else 2.0, acc if elem != "kiwami" else hx("#ffe040"))
        if tier >= 6:   # 表紙の紋様（属性の色の輪）
            a.ring(34, 32, 12, 1.0, acc if elem != "kiwami" else hx("#ffe040"))
        if tier == 7:
            for k in range(6):
                ang = TAU * (ph + k / 6)
                a.ball(34 + 15 * math.cos(ang), 32 + 15 * math.sin(ang) * 0.8, 1.0, deep, acc, hx("#ffffff"))

    gem = gem_of(elem)
    return G.book(cover_of(elem, tier), G.PAGE, trim, gem, deco=deco, star=(elem == "kiwami" and tier >= 5))


# ================= 聖杖 =================

def holy(elem, tier, gou, ph=0.0):
    acc, deep = ACCENT[elem], DEEP[elem]
    shaft = WOOD if tier == 2 else H.SILVER if tier == 3 else NETH if tier == 4 else (hx("#d8d8e8"), hx("#f4f4ff"), hx("#ffffff")) if tier in (5, 6) else NIGHT
    head = tier_cols(tier) if tier >= 3 else H.SILVER
    gem = gem_of(elem)
    halo = acc if elem not in ("none", "kiwami") else hx("#fff0a0")
    cx, cy = 46, 18

    def deco(a):
        if gou:   # 錫杖：金の輪
            for k, ang in enumerate((-60, -20, 20, 60) if tier >= 4 else (-40, 40)):
                sw = 4 * math.sin(TAU * (ph + k * 0.25)) if tier >= 5 else 0
                r = math.radians(ang + 90 + sw)
                x, y = cx + 10.5 * math.cos(r), cy + 10.5 * math.sin(r)
                a.ring(x, y, 2.0, 0.9, GOLD[1])
        else:     # 御幣：紙垂
            for k, side in enumerate((-1, 1)):
                sw = 1.0 * math.sin(TAU * (ph + k * 0.5)) if tier >= 5 else 0
                x0 = cx + side * 5 + sw
                pts = [(x0, cy + 4), (x0 + side * 2.5, cy + 7), (x0, cy + 10), (x0 + side * 2.5, cy + 13), (x0, cy + 16)]
                a.d.line([a.P(*p) for p in pts], fill=hx("#ffffff") + (255,), width=int(1.6 * 8))
        if tier >= 5:
            orbit(a, cx, cy, 13, elem, tier, ph, 3 if tier < 7 else 5)
        if elem == "kiwami":
            a.star(cx, cy, 3.6, 1.4, 5, hx("#ffe040"))
        if tier == 7:
            a.star(cx, cy - 13, 3.0, 1.1, 4, hx("#fff4c0"), rot=0)

    return H.holy(shaft, head, gem, halo, wings=tier >= 5, deco=deco)


# ================= まとめ =================

def table():
    out = {}
    for k, v in katana_table().items():
        suf = k[len("katana_"):]
        for pre in ("jbow_", "jstaff_", "jgrim_", "jholy_"):
            out[pre + suf] = (pre[:-1],) + v
    return out


def draw(kind, e, t, g, ph, pull=0):
    if kind == "jbow": return bow(e, t, g, pull, ph)
    if kind == "jstaff": return staff(e, t, g, ph)
    if kind == "jgrim": return grimoire(e, t, g, ph)
    return holy(e, t, g, ph)


def save(out, name, t, fn):
    mc = os.path.join(out, name + ".png.mcmeta")
    if t >= 5:
        frames = [fn(f / FRAMES) for f in range(FRAMES)]
        strip = Image.new("RGBA", (64, 64 * FRAMES), (0, 0, 0, 0))
        for f, fr in enumerate(frames): strip.alpha_composite(fr, (0, 64 * f))
        strip.save(os.path.join(out, name + ".png"))
        with open(mc, "w") as fp: json.dump({"animation": {"frametime": 2}}, fp)
        return frames[0]
    im = fn(0.0)
    im.save(os.path.join(out, name + ".png"))
    if os.path.exists(mc): os.remove(mc)
    return im


if __name__ == "__main__":
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    only = sys.argv[sys.argv.index("--only") + 1] if "--only" in sys.argv else None
    imgs = []
    for k, (kind, e, t, g) in table().items():
        if only and kind != only: continue
        imgs.append(save(out, k, t, lambda ph: draw(kind, e, t, g, ph)))
        if kind == "jbow":
            for i in range(3):
                save(out, f"{k}_pulling_{i}", t, lambda ph, i=i: draw(kind, e, t, g, ph, i + 1))
    if "--preview" in sys.argv:
        prev = sys.argv[sys.argv.index("--preview") + 1]
        cols = 12
        rows = (len(imgs) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * 100 + 4, rows * 100 + 4), (40, 44, 52, 255))
        for i, im in enumerate(imgs):
            sheet.alpha_composite(im.resize((96, 96), Image.NEAREST), ((i % cols) * 100 + 4, (i // cols) * 100 + 4))
        sheet.save(prev)
    print(len(imgs))
