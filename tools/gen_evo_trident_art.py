"""
進化台の三叉槍（分岐ツリー、4〜7段目）の絵（64×64）。左下が石突き、右上が穂先。
  4段目：怒涛（剛）は太い刃、潮騒（迅）は細く長い真ん中の刃
  5段目：属性の色の刃と、穂先のまわりの模様（動く）
  6段目：模様が大きくなり、口金に宝玉、刃先が光る
  7段目：冠のような飾りと光のオーラ
    python3 tools/gen_evo_trident_art.py 出力フォルダ [--preview 出力.png]
"""
import math, os, sys, json
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from gen_staff_art import Art, hx, mix, NETH, MOON, GOLD, NIGHT
from gen_spear_art import at, AQUA_SHAFT, SEA
from gen_evo_katana_art import BLADE, ACCENT, DEEP, END, FRAMES, TAU, motif_back

U = (0.7071, -0.7071)


def trident(elem, tier, gou, ph=0.0):
    a = Art()
    head = SEA if tier == 4 else BLADE[elem][0]
    edge = hx("#e0fbff") if tier == 4 else BLADE[elem][1]
    acc, deep = ACCENT[elem], DEEP[elem]
    shaft = AQUA_SHAFT if tier == 4 else NETH if tier == 5 else MOON if tier == 6 else NIGHT
    collar = GOLD if tier != 6 else MOON
    s0, s1 = (6, 58), (40, 24)
    base = s1
    pw = 1.8 if gou else 1.2          # 刃の太さ
    side_v = 8.0 if gou else 6.5      # 横の刃の位置
    lens = (13, 18, 13) if gou else (11, 21, 11)

    # 後ろ：オーラと模様
    if tier == 7:
        dn = mix(deep, acc, 0.5 + 0.5 * math.sin(TAU * ph))
        for v, L in ((-side_v, lens[0]), (0, lens[1]), (side_v, lens[2])):   # 刃のまわりだけ光る
            g = pw + 1.3
            a.poly([at(base, 1, v - g), at(base, L, v - g), at(base, L + 6, v), at(base, L, v + g), at(base, 1, v + g)], dn)
        a.poly([at(base, -0.5, -side_v - 2.3), at(base, 5, -side_v - 2.3), at(base, 5, side_v + 2.3), at(base, -0.5, side_v + 2.3)], dn)
    if tier >= 5:
        line = [at(base, -14 + i * 0.9, side_v * 0.25) for i in range(31)]
        motif_back(a, elem, tier, line, acc, deep, ph)

    a.shaft(*s0, *s1, 3.2, *shaft)
    for t in ((0.2,) if tier == 5 else (0.15, 0.3) if tier == 6 else (0.12, 0.24, 0.36) if tier == 7 else ()):
        x, y = s0[0] + (s1[0] - s0[0]) * t, s0[1] + (s1[1] - s0[1]) * t
        a.shaft(x - 1.3, y + 1.3, x + 1.3, y - 1.3, 4.4, *collar)

    # 横の棒（三叉の根元）
    a.poly([at(base, 1, -side_v - 1), at(base, 3.5, -side_v - 1), at(base, 3.5, side_v + 1), at(base, 1, side_v + 1)], head[1])
    a.poly([at(base, 1, -side_v - 1), at(base, 1.8, -side_v - 1), at(base, 1.8, side_v + 1), at(base, 1, side_v + 1)], head[2])
    # 3本の刃
    for v, L in ((-side_v, lens[0]), (0, lens[1]), (side_v, lens[2])):
        prong = [at(base, 3, v - pw), at(base, L, v - pw * 0.85), at(base, L + 4, v), at(base, L, v + pw * 0.85), at(base, 3, v + pw)]
        a.poly([(x + 0.7, y + 0.7) for x, y in prong], head[0])
        a.poly(prong, head[1])
        a.poly([at(base, L, v - pw * 0.85), at(base, L + 4, v), at(base, L, v)], edge)
        a.d.line([a.P(*at(base, 4, v)), a.P(*at(base, L - 1, v))], fill=head[2] + (255,), width=int(0.6 * 8))
        if gou:   # かえし
            a.poly([at(base, L - 1, v + pw), at(base, L + 1.5, v + pw + 2.2), at(base, L + 1, v + 0.2)], head[1])
        if tier >= 6:   # 刃先の光
            r0 = (2.2 if tier == 7 else 1.6) * (0.7 + 0.45 * (0.5 + 0.5 * math.sin(TAU * (ph * 2 + v * 0.05))))
            x, y = at(base, L + 2, v)
            a.star(x, y, r0, 0.5, 4, hx("#ffffff"), rot=0)
    if tier >= 5:   # 真ん中の刃に属性の筋
        a.d.line([a.P(*at(base, 5, 0)), a.P(*at(base, lens[1] - 2, 0))], fill=acc + (255,), width=int(0.6 * 8))
        k = int(ph * 24) - 2   # 流れる光
        if 0 <= k <= lens[1] - 4:
            x, y = at(base, 4 + k, 0)
            a.star(x, y, 1.3, 0.4, 4, hx("#ffffff"), rot=0)
    if tier == 7:   # 冠
        for v in (-side_v * 0.55, side_v * 0.55):
            a.poly([at(base, 2, v - 1.5), at(base, 7, v), at(base, 2, v + 1.5)], GOLD[1])
        x, y = at(base, 2)
        a.star(x, y, 3.4, 1.4, 6, GOLD[1])
    # 口金と石突き
    a.shaft(*at(base, -2.5), *at(base, 1.5), 4.8, *collar)
    if tier >= 6:
        x, y = at(base, -0.5)
        a.ball(x, y, 1.9, deep, acc, hx("#ffffff"))
    elif tier == 5:
        x, y = at(base, -0.5)
        a.ball(x, y, 1.5, *END)
    a.ball(*s0, 2.2, *collar)
    return a.finish(glow=(52, 12, 14, acc) if tier == 7 else None)


def table():
    out = {"trident_g4": ("water", 4, True), "trident_j4": ("water", 4, False)}
    for t in (5, 6, 7):
        out[f"trident_g{t}_water"] = ("water", t, True)
        out[f"trident_g{t}_thunder"] = ("thunder", t, True)
        out[f"trident_j{t}_ice"] = ("ice", t, False)
        if t == 5:
            out["trident_j5_mu"] = ("none", 5, False)
        else:
            out[f"trident_j{t}_mu"] = ("none", t, False)
            out[f"trident_j{t}_kiwami"] = ("kiwami", t, False)
    return out


if __name__ == "__main__":
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    imgs = []
    for k, (e, t, g) in table().items():
        mc = os.path.join(out, k + ".png.mcmeta")
        if t >= 5:
            frames = [trident(e, t, g, f / FRAMES) for f in range(FRAMES)]
            strip = Image.new("RGBA", (64, 64 * FRAMES), (0, 0, 0, 0))
            for f, fr in enumerate(frames): strip.alpha_composite(fr, (0, 64 * f))
            strip.save(os.path.join(out, k + ".png"))
            with open(mc, "w") as fp: json.dump({"animation": {"frametime": 2}}, fp)
            imgs.append(frames[0])
        else:
            im = trident(e, t, g); im.save(os.path.join(out, k + ".png"))
            if os.path.exists(mc): os.remove(mc)
            imgs.append(im)
    if "--preview" in sys.argv:
        prev = sys.argv[sys.argv.index("--preview") + 1]
        cols = 8
        rows = (len(imgs) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * 140 + 4, rows * 140 + 4), (40, 44, 52, 255))
        for i, im in enumerate(imgs):
            sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), ((i % cols) * 140 + 6, (i // cols) * 140 + 6))
        sheet.save(prev)
    print(len(imgs))
