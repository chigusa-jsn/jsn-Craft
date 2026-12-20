"""
進化台の騎士剣（分岐ツリー）の絵（64×64）。段階が上がるほど飾りが増える。
  2段目：鉄の十字の鍔
  3段目：金の鍔（先が丸まる）と、刃の溝
  4段目：鍔の真ん中に属性の宝石、柄に色の巻き
  5段目：属性の模様（動く）と、翼の形の鍔
  6段目：模様が大きくなり、柄頭に宝玉、切っ先が光る
  7段目：大きな翼の鍔と光のオーラ
剛（両手剣）は長く幅広の刃と長い柄、迅（細剣）は細い刃と、手を守る輪の鍔。
    python3 tools/gen_evo_sword_art.py 出力フォルダ [--preview 出力.png]
"""
import math, os, sys, json
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from gen_staff_art import Art, hx, mix, NETH, MOON, GOLD, IRON, NIGHT
from gen_evo_katana_art import BLADE, ACCENT, DEEP, BLACK, AZ, END, FRAMES, TAU, motif_back, motif_front, table as katana_table

U = (0.7071, -0.7071)   # 刃の向き（右上）
Pp = (0.7071, 0.7071)   # 刃に直角（右下）


def at(o, u, v=0.0):
    return (o[0] + U[0] * u + Pp[0] * v, o[1] + U[1] * u + Pp[1] * v)


def sword(elem, tier, gou, ph=0.0):
    a = Art()
    blade, hamon = BLADE[elem]
    acc, deep = ACCENT[elem], DEEP[elem]
    if gou:
        G, L, W, grip_len = (19, 45), 40, 3.4, 10
    else:
        G, L, W, grip_len = (21, 43), 36, 1.6, 7
    N = 30
    def half(i): return W * (1 - 0.25 * (i / N)) if i < N - 4 else W * (1 - 0.25 * (i / N)) * (N - i) / 4
    right = [at(G, L * i / N, half(i)) for i in range(N + 1)]
    left = [at(G, L * i / N, -half(i)) for i in range(N + 1)]
    tip = at(G, L + (2.5 if gou else 3.5))

    # ---- 刃の後ろ（オーラ・模様）
    if tier == 7:
        dn = mix(deep, acc, 0.5 + 0.5 * math.sin(TAU * ph))
        a.poly([at(G, L * i / N, half(i) + 1.4) for i in range(2, N + 1)] + [at(G, L + 4.5)]
               + [at(G, L * i / N, -half(i) - 1.4) for i in range(2, N + 1)][::-1], dn)
    if tier >= 5:
        motif_back(a, elem, tier, right, acc, deep, ph)

    # ---- 刃
    body = right + [tip] + left[::-1]
    a.poly([(x + 0.8, y + 0.8) for x, y in body], blade[0])
    a.poly(body, blade[1])
    # 刃先（両側）を明るく
    a.poly(left + [tip] + [at(G, L * i / N, -half(i) * 0.45) for i in range(N, -1, -1)], blade[2])
    if tier >= 3:   # 樋（真ん中の溝）
        a.d.line([a.P(*at(G, 2)), a.P(*at(G, L * 0.72))], fill=blade[0] + (255,), width=int((0.9 if gou else 0.5) * 8))
    if tier >= 4 and elem not in ("none",):   # 溝に属性の色
        a.d.line([a.P(*at(G, 3)), a.P(*at(G, L * 0.66))], fill=acc + (255,), width=int((0.5 if gou else 0.3) * 8))
    if tier >= 5 and elem in ("none", "kiwami"):   # 金の彫り
        for u in (6, 11, 16):
            x, y = at(G, u)
            a.ball(x, y, 0.8 if gou else 0.6, GOLD[0], GOLD[1], GOLD[2])
    if tier >= 4:
        motif_front(a, elem, tier, right, left, acc, deep, W * 2, ph)
    if tier >= 5:   # 刃を流れる光
        k = int(ph * 34) - 2
        if 2 <= k <= 26:
            x, y = at(G, L * k / N)
            a.star(x, y, 1.8 if tier == 7 else 1.4, 0.45, 4, hx("#ffffff"), rot=0)
    if tier >= 6:   # 切っ先の光
        r0 = (2.6 if tier == 7 else 2.0) * (0.7 + 0.45 * (0.5 + 0.5 * math.sin(TAU * ph * 2)))
        x, y = at(G, L - 1)
        a.star(x, y, r0, 0.6, 4, hx("#ffffff"), rot=0)

    # ---- 柄
    if tier == 2: grip, wrap = (hx("#3a2414"), hx("#6a4428"), hx("#8a6038")), hx("#a07848")
    elif tier == 3: grip, wrap = AZ, hx("#ffffff")
    elif tier == 4: grip, wrap = BLACK, deep if elem != "none" else hx("#e02a20")
    elif tier == 5: grip, wrap = BLACK, acc
    elif tier == 6: grip, wrap = AZ if not gou else BLACK, acc
    else: grip, wrap = NIGHT, GOLD[1]
    g0, g1 = at(G, -1), at(G, -grip_len)
    a.shaft(*g1, *g0, 3.0 if gou else 2.4, *grip)
    for k in range(1, grip_len - 1, 2):
        x, y = at(G, -k - 0.5)
        a.poly([at((x, y), 0, -1.3), at((x, y), 0.8, -1.3), at((x, y), 0.8, 1.3), at((x, y), 0, 1.3)], wrap)
    # 柄頭
    px, py = at(G, -grip_len - 1)
    if tier <= 2: a.ball(px, py, 2.0, *IRON)
    elif tier <= 5: a.ball(px, py, 2.2, *GOLD)
    else:
        a.ball(px, py, 2.6, *GOLD)
        a.ball(px, py, 1.5, deep, acc, hx("#ffffff"))

    # ---- 鍔
    guard(a, tier, G, gou, acc, deep, elem)
    return a.finish(glow=(40, 24, 20, acc) if tier == 7 else None)


def guard(a, tier, G, gou, acc, deep, elem):
    span = 9.0 if gou else 5.0
    th = 2.0 if gou else 1.5
    if not gou:   # 細剣：手を守る輪（柄の横をまわる弓）
        col = IRON if tier <= 2 else GOLD if tier in (3, 7) else MOON if tier == 6 else NETH
        pts = [at(G, -0.5, -span * 0.6), at(G, -3, -span * 0.95), at(G, -6, -span * 0.75), at(G, -7.5, -0.8)]
        a.d.line([a.P(*p) for p in pts], fill=col[1] + (255,), width=int(1.0 * 8))
    if tier <= 2:
        cols = IRON
    elif tier == 3:
        cols = GOLD
    elif tier == 4:
        cols = NETH
    elif tier == 5:
        cols = END
    elif tier == 6:
        cols = MOON
    else:
        cols = GOLD
    # 十字の棒
    bar = [at(G, -th, -span), at(G, 0, -span), at(G, 0, span), at(G, -th, span)]
    a.poly([(x + 0.6, y + 0.6) for x, y in bar], cols[0])
    a.poly(bar, cols[1])
    a.d.line([a.P(*at(G, -0.2, -span)), a.P(*at(G, -0.2, span))], fill=cols[2] + (255,), width=int(0.5 * 8))
    if tier == 3:   # 先が丸まる
        for s in (-1, 1):
            x, y = at(G, -th / 2, s * span)
            a.ball(x, y, 1.3, *GOLD)
    if tier >= 5:   # 翼の形
        wing = 1.0 if tier == 5 else 1.3 if tier == 6 else 1.7
        for s in (-1, 1):
            p = [at(G, -0.5, s * span * 0.5), at(G, 3.2 * wing, s * (span + 1.5 * wing)), at(G, 1.5 * wing, s * (span + 2.6 * wing)),
                 at(G, -1.0, s * span)]
            a.poly(p, cols[0])
            a.poly([at(G, -0.3, s * span * 0.6), at(G, 2.8 * wing, s * (span + 1.2 * wing)), at(G, 1.2 * wing, s * (span + 2.0 * wing)), at(G, -0.6, s * span * 0.9)], cols[1])
            if tier == 7:
                x, y = at(G, 2.0 * wing, s * (span + 1.9 * wing))
                a.ball(x, y, 1.0, deep, acc, hx("#ffffff"))
    if tier >= 4:   # 真ん中の宝石
        x, y = at(G, -th / 2)
        r = 1.7 if tier == 4 else 2.0 if tier < 7 else 2.4
        if elem == "none":
            a.ball(x, y, r, *(GOLD if tier < 7 else NIGHT))
        else:
            a.ball(x, y, r, deep, acc, hx("#ffffff"))
        if tier == 7:
            a.star(x, y, r + 1.6, r * 0.8, 8, GOLD[1], rot=22.5)
            a.ball(x, y, r, deep, acc, hx("#ffffff"))


def table():
    return {k.replace("katana_", "ksword_"): v for k, v in katana_table().items()}


if __name__ == "__main__":
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    imgs = []
    for k, (e, t, g) in table().items():
        mc = os.path.join(out, k + ".png.mcmeta")
        if t >= 5:
            frames = [sword(e, t, g, f / FRAMES) for f in range(FRAMES)]
            strip = Image.new("RGBA", (64, 64 * FRAMES), (0, 0, 0, 0))
            for f, fr in enumerate(frames): strip.alpha_composite(fr, (0, 64 * f))
            strip.save(os.path.join(out, k + ".png"))
            with open(mc, "w") as fp: json.dump({"animation": {"frametime": 2}}, fp)
            imgs.append(frames[0])
        else:
            im = sword(e, t, g); im.save(os.path.join(out, k + ".png"))
            if os.path.exists(mc): os.remove(mc)
            imgs.append(im)
    if "--preview" in sys.argv:
        prev = sys.argv[sys.argv.index("--preview") + 1]
        cols = 12
        rows = (len(imgs) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * 100 + 4, rows * 100 + 4), (40, 44, 52, 255))
        for i, im in enumerate(imgs):
            sheet.alpha_composite(im.resize((96, 96), Image.NEAREST), ((i % cols) * 100 + 4, (i // cols) * 100 + 4))
        sheet.save(prev)
    print(len(imgs))
