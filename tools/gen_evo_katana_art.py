"""
進化台の刀（分岐ツリー）の絵（64×64）を作る。段階が上がるほど飾りが増える。
  2段目：丸い鍔の素朴な刀
  3段目：金の鎺（はばき）と花形の鍔、刃の溝
  4段目：属性の色の刃文、木瓜形の鍔
  5段目：属性の模様（炎・波・氷の結晶・稲妻など）と下げ緒
  6段目：模様が大きくなり、鍔に宝玉、切っ先が光る
  7段目：大きな飾り鍔と光のオーラ
剛（野太刀）は長く太い刃、迅（小太刀）は短く細い刃。
    python3 tools/gen_evo_katana_art.py 出力フォルダ [--preview 出力.png]
"""
import math, os, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from gen_staff_art import Art, hx, mix, NETH, MOON, GOLD, IRON, NIGHT

FRAMES = 8   # 5段目からは動く絵（8コマ）
TAU = math.pi * 2

BLADE = {
    "none":    ((hx("#3a3a44"), hx("#a8a8b8"), hx("#e8e8f0")), hx("#ffffff")),
    "fire":    ((hx("#6a1408"), hx("#d8482a"), hx("#ffb080")), hx("#ffe0a0")),
    "light":   ((hx("#8a7020"), hx("#f0dc80"), hx("#fffbe0")), hx("#ffffff")),
    "earth":   ((hx("#3a2814"), hx("#9a7048"), hx("#d8b890")), hx("#f0e0c0")),
    "dark":    ((hx("#14081e"), hx("#4a2a6a"), hx("#9a7ac0")), hx("#d0b0ff")),
    "water":   ((hx("#0c3060"), hx("#3a86d0"), hx("#a0d8ff")), hx("#e0f4ff")),
    "ice":     ((hx("#4a7a9a"), hx("#bfe8ff"), hx("#ffffff")), hx("#ffffff")),
    "wind":    ((hx("#145a3c"), hx("#52c898"), hx("#c8ffe8")), hx("#f0fff8")),
    "thunder": ((hx("#6a5408"), hx("#eccc28"), hx("#fff8a0")), hx("#ffffff")),
    "kiwami":  ((hx("#0e0e14"), hx("#4a4a5c"), hx("#c8c8d8")), hx("#ff5a4a")),
}
ACCENT = {"fire": hx("#ffa040"), "light": hx("#fff4b0"), "earth": hx("#e0b070"), "dark": hx("#c080ff"),
          "water": hx("#80c8ff"), "ice": hx("#ffffff"), "wind": hx("#a0ffd8"), "thunder": hx("#fff060"),
          "kiwami": hx("#ff4040"), "none": hx("#e0e0e8")}
DEEP = {"fire": hx("#c02810"), "light": hx("#e0b030"), "earth": hx("#7a5028"), "dark": hx("#6a2aa0"),
        "water": hx("#2060c0"), "ice": hx("#70b0e0"), "wind": hx("#209a68"), "thunder": hx("#d0a010"),
        "kiwami": hx("#b01818"), "none": hx("#8a8a9a")}
BLACK = (hx("#1a1a22"), hx("#3a3a48"), hx("#5a5a6a"))
AZ = (hx("#1a3a7a"), hx("#3a7ae0"), hx("#a0d0ff"))
END = (hx("#2a1240"), hx("#8a4ac0"), hx("#e0b0ff"))


def katana(elem, tier, gou, ph=0.0):
    a = Art()
    blade, hamon = BLADE[elem]
    acc, deep = ACCENT[elem], DEEP[elem]
    if gou:
        bx, by, L, W, bend_k = 20, 44, 42, 4.4, 2.6
    else:
        bx, by, L, W, bend_k = 22, 42, 32, 3.0, 1.6

    def spine(t):
        x = bx + L * t
        y = by - L * 0.93 * t
        bend = bend_k * math.sin(math.pi * t)
        return (x - bend * 0.7071, y - bend * 0.7071)
    Nv = (-0.7071, -0.7071)
    back = [spine(i / 30) for i in range(31)]
    def wid(i): return W * (1 - 0.6 * (i / 30) ** 3)
    edge = [(x + Nv[0] * wid(i), y + Nv[1] * wid(i)) for i, (x, y) in enumerate(back)]
    tip = (back[-1][0] + 1.5, back[-1][1] - 1.5)

    # ---- 刃の後ろの飾り（オーラ・模様の大きいもの）
    if tier == 7:
        deep_now = mix(deep, acc, 0.5 + 0.5 * math.sin(TAU * ph))   # オーラが明るくなったり暗くなったり
        a.poly([(x - Nv[0] * 1.4, y - Nv[1] * 1.4) for x, y in back[3:]] + [tip]
               + [(x + Nv[0] * 1.4, y + Nv[1] * 1.4) for x, y in edge[3:]][::-1], deep_now)
    if tier >= 5:
        motif_back(a, elem, tier, back, acc, deep, ph)

    # ---- 刃
    body = back + [tip] + edge[::-1]
    a.poly([(x + 0.8, y + 0.8) for x, y in body], blade[0])
    a.poly(body, blade[1])
    ham_col = hamon if tier < 4 or elem in ("none", "ice", "light") else acc
    ham = []
    for i in range(31):
        t = i / 30
        x, y = back[i]
        wave = 0.14 if tier < 4 else 0.2
        w = W * (0.42 + wave * math.sin(t * (36 if tier < 6 else 48))) * (1 - 0.6 * t ** 3)
        ham.append((x + Nv[0] * w, y + Nv[1] * w))
    a.poly(edge + ham[::-1], ham_col)
    a.d.line([a.P(*p) for p in back], fill=blade[2] + (255,), width=int(0.6 * 8))
    if tier >= 3:   # 樋（刃の溝）
        groove = [(x + Nv[0] * W * 0.25, y + Nv[1] * W * 0.25) for x, y in back[2:18]]
        a.d.line([a.P(*p) for p in groove], fill=blade[0] + (255,), width=int(0.5 * 8))
    if tier >= 5 and elem in ("none", "kiwami"):   # 金の彫り
        for i in (6, 10, 14):
            x, y = back[i]
            a.ball(x + Nv[0] * W * 0.25, y + Nv[1] * W * 0.25, 0.7, GOLD[0], GOLD[1], GOLD[2])
    if tier >= 4:
        motif_front(a, elem, tier, back, edge, acc, deep, W, ph)
    if tier >= 5:   # 刃を流れる光（根元から切っ先へ）
        k = int(ph * 34) - 2
        if 2 <= k <= 28:
            x, y = back[k]
            a.star(x + Nv[0] * W * 0.45, y + Nv[1] * W * 0.45, 1.8 if tier == 7 else 1.4, 0.45, 4, hx("#ffffff"), rot=0)
    if tier >= 6:   # 切っ先の光（またたく）
        r0 = (2.6 if tier == 7 else 2.0) * (0.7 + 0.45 * (0.5 + 0.5 * math.sin(TAU * ph * 2)))
        a.star(tip[0] - 1.2, tip[1] + 1.2, r0, 0.6, 4, hx("#ffffff"), rot=0)

    cx, cy = bx - 1, by + 1
    if tier >= 3:   # 鎺（はばき）
        a.poly([back[0], back[2], edge[2], edge[0]], GOLD[1])
        a.poly([back[0], back[1], edge[1], edge[0]], GOLD[2])
    if tier >= 5:   # 下げ緒
        cord = hx("#c01818") if elem == "kiwami" else deep if elem != "none" else hx("#5a2a8a")
        pts = [(cx - 1, cy + 2), (cx - 3, cy + 7), (cx - 1, cy + 11), (cx - 4, cy + 15)]
        a.d.line([a.P(*p) for p in pts], fill=cord + (255,), width=int(1.1 * 8))
        a.ball(cx - 4, cy + 15.5, 1.5, cord, acc, hx("#ffffff"))

    # ---- 柄
    if tier <= 2: grip, wrap = BLACK, hx("#c0c0c8")
    elif tier == 3: grip, wrap = AZ, hx("#ffffff")
    elif tier == 4: grip, wrap = BLACK, deep if elem != "none" else hx("#e02a20")
    elif tier == 5: grip, wrap = BLACK, acc
    elif tier == 6: grip, wrap = BLACK if gou else AZ, acc
    else: grip, wrap = NIGHT, GOLD[1]
    n = 5 if gou else 4
    for i in range(n):
        x, y = cx - 3 - i * 2.4, cy + 3 + i * 2.4
        a.ball(x, y, 2.1, *grip)
        a.poly([(x, y - 1.6), (x + 1.4, y), (x, y + 1.6), (x - 1.4, y)], wrap)
    ex, ey = cx - 3 - n * 2.4 + 1, cy + 3 + n * 2.4 - 1
    a.ball(ex, ey, 2.0, *(GOLD if tier >= 3 else BLACK))

    tsuba(a, tier, cx, cy, gou, acc, deep)
    return a.finish(glow=(36, 26, 20, acc) if tier == 7 else None)


def tsuba(a, tier, cx, cy, gou, acc, deep):
    r = 4.8 if gou else 4.0
    if tier <= 2:
        a.ball(cx, cy, r, *BLACK); a.ring(cx, cy, r - 1.0, 0.8, BLACK[2])
    elif tier == 3:   # 花形
        for ang in (45, 135, 225, 315):
            a.ball(cx + math.cos(math.radians(ang)) * r * 0.45, cy + math.sin(math.radians(ang)) * r * 0.45, r * 0.62, *GOLD)
        a.ball(cx, cy, r * 0.45, *GOLD)
    elif tier == 4:   # 金のふちの黒い鍔
        a.ball(cx, cy, r + 0.6, *GOLD)
        a.ball(cx, cy, r - 0.6, *NETH)
        a.ring(cx, cy, r - 0.6, 0.6, GOLD[2])
    elif tier == 5:   # 星形の鍔と属性の玉
        a.star(cx, cy, r + 1.4, r * 0.75, 8, END[1], rot=22.5)
        a.ball(cx, cy, r * 0.75, *END)
        a.ball(cx, cy, 1.6, deep, acc, hx("#ffffff"))
    elif tier == 6:   # 月の鍔
        a.ball(cx, cy, r + 0.6, *MOON)
        a.arc(cx, cy, r + 2.2, 150, 300, 1.2, hx("#eef4ff"))
        a.ring(cx, cy, r - 0.4, 0.6, hx("#ffffff"))
        a.ball(cx, cy, 2.0, deep, acc, hx("#ffffff"))
    else:             # 大きな飾り鍔
        a.star(cx, cy, r + 2.6, r * 0.9, 8, GOLD[0], rot=22.5)
        a.star(cx, cy, r + 1.8, r * 0.8, 8, GOLD[1], rot=22.5)
        a.ball(cx, cy, r * 0.7, *NIGHT)
        a.ball(cx, cy, 2.3, deep, acc, hx("#ffffff"))


def motif_back(a, elem, tier, back, acc, deep, ph=0.0):
    """刃の背の側にはみ出す模様"""
    B = (0.7071, 0.7071)
    big = 1.0 if tier == 5 else 1.4 if tier == 6 else 1.8
    idx = (8, 14, 20, 26) if tier >= 6 else (10, 18, 25)
    for n_, i in enumerate(idx):
        x, y = back[i]
        wob = 0.6 + 0.75 * (0.5 + 0.5 * math.sin(TAU * (ph + n_ * 0.31)))   # ゆらめき
        if elem == "fire":
            h = 3.2 * big * wob
            a.poly([(x - 1.2, y + 0.8), (x + B[0] * h + 1.2, y + B[1] * h - 1.6), (x + 1.4, y - 0.6)], deep)
            a.poly([(x - 0.4, y + 0.4), (x + B[0] * h * 0.7 + 0.6, y + B[1] * h * 0.7 - 0.8), (x + 0.8, y - 0.2)], acc)
        elif elem == "ice":
            h = 2.4 * big
            a.poly([(x - 0.9, y), (x + B[0] * h, y + B[1] * h), (x + 0.9, y - 0.2), (x, y - 0.9)], hx("#9ad8ff"))
            a.poly([(x - 0.3, y), (x + B[0] * h * 0.7, y + B[1] * h * 0.7), (x + 0.3, y - 0.2)], hx("#ffffff"))
            if int(ph * FRAMES + n_ * 3) % FRAMES in (0, 1):   # 結晶がきらっ
                a.star(x + B[0] * h, y + B[1] * h, 1.4, 0.4, 4, hx("#ffffff"), rot=0)
        elif elem == "earth":
            s = 1.3 * big * (0.9 + 0.2 * (0.5 + 0.5 * math.sin(TAU * (ph + n_ * 0.4))))
            a.poly([(x - s, y), (x, y - s * 0.6), (x + s * 1.2, y + s * 0.6), (x + s * 0.2, y + s * 1.4)], deep)
            a.poly([(x - s * 0.5, y), (x, y - s * 0.3), (x + s * 0.5, y + s * 0.4)], acc)
        elif elem == "light":
            h = 3.0 * big * wob
            a.d.line([a.P(x, y), a.P(x + B[0] * h, y + B[1] * h)], fill=acc + (255,), width=int(0.9 * 8))
            a.star(x + B[0] * h, y + B[1] * h, 1.0 * big, 0.35, 4, hx("#ffffff"), rot=0)
        elif elem == "dark":
            sway = 0.9 * math.sin(TAU * (ph + n_ * 0.25))
            x, y = x + sway * 0.7071, y - sway * 0.7071
            h = 2.8 * big * wob
            a.poly([(x - 1, y + 0.6), (x + B[0] * h - 0.8, y + B[1] * h + 0.6), (x + B[0] * h * 0.5 + 1.2, y + B[1] * h * 0.5 - 0.2), (x + 1.2, y - 0.4)], deep)
        elif elem == "kiwami":
            h = 2.2 * big * wob
            a.poly([(x - 0.8, y + 0.6), (x + B[0] * h, y + B[1] * h), (x + 0.8, y - 0.6)], hx("#c01818"))
    if elem == "wind":   # 渦がまわる
        rot = ph * 360
        for i in idx[::2]:
            x, y = back[i]
            a.arc(x + 1.2 * big, y + 1.2 * big, 2.2 * big, 300 + rot, 140 + rot, 0.9, acc)
    if elem == "water":   # 波が流れる
        shift = int(ph * 6)
        for i in idx:
            i = min(29, i + shift)
            x, y = back[i]
            a.arc(x + 1.0 * big, y + 1.0 * big, 1.5 * big, 200, 20, 0.8, acc)
    if elem == "thunder" and int(ph * FRAMES) in (0, 1, 4):   # 稲妻がピカッ
        for i in idx[::2]:
            x, y = back[i]
            h = 3.0 * big
            pts = [(x, y), (x + h * 0.5, y + h * 0.2), (x + h * 0.3, y + h * 0.5), (x + h * 0.8, y + h * 0.8)]
            a.d.line([a.P(*p) for p in pts], fill=acc + (255,), width=int(0.9 * 8))


def motif_front(a, elem, tier, back, edge, acc, deep, W, ph=0.0):
    """刃の上の模様"""
    if elem == "water":
        off = int(ph * (6 if tier < 6 else 4)) if tier >= 5 else 0
        for i in range(4 + off, 28, 6 if tier < 6 else 4):
            x, y = edge[i]
            a.arc(x + 0.6, y + 0.6, 1.4, 180, 360, 0.7, hx("#ffffff"))
    elif elem == "thunder" and tier >= 5:
        pts = []
        for k, i in enumerate(range(4, 29, 3)):
            x, y = back[i]
            off = W * (0.3 if k % 2 == 0 else 0.7)
            pts.append((x - 0.7071 * off, y - 0.7071 * off))
        col = hx("#ffffff") if int(ph * FRAMES) in (0, 1, 4) else acc
        a.d.line([a.P(*p) for p in pts], fill=col + (255,), width=int(0.7 * 8))
    elif elem == "fire" and tier == 4:
        for i in (12, 20):
            x, y = back[i]
            a.ball(x - 1, y - 1, 0.8, deep, acc, hx("#ffffff"))
    elif elem in ("light", "ice"):
        for n_, i in enumerate((9, 17, 24)):
            x, y = back[i]
            r = 1.2 * (0.6 + 0.6 * (0.5 + 0.5 * math.sin(TAU * (ph + n_ * 0.33)))) if tier >= 5 else 1.2
            a.star(x - W * 0.5, y - W * 0.5, r, 0.4, 4, hx("#ffffff"), rot=0)


def table():
    out = {"katana_g2": ("none", 2, True), "katana_j2": ("none", 2, False)}
    out.update({"katana_g3_fire": ("fire", 3, True), "katana_g3_mu": ("none", 3, True),
                "katana_j3_water": ("water", 3, False), "katana_j3_mu": ("none", 3, False),
                "katana_g4_fire": ("fire", 4, True), "katana_g4_earth": ("earth", 4, True), "katana_g4_mu": ("none", 4, True),
                "katana_j4_water": ("water", 4, False), "katana_j4_wind": ("wind", 4, False), "katana_j4_mu": ("none", 4, False)})
    for t in (5, 6, 7):
        for e in ("fire", "light", "earth", "dark", "mu", "kiwami"):
            out[f"katana_g{t}_{e}"] = ("none" if e == "mu" else e, t, True)
        for e in ("water", "ice", "wind", "thunder", "mu", "kiwami"):
            out[f"katana_j{t}_{e}"] = ("none" if e == "mu" else e, t, False)
    return out

if __name__ == "__main__":
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    imgs = []
    import json
    for k, (e, t, g) in table().items():
        mc = os.path.join(out, k + ".png.mcmeta")
        if t >= 5:   # 動く絵：8コマを縦に並べる
            frames = [katana(e, t, g, f / FRAMES) for f in range(FRAMES)]
            strip = Image.new("RGBA", (64, 64 * FRAMES), (0, 0, 0, 0))
            for f, fr in enumerate(frames): strip.alpha_composite(fr, (0, 64 * f))
            strip.save(os.path.join(out, k + ".png"))
            with open(mc, "w") as fp: json.dump({"animation": {"frametime": 2}}, fp)
            im = frames[0]
            if "--frames" in sys.argv: imgs.extend(frames); continue
        else:
            im = katana(e, t, g); im.save(os.path.join(out, k + ".png"))
            if os.path.exists(mc): os.remove(mc)
            if "--frames" in sys.argv: continue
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
