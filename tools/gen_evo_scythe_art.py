"""
ネクロマンサーの大鎌（分岐ツリー）の絵（64×64）。左下が石突き、右上の柄の先から、左へ大きな三日月の刃が出る。
  剛（大鎌）：長い柄に大きな刃。段階が上がると刃の背にとげ、7段目は刃のうしろに光の輪
  迅（鎖鎌）：短い柄に小ぶりの刃、石突きから鎖と分銅がたれる
  はじまり（錆びた大鎌）：木の柄に、さびた刃
  5段目からは動く絵（刃をきらめきが走り、属性の飾りがゆらめく）
    python3 tools/gen_evo_scythe_art.py 出力フォルダ [--preview 出力.png] [--models モデルのフォルダ]
"""
import math, os, sys, json
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from gen_staff_art import Art, hx, mix, NETH, MOON, GOLD, IRON, NIGHT, WOOD
from gen_evo_katana_art import BLADE, ACCENT, DEEP, BLACK, FRAMES, TAU, table as katana_table
from gen_evo_melee_art import at, shaft_cols, bands, sparkle_flow, aura_col

RUST = ((hx("#4a2414"), hx("#8a4a28"), hx("#c08050")), hx("#e0b080"))
CHAIN = (hx("#3a3a44"), hx("#8a8a98"), hx("#d0d0dc"))


def blade_pts(B0, Lh, R, W, sweep, shrink=0.0):
    """刃の背（外側）と刃（内側）の点。柄の先 u=Lh から、v のマイナス側（左上）へ出て、先が下へ曲がる"""
    cu = Lh - R   # 円の中心（柄の上）
    back, edge = [], []
    n = 24
    for i in range(n + 1):
        t = i / n
        th = math.radians(sweep * t)
        r = R + 0.6 - shrink * (1 - t)
        back.append(at(B0, cu + r * math.cos(th), -r * math.sin(th)))
        w = W * (1 - t) ** 0.8 + 0.4
        r2 = R - w
        edge.append(at(B0, cu + r2 * math.cos(th), -r2 * math.sin(th)))
    return back, edge


def motif(a, elem, tier, back, acc, deep, ph):
    """刃の背の飾り（5段目から）"""
    big = 1.0 if tier == 5 else 1.3 if tier == 6 else 1.6
    for n_, i in enumerate((5, 11, 17)):
        x, y = back[i]
        wob = 0.6 + 0.8 * (0.5 + 0.5 * math.sin(TAU * (ph + n_ * 0.31)))
        if elem in ("fire", "dark"):   # 鬼火・魂の火がゆらめく
            h = 3.2 * big * wob
            a.poly([(x - 1.3, y + 0.4), (x + 0.2, y - h - 1), (x + 1.3, y + 0.2)], deep)
            a.poly([(x - 0.6, y + 0.2), (x + 0.2, y - h * 0.65), (x + 0.7, y + 0.1)], acc)
        elif elem in ("ice", "light"):
            r = 1.3 * big * (0.7 + 0.5 * (0.5 + 0.5 * math.sin(TAU * (ph + n_ * 0.33))))
            a.star(x, y - 1.6 * big, r, 0.4, 4, hx("#ffffff") if elem == "ice" else acc, rot=0)
        elif elem == "earth":
            s = 1.3 * big
            a.poly([(x - s, y), (x, y - s * 1.6), (x + s, y), (x, y + s * 0.5)], deep)
            a.poly([(x - s * 0.5, y), (x, y - s), (x + s * 0.4, y)], acc)
        elif elem == "water":
            a.arc(x, y - 1.2 * big, 1.6 * big, 180 + ph * 360, 360 + ph * 360, 0.8, acc)
        elif elem == "wind":
            a.arc(x, y - 1.5 * big, 1.8 * big, 300 + ph * 360, 140 + ph * 360, 0.9, acc)
        elif elem == "thunder":
            if int(ph * FRAMES + n_) % FRAMES in (0, 1, 4):
                h = 3.0 * big
                pts = [(x, y), (x + h * 0.3, y - h * 0.4), (x - h * 0.1, y - h * 0.55), (x + h * 0.25, y - h)]
                a.d.line([a.P(*p) for p in pts], fill=acc + (255,), width=int(0.9 * 8))
        elif elem == "kiwami":
            h = 2.4 * big * wob
            a.poly([(x - 0.8, y + 0.2), (x, y - h), (x + 0.8, y + 0.2)], hx("#c01818"))


def scythe(elem, tier, gou, ph=0.0, start=False):
    a = Art()
    blade, hamon = RUST if start else BLADE[elem]
    acc, deep = ACCENT[elem], DEEP[elem]
    B0 = (7, 59) if gou else (12, 54)
    Lh = 52 if gou else 40
    R = (19.0 + 0.4 * tier) if gou else (12.5 + 0.3 * tier)
    W = 6.2 if gou else 4.4
    sweep = 118 if gou else 125
    if start:
        R, W = 17.5, 5.4

    back, edge = blade_pts(B0, Lh, R, W, sweep)
    # うしろ：7段目の光の輪
    if tier == 7:
        ob, oe = blade_pts(B0, Lh, R + 1.8, W + 3.4, sweep + 6)
        a.poly(ob + oe[::-1], aura_col(deep, acc, ph))
    if tier >= 5 and not start:
        motif(a, elem, tier, back, acc, deep, ph)

    # 迅：鎖と分銅（石突きからたれる）
    if not gou and not start:
        x0, y0 = B0
        for k in range(5):
            sway = 0.8 * math.sin(TAU * ph + k * 0.6) if tier >= 5 else 0
            a.ring(x0 - 1.5 - k * 0.9 + sway, y0 + 1.5 + k * 1.6, 0.9, 0.55, CHAIN[1])
        wx, wy = x0 - 6.5 + (0.8 * math.sin(TAU * ph + 3) if tier >= 5 else 0), y0 + 9.2
        a.ball(wx, wy, 1.9, *(GOLD if tier >= 4 else IRON))

    # 柄
    top = at(B0, Lh + 3)
    sc = WOOD if start else shaft_cols(tier, gou)
    a.shaft(*B0, *top, 2.9 if gou else 2.6, *sc)
    if not start:
        bands(a, B0, at(B0, Lh - 4), tier, GOLD if tier != 6 else MOON)
        a.ball(*B0, 2.0, *(GOLD if tier >= 3 else IRON))
    # 剛：持ち手（柄の途中の横木）
    if gou:
        g0, g1 = at(B0, Lh * 0.45, -2.2), at(B0, Lh * 0.45, 2.2)
        a.shaft(*g0, *g1, 1.7, *(sc if tier < 3 else (GOLD if tier != 6 else MOON)))

    # 刃の背のとげ（剛の4段目から）
    if gou and tier >= 4 and not start:
        for i in (7, 13):
            x, y = back[i]
            a.poly([(x - 1.2, y + 0.6), (x - 0.4, y - 3.0 - tier * 0.25), (x + 1.2, y + 0.4)], blade[0])

    # 刃
    a.poly([(x + 0.7, y + 0.7) for x, y in back + edge[::-1]], blade[0])
    a.poly(back + edge[::-1], blade[1])
    _, mid = blade_pts(B0, Lh, R, W * 0.45, sweep)
    a.poly(back[:20] + mid[:20][::-1], mix(blade[0], blade[1], 0.55) if tier >= 4 else blade[1])
    _, e2 = blade_pts(B0, Lh, R, W * 0.78, sweep)
    edge_col = blade[2] if start or tier < 4 or elem in ("none", "ice", "light") else acc
    a.poly(edge + e2[::-1], edge_col)
    if start:   # さびの点
        for i in (4, 9, 15):
            x, y = mid[i]
            r0 = RUST[0][0]; a.ball(x, y, 0.8, r0, r0, RUST[0][1])
    if tier >= 5 and not start:
        sparkle_flow(a, e2[2:22], ph, tier == 7)

    # 刃の付け根
    cx, cy = at(B0, Lh)
    col = IRON if tier <= 2 or start else GOLD if tier != 6 else MOON
    a.ball(cx, cy, 2.5 if gou else 2.1, *col)
    if tier >= 3 and not start and elem != "none":
        a.ball(cx, cy, 1.4, deep, acc, hx("#ffffff"))
    if tier == 7:
        a.star(cx, cy, 4.0, 1.5, 6, GOLD[1])
        a.ball(cx, cy, 1.6, deep, acc, hx("#ffffff"))
    return a.finish(glow=(int(cx) - 6, int(cy) + 2, 18, acc) if tier == 7 else None)


def table():
    out = {"rusty_scythe": ("none", 1, True, True)}
    for k, (e, t, g) in katana_table().items():
        out["jscythe_" + k[len("katana_"):]] = (e, t, g, False)
    return out


MODEL = {"parent": "minecraft:item/handheld", "textures": {"layer0": None}}

if __name__ == "__main__":
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    models = sys.argv[sys.argv.index("--models") + 1] if "--models" in sys.argv else None
    imgs = []
    for k, (e, t, g, st) in table().items():
        mc = os.path.join(out, k + ".png.mcmeta")
        if t >= 5:
            frames = [scythe(e, t, g, f / FRAMES, st) for f in range(FRAMES)]
            strip = Image.new("RGBA", (64, 64 * FRAMES), (0, 0, 0, 0))
            for f, fr in enumerate(frames): strip.alpha_composite(fr, (0, 64 * f))
            strip.save(os.path.join(out, k + ".png"))
            with open(mc, "w") as fp: json.dump({"animation": {"frametime": 2}}, fp)
            imgs.append(frames[0])
        else:
            im = scythe(e, t, g, 0.0, st)
            im.save(os.path.join(out, k + ".png"))
            if os.path.exists(mc): os.remove(mc)
            imgs.append(im)
        if models:
            m = json.loads(json.dumps(MODEL))
            m["textures"]["layer0"] = "jsn_craft:item/weapon/" + k
            with open(os.path.join(models, k + ".json"), "w") as fp: json.dump(m, fp, indent=2)
    if "--preview" in sys.argv:
        prev = sys.argv[sys.argv.index("--preview") + 1]
        cols = 13
        rows = (len(imgs) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * 100 + 4, rows * 100 + 4), (40, 44, 52, 255))
        for i, im in enumerate(imgs):
            sheet.alpha_composite(im.resize((96, 96), Image.NEAREST), ((i % cols) * 100 + 4, (i // cols) * 100 + 4))
        sheet.save(prev)
    print(len(imgs))
