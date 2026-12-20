"""
進化台の大斧・槍・短剣（分岐ツリー）の絵（64×64）。段階が上がるほど飾りが増え、5段目からは動く絵。
  大斧：剛（戦斧）は大きな三日月の刃と背のとげ、7段目は両刃。迅（手斧）は小ぶりで速そうな刃
  槍：剛（十文字槍）は横に刃が出る穂先、迅（短槍）は細く鋭い穂先。7段目は1本ずつ目印の飾り
       朱雀＝炎の羽、玄武＝亀甲の模様と蛇、青龍＝龍のうろこ、白虎＝虎のしま、麒麟＝稲妻のたてがみ、
       天沼矛＝しずくと宝玉、天逆鉾＝逆向きの鍔、御手杵＝太く長い穂先、日本号＝金の龍の彫り、
       蜻蛉切＝穂先のトンボ、人間無骨＝赤い十字の刃、垂氷＝つらら
  短剣：剛（山刀）は幅広の片刃、迅（苦無）は木の葉形の刃と輪の柄頭
    python3 tools/gen_evo_melee_art.py 出力フォルダ [--preview 出力.png]
"""
import math, os, sys, json
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from gen_staff_art import Art, hx, mix, NETH, MOON, GOLD, IRON, NIGHT, WOOD
from gen_evo_katana_art import BLADE, ACCENT, DEEP, BLACK, AZ, END, FRAMES, TAU, motif_back, table as katana_table

U = (0.7071, -0.7071)   # 右上
Pp = (0.7071, 0.7071)   # 右下（直角）


def at(o, u, v=0.0):
    return (o[0] + U[0] * u + Pp[0] * v, o[1] + U[1] * u + Pp[1] * v)


def shaft_cols(tier, gou):
    if tier == 2: return WOOD
    if tier == 3: return AZ if not gou else (hx("#3a2414"), hx("#6a4428"), hx("#8a6038"))
    if tier == 4: return NETH
    if tier == 5: return BLACK
    if tier == 6: return MOON
    return NIGHT


def bands(a, s0, s1, tier, col=GOLD):
    ts = {3: (0.3,), 4: (0.2, 0.45), 5: (0.15, 0.3, 0.6), 6: (0.12, 0.24, 0.5), 7: (0.1, 0.2, 0.3, 0.55)}.get(tier, ())
    for t in ts:
        x, y = s0[0] + (s1[0] - s0[0]) * t, s0[1] + (s1[1] - s0[1]) * t
        a.shaft(x - 1.2, y + 1.2, x + 1.2, y - 1.2, 4.2, *col)


def sparkle_flow(a, pts, ph, big=False):
    k = int(ph * (len(pts) + 4)) - 2
    if 0 <= k < len(pts):
        x, y = pts[k]
        a.star(x, y, 1.8 if big else 1.4, 0.45, 4, hx("#ffffff"), rot=0)


def aura_col(deep, acc, ph):
    return mix(deep, acc, 0.5 + 0.5 * math.sin(TAU * ph))


# ================= 大斧 =================

def axe(elem, tier, gou, ph=0.0):
    a = Art()
    blade, hamon = BLADE[elem]
    acc, deep = ACCENT[elem], DEEP[elem]
    B0 = (7, 59) if gou else (9, 57)
    Lh = 50 if gou else 44
    uc = Lh - (11 if gou else 8)
    hw, D = (13.5, 15.0) if gou else (9.0, 11.0)
    if tier == 7 and gou: hw, D = 12.5, 13.5
    N = 30

    def crescent(sign, hw, D, shrink=0.0):
        outer = []
        for i in range(N + 1):
            t = math.radians(-78 + 156 * i / N)
            u = uc + hw * math.sin(t) * (1.3 if t < 0 else 1.0)   # 下の角を長く（ひげの形）
            v = sign * (2 + (D - shrink) * (0.45 + 0.55 * math.cos(t)) * (1.08 if t < 0 else 1.0))
            outer.append(at(B0, u, v))
        inner = [at(B0, uc + hw * 0.42, sign * 2), at(B0, uc - hw * 0.42, sign * 2)]
        return outer, inner

    outer, inner = crescent(1, hw, D)
    # 後ろ：オーラと模様
    if tier == 7:
        o2, i2 = crescent(1, hw + 1.6, D + 1.8)
        a.poly(o2 + i2, aura_col(deep, acc, ph))
        if gou:
            o3, i3 = crescent(-1, hw * 0.8 + 1.4, D * 0.75 + 1.6)
            a.poly(o3 + i3, aura_col(deep, acc, ph))
    if tier >= 5:
        motif_back(a, elem, tier, outer, acc, deep, ph)

    # 柄
    s1 = at(B0, Lh)
    sc = shaft_cols(tier, gou)
    a.shaft(*B0, *s1, 3.2 if gou else 2.8, *sc)
    bands(a, B0, at(B0, uc - hw * 0.5), tier, GOLD if tier != 6 else MOON)
    a.ball(*B0, 2.3, *(GOLD if tier >= 3 else IRON))

    # 背のとげ・両刃
    if gou and tier >= 3 and not (tier == 7):
        sp = [at(B0, uc - 3, -1.5), at(B0, uc, -7 - tier * 0.5), at(B0, uc + 3, -1.5)]
        a.poly([(x + 0.6, y + 0.6) for x, y in sp], blade[0]); a.poly(sp, blade[1])
    if gou and tier == 7:   # 両刃
        o3, i3 = crescent(-1, hw * 0.8, D * 0.75)
        a.poly([(x + 0.7, y + 0.7) for x, y in o3 + i3], blade[0]); a.poly(o3 + i3, blade[1])
        e3, _ = crescent(-1, hw * 0.8, D * 0.75, shrink=1.6)
        a.poly(o3 + e3[::-1], blade[2])
    if not gou and tier >= 4:   # 手斧：背に小さな鉤
        hk = [at(B0, uc - 1, -1.5), at(B0, uc - 3.5, -5), at(B0, uc + 1.5, -2.5)]
        a.poly(hk, blade[1])

    # 刃
    a.poly([(x + 0.8, y + 0.8) for x, y in outer + inner], blade[0])
    a.poly(outer + inner, blade[1])
    mid_o, _ = crescent(1, hw * 0.78, D * 0.62)   # 面の濃い帯
    a.poly(mid_o + inner, blade[0] if tier >= 6 else mix(blade[0], blade[1], 0.55))
    a.poly(crescent(1, hw * 0.72, D * 0.56)[0] + inner, blade[1])
    edge_in, _ = crescent(1, hw, D, shrink=2.2 if gou else 1.6)
    a.poly(outer + edge_in[::-1], blade[2] if tier < 4 or elem in ("none", "ice", "light") else acc)
    if tier >= 3:   # 刃の穴・彫り
        cx, cy = at(B0, uc, 2 + D * 0.42)
        if tier >= 4 and elem != "none":
            a.ball(cx, cy, 1.9 if gou else 1.3, deep, acc, hx("#ffffff"))
        else:
            a.ball(cx, cy, 1.5 if gou else 1.1, *(GOLD if tier >= 3 else IRON))
    if tier >= 5:
        sparkle_flow(a, [at(B0, uc + hw * math.sin(math.radians(-70 + 140 * i / 12)), 2 + (D - 1.2) * (0.5 + 0.5 * math.cos(math.radians(-70 + 140 * i / 12))))
                         for i in range(13)], ph, tier == 7)
    # 頭のとげ・口金
    if tier >= 4:
        top = [at(B0, Lh - 1, -1.4), at(B0, Lh + (6 if gou else 4), 0), at(B0, Lh - 1, 1.4)]
        a.poly(top, (GOLD if tier in (5, 7) else IRON)[1])
    cx, cy = at(B0, uc)
    col = IRON if tier <= 2 else GOLD if tier != 6 else MOON
    a.ball(cx, cy, 2.4 if gou else 2.0, *col)
    if tier >= 6:
        a.ball(cx, cy, 1.4, deep, acc, hx("#ffffff"))
    if tier == 7:
        a.star(cx, cy, 4.2, 1.6, 6, GOLD[1])
        a.ball(cx, cy, 1.6, deep, acc, hx("#ffffff"))
    return a.finish(glow=(int(cx) + 6, int(cy) + 4, 18, acc) if tier == 7 else None)


# ================= 槍 =================

def spear(elem, tier, gou, ph=0.0, sig=None):
    a = Art()
    blade, hamon = BLADE[elem]
    acc, deep = ACCENT[elem], DEEP[elem]
    s0, s1 = (6, 58), (42, 22)
    base = s1
    L = 19 if gou else 21
    W = 4.6 if gou else 3.2
    if sig == "otegine":
        L, W = 22, 4.2
    sc = shaft_cols(tier, gou)

    def leaf(L, W, grow=0.0):
        return [at(base, 0 - grow, 1.8 + grow), at(base, L * 0.38, W + grow), at(base, L + 1.8 * grow, 0),
                at(base, L * 0.38, -W - grow), at(base, 0 - grow, -1.8 - grow)]

    # 後ろ
    if tier == 7:
        a.poly(leaf(L, W, 1.6), aura_col(deep, acc, ph))
    if tier >= 5:
        line = [at(base, -26 + i * 0.85, 1.6) for i in range(31)]
        motif_back(a, elem, tier, line, acc, deep, ph)
    if sig == "suzaku":   # 炎の羽
        for k, (u, v, s) in enumerate(((-3, 4, 1), (-7, 5, 1), (-3, -4, -1), (-7, -5, -1))):
            fl = 0.8 + 0.3 * math.sin(TAU * (ph + k * 0.25))
            a.poly([at(base, u, v * 0.4), at(base, u - 7 * fl, v * 2.2), at(base, u + 1, v * 0.9)], hx("#c02810"))
            a.poly([at(base, u, v * 0.4), at(base, u - 5 * fl, v * 1.7), at(base, u + 0.5, v * 0.7)], hx("#ffa040"))
    if sig == "kirin":    # 稲妻のたてがみ
        if int(ph * FRAMES) in (0, 1, 3, 4, 6):
            for k in range(4):
                u = -4 - k * 3.2
                a.d.line([a.P(*at(base, u, 1.4)), a.P(*at(base, u - 1.4, 4.4)), a.P(*at(base, u - 0.2, 5.0)), a.P(*at(base, u - 1.8, 8))],
                         fill=hx("#fff060") + (255,), width=int(0.9 * 8))

    # 柄
    a.shaft(*s0, *s1, 3.0 if gou else 2.6, *sc)
    bands(a, s0, s1, tier, GOLD if tier != 6 else MOON)
    if sig == "byakko":   # 白い柄に虎のしま
        a.shaft(*at(s0, 8), *s1, 3.0, hx("#8a8a98"), hx("#f0f0f4"), hx("#ffffff"))
        for t in (0.3, 0.4, 0.5, 0.6, 0.7, 0.8):
            x, y = s0[0] + (s1[0] - s0[0]) * t, s0[1] + (s1[1] - s0[1]) * t
            a.d.line([a.P(x - 1.6, y - 1.6), a.P(x + 0.4, y + 0.4), a.P(x + 1.8, y + 1.2)], fill=hx("#14141c") + (255,), width=int(1.1 * 8))
    if sig == "seiryu":   # 柄にからむ龍（うねりながら口金へ）
        pts = [at(base, -26 + k * 1.2, 3.0 * math.sin(k * 0.55 + TAU * ph)) for k in range(20)]
        a.d.line([a.P(*p) for p in pts], fill=hx("#0a3a48") + (255,), width=int(3.0 * 8))
        a.d.line([a.P(*p) for p in pts], fill=hx("#1e8a96") + (255,), width=int(2.0 * 8))
        a.d.line([a.P(*p) for p in pts[::2]], fill=hx("#a0fff0") + (255,), width=int(0.6 * 8))
        hx_, hy_ = pts[-1]
        a.ball(hx_, hy_, 2.4, hx("#0a3a48"), hx("#1e8a96"), hx("#a0fff0"))
        a.poly([(hx_, hy_), at((hx_, hy_), -1, -4.5), at((hx_, hy_), 1, -1.5)], GOLD[1])   # 角
        a.ball(hx_ + 0.6, hy_ - 0.2, 0.7, hx("#ffe040"), hx("#ffe040"), hx("#ffffff"))   # 目
    if sig == "genbu":    # 柄に蛇
        for k in range(10):
            t = 0.25 + k * 0.05
            x, y = s0[0] + (s1[0] - s0[0]) * t, s0[1] + (s1[1] - s0[1]) * t
            off = 1.8 * math.sin(k * 1.3 + TAU * ph)
            a.ball(x + off * 0.7, y + off * 0.7, 1.1, hx("#1a2a14"), hx("#4a7a3a"), hx("#a0d080"))

    # 十文字の横刃
    if gou:
        side = 9.5 if tier >= 5 else 8.0
        for s in (-1, 1):
            if sig == "sakahoko":   # 天逆鉾：後ろ向きの鍔
                p = [at(base, 1, s * 1.5), at(base, -6, s * side), at(base, -3.5, s * (side - 1.5)), at(base, 3, s * 2)]
            else:
                p = [at(base, 1.5, s * 1.5), at(base, 4.5, s * side), at(base, 7.5, s * (side - 1)), at(base, 5, s * 1.5)]
            a.poly([(x + 0.6, y + 0.6) for x, y in p], blade[0])
            a.poly(p, blade[1])
            a.poly([p[1], p[2], at(base, 5.5, s * (side - 2.5))], blade[2])
    if sig == "ningen":   # 人間無骨：赤い十字
        for s in (-1, 1):
            p = [at(base, 3, s * 1.2), at(base, 6, s * 8.5), at(base, 8.5, s * 7.5), at(base, 6, s * 1.2)]
            a.poly([(x + 0.6, y + 0.6) for x, y in p], hx("#5a0808")); a.poly(p, hx("#d02020"))

    # 穂先
    lf = leaf(L, W)
    a.poly([(x + 0.8, y + 0.8) for x, y in lf], blade[0])
    a.poly(lf, blade[1])
    a.poly([at(base, 1, 0), at(base, L * 0.38, W), at(base, L, 0)], blade[2] if tier < 4 or elem in ("none", "ice", "light") else acc)
    a.d.line([a.P(*at(base, 1, 0)), a.P(*at(base, L - 2, 0))], fill=blade[0] + (255,), width=int(0.6 * 8))
    if sig == "genbu":    # 亀甲
        for (u, v) in ((4.5, -1.8), (8.5, 0), (4.5, 1.8), (12, 0)):
            x, y = at(base, u, v)
            a.star(x, y, 2.0, 1.75, 6, hx("#1a3014"), rot=0)
            a.star(x, y, 1.3, 1.1, 6, hx("#5a8a40"), rot=0)
    if sig == "byakko":
        for u in (5, 8.5, 12):
            a.d.line([a.P(*at(base, u, -W * 0.7)), a.P(*at(base, u + 1.5, 0)), a.P(*at(base, u, W * 0.7))], fill=hx("#14141c") + (255,), width=int(0.8 * 8))
    if sig == "seiryu" or sig == "nihongo":   # うろこ・金の龍の彫り
        col = hx("#a0fff0") if sig == "seiryu" else GOLD[1]
        for k in range(4):
            x, y = at(base, 3 + k * 2.8, 0.9 * (1 if k % 2 else -1))
            a.ball(x, y, 0.8, col, col, hx("#ffffff"))
    if sig == "tonbo":   # トンボ
        x, y = at(base, L - 1.5, 0)
        for s in (-1, 1):
            a.poly([(x, y), at((x, y), -0.6, s * 4), at((x, y), 0.8, s * 3.6)], hx("#c0f0ff"))
            a.poly([(x, y), at((x, y), -2.0, s * 3.4), at((x, y), -0.8, s * 3.6)], hx("#a0d8f0"))
        a.ball(x, y, 0.8, hx("#1a4a2a"), hx("#3a9a5a"), hx("#a0ffc0"))
    if sig == "taruhi":  # つらら
        for k, (u, v) in enumerate(((-1, 2.5), (-1, -2.5), (2, 3.2), (2, -3.2))):
            h = 3.5 + 1.2 * math.sin(TAU * (ph + k * 0.3))
            a.poly([at(base, u, v * 0.7), at(base, u - h * 0.4, v + (h if v > 0 else -h)), at(base, u + 0.8, v * 0.8)], hx("#e0f8ff"))
    if sig == "nuboko":  # しずく
        k = int(ph * 6)
        x, y = at(base, L * 0.6, 0)
        a.ball(x + 1 + k * 0.6, y + 1 + k * 0.6, 1.0, hx("#3a7ae0"), hx("#a0d8ff"), hx("#ffffff"))
    if tier >= 5:
        sparkle_flow(a, [at(base, 2 + i, 0) for i in range(int(L) - 2)], ph, tier == 7)
    if tier >= 6:
        r0 = (2.4 if tier == 7 else 1.8) * (0.7 + 0.45 * (0.5 + 0.5 * math.sin(TAU * ph * 2)))
        x, y = at(base, L - 0.5)
        a.star(x, y, r0, 0.55, 4, hx("#ffffff"), rot=0)

    # 口金・房・石突き
    collar = GOLD if tier not in (2, 6) else IRON if tier == 2 else MOON
    a.shaft(*at(base, -3), *at(base, 0.5), 4.4, *collar)
    if tier >= 3:   # 房飾り
        tas = hx("#c02a2a") if elem in ("none", "kiwami") else deep
        for k in (-1, 1):
            p0 = at(base, -3.5, 0)
            a.d.line([a.P(*p0), a.P(p0[0] - 2 + k * 2.3, p0[1] + 6.5)], fill=tas + (255,), width=int(1.3 * 8))
    if tier >= 6 or sig == "nuboko":
        x, y = at(base, -1.2)
        a.ball(x, y, 1.9, deep, acc, hx("#ffffff"))
    a.ball(*s0, 2.2, *collar)
    gx, gy = at(base, L * 0.5)
    return a.finish(glow=(int(gx), int(gy), 16, acc) if tier == 7 else None)


SIGS = {"g7_fire": "suzaku", "g7_light": "nuboko", "g7_earth": "otegine", "g7_dark": "genbu", "g7_mu": "nihongo", "g7_kiwami": "sakahoko",
        "j7_water": "seiryu", "j7_ice": "taruhi", "j7_wind": "byakko", "j7_thunder": "kirin", "j7_mu": "tonbo", "j7_kiwami": "ningen"}


# ================= 短剣 =================

def dagger(elem, tier, gou, ph=0.0):
    a = Art()
    blade, hamon = BLADE[elem]
    acc, deep = ACCENT[elem], DEEP[elem]
    G = (18, 46)
    N = 24
    if gou:   # 山刀：幅広の片刃
        L0, L1, W = 5, 33, 3.6
        back = [at(G, L0 + (L1 - L0) * i / N, -1.2) for i in range(N + 1)]
        edge = [at(G, L0 + (L1 - L0) * i / N, W * (1 - 0.15 * i / N) if i < N - 5 else W * (N - i) / 5 * 0.85) for i in range(N + 1)]
        tip = at(G, L1 + 1.5, -0.6)
    else:     # 苦無：木の葉形
        L0, L1 = 5, 31
        def w(i):
            t = i / N
            return 3.0 * (t / 0.3) if t < 0.3 else 3.0 * (1 - (t - 0.3) / 0.7)
        back = [at(G, L0 + (L1 - L0) * i / N, -max(0.8, w(i))) for i in range(N + 1)]
        edge = [at(G, L0 + (L1 - L0) * i / N, max(0.8, w(i))) for i in range(N + 1)]
        tip = at(G, L1 + 2)
    if tier == 7:
        a.poly([at(G, L0, 0)] + [(x + Pp[0] * 1.5, y + Pp[1] * 1.5) for x, y in edge] + [at(G, L1 + 4.5, 0)]
               + [(x - Pp[0] * 1.5, y - Pp[1] * 1.5) for x, y in back][::-1], aura_col(deep, acc, ph))
    if tier >= 5:
        ext = edge + [edge[-1]] * (31 - len(edge))
        motif_back(a, elem, tier, ext, acc, deep, ph)
    body = back + [tip] + edge[::-1]
    a.poly([(x + 0.7, y + 0.7) for x, y in body], blade[0])
    a.poly(body, blade[1])
    mid = [at(G, L0 + (L1 - L0) * i / N, (1.4 if gou else 0)) for i in range(N + 1)]
    a.poly(edge + [tip] + mid[::-1], blade[2] if tier < 4 or elem in ("none", "ice", "light") else acc)
    if tier >= 3:
        a.d.line([a.P(*at(G, L0 + 2, 0.2 if gou else 0)), a.P(*at(G, L1 - 5, 0.2 if gou else 0))], fill=blade[0] + (255,), width=int(0.5 * 8))
    if tier >= 5:
        sparkle_flow(a, [at(G, L0 + 2 + i * 1.1, 0.6 if gou else 0) for i in range(22)], ph, tier == 7)
    if tier >= 6:
        r0 = (2.2 if tier == 7 else 1.7) * (0.7 + 0.45 * (0.5 + 0.5 * math.sin(TAU * ph * 2)))
        x, y = tip
        a.star(x - 0.8, y + 0.8, r0, 0.5, 4, hx("#ffffff"), rot=0)

    # 柄
    grip = (hx("#3a2414"), hx("#6a4428"), hx("#8a6038")) if tier == 2 else AZ if tier == 3 else BLACK if tier in (4, 5) else AZ if tier == 6 else NIGHT
    wrap = hx("#c0b090") if tier == 2 else hx("#ffffff") if tier == 3 else acc if tier >= 5 else (deep if elem != "none" else hx("#e02a20"))
    g0, g1 = at(G, -9), at(G, 4)
    a.shaft(*g0, *g1, 2.8, *grip)
    for k in range(-8, 3, 2):
        x, y = at(G, k)
        a.poly([at((x, y), 0, -1.3), at((x, y), 0.7, -1.3), at((x, y), 0.7, 1.3), at((x, y), 0, 1.3)], wrap)
    # 鍔
    gc = IRON if tier == 2 else GOLD if tier in (3, 7) else NETH if tier == 4 else END if tier == 5 else MOON
    span = 5.0 if gou else 3.2
    if gou or tier >= 3:
        bar = [at(G, 3.2, -span), at(G, 5, -span), at(G, 5, span), at(G, 3.2, span)]
        a.poly(bar, gc[1])
        a.d.line([a.P(*at(G, 4.6, -span)), a.P(*at(G, 4.6, span))], fill=gc[2] + (255,), width=int(0.4 * 8))
    if tier >= 5:   # 鍔の先の飾り
        for s in (-1, 1):
            x, y = at(G, 4, s * (span + 0.6))
            a.ball(x, y, 1.1 if tier < 7 else 1.4, deep, acc, hx("#ffffff"))
    if tier >= 4:
        x, y = at(G, 4.1)
        a.ball(x, y, 1.3, deep, acc, hx("#ffffff")) if elem != "none" else a.ball(x, y, 1.2, *GOLD)
    # 柄頭
    px, py = at(G, -10.5)
    if not gou:   # 苦無の輪
        a.ring(px, py, 2.3, 1.0, (GOLD if tier >= 3 else IRON)[1])
        if tier >= 6:
            a.ball(px, py, 1.2, deep, acc, hx("#ffffff"))
    else:
        a.ball(px, py, 2.0, *(GOLD if tier >= 3 else IRON))
        if tier >= 6:
            a.ball(px, py, 1.2, deep, acc, hx("#ffffff"))
    if tier >= 5:   # 下げ緒
        cord = deep if elem != "none" else hx("#5a2a8a")
        pts = [at(G, -10.5, 1.5), at(G, -12, 5), at(G, -10.5, 8)]
        a.d.line([a.P(*p) for p in pts], fill=cord + (255,), width=int(1.0 * 8))
        x, y = pts[-1]
        a.ball(x, y, 1.3, cord, acc, hx("#ffffff"))
    gx, gy = at(G, 18)
    return a.finish(glow=(int(gx), int(gy), 16, acc) if tier == 7 else None)


def table():
    out = {}
    for k, v in katana_table().items():
        suf = k[len("katana_"):]
        out["jaxe_" + suf] = ("axe",) + v + (None,)
        out["jspear_" + suf] = ("spear",) + v + (SIGS.get(suf),)
        out["jdagger_" + suf] = ("dagger",) + v + (None,)
    return out


def draw(kind, e, t, g, ph, sig):
    if kind == "axe": return axe(e, t, g, ph)
    if kind == "spear": return spear(e, t, g, ph, sig)
    return dagger(e, t, g, ph)


if __name__ == "__main__":
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    only = sys.argv[sys.argv.index("--only") + 1] if "--only" in sys.argv else None
    imgs = []
    for k, (kind, e, t, g, sig) in table().items():
        if only and kind != only: continue
        mc = os.path.join(out, k + ".png.mcmeta")
        if t >= 5:
            frames = [draw(kind, e, t, g, f / FRAMES, sig) for f in range(FRAMES)]
            strip = Image.new("RGBA", (64, 64 * FRAMES), (0, 0, 0, 0))
            for f, fr in enumerate(frames): strip.alpha_composite(fr, (0, 64 * f))
            strip.save(os.path.join(out, k + ".png"))
            with open(mc, "w") as fp: json.dump({"animation": {"frametime": 2}}, fp)
            imgs.append(frames[0])
        else:
            im = draw(kind, e, t, g, 0.0, sig); im.save(os.path.join(out, k + ".png"))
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
