"""和ファンタジーのギルド「月灯り亭」（家キット用の設計図・64×64）。
座標：x=左右、y=高さ（0=床。地面と同じ高さ）、z=0 が正面（入口の側・北）。置くときに回る。
楼閣風の2階建て＋望楼。家具は jsn_furniture を使う。
1階：入口・受付2か所と依頼の掲示板・畳の小上がり（囲炉裏）・テーブル席・酒樽のバー・光る桜の吹き抜け・中の階段2つ。
2階：吹き抜けの回廊・畳の宿・ギルドマスターの部屋。裏：広い中庭（池・赤い反り橋2つ・小島・祠・桜）。"""
import json, os, math, random
R = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/data/jsn_craft/houses")
random.seed(11)

X, Y, Z = 64, 52, 64
B = {}
def M(s): return s if ":" in s else "minecraft:" + s
def st(name, **p):
    n = M(name)
    return n if not p else n + "[" + ",".join(f"{k}={v}" for k, v in p.items()) + "]"
def F(name, facing="north", **p): return st("jsn_furniture:" + name, facing=facing, **p)
def set_(x, y, z, s):
    if 0 <= x < X and 0 <= y < Y and 0 <= z < Z: B[(x, y, z)] = M(s)
def get(x, y, z): return B.get((x, y, z), "minecraft:air")
def fill(x0, y0, z0, x1, y1, z1, s):
    for x in range(min(x0, x1), max(x0, x1) + 1):
        for y in range(min(y0, y1), max(y0, y1) + 1):
            for z in range(min(z0, z1), max(z0, z1) + 1): set_(x, y, z, s)
def stairs(mat, facing, half="bottom"): return st(mat + "_stairs", facing=facing, half=half, shape="straight", waterlogged="false")
def slab(mat, t="bottom"): return st(mat + "_slab", type=t, waterlogged="false")
LANTERN_H = st("lantern", hanging="true", waterlogged="false")
LANTERN = st("lantern", hanging="false", waterlogged="false")
CHAIN = st("chain", axis="y", waterlogged="false")
WHITE, STONE, FLOOR, CEIL, ROOF = "white_concrete", "stone_bricks", "spruce_planks", "dark_oak_planks", "deepslate_tile"
PILLAR = st("dark_oak_log", axis="y")
RAIL = st("mangrove_fence", waterlogged="false")
RED = "red_concrete"
TATAMI = F("tatami")
def beam(axis): return st("stripped_dark_oak_log", axis=axis)
def chochin(x, y, z, c="red"): set_(x, y, z, F("chochin_" + c, lit="true"))
def tall(x, y, z, name, facing="north"):
    set_(x, y, z, F(name, facing, half="lower")); set_(x, y + 1, z, F(name, facing, half="upper"))
def futon(x, y, z, facing="south"):
    dz = {"south": 1, "north": -1}[facing]
    set_(x, y, z, F("futon", facing, part="foot", occupied="false")); set_(x, y, z + dz, F("futon", facing, part="head", occupied="false"))

def windows(y0, y1, xs, zs):
    for x in xs:
        for z in zs:
            for y in range(y0, y1 + 1):
                if get(x, y, z) == M(WHITE): set_(x, y, z, "glass_pane")
def walls(x0, x1, z0, z1, y0, y1, step, lower=None):
    for y in range(y0, y1 + 1):
        m = lower if lower and y < y0 + 2 else WHITE
        for x in range(x0, x1 + 1):
            for z in (z0, z1): set_(x, y, z, m)
        for z in range(z0, z1 + 1):
            for x in (x0, x1): set_(x, y, z, m)
    for x in list(range(x0, x1 + 1, step)) + [x1]:
        for z in (z0, z1): fill(x, y0, z, x, y1, z, PILLAR)
    for z in list(range(z0, z1 + 1, step)) + [z1]:
        for x in (x0, x1): fill(x, y0, z, x, y1, z, PILLAR)
def ring_roof(x0, x1, z0, z1, ys, mat):
    for d, y in enumerate(ys):
        a0, a1, b0, b1 = x0 - 1 - d, x1 + 1 + d, z0 - 1 - d, z1 + 1 + d
        for x in range(a0, a1 + 1):
            for z in range(b0, b1 + 1):
                if a0 < x < a1 and b0 < z < b1: continue
                dists = {"south": z - b0, "north": b1 - z, "east": x - a0, "west": a1 - x}
                set_(x, y, z, stairs(mat, min(dists, key=dists.get)))
def upturn(x0, x1, z0, z1, d, y, mat):
    a0, a1, b0, b1 = x0 - 1 - d, x1 + 1 + d, z0 - 1 - d, z1 + 1 + d
    for (cx, cz) in ((a0, b0), (a1, b0), (a0, b1), (a1, b1)):
        set_(cx, y + 1, cz, slab(mat))
        set_(cx + (1 if cx == a0 else -1), y + 1, cz, slab(mat))
        set_(cx, y + 1, cz + (1 if cz == b0 else -1), slab(mat))
def hip(x0, x1, z0, z1, y_base, stop, mat, step):
    d = 0
    while True:
        a0, a1, b0, b1 = x0 + d, x1 - d, z0 + d, z1 - d
        if a0 > a1 or b0 > b1: break
        y = y_base + d // step
        for x in range(a0, a1 + 1):
            for z in range(b0, b1 + 1):
                if (a0 < x < a1 and b0 < z < b1) or stop(x, z): continue
                dists = {"south": z - b0, "north": b1 - z, "east": x - a0, "west": a1 - x}
                set_(x, y, z, stairs(mat, min(dists, key=dists.get)))
        d += 1
def stone_lantern(x, z, y=1):
    set_(x, y, z, "polished_andesite")
    set_(x, y + 1, z, st("andesite_wall", up="true", north="none", south="none", east="none", west="none", waterlogged="false"))
    set_(x, y + 2, z, "chiseled_stone_bricks"); set_(x, y + 3, z, LANTERN); set_(x, y + 4, z, slab("andesite"))

# ================= 敷地 =================
fill(0, 0, 0, X - 1, 0, Z - 1, "grass_block")
fill(1, 0, 0, X - 2, 0, 6, STONE)
for x in range(1, X - 1):
    for z in range(0, 7):
        if random.random() < 0.16: set_(x, 0, z, random.choice(["cracked_stone_bricks", "mossy_stone_bricks", "polished_andesite"]))
fill(28, 0, 0, 35, 0, 6, "polished_andesite")
# 鳥居
for px in (25, 38):
    fill(px, 1, 1, px, 9, 1, RED); set_(px, 1, 1, "black_concrete")
fill(24, 8, 1, 39, 8, 1, RED)
fill(23, 10, 1, 40, 10, 1, "black_concrete"); fill(24, 9, 1, 39, 9, 1, RED)
set_(23, 10, 1, stairs("blackstone", "east")); set_(40, 10, 1, stairs("blackstone", "west"))
set_(31, 9, 1, "gold_block"); set_(32, 9, 1, "gold_block")
for (x, z) in ((20, 3), (43, 3)): stone_lantern(x, z)
for (x, z, f) in ((27, 5, "south"), (36, 5, "south")): set_(x, 1, z, F("kitsune_statue", f))

# ================= 1階 =================
X0, X1, Z0, Z1 = 4, 59, 7, 42
fill(X0 - 1, 0, Z0 - 1, X1 + 1, 0, Z1 + 1, STONE)
fill(X0, 0, Z0, X1, 0, Z1, FLOOR)
walls(X0, X1, Z0, Z1, 1, 9, 5, lower=STONE)
for x in range(X0, X1 + 1):
    for z in (Z0, Z1):
        if get(x, 9, z) != M(PILLAR): set_(x, 9, z, beam("x"))
for z in range(Z0, Z1 + 1):
    for x in (X0, X1):
        if get(x, 9, z) != M(PILLAR): set_(x, 9, z, beam("z"))
for x0 in range(X0, X1, 5): windows(4, 6, range(x0 + 2, x0 + 4), (Z0, Z1))
for z0 in range(Z0, Z1, 5): windows(4, 6, (X0, X1), range(z0 + 2, z0 + 4))
# 正面の入口（のれん・提灯）
fill(29, 1, Z0, 34, 6, Z0, "air")
fill(29, 7, Z0, 34, 7, Z0, beam("x"))
for x in range(29, 35): set_(x, 6, Z0, F("red_noren", "north"))
fill(26, 9, Z0 - 1, 37, 9, Z0 - 1, CEIL)               # 入口の上の梁
for x in (27, 36): chochin(x, 8, Z0 - 1)
fill(28, 10, Z0 - 1, 35, 11, Z0 - 1, CEIL)            # 看板
fill(29, 10, Z0 - 2, 34, 11, Z0 - 2, st("dark_oak_wall_sign", facing="north", waterlogged="false"))
set_(31, 12, Z0 - 1, "gold_block"); set_(32, 12, Z0 - 1, "gold_block")
for (x, z) in ((27, Z0 - 1), (36, Z0 - 1)): set_(x, 1, z, F("bonsai", "north"))
# 裏口（左右）
BACK_DOORS = (14, 49)
for bx in BACK_DOORS:
    fill(bx - 1, 1, Z1, bx + 1, 5, Z1, "air")
    fill(bx - 1, 5, Z1, bx + 1, 5, Z1, F("white_noren", "south"))
    fill(bx - 1, 6, Z1, bx + 1, 6, Z1, beam("x"))
    set_(bx - 2, 1, Z1 + 1, F("bonsai", "south")); set_(bx + 2, 1, Z1 + 1, F("bonsai", "south"))

# ================= 2階・屋根・望楼 =================
U0, U1, W0, W1 = X0 + 2, X1 - 2, Z0 + 2, Z1 - 2
fill(X0, 10, Z0, X1, 10, Z1, beam("x"))                 # 1階の壁の上
fill(X0 + 1, 10, Z0 + 1, X1 - 1, 10, Z1 - 1, FLOOR)
ring_roof(U0, U1, W0, W1, [12, 11, 11, 10], ROOF)
upturn(U0, U1, W0, W1, 3, 10, ROOF)
AT0, AT1, AZ0, AZ1 = 23, 40, 17, 32                    # 吹き抜け
fill(AT0, 10, AZ0, AT1, 10, AZ1, "air")
walls(U0, U1, W0, W1, 11, 17, 4)
for x0 in range(U0, U1, 4): windows(12, 15, range(x0 + 1, x0 + 4), (W0, W1))
for z0 in range(W0, W1, 4): windows(12, 15, (U0, U1), range(z0 + 1, z0 + 4))
fill(U0 + 1, 18, W0 + 1, U1 - 1, 18, W1 - 1, CEIL)
T0, T1, TZ0, TZ1 = AT0 - 1, AT1 + 1, AZ0 - 1, AZ1 + 1
in_tower = lambda x, z: T0 <= x <= T1 and TZ0 <= z <= TZ1
hip(U0 - 1, U1 + 1, W0 - 1, W1 + 1, 18, in_tower, ROOF, 3)
upturn(U0, U1, W0, W1, 0, 18, ROOF)
for x in range(U0, U1 + 1):                             # 屋根の裏をふさぐ
    for z in range(W0, W1 + 1):
        if in_tower(x, z): continue
        top = next((y for y in range(Y - 1, 18, -1) if "stairs" in get(x, y, z)), None)
        if top:
            for y in range(19, top):
                if get(x, y, z) == "minecraft:air": set_(x, y, z, CEIL)
fill(AT0, 18, AZ0, AT1, 18, AZ1, "air")
TY1 = 33
walls(T0, T1, TZ0, TZ1, 18, TY1, 4)
for x0 in range(T0, T1, 4): windows(28, 31, range(x0 + 1, x0 + 4), (TZ0, TZ1))
for z0 in range(TZ0, TZ1, 4): windows(28, 31, (T0, T1), range(z0 + 1, z0 + 4))
for x in range(T0 - 1, T1 + 2):                         # 望楼の縁側
    for z in range(TZ0 - 1, TZ1 + 2):
        if in_tower(x, z): continue
        if get(x, 26, z) == "minecraft:air": set_(x, 26, z, slab("spruce", "top"))
        edge = x in (T0 - 1, T1 + 1) or z in (TZ0 - 1, TZ1 + 1)
        if edge and get(x, 27, z) == "minecraft:air": set_(x, 27, z, RAIL)
ring_roof(T0 + 1, T1 - 1, TZ0 + 1, TZ1 - 1, [TY1 + 2, TY1 + 1, TY1 + 1], ROOF)
upturn(T0 + 1, T1 - 1, TZ0 + 1, TZ1 - 1, 2, TY1 + 1, ROOF)
hip(T0, T1, TZ0, TZ1, TY1 + 3, lambda x, z: False, ROOF, 1)
fill(T0 + 1, TY1 + 1, TZ0 + 1, T1 - 1, TY1 + 1, TZ1 - 1, CEIL)
top_y = max(y for (x, y, z), v in B.items() if "deepslate_tile_stairs" in v and in_tower(x, z))
cz = (TZ0 + TZ1) // 2
for x in range(T0 + 8, T1 - 7): set_(x, top_y + 1, cz, slab(ROOF))
for x in (T0 + 8, T1 - 8):
    set_(x, top_y + 1, cz, "gold_block"); set_(x, top_y + 2, cz, st("end_rod", facing="up"))

# 吹き抜けの手すり（2階）
for x in range(AT0 - 1, AT1 + 2):
    for z in (AZ0 - 1, AZ1 + 1): set_(x, 11, z, RAIL)
for z in range(AZ0 - 1, AZ1 + 2):
    for x in (AT0 - 1, AT1 + 1): set_(x, 11, z, RAIL)

# ================= 光る桜（大きさは前と同じ） =================
tx, tz = 31, 24
fill(tx - 3, 0, tz - 3, tx + 4, 0, tz + 4, "moss_block")
for x in range(tx - 4, tx + 6):
    for z in (tz - 4, tz + 5): set_(x, 1, z, slab("mossy_stone_brick"))
for z in range(tz - 4, tz + 6):
    for x in (tx - 4, tx + 5): set_(x, 1, z, slab("mossy_stone_brick"))
for (dx, dz) in ((-2, 0), (3, 1), (0, -2), (1, 3), (-1, 3), (3, -2)):
    set_(tx + dx, 1, tz + dz, random.choice(["pink_tulip", "lily_of_the_valley", "allium"]))
LOG = st("cherry_log", axis="y")
CY = 21                                                 # 花の中心の高さ（2階の目の高さより上）
fill(tx, 1, tz, tx + 1, CY - 2, tz + 1, LOG)
for (dx, dz, ax) in ((-1, 0, "x"), (2, 1, "x"), (0, -1, "z"), (1, 2, "z")): set_(tx + dx, 1, tz + dz, st("cherry_log", axis=ax))
for (dx, dz, ax, dy) in ((-1, 0, "x", -4), (-2, 0, "x", -3), (2, 1, "x", -5), (3, 1, "x", -4), (0, -1, "z", -3), (0, -2, "z", -2), (1, 2, "z", -4), (1, 3, "z", -3)):
    set_(tx + dx, CY + dy, tz + dz, st("cherry_log", axis=ax))
LEAF = st("cherry_leaves", distance="1", persistent="true", waterlogged="false")
for x in range(tx - 7, tx + 9):
    for y in range(CY - 6, CY + 7):
        for z in range(tz - 7, tz + 9):
            if not (AT0 <= x <= AT1 and AZ0 <= z <= AZ1): continue
            dx, dy, dz = x - tx - 0.5, (y - CY) * 1.4, z - tz - 0.5
            r = math.sqrt(dx * dx + dy * dy + dz * dz)
            if r < 6.8 + random.random() * 0.8 and get(x, y, z) == "minecraft:air":
                if r > 5.8 or random.random() < 0.55: set_(x, y, z, LEAF)
                if 2.5 < r < 5.5 and random.random() < 0.06: set_(x, y, z, "shroomlight")
for _ in range(18):
    x, z = tx + random.randint(-5, 6), tz + random.randint(-5, 6)
    for y in range(CY - 6, 2, -1):
        if get(x, y + 1, z) == M(LEAF) and get(x, y, z) == "minecraft:air":
            set_(x, y, z, st("cave_vines", age="25", berries="true")); break
# 吹き抜けのシャンデリア（望楼の天井から）
for (lx, lz) in ((AT0 + 1, AZ0 + 1), (AT1 - 1, AZ0 + 1), (AT0 + 1, AZ1 - 1), (AT1 - 1, AZ1 - 1)):
    fill(lx, 14, lz, lx, TY1, lz, CHAIN)
    set_(lx, 13, lz, F("chandelier", lit="true"))

# ================= 1階のなか =================
# 天井の提灯（白）
for x in range(X0 + 3, X1 - 1, 5):
    for z in range(Z0 + 3, Z1 - 1, 5):
        if AT0 - 2 <= x <= AT1 + 2 and AZ0 - 2 <= z <= AZ1 + 2: continue
        chochin(x, 9, z, "white")
# 入口の両わき
for x in (28, 35): set_(x, 1, Z0 + 1, F("andon", "south", lit="true"))
# ---- 受付2か所と依頼の掲示板（奥） ----
for (c0, c1) in ((17, 25), (38, 46)):
    for x in range(c0, c1 + 1): set_(x, 1, 36, F("dark_oak_counter", "north"))
    set_(c0, 1, 37, F("dark_oak_counter", "west")); set_(c0, 1, 38, F("dark_oak_counter", "west"))
    set_(c1, 1, 37, F("dark_oak_counter", "east")); set_(c1, 1, 38, F("dark_oak_counter", "east"))
    set_(c0 + 2, 2, 36, F("cash_register", "north")); set_(c1 - 2, 2, 36, F("maneki_neko", "north"))
    set_((c0 + c1) // 2, 2, 36, F("andon", "north", lit="true"))
    for x in range(c0, c1 + 1):
        set_(x, 1, Z1 - 1, st("barrel", facing="north", open="false") if x % 2 else "bookshelf")
        set_(x, 2, Z1 - 1, "bookshelf" if x % 2 else st("barrel", facing="north", open="false"))
    set_(c0 + 1, 3, Z1 - 1, F("kakejiku_wa", "north")) if False else None
# 掲示板：真ん中の奥の壁
fill(26, 1, Z1 - 1, 37, 8, Z1 - 1, CEIL)
fill(26, 8, Z1 - 1, 37, 8, Z1 - 1, beam("x"))
for x in range(27, 37):
    for y in range(2, 7):
        if random.random() < 0.6: set_(x, y, Z1 - 2, st("birch_trapdoor", facing="north", half="top", open="true", powered="false", waterlogged="false"))
fill(26, 7, Z1 - 2, 37, 7, Z1 - 2, st("spruce_trapdoor", facing="north", half="top", open="false", powered="false", waterlogged="false"))
set_(31, 7, Z1 - 2, "gold_block"); set_(32, 7, Z1 - 2, "gold_block")
for x in (26, 37): chochin(x, 9, Z1 - 3, "red")
# ---- 和室（小上がり・畳）：左の手前 ----
WX0, WX1, WZ0, WZ1 = X0 + 1, 19, Z0 + 1, 20
fill(WX0, 1, WZ0, WX1, 1, WZ1, TATAMI)
fill(WX0, 1, WZ1 + 1, WX1, 1, WZ1 + 1, stairs("spruce", "south"))       # 上がり口（段）
fill(WX1 + 1, 1, WZ0, WX1 + 1, 1, WZ1, stairs("spruce", "east"))
set_(WX1 + 1, 1, WZ1 + 1, stairs("spruce", "south"))
set_((WX0 + WX1) // 2, 2, (WZ0 + WZ1) // 2, F("irori", lit="true"))     # 真ん中に囲炉裏
for (cx_, cz_) in ((WX0 + 3, WZ0 + 3), (WX1 - 3, WZ0 + 3), (WX0 + 3, WZ1 - 3), (WX1 - 3, WZ1 - 3)):
    set_(cx_, 2, cz_, F("dark_oak_chabudai"))
    for (dx, dz, f) in ((-1, 0, "east"), (1, 0, "west"), (0, -1, "south"), (0, 1, "north")):
        set_(cx_ + dx, 2, cz_ + dz, F("red_zabuton", f))
for z in (WZ0 + 2, WZ1 - 2): set_(WX0, 2, z, F("andon", "east", lit="true"))
set_(WX0, 3, (WZ0 + WZ1) // 2, F("kakejiku_fuji", "east"))
set_(WX0, 3, (WZ0 + WZ1) // 2 - 4, F("kakejiku_koi", "east"))
set_(WX0, 3, (WZ0 + WZ1) // 2 + 4, F("kakejiku_wa", "east"))
# ---- テーブル席：左の奥 ----
for (cx_, cz_) in ((8, 25), (14, 25), (8, 30), (14, 30)):
    set_(cx_, 1, cz_, F("spruce_table"))
    set_(cx_ - 1, 1, cz_, F("spruce_chair", "east")); set_(cx_ + 1, 1, cz_, F("spruce_chair", "west"))
    set_(cx_, 1, cz_ - 1, F("spruce_chair", "south")); set_(cx_, 1, cz_ + 1, F("spruce_chair", "north"))
    set_(cx_, 2, cz_, F("andon", lit="true")) if (cx_ + cz_) % 2 else None
# ---- 酒樽のバー：右 ----
BX = 51
for z in range(Z0 + 3, 33):
    set_(BX, 1, z, F("dark_oak_counter", "west"))
    if z % 2: set_(BX - 1, 1, z, F("dark_oak_stool", "east"))
    for y in (1, 2, 3): set_(X1 - 1, y, z, st("barrel", facing="west", open="false"))
for z in range(Z0 + 5, 33, 5): set_(BX, 2, z, F("andon", "west", lit="true"))
set_(BX, 1, Z0 + 2, F("dark_oak_counter", "north")); set_(BX, 1, 33, F("dark_oak_counter", "south"))
for z in range(Z0 + 4, 33, 4): chochin(BX + 3, 9, z, "red")
# ---- 2階への階段（中の両わき・幅3） ----
for (s0, s1) in ((U0 + 1, U0 + 3), (U1 - 3, U1 - 1)):
    for k in range(1, 11):
        z = W1 - 1 - (k - 1)
        for x in range(s0, s1 + 1):
            set_(x, k, z, stairs("spruce", "north"))
            for yy in range(k + 1, 11):
                if get(x, yy, z) not in ("minecraft:air",) and "stairs" not in get(x, yy, z): set_(x, yy, z, "air")
            if k < 10: set_(x, 10, z, "air")
    for z in range(W1 - 10, W1):                       # 2階の階段のまわりの手すり
        set_(s1 + 1 if s0 == U0 + 1 else s0 - 1, 11, z, RAIL)

# ================= 2階のなか =================
for x in range(U0 + 3, U1 - 1, 5):
    for z in range(W0 + 3, W1 - 1, 5):
        if AT0 - 2 <= x <= AT1 + 2 and AZ0 - 2 <= z <= AZ1 + 2: continue
        chochin(x, 17, z, "white")
def shoji_x(x, z0, z1, doors=()):
    for z in range(z0, z1 + 1):
        for y in range(11, 18):
            set_(x, y, z, PILLAR if (z - z0) % 4 == 0 or y == 17 else "white_stained_glass_pane")
    for z in doors:
        set_(x, 11, z, F("shoji", "east", half="lower", hinge="left", open="false"))
        set_(x, 12, z, F("shoji", "east", half="upper", hinge="left", open="false"))
def shoji_z(z, x0, x1, doors=()):
    for x in range(x0, x1 + 1):
        for y in range(11, 18):
            set_(x, y, z, PILLAR if (x - x0) % 4 == 0 or y == 17 else "white_stained_glass_pane")
    for x in doors:
        set_(x, 11, z, F("shoji", "south", half="lower", hinge="left", open="false"))
        set_(x, 12, z, F("shoji", "south", half="upper", hinge="left", open="false"))
def room(x0, x1, z0, z1, beds):
    fill(x0, 10, z0, x1, 10, z1, TATAMI)
    for (bx, bz, f) in beds: futon(bx, 11, bz, f)
    set_(x0, 11, z0, F("andon", "south", lit="true"))
# 正面側の部屋（吹き抜けの手前）：z W0+1..AZ0-4
FZ = AZ0 - 4
shoji_z(FZ, U0 + 1, U1 - 1, doors=[x for x in range(U0 + 6, U1 - 1, 9)])
for x in range(U0 + 10, U1 - 1, 9): shoji_x(x, W0 + 1, FZ - 1)
for x0 in range(U0 + 1, U1 - 1, 9):
    room(x0, min(x0 + 8, U1 - 1), W0 + 1, FZ - 1, [(x0 + 2, W0 + 1, "south"), (x0 + 5, W0 + 1, "south")])
# 左右の部屋（回廊の外）：x U0+1..AT0-4 と AT1+4..U1-1、z FZ+1..W1-11（階段の手前まで）
LX, RX = AT0 - 4, AT1 + 4
shoji_x(LX, FZ + 1, W1 - 11, doors=[FZ + 4, FZ + 11])
shoji_x(RX, FZ + 1, W1 - 11, doors=[FZ + 4, FZ + 11])
shoji_z(FZ + 8, U0 + 1, LX - 1); shoji_z(FZ + 8, RX + 1, U1 - 1)
shoji_z(W1 - 11, U0 + 1, LX - 1); shoji_z(W1 - 11, RX + 1, U1 - 1)
for (x0, x1) in ((U0 + 1, LX - 1), (RX + 1, U1 - 1)):
    room(x0, x1, FZ + 1, FZ + 7, [(x0 + 2, FZ + 2, "south"), (x0 + 6, FZ + 2, "south")])
    room(x0, x1, FZ + 9, W1 - 12, [(x0 + 2, FZ + 10, "south"), (x0 + 6, FZ + 10, "south")])
# 奥：ギルドマスターの部屋
MZ = AZ1 + 4
shoji_z(MZ, LX + 1, RX - 1, doors=[31])
shoji_x(LX + 1, MZ, W1 - 1); shoji_x(RX - 1, MZ, W1 - 1)
fill(LX + 2, 10, MZ + 1, RX - 2, 10, W1 - 1, TATAMI)
set_(31, 11, W1 - 2, F("dark_oak_desk", "north")); set_(32, 11, W1 - 2, F("dark_oak_desk", "north"))
set_(31, 11, W1 - 3, F("red_zabuton", "south"))
for x in range(LX + 2, RX - 1):
    if x not in (31, 32): set_(x, 11, W1 - 1, "bookshelf"); set_(x, 12, W1 - 1, "bookshelf")
set_(31, 13, W1 - 1, F("kakejiku_wa", "north")); set_(32, 13, W1 - 1, F("kakejiku_fuji", "north"))
tall(LX + 2, 11, MZ + 1, "grandfather_clock", "south")
set_(RX - 2, 11, MZ + 1, F("bonsai", "south")); set_(RX - 2, 12, MZ + 1, "air")
set_(33, 12, W1 - 2, F("maneki_neko_gold", "north"))
for x in (LX + 2, RX - 2): set_(x, 11, W1 - 2, F("andon", "north", lit="true"))

# ================= 裏の中庭（広め） =================
G0 = Z1 + 2
fill(1, 0, G0, X - 2, 0, Z - 2, "grass_block")
PCX, PCZ, PRX, PRZ = 31.5, G0 + 8, 23.0, 6.0
for x in range(1, X - 1):
    for z in range(G0, Z - 1):
        dx, dz = (x - PCX) / PRX, (z - PCZ) / PRZ
        r = dx * dx + dz * dz
        if r < 1.0: set_(x, 0, z, st("water", level="0"))
        elif r < 1.28: set_(x, 0, z, random.choice(["mossy_cobblestone", "cobblestone", "andesite", "mossy_stone_bricks"]))
# 小島と灯籠
for x in range(29, 35):
    for z in range(PCZ - 2, PCZ + 3):
        if (x - PCX) ** 2 / 9 + (z - PCZ) ** 2 / 6 < 1: set_(x, 0, z, "moss_block")
stone_lantern(31, PCZ)
set_(33, 1, PCZ + 1, F("bonsai", "south"))
# 裏口からの道と赤い反り橋
for bx in BACK_DOORS:
    wet = [z for z in range(Z1 + 1, Z - 1) if any("water" in get(bx + k, 0, z) for k in (-2, -1, 0, 1, 2))]
    for z in range(Z1 + 1, Z - 1):
        if wet and wet[0] - 1 <= z <= wet[-1] + 1:
            arch = 1 if wet[0] + 1 <= z <= wet[-1] - 1 else 0
            fill(bx - 1, 0, z, bx + 1, 0, z, "mangrove_planks")
            if arch: fill(bx - 1, 1, z, bx + 1, 1, z, slab("mangrove"))
            set_(bx - 2, 1 + arch, z, RAIL); set_(bx + 2, 1 + arch, z, RAIL)
            set_(bx - 2, arch, z, "mangrove_planks"); set_(bx + 2, arch, z, "mangrove_planks")
        else:
            fill(bx - 1, 0, z, bx + 1, 0, z, "polished_andesite")
# 奥の祠（真ん中）
SZ = Z - 5
fill(28, 0, SZ - 1, 35, 0, Z - 2, "polished_andesite")
fill(29, 1, SZ, 34, 1, SZ + 2, "stone_bricks")
for (px, pz) in ((29, SZ), (34, SZ), (29, SZ + 2), (34, SZ + 2)): fill(px, 2, pz, px, 4, pz, RED)
fill(29, 2, SZ + 2, 34, 4, SZ + 2, CEIL)
fill(30, 2, SZ + 1, 33, 2, SZ + 1, F("dark_oak_shelf", "north")) if False else None
set_(31, 2, SZ + 1, F("daruma_red", "north")); set_(32, 2, SZ + 1, F("maneki_neko", "north"))
for x in range(28, 36):
    set_(x, 5, SZ - 1, stairs(ROOF, "south")); set_(x, 5, SZ + 3, stairs(ROOF, "north"))
    for z in range(SZ, SZ + 3): set_(x, 6 if z == SZ + 1 else 5, z, slab(ROOF) if z == SZ + 1 else stairs(ROOF, "south" if z == SZ else "north"))
for (x, f) in ((27, "north"), (36, "north")): set_(x, 1, SZ - 2, F("kitsune_statue", f))
chochin(30, 4, SZ - 1, "red") if False else None
# 桜とベンチと灯籠
for (sx, sz) in ((4, G0 + 3), (59, G0 + 3), (6, Z - 5), (57, Z - 5)):
    fill(sx, 1, sz, sx, 4, sz, LOG)
    for x in range(sx - 2, sx + 3):
        for y in range(4, 7):
            for z in range(sz - 2, sz + 3):
                if abs(x - sx) + abs(z - sz) + abs(y - 5) <= 3 and get(x, y, z) == "minecraft:air": set_(x, y, z, LEAF)
for (x, z) in ((20, G0 + 1), (43, G0 + 1), (20, Z - 4), (43, Z - 4)): stone_lantern(x, z)
for (x, z) in ((9, Z - 3), (54, Z - 3)):
    set_(x, 1, z, F("garden_table")); set_(x - 1, 1, z, F("garden_chair", "east")); set_(x + 1, 1, z, F("garden_chair", "west"))
# 竹垣
for z in range(0, Z):
    for x in (0, X - 1):
        set_(x, 1, z, st("bamboo_fence", waterlogged="false")); set_(x, 2, z, st("bamboo_fence", waterlogged="false"))
for x in range(0, X):
    set_(x, 1, Z - 1, st("bamboo_fence", waterlogged="false")); set_(x, 2, Z - 1, st("bamboo_fence", waterlogged="false"))
for bx in BACK_DOORS:
    for x in range(bx - 1, bx + 2): set_(x, 1, Z - 1, "air"); set_(x, 2, Z - 1, "air")

# ================= 保存 =================
def save(id_, name, desc):
    chars = list("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789#$%&*+-=?@^~<>")
    pal, inv = {".": "minecraft:air"}, {"minecraft:air": "."}
    for i, s in enumerate(sorted(v for v in set(B.values()) if v != "minecraft:air")):
        c = chars[i] if i < len(chars) else chr(0x4E00 + i)
        pal[c] = s; inv[s] = c
    layers = [["".join(inv[B.get((x, y, z), "minecraft:air")] for x in range(X)) for z in range(Z)] for y in range(Y)]
    with open(f"{R}/{id_}.json", "w", encoding="utf-8") as f:
        json.dump({"name": name, "description": desc, "size": [X, Y, Z], "palette": pal, "layers": layers}, f, ensure_ascii=False, indent=0)
    print(id_, name, f"{X}x{Y}x{Z}", sum(1 for v in B.values() if v != "minecraft:air"), "blocks", len(pal), "kinds")

save("guild", "和風ギルド「月灯り亭」", "楼閣風のギルド（64×64）。受付2か所・依頼の掲示板・畳の小上がり・テーブル席・酒樽のバー・光る桜の吹き抜け・畳の宿・ギルドマスターの部屋・池と祠のある中庭")
