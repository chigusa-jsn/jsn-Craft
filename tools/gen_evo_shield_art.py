"""
進化台の大盾（分岐ツリー）の絵。今の大盾と同じ 256×256（ShieldModel に貼る）。
段階が上がるほど、ふちと紋章が豪華になる。
  2段目：鉄のふちと鋲だけ
  3段目：金のふち、属性の紋章（小）
  4段目：ふちに飾り、紋章が大きく
  5段目：四すみの飾り、紋章のまわりに輪
  6段目：月銀のふち、紋章のまわりに光の筋
  7段目：金と宝石のふち、大きな紋章と星
堅は厚いふちと鋲がたくさん、反はふちにとげ（防いだら返す）。
    python3 tools/gen_evo_shield_art.py 出力フォルダ [--preview 出力.png]
"""
import math, os, sys, zlib
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
from gen_staff_art import hx
from gen_shield_art import FW, FH, star_poly, IRON, GOLD, NETH, MOON, NIGHT
from gen_evo_katana_art import table as katana_table

FACE = {   # 盾の面の色（暗・中・明）
    "none": (hx("#4a4a58"), hx("#7a7a8c"), hx("#a8a8b8")),
    "fire": (hx("#5a1008"), hx("#a8301c"), hx("#e06040")),
    "light": (hx("#8a6a20"), hx("#e8d8a0"), hx("#fff8e0")),
    "earth": (hx("#3a2814"), hx("#7a5634"), hx("#a8805a")),
    "dark": (hx("#100818"), hx("#2e1a44"), hx("#5a3a80")),
    "water": (hx("#0c2a50"), hx("#2a6aa8"), hx("#5aa0e0")),
    "ice": (hx("#5a8aa8"), hx("#b8e0f4"), hx("#ffffff")),
    "wind": (hx("#104a34"), hx("#2e8a64"), hx("#6ac8a0")),
    "thunder": (hx("#3a3010"), hx("#6a5a20"), hx("#a89030")),
    "kiwami": (hx("#0e0e14"), hx("#2a2a36"), hx("#4a4a5c")),
}
SYM = {   # 紋章の色（暗・中・明）
    "none": (hx("#5a5a68"), hx("#c8c8d8"), hx("#ffffff")),
    "fire": (hx("#c02810"), hx("#ffa040"), hx("#fff0a0")),
    "light": (hx("#c09020"), hx("#ffe060"), hx("#ffffff")),
    "earth": (hx("#4a3018"), hx("#c09060"), hx("#f0d8b0")),
    "dark": (hx("#6a2aa0"), hx("#c080ff"), hx("#f0d8ff")),
    "water": (hx("#1a4a90"), hx("#80c8ff"), hx("#ffffff")),
    "ice": (hx("#4a8ac0"), hx("#ffffff"), hx("#ffffff")),
    "wind": (hx("#1a7a50"), hx("#a0ffd8"), hx("#ffffff")),
    "thunder": (hx("#c09010"), hx("#fff060"), hx("#ffffff")),
    "kiwami": (hx("#8a1010"), hx("#ff4040"), hx("#ffc0c0")),
}
END = (hx("#2a1240"), hx("#8a4ac0"), hx("#e0b0ff"))


def rim_of(tier):
    return {2: IRON, 3: GOLD, 4: (NETH[0], GOLD[1], GOLD[2]), 5: END, 6: (hx("#7a88b0"), hx("#e8ecff"), hx("#ffffff")), 7: GOLD}[tier]


def emblem(d, K, elem, tier, sym, cx, cy, s):
    """属性の紋章。s は大きさ（1 が基本）"""
    P = lambda x, y: (x * K, y * K)
    c0, c1, c2 = (c + (255,) for c in sym)
    if elem == "fire":   # 炎
        for k, col in ((1.0, c0), (0.72, c1), (0.42, c2)):
            pts = [P(cx - 9 * s * k, cy + 9 * s * k), P(cx - 7 * s * k, cy - 2 * s * k), P(cx - 3 * s * k, cy + 1 * s * k),
                   P(cx - 2 * s * k, cy - 10 * s * k), P(cx + 2 * s * k, cy - 3 * s * k), P(cx + 5 * s * k, cy - 14 * s * k),
                   P(cx + 9 * s * k, cy + 1 * s * k), P(cx + 8 * s * k, cy + 9 * s * k)]
            d.polygon(pts, fill=col)
    elif elem == "light":   # 太陽
        for i in range(12):
            a = math.radians(i * 30)
            r1, r2 = 9 * s, (15 if i % 2 == 0 else 12) * s
            d.polygon([P(cx + math.cos(a - 0.12) * r1, cy + math.sin(a - 0.12) * r1), P(cx + math.cos(a) * r2, cy + math.sin(a) * r2),
                       P(cx + math.cos(a + 0.12) * r1, cy + math.sin(a + 0.12) * r1)], fill=c1)
        d.ellipse([*P(cx - 8 * s, cy - 8 * s), *P(cx + 8 * s, cy + 8 * s)], fill=c0)
        d.ellipse([*P(cx - 6.5 * s, cy - 6.5 * s), *P(cx + 6.5 * s, cy + 6.5 * s)], fill=c1)
        d.ellipse([*P(cx - 4 * s, cy - 5 * s), *P(cx + 1 * s, cy)], fill=c2)
    elif elem == "earth":   # 山
        d.polygon([P(cx - 14 * s, cy + 9 * s), P(cx - 4 * s, cy - 9 * s), P(cx + 2 * s, cy + 1 * s), P(cx + 6 * s, cy - 5 * s), P(cx + 14 * s, cy + 9 * s)], fill=c0)
        d.polygon([P(cx - 10 * s, cy + 9 * s), P(cx - 4 * s, cy - 6 * s), P(cx + 4 * s, cy + 9 * s)], fill=c1)
        d.polygon([P(cx - 6 * s, cy - 2 * s), P(cx - 4 * s, cy - 9 * s), P(cx - 1.5 * s, cy - 2 * s)], fill=c2)
    elif elem == "dark":   # 三日月と目
        d.ellipse([*P(cx - 11 * s, cy - 11 * s), *P(cx + 11 * s, cy + 11 * s)], fill=c1)
        d.ellipse([*P(cx - 6 * s, cy - 13 * s), *P(cx + 15 * s, cy + 8 * s)], fill=FACE["dark"][1] + (255,))
        d.ellipse([*P(cx - 6 * s, cy - 2 * s), *P(cx + 0 * s, cy + 4 * s)], fill=c2)
        d.ellipse([*P(cx - 4.2 * s, cy - 0.2 * s), *P(cx - 1.8 * s, cy + 2.2 * s)], fill=c0)
    elif elem == "water":   # 波
        for k in range(3):
            y = cy - 7 * s + k * 7 * s
            for j in range(3):
                x = cx - 12 * s + j * 8 * s
                d.arc([*P(x, y - 3 * s), *P(x + 8 * s, y + 5 * s)], 180, 360, fill=c1 if k != 1 else c2, width=max(K, int(2.0 * s * K)))
    elif elem == "ice":   # 雪の結晶
        for i in range(6):
            a = math.radians(i * 60 - 90)
            ex, ey = cx + math.cos(a) * 13 * s, cy + math.sin(a) * 13 * s
            d.line([P(cx, cy), P(ex, ey)], fill=c1, width=max(K, int(2.2 * s * K)))
            for t in (0.5, 0.75):
                bx, by = cx + math.cos(a) * 13 * s * t, cy + math.sin(a) * 13 * s * t
                for da in (-0.8, 0.8):
                    d.line([P(bx, by), P(bx + math.cos(a + da) * 4 * s, by + math.sin(a + da) * 4 * s)], fill=c1, width=max(K, int(1.4 * s * K)))
        d.ellipse([*P(cx - 3 * s, cy - 3 * s), *P(cx + 3 * s, cy + 3 * s)], fill=c0)
    elif elem == "wind":   # 渦
        for k, r in enumerate((12, 8.5, 5)):
            d.arc([*P(cx - r * s, cy - r * s), *P(cx + r * s, cy + r * s)], 200 + k * 50, 200 + k * 50 + 250,
                  fill=c1 if k != 1 else c2, width=max(K, int(2.2 * s * K)))
    elif elem == "thunder":   # 稲妻
        pts = [P(cx + 3 * s, cy - 15 * s), P(cx - 7 * s, cy + 2 * s), P(cx - 1 * s, cy + 2 * s), P(cx - 4 * s, cy + 15 * s),
               P(cx + 8 * s, cy - 3 * s), P(cx + 2 * s, cy - 3 * s), P(cx + 7 * s, cy - 15 * s)]
        d.polygon([(x + K, y + K) for x, y in pts], fill=c0)
        d.polygon(pts, fill=c1)
    elif elem == "kiwami":   # 交わる二本の剣と赤い玉
        for sx in (-1, 1):
            d.line([P(cx - 11 * s * sx, cy - 11 * s), P(cx + 9 * s * sx, cy + 9 * s)], fill=hx("#d8d8e0") + (255,), width=max(K, int(2.4 * s * K)))
            d.line([P(cx + 5 * s * sx, cy + 9 * s), P(cx + 9 * s * sx, cy + 5 * s)], fill=GOLD[1] + (255,), width=max(K, int(2.0 * s * K)))
        d.ellipse([*P(cx - 4 * s, cy - 4 * s), *P(cx + 4 * s, cy + 4 * s)], fill=c0)
        d.ellipse([*P(cx - 3 * s, cy - 3 * s), *P(cx + 1.5 * s, cy + 1.5 * s)], fill=c1)
    else:   # 無：十字
        d.rectangle([*P(cx - 2.5 * s, cy - 13 * s), *P(cx + 2.5 * s, cy + 13 * s)], fill=c1)
        d.rectangle([*P(cx - 10 * s, cy - 2.5 * s), *P(cx + 10 * s, cy + 2.5 * s)], fill=c1)
        d.rectangle([*P(cx - 0.8 * s, cy - 12 * s), *P(cx + 0.2 * s, cy + 12 * s)], fill=c2)


def front(elem, tier, gou):
    K = 8
    face, sym, rim = FACE[elem], SYM[elem], rim_of(tier)
    img = Image.new("RGBA", (FW * K, FH * K), face[1] + (255,))
    d = ImageDraw.Draw(img)
    P = lambda x, y: (x * K, y * K)
    # 面の光
    for y in range(0, FH * K, K):
        t = y / (FH * K)
        c = tuple(int(face[1][i] + (face[2][i] - face[1][i]) * max(0, 0.5 - abs(t - 0.3)) * 1.4) for i in range(3))
        d.rectangle([0, y, FW * K, y + K], fill=c + (255,))
    if tier >= 4:   # 面の模様（ななめの帯。半透明の穴にならないよう、別の層に描いて重ねる）
        lay = Image.new("RGBA", img.size, (0, 0, 0, 0))
        ld = ImageDraw.Draw(lay)
        for k in range(-4, 8):
            x0 = k * 10
            ld.polygon([P(x0, 0), P(x0 + 3, 0), P(x0 + 3 + FH * 0.5, FH), P(x0 + FH * 0.5, FH)], fill=face[0] + (60,))
        img.alpha_composite(lay)
        d = ImageDraw.Draw(img)
    # ふち
    w = (5 if gou else 4) * K
    d.rectangle([0, 0, FW * K - 1, FH * K - 1], outline=rim[1] + (255,), width=w)
    d.rectangle([w, w, FW * K - 1 - w, FH * K - 1 - w], outline=rim[0] + (255,), width=K)
    d.line([K, K, FW * K - K, K], fill=rim[2] + (255,), width=K)
    if tier >= 4:   # ふちの飾り（点々）
        for y in range(10, FH - 6, 8):
            for x in (2.5, FW - 2.5):
                d.ellipse([*P(x - 0.8, y - 0.8), *P(x + 0.8, y + 0.8)], fill=rim[2] + (255,))
    # 反：ふちにとげ
    if not gou:
        sp = rim_of(max(tier, 3))
        for y in range(8, FH - 4, 10 if tier < 5 else 7):
            for x, dirx in ((0, -1), (FW, 1)):
                d.polygon([P(x, y - 2), P(x - dirx * 4, y), P(x, y + 2)], fill=sp[2] + (255,))
                d.polygon([P(x, y - 1), P(x - dirx * 3, y), P(x, y + 1)], fill=sp[1] + (255,))
        for x in range(8, FW - 4, 10):
            d.polygon([P(x - 2, FH), P(x, FH - 4), P(x + 2, FH)], fill=sp[2] + (255,))
    # 鋲
    rv = GOLD if tier >= 3 else IRON
    spots = [(7, 7), (FW - 8, 7), (7, FH - 8), (FW - 8, FH - 8)]
    if gou: spots += [(7, FH // 2), (FW - 8, FH // 2), (FW // 2, 7), (FW // 2, FH - 8)]
    if gou and tier >= 4: spots += [(7, FH // 4), (FW - 8, FH // 4), (7, FH * 3 // 4), (FW - 8, FH * 3 // 4)]
    for (x, y) in spots:
        d.ellipse([*P(x - 1.8, y - 1.8), *P(x + 1.8, y + 1.8)], fill=rv[0] + (255,))
        d.ellipse([*P(x - 1.5, y - 1.5), *P(x + 1.3, y + 1.3)], fill=rv[1] + (255,))
        d.ellipse([*P(x - 1.0, y - 1.2), *P(x + 0.1, y - 0.1)], fill=rv[2] + (255,))
    cx, cy = FW / 2, FH * 0.44
    if tier >= 5:   # 四すみの飾り
        for (x, y, sx, sy) in ((9, 11, 1, 1), (FW - 9, 11, -1, 1), (9, FH - 12, 1, -1), (FW - 9, FH - 12, -1, -1)):
            d.polygon([P(x, y), P(x + sx * 7, y), P(x, y + sy * 7)], fill=rim[1] + (255,))
            d.polygon([P(x + sx * 1, y + sy * 1), P(x + sx * 4.5, y + sy * 1), P(x + sx * 1, y + sy * 4.5)], fill=rim[2] + (255,))
    if tier >= 6:   # 光の筋
        for i in range(16):
            a = math.radians(i * 22.5)
            d.line([P(cx + math.cos(a) * 16, cy + math.sin(a) * 16), P(cx + math.cos(a) * (22 if i % 2 == 0 else 19), cy + math.sin(a) * (22 if i % 2 == 0 else 19))],
                   fill=sym[2] + (255,), width=K)
    if tier >= 5:   # 紋章のまわりの輪
        r = 16 if tier < 7 else 17
        d.ellipse([*P(cx - r, cy - r), *P(cx + r, cy + r)], fill=face[0] + (255,), outline=rim[1] + (255,), width=int(1.6 * K))
    if tier >= 3:
        s = {3: 0.7, 4: 0.85, 5: 0.9, 6: 0.95, 7: 1.0}[tier]
        emblem(d, K, elem, tier, sym, cx, cy, s)
    if tier >= 4:   # 紋章の下の宝石
        gy = FH * 0.78
        d.polygon([P(cx, gy - 5), P(cx + 4, gy), P(cx, gy + 5), P(cx - 4, gy)], fill=rim[1] + (255,))
        d.ellipse([*P(cx - 2.4, gy - 2.4), *P(cx + 2.4, gy + 2.4)], fill=sym[0] + (255,))
        d.ellipse([*P(cx - 1.8, gy - 2.0), *P(cx + 1.2, gy + 1.2)], fill=sym[1] + (255,))
    if tier == 7:   # 星
        for (x, y, r) in ((9, 22, 2.6), (FW - 9, 22, 2.6), (cx, FH - 6, 2.2), (cx, 6, 2.2)):
            d.polygon([P(*p) for p in star_poly(x, y, r, r * 0.35, 4, 0)], fill=hx("#fff4c0") + (255,))
    out = img.resize((FW, FH), Image.LANCZOS)
    out.putalpha(255)   # 盾の面に透けるところを作らない
    return out


def texture(elem, tier, gou):
    tex = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    rim = rim_of(tier)
    d = ImageDraw.Draw(tex)
    d.rectangle([0, 0, 103, 91], fill=rim[0] + (255,))   # ふち・側面
    d.rectangle([0, 0, 103, 3], fill=rim[1] + (255,))
    back = FACE[elem][0]
    d.rectangle([56, 4, 103, 91], fill=back + (255,))     # 裏
    for y in range(8, 92, 12): d.line([56, y, 103, y], fill=tuple(max(0, c - 15) for c in back) + (255,), width=2)
    tex.paste(front(elem, tier, gou), (4, 4))             # 表
    d.rectangle([104, 0, 167, 47], fill=hx("#3a2418") + (255,))   # 持ち手
    d.rectangle([104, 0, 167, 3], fill=hx("#6a4428") + (255,))
    return tex


def table():
    return {k.replace("katana_", "tshield_"): v for k, v in katana_table().items()}


if __name__ == "__main__":
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    fronts = []
    for k, (e, t, g) in table().items():
        tex = texture(e, t, g)
        tex.save(os.path.join(out, k + ".png"))
        fronts.append(tex.crop((4, 4, 52, 92)))
    if "--preview" in sys.argv:
        prev = sys.argv[sys.argv.index("--preview") + 1]
        cols = 12
        rows = (len(fronts) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * 100 + 8, rows * 180 + 8), (40, 44, 52, 255))
        for i, f in enumerate(fronts):
            sheet.alpha_composite(f.resize((96, 176), Image.NEAREST), ((i % cols) * 100 + 6, (i // cols) * 180 + 6))
        sheet.save(prev)
    print(len(fronts))
