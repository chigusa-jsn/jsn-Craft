"""
進化台の刀（分岐ツリー）の絵（64×64）を作る。
剛（野太刀）は長く太い刃、迅（小太刀）は短く細い刃。刃の色が属性、鍔と柄が段階。
    python3 tools/gen_evo_katana_art.py 出力フォルダ [--preview 出力.png]
"""
import math, os, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from gen_staff_art import Art, hx, NETH, MOON, GOLD, IRON, NIGHT

def katana(blade, hamon, tsuba, grip, wrap, gou, deco=None, glow=None):
    a = Art()
    if gou:   # 野太刀：長くて太い
        bx, by, L, W, bend_k = 20, 44, 42, 4.4, 2.6
    else:     # 小太刀：短くて細い
        bx, by, L, W, bend_k = 22, 42, 32, 3.0, 1.6
    def spine(t):
        x = bx + L * t
        y = by - L * 0.93 * t
        bend = bend_k * math.sin(math.pi * t)
        return (x - bend * 0.7071, y - bend * 0.7071)
    N = (-0.7071, -0.7071)
    back = [spine(i / 30) for i in range(31)]
    edge = [(x + N[0] * W * (1 - 0.6 * (i / 30) ** 3), y + N[1] * W * (1 - 0.6 * (i / 30) ** 3)) for i, (x, y) in enumerate(back)]
    tip = (back[-1][0] + 1.5, back[-1][1] - 1.5)
    body = back + [tip] + edge[::-1]
    a.poly([(x + 0.8, y + 0.8) for x, y in body], blade[0])
    a.poly(body, blade[1])
    ham = []
    for i in range(31):
        t = i / 30
        x, y = back[i]
        w = W * (0.42 + 0.14 * math.sin(t * 36)) * (1 - 0.6 * t ** 3)
        ham.append((x + N[0] * w, y + N[1] * w))
    a.poly(edge + ham[::-1], hamon)
    a.d.line([a.P(*p) for p in back], fill=blade[2] + (255,), width=int(0.6 * 8))
    cx, cy = bx - 1, by + 1
    a.ball(cx, cy, 4.8 if gou else 4.0, *tsuba)
    a.ring(cx, cy, 3.8 if gou else 3.0, 0.8, tsuba[2])
    n = 5 if gou else 4
    for i in range(n):
        x, y = cx - 3 - i * 2.4, cy + 3 + i * 2.4
        a.ball(x, y, 2.1, *grip)
        a.poly([(x, y - 1.6), (x + 1.4, y), (x, y + 1.6), (x - 1.4, y)], wrap)
    ex, ey = cx - 3 - n * 2.4 + 1, cy + 3 + n * 2.4 - 1
    a.ball(ex, ey, 2.0, *tsuba)
    if deco: deco(a, back)
    return a.finish(glow=glow)

# 刃の色（影・本体・光）と刃文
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
BLACK = (hx("#1a1a22"), hx("#3a3a48"), hx("#5a5a6a"))
AZ = (hx("#1a3a7a"), hx("#3a7ae0"), hx("#a0d0ff"))
END = (hx("#2a1240"), hx("#8a4ac0"), hx("#e0b0ff"))
RED = (hx("#5a0a0a"), hx("#b02020"), hx("#ff8080"))
# 段階ごとの鍔・柄・柄巻き
TIER = {
    2: (BLACK, BLACK, hx("#c0c0c8")),
    3: (GOLD, AZ, hx("#ffffff")),
    4: (GOLD, BLACK, hx("#e02a20")),
    5: (END, BLACK, hx("#d0a0ff")),
    6: (MOON, AZ, hx("#eef4ff")),
    7: (GOLD, NIGHT, GOLD[1]),
}

def sparkles(elem, tier):
    col = ACCENT[elem]
    def deco(a, back):
        if tier >= 5:
            for t in (0.3, 0.55, 0.8):
                x, y = back[int(t * 30)]
                a.star(x - 2.2, y - 2.2, 1.3, 0.45, 4, col, rot=0)
        if tier >= 6 and elem != "none":
            x, y = back[-1]
            a.star(x + 3, y + 6, 1.8, 0.6, 4, col, rot=0)
        if tier == 6:
            a.arc(18, 46, 6.5, 200, 340, 1.0, hx("#eef4ff"))
    return deco

def make(elem, tier, gou):
    blade, hamon = BLADE[elem]
    tsuba, grip, wrap = TIER[tier]
    glow = (36, 26, 20, ACCENT[elem]) if tier == 7 else None
    return katana(blade, hamon, tsuba, grip, wrap, gou, deco=sparkles(elem, tier), glow=glow)

# id → (属性, 段階, 剛か)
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
    for k, (e, t, g) in table().items():
        im = make(e, t, g); im.save(os.path.join(out, k + ".png")); imgs.append(im)
    if "--preview" in sys.argv:
        prev = sys.argv[sys.argv.index("--preview") + 1]
        cols = 12
        rows = (len(imgs) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * 100 + 4, rows * 100 + 4), (40, 44, 52, 255))
        for i, im in enumerate(imgs):
            sheet.alpha_composite(im.resize((96, 96), Image.NEAREST), ((i % cols) * 100 + 4, (i // cols) * 100 + 4))
        sheet.save(prev)
    print(len(imgs))
