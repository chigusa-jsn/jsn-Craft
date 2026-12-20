"""
進化台の籠手・鞭・勝負札（分岐ツリー）の絵。5段目からは動く絵。
  籠手：アイテムの絵（64×64、左右ひと組）と、腕にはめた見た目（128×128）
        剛（鉄拳）は太い拳と関節のとげ、迅（手甲）は細身で手首に刃のひれ
  鞭  ：剛（鎖鞭）は金属の玉の鎖、迅（長鞭）は細く長く2回まわる
  勝負札：剛（花札）は黒い裏の札、迅（かるた）は藍色の裏の細長い札。表に属性の絵柄
    python3 tools/gen_evo_misc_art.py アセットのフォルダ [--preview 出力.png] [--only gaunt|jwhip|jcards]
"""
import math, os, sys, json
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
from gen_staff_art import Art, hx, mix, NETH, MOON, GOLD, IRON, NIGHT, WOOD
from gen_evo_katana_art import BLADE, ACCENT, DEEP, BLACK, AZ, END, FRAMES, TAU, table as katana_table
from gen_gauntlet_art import fist, arm_texture, LEATHER
import gen_whip_art as W


def tier_cols(tier):
    return {2: IRON, 3: GOLD, 4: NETH, 5: END, 6: MOON, 7: GOLD}[tier]


def sparkle(a, x, y, r=1.4):
    a.star(x, y, r, r * 0.32, 4, hx("#ffffff"), rot=0)


def elem_bits(a, elem, x, y, s, ph, k, acc, deep):
    """属性の小さな飾り（炎・しずく・結晶・稲妻など）。x,y を根元に上へ"""
    wob = 0.75 + 0.4 * (0.5 + 0.5 * math.sin(TAU * (ph + k * 0.29)))
    if elem == "fire":
        h = 5 * s * wob
        a.poly([(x - 1.6 * s, y), (x, y - h), (x + 1.6 * s, y)], deep)
        a.poly([(x - 0.8 * s, y), (x, y - h * 0.6), (x + 0.8 * s, y)], acc)
    elif elem == "water":
        yy = y - ((ph * 6 + k * 2) % 6) * s
        a.ball(x, yy, 1.1 * s, deep, acc, hx("#ffffff"))
    elif elem == "ice":
        a.star(x, y - 2 * s, 2.0 * s * wob, 0.6 * s, 6, hx("#e8f8ff"), rot=0)
    elif elem == "thunder":
        if int(ph * FRAMES + k) % 3 != 2:
            a.d.line([a.P(x, y), a.P(x + 1.5 * s, y - 2 * s), a.P(x - 0.5 * s, y - 3 * s), a.P(x + 1 * s, y - 5 * s)], fill=acc + (255,), width=int(0.8 * 8))
    elif elem == "wind":
        a.arc(x, y - 2 * s, 2.2 * s, 200 + ph * 360, 40 + ph * 360, 0.8, acc)
    elif elem == "light":
        sparkle(a, x, y - 2 * s, 1.8 * s * wob)
    elif elem == "dark":
        a.ball(x + math.sin(TAU * (ph + k * 0.3)) * s, y - 2 * s * wob, 1.4 * s, hx("#14081e"), deep, acc)
    elif elem == "earth":
        a.poly([(x - 1.4 * s, y), (x - 0.4 * s, y - 2.6 * s * wob), (x + 1.4 * s, y - 1.2 * s), (x + 0.6 * s, y + 0.4 * s)], deep)
    elif elem == "kiwami":
        a.poly([(x - 1.2 * s, y), (x, y - 4.5 * s * wob), (x + 1.2 * s, y)], hx("#d02020"))
    else:
        sparkle(a, x, y - 2 * s, 1.3 * s * wob)


# ================= 籠手 =================

def g_palette(elem, tier, gou):
    blade = BLADE[elem][0]
    metal = blade if tier >= 3 else (IRON if gou else LEATHER)
    knuckle = tier_cols(tier) if gou else (metal if tier < 4 else tier_cols(tier))
    cuff = BLACK if tier in (4, 5) else AZ if tier in (3, 6) else NIGHT if tier == 7 else LEATHER
    gem = (DEEP[elem], ACCENT[elem], hx("#ffffff")) if tier >= 4 else None
    return metal, knuckle, cuff, gem


def gauntlet(elem, tier, gou, ph=0.0):
    a = Art()
    acc, deep = ACCENT[elem], DEEP[elem]
    metal, knuckle, cuff, gem = g_palette(elem, tier, gou)
    spots = ((20, 26, True), (44, 30, False))
    if tier == 7:   # 後ろの光
        for cx, cy, _ in spots:
            a.ball(cx, cy + 4, 13.5, mix(deep, acc, 0.5 + 0.5 * math.sin(TAU * ph)), mix(deep, acc, 0.3), acc)
    for cx, cy, flip in spots:
        fist(a, cx, cy, metal, knuckle, cuff, flip=flip, gem=gem, star=(tier == 7))
        if gou and tier >= 4:   # 関節のとげ
            for i in range(4):
                x = cx - 6 + i * 4
                a.poly([(x - 1.2, cy - 8), (x, cy - 12.5 - (tier - 4) * 0.8), (x + 1.2, cy - 8)], tier_cols(tier)[2])
        if not gou and tier >= 4:   # 手首の刃のひれ
            s = -1 if flip else 1
            a.poly([(cx + s * 7.5, cy + 16), (cx + s * (13 + tier * 0.6), cy + 4), (cx + s * 8, cy + 9)], BLADE[elem][0][2])
            a.poly([(cx + s * 7.5, cy + 15), (cx + s * (11.5 + tier * 0.5), cy + 6), (cx + s * 8, cy + 10)], acc if elem != "none" else IRON[1])
        if tier >= 3:   # 手首の金の帯
            a.poly([(cx - 7.5, cy + 12), (cx + 7.5, cy + 12), (cx + 7.7, cy + 13.5), (cx - 7.7, cy + 13.5)], tier_cols(tier)[1])
    if tier >= 5:
        for k, (cx, cy, _) in enumerate(spots):
            for j in range(3):
                elem_bits(a, elem, cx - 6 + j * 6, cy - 10, 1.0 if tier < 7 else 1.25, ph, k * 3 + j, acc, deep)
    if tier >= 6:
        for k, (cx, cy, _) in enumerate(spots):
            if int(ph * FRAMES) % 4 == k * 2:
                sparkle(a, cx + 5, cy - 3, 2.0)
    return a.finish(glow=(32, 30, 26, acc) if tier == 7 else None)


def gauntlet_arm(elem, tier, gou):
    metal, knuckle, cuff, gem = g_palette(elem, tier, gou)
    return arm_texture(dict(metal=metal, knuckle=knuckle, cuff=cuff, gem=gem, star=(tier == 7)))


# ================= 鞭 =================

def bez(*a):
    return W.bez(*a)


PATH_LONG = (bez((22, 42), (34, 28), (60, 34), (54, 48), 34) + bez((54, 48), (48, 60), (28, 54), (30, 40), 34)
             + bez((30, 40), (32, 28), (42, 22), (48, 24), 26) + bez((48, 24), (56, 28), (60, 18), (52, 12), 20)
             + bez((52, 12), (46, 8), (50, 3), (60, 3), 20))


def whip(elem, tier, gou, ph=0.0):
    a = Art()
    acc, deep = ACCENT[elem], DEEP[elem]
    body = BLADE[elem][0] if tier >= 3 else (W.DLEATHER if gou else W.LEATHER)
    old = W.PATH
    W.PATH = old if gou else PATH_LONG
    try:
        if tier == 7:
            W.lash(a, (mix(deep, acc, 0.5 + 0.5 * math.sin(TAU * ph)),) * 3, w0=6.0 if gou else 4.6, w1=3.0)
        metal = tier_cols(tier)
        if tier in (5, 6) and elem != "none":   # 鎖の玉は属性の色
            metal = (deep, acc, hx("#ffffff"))
        if gou:
            W.lash(a, body, w0=3.8, w1=1.4, beads=lambda a, x, y, r: a.ball(x, y, r * 1.1, *metal), bead_every=6 if tier < 5 else 5,
                   barbs=(metal[2] if tier >= 4 else None))
        else:
            W.lash(a, body, w0=3.0, w1=0.9, beads=(lambda a, x, y, r: a.ball(x, y, r * 0.8, *metal)) if tier >= 3 else None, bead_every=14)
        P = W.PATH
        n = len(P)
        if tier >= 5:   # 流れる光と、先の属性の飾り
            k = int(ph * (n + 8)) - 4
            if 0 <= k < n:
                sparkle(a, *P[k], 1.8 if tier == 7 else 1.4)
            for j, i in enumerate((n // 4, n // 2, 3 * n // 4)):
                x, y = P[i]
                elem_bits(a, elem, x, y, 0.9, ph, j, acc, deep)
        tip = P[-1]
        if tier >= 4:   # 先の刃・房
            if gou:
                a.star(*tip, 2.8 if tier < 7 else 3.4, 1.1, 4, metal[1], rot=0)
            else:
                a.ball(*tip, 1.6, deep, acc, hx("#ffffff"))
        if tier >= 6:
            r0 = (2.4 if tier == 7 else 1.8) * (0.7 + 0.45 * (0.5 + 0.5 * math.sin(TAU * ph * 2)))
            sparkle(a, tip[0], tip[1], r0)
    finally:
        W.PATH = old
    grip = (hx("#3a2414"), hx("#6a4428"), hx("#8a6038")) if tier == 2 else AZ if tier == 3 else BLACK if tier in (4, 5) else MOON if tier == 6 else NIGHT
    W.handle(a, grip, tier_cols(tier), 2.8 if gou else 2.4)
    if tier >= 4:
        a.ball(21.5, 43.5, 1.5, deep, acc, hx("#ffffff"))
    return a.finish(glow=(40, 28, 22, acc) if tier == 7 else None)


# ================= 勝負札 =================

def card_face(d, K, elem, cx, cy, s):
    """札の表の絵柄（花札ふう）"""
    P = lambda x, y: (x * K, y * K)
    if elem == "fire":   # もみじ
        for i in range(5):
            ang = math.radians(-90 + (i - 2) * 38)
            d.polygon([P(cx, cy), P(cx + math.cos(ang - 0.25) * 2 * s, cy + math.sin(ang - 0.25) * 2 * s),
                       P(cx + math.cos(ang) * 4.5 * s, cy + math.sin(ang) * 4.5 * s), P(cx + math.cos(ang + 0.25) * 2 * s, cy + math.sin(ang + 0.25) * 2 * s)],
                      fill=hx("#d02818") + (255,))
        d.line([P(cx, cy), P(cx, cy + 3.5 * s)], fill=hx("#8a1810") + (255,), width=K)
    elif elem == "light":   # 鳳凰と日の丸
        d.ellipse([*P(cx - 3.2 * s, cy - 4 * s), *P(cx + 3.2 * s, cy + 2.4 * s)], fill=hx("#e83020") + (255,))
        d.polygon([P(cx - 3 * s, cy + 3 * s), P(cx, cy + 0.5 * s), P(cx + 3 * s, cy + 3 * s), P(cx, cy + 4.5 * s)], fill=hx("#e0a830") + (255,))
    elif elem == "earth":   # 萩といのしし
        d.ellipse([*P(cx - 3.5 * s, cy - 1 * s), *P(cx + 3.5 * s, cy + 3.5 * s)], fill=hx("#6a4428") + (255,))
        for (x, y) in ((-2, -3), (0, -4), (2, -3)):
            d.ellipse([*P(cx + x * s - 0.9 * s, cy + y * s - 0.9 * s), *P(cx + x * s + 0.9 * s, cy + y * s + 0.9 * s)], fill=hx("#d04a8a") + (255,))
    elif elem == "dark":   # 雨（柳と傘）
        d.polygon([P(cx - 4 * s, cy - 0.5 * s), P(cx, cy - 4 * s), P(cx + 4 * s, cy - 0.5 * s)], fill=hx("#2a1a3a") + (255,))
        d.line([P(cx, cy - 0.5 * s), P(cx, cy + 4 * s)], fill=hx("#1a1018") + (255,), width=K)
        for x in (-3, -1, 1, 3):
            d.line([P(cx + x * s, cy + 1 * s), P(cx + (x - 0.8) * s, cy + 3.5 * s)], fill=hx("#5a6a9a") + (255,), width=max(1, K // 2))
    elif elem == "water":   # 菖蒲と青短
        d.rectangle([*P(cx - 1.2 * s, cy - 4.5 * s), *P(cx + 1.2 * s, cy + 1.5 * s)], fill=hx("#2a4ac0") + (255,))
        for x in (-2.5, 2.5):
            d.ellipse([*P(cx + x * s - 1.2 * s, cy + 2 * s), *P(cx + x * s + 1.2 * s, cy + 4.5 * s)], fill=hx("#7a3ab0") + (255,))
    elif elem == "ice":   # 月
        d.rectangle([*P(cx - 4 * s, cy - 4.5 * s), *P(cx + 4 * s, cy + 4.5 * s)], fill=hx("#3a5a8a") + (255,))
        d.ellipse([*P(cx - 2.8 * s, cy - 3.5 * s), *P(cx + 2.8 * s, cy + 2 * s)], fill=hx("#f8f8ff") + (255,))
    elif elem == "wind":   # 桜
        for (x, y) in ((0, -2), (-2.4, 0.5), (2.4, 0.5), (0, 2.6)):
            for i in range(5):
                ang = math.radians(i * 72)
                d.ellipse([*P(cx + x * s + math.cos(ang) * 0.9 * s - 0.8 * s, cy + y * s + math.sin(ang) * 0.9 * s - 0.8 * s),
                           *P(cx + x * s + math.cos(ang) * 0.9 * s + 0.8 * s, cy + y * s + math.sin(ang) * 0.9 * s + 0.8 * s)], fill=hx("#ffb0c8") + (255,))
    elif elem == "thunder":   # 鬼札（雷）
        d.polygon([P(cx + 1 * s, cy - 4.5 * s), P(cx - 2.5 * s, cy + 0.5 * s), P(cx - 0.2 * s, cy + 0.5 * s), P(cx - 1.4 * s, cy + 4.5 * s),
                   P(cx + 2.8 * s, cy - 1 * s), P(cx + 0.6 * s, cy - 1 * s), P(cx + 2.4 * s, cy - 4.5 * s)], fill=hx("#f0c020") + (255,))
    elif elem == "kiwami":   # 五光（金の丸）
        d.ellipse([*P(cx - 3.8 * s, cy - 3.8 * s), *P(cx + 3.8 * s, cy + 3.8 * s)], fill=hx("#e0a830") + (255,))
        d.ellipse([*P(cx - 2.4 * s, cy - 2.4 * s), *P(cx + 2.4 * s, cy + 2.4 * s)], fill=hx("#c01818") + (255,))
    else:   # 松
        for k in range(3):
            y = cy - 3 * s + k * 2.5 * s
            d.polygon([P(cx - (2 + k) * s, y + 1.2 * s), P(cx, y - 1.2 * s), P(cx + (2 + k) * s, y + 1.2 * s)], fill=hx("#2a7a3a") + (255,))
        d.rectangle([*P(cx - 0.5 * s, cy + 3 * s), *P(cx + 0.5 * s, cy + 4.5 * s)], fill=hx("#6a4428") + (255,))


def cards(elem, tier, gou, ph=0.0):
    K = 8
    N = 64
    img = Image.new("RGBA", (N * K, N * K), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    P = lambda x, y: (x * K, y * K)
    acc, deep = ACCENT[elem], DEEP[elem]
    w, h = (9.5, 14.5) if gou else (8.0, 16.0)
    back = hx("#1a1418") if gou else hx("#1a2a5a")
    back2 = hx("#c01818") if gou else hx("#e0e8ff")
    edge = tier_cols(tier) if tier >= 3 else (hx("#3a3a44"), hx("#e8e0d0"), hx("#ffffff"))
    n = 3 if tier <= 3 else 4 if tier <= 5 else 5
    angs = [(-40 + 80 * i / (n - 1)) for i in range(n)]
    pivot = (31, 52)

    def quad(ang, sc=1.0, lift=0.0):
        c, s_ = math.cos(math.radians(ang)), math.sin(math.radians(ang))
        cx, cy = pivot[0] + math.sin(math.radians(ang)) * (14 + lift), pivot[1] - math.cos(math.radians(ang)) * (14 + lift)
        pts = [(-w * sc, -h * sc), (w * sc, -h * sc), (w * sc, h * sc), (-w * sc, h * sc)]
        return [(cx + x * c - y * s_, cy + x * s_ + y * c) for x, y in pts], (cx, cy)

    if tier == 7:   # 後ろの光
        col = mix(deep, acc, 0.5 + 0.5 * math.sin(TAU * ph))
        for ang in angs:
            q, _ = quad(ang, 1.18)
            d.polygon([P(*p) for p in q], fill=col + (255,))
    for i, ang in enumerate(angs):
        front = i == n - 1
        lift = 2.5 if front and tier >= 5 else 0
        q, (cx, cy) = quad(ang, 1.0, lift)
        d.polygon([P(x + 0.7, y + 0.7) for x, y in q], fill=hx("#100a10") + (255,))
        d.polygon([P(*p) for p in q], fill=edge[1] + (255,))
        qi, _ = quad(ang, 0.84, lift)
        if front:
            d.polygon([P(*p) for p in qi], fill=hx("#f8f2e2") + (255,))
            if tier >= 4 or elem in ("none",):
                card_face(d, K, elem, cx, cy, 1.5 if gou else 1.35)
            else:
                card_face(d, K, "none" if tier == 2 else elem, cx, cy, 1.4)
        else:
            d.polygon([P(*p) for p in qi], fill=back + (255,))
            qm, _ = quad(ang, 0.4, lift)   # 裏の模様
            d.polygon([P(*p) for p in qm], fill=back2 + (255,))
    # 真ん中の留め具
    gx, gy = pivot
    gc = tier_cols(tier) if tier >= 3 else IRON
    d.ellipse([*P(gx - 3, gy - 3), *P(gx + 3, gy + 3)], fill=gc[0] + (255,))
    d.ellipse([*P(gx - 2.4, gy - 2.6), *P(gx + 2, gy + 2)], fill=gc[1] + (255,))
    if tier >= 4:
        d.ellipse([*P(gx - 1.4, gy - 1.4), *P(gx + 1.4, gy + 1.4)], fill=acc + (255,))
    # 光（動く）
    a = Art()
    a.img = img
    a.d = d
    if tier >= 5:
        qf, (fx, fy) = quad(angs[-1], 1.0, 2.5)
        t = (ph * 1.4) % 1.4 - 0.2
        if 0 <= t <= 1:   # 表の札をなでる光
            x0, y0 = qf[0][0] + (qf[2][0] - qf[0][0]) * t, qf[0][1] + (qf[2][1] - qf[0][1]) * t
            sparkle(a, x0, y0, 1.8 if tier == 7 else 1.4)
        for j in range(2):
            q, (cx, cy) = quad(angs[j], 1.0)
            elem_bits(a, elem, cx, cy - h * 0.6, 0.9, ph, j, acc, deep)
    if tier >= 6:
        r0 = (2.6 if tier == 7 else 2.0) * (0.7 + 0.45 * (0.5 + 0.5 * math.sin(TAU * ph * 2)))
        qf, _ = quad(angs[-1], 1.0, 2.5)
        sparkle(a, *qf[1], r0)
    return a.finish(glow=(30, 26, 26, acc) if tier == 7 else None)


def table():
    out = {}
    for k, v in katana_table().items():
        suf = k[len("katana_"):]
        out["gaunt_" + suf] = ("gaunt",) + v
        out["jwhip_" + suf] = ("jwhip",) + v
        out["jcards_" + suf] = ("jcards",) + v
    return out


def draw(kind, e, t, g, ph):
    if kind == "gaunt": return gauntlet(e, t, g, ph)
    if kind == "jwhip": return whip(e, t, g, ph)
    return cards(e, t, g, ph)


if __name__ == "__main__":
    root = sys.argv[1]
    item_dir = os.path.join(root, "textures/item/weapon")
    arm_dir = os.path.join(root, "textures/entity/gauntlet")
    os.makedirs(item_dir, exist_ok=True); os.makedirs(arm_dir, exist_ok=True)
    only = sys.argv[sys.argv.index("--only") + 1] if "--only" in sys.argv else None
    imgs = []
    for k, (kind, e, t, g) in table().items():
        if only and kind != only: continue
        mc = os.path.join(item_dir, k + ".png.mcmeta")
        if t >= 5:
            frames = [draw(kind, e, t, g, f / FRAMES) for f in range(FRAMES)]
            strip = Image.new("RGBA", (64, 64 * FRAMES), (0, 0, 0, 0))
            for f, fr in enumerate(frames): strip.alpha_composite(fr, (0, 64 * f))
            strip.save(os.path.join(item_dir, k + ".png"))
            with open(mc, "w") as fp: json.dump({"animation": {"frametime": 2}}, fp)
            imgs.append(frames[0])
        else:
            im = draw(kind, e, t, g, 0.0); im.save(os.path.join(item_dir, k + ".png"))
            if os.path.exists(mc): os.remove(mc)
            imgs.append(im)
        if kind == "gaunt":
            gauntlet_arm(e, t, g).save(os.path.join(arm_dir, k + ".png"))
    if "--preview" in sys.argv:
        prev = sys.argv[sys.argv.index("--preview") + 1]
        cols = 12
        rows = (len(imgs) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * 100 + 4, rows * 100 + 4), (40, 44, 52, 255))
        for i, im in enumerate(imgs):
            sheet.alpha_composite(im.resize((96, 96), Image.NEAREST), ((i % cols) * 100 + 4, (i // cols) * 100 + 4))
        sheet.save(prev)
    print(len(imgs))
