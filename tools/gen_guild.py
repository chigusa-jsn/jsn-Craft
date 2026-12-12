"""和ファンタジーのギルド（家キット用の設計図）。
座標：x=左右、y=高さ（0=床。地面と同じ高さ）、z=0 が正面（入口の側・北）。置くときに回る。
楼閣風の2階建て＋望楼。1階：受付（番台）・依頼の掲示板・居酒屋（小上がり）・酒樽のバー。
真ん中は望楼まで吹き抜けで、光る大木（桜）が立つ。2階：回廊・部屋・ギルドマスターの部屋。裏に池と赤い橋の中庭。"""
import json, os, math, random
R = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/data/jsn_craft/houses")
random.seed(7)

X, Y, Z = 47, 42, 48
B = {}
def M(s): return s if ":" in s else "minecraft:" + s
def st(name, **p):
    n = M(name)
    if not p: return n
    return n + "[" + ",".join(f"{k}={v}" for k, v in p.items()) + "]"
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
WHITE = "white_concrete"
PILLAR = st("dark_oak_log", axis="y")
STONE = "stone_bricks"
FLOOR = "spruce_planks"
CEIL = "dark_oak_planks"
ROOF = "deepslate_tile"
RAIL = st("mangrove_fence", waterlogged="false")
RED = "red_concrete"
def beam(axis): return st("stripped_dark_oak_log", axis=axis)

# ================= 外まわり =================
# 敷地の床（石畳）
fill(0, 0, 0, X - 1, 0, Z - 1, "grass_block")
fill(1, 0, 0, X - 2, 0, 6, "stone_bricks")
for x in range(1, X - 1):
    for z in range(0, 7):
        if random.random() < 0.18: set_(x, 0, z, random.choice(["cracked_stone_bricks", "mossy_stone_bricks", "polished_andesite"]))
# 入口の道
fill(20, 0, 0, 26, 0, 6, "polished_andesite")

# 鳥居（入口の手前）
for px in (17, 29):
    fill(px, 1, 1, px, 8, 1, RED)
    set_(px, 1, 1, "black_concrete")
fill(16, 7, 1, 30, 7, 1, RED)                         # 貫
fill(15, 9, 1, 31, 9, 1, "black_concrete")            # 笠木
fill(16, 8, 1, 30, 8, 1, RED)
set_(15, 9, 1, stairs("blackstone", "east")); set_(31, 9, 1, stairs("blackstone", "west"))
set_(23, 8, 1, "gold_block")                           # 額（ギルドの紋章）

# 石灯籠（4つ）
def stone_lantern(x, z):
    set_(x, 1, z, "polished_andesite")
    set_(x, 2, z, st("andesite_wall", up="true", north="none", south="none", east="none", west="none", waterlogged="false"))
    set_(x, 3, z, "chiseled_stone_bricks")
    set_(x, 4, z, LANTERN)
    set_(x, 5, z, slab("andesite"))
for (x, z) in ((14, 3), (32, 3)): stone_lantern(x, z)

# ================= 本館 1階 =================
X0, X1, Z0, Z1 = 3, 43, 7, 38          # 1階の外壁
fill(X0 - 1, 0, Z0 - 1, X1 + 1, 0, Z1 + 1, STONE)     # 石の土台
fill(X0, 0, Z0, X1, 0, Z1, FLOOR)
for y in range(1, 8):
    for x in range(X0, X1 + 1):
        for z in (Z0, Z1):
            set_(x, y, z, STONE if y <= 2 else WHITE)
    for z in range(Z0, Z1 + 1):
        for x in (X0, X1):
            set_(x, y, z, STONE if y <= 2 else WHITE)
# 柱（5ブロックごと）と梁
for x in list(range(X0, X1 + 1, 5)) + [X1]:
    for z in (Z0, Z1): fill(x, 1, z, x, 7, z, PILLAR)
for z in list(range(Z0, Z1 + 1, 5)) + [Z1]:
    for x in (X0, X1): fill(x, 1, z, x, 7, z, PILLAR)
for x in range(X0, X1 + 1):
    for z in (Z0, Z1):
        if get(x, 7, z) != M(PILLAR): set_(x, 7, z, beam("x"))
for z in range(Z0, Z1 + 1):
    for x in (X0, X1):
        if get(x, 7, z) != M(PILLAR): set_(x, 7, z, beam("z"))
# 窓（柱と柱のあいだ）
def windows(y0, y1, xs, zs):
    for x in xs:
        for z in zs:
            for y in range(y0, y1 + 1):
                if get(x, y, z) == M(WHITE): set_(x, y, z, "glass_pane")
for x0 in range(X0, X1, 5):
    windows(4, 5, range(x0 + 2, x0 + 4), (Z0, Z1))
for z0 in range(Z0, Z1, 5):
    windows(4, 5, (X0, X1), range(z0 + 2, z0 + 4))

# 正面の入口（のれん）
fill(21, 1, Z0, 25, 5, Z0, "air")
fill(21, 6, Z0, 25, 6, Z0, beam("x"))
for x in range(21, 26):
    set_(x, 6, Z0 - 1, st("red_wall_banner", facing="north"))
set_(20, 4, Z0 - 1, st("lantern", hanging="false", waterlogged="false"))
fill(20, 1, Z0 - 1, 20, 3, Z0 - 1, st("dark_oak_fence", waterlogged="false"))
fill(26, 1, Z0 - 1, 26, 3, Z0 - 1, st("dark_oak_fence", waterlogged="false"))
set_(26, 4, Z0 - 1, LANTERN)
# 正面の看板（入口の上）
fill(19, 8, Z0 - 1, 27, 9, Z0 - 1, "dark_oak_planks")
fill(21, 8, Z0 - 2, 25, 9, Z0 - 2, st("dark_oak_wall_sign", facing="north", waterlogged="false"))
set_(23, 10, Z0 - 1, "gold_block")
# 裏口（左右の2か所。番台の真後ろはふさぐ）
BACK_DOORS = (13, 33)
for bx in BACK_DOORS:
    fill(bx - 1, 1, Z1, bx + 1, 4, Z1, "air")
    fill(bx - 1, 5, Z1, bx + 1, 5, Z1, beam("x"))
    set_(bx - 2, 4, Z1 + 1, LANTERN); set_(bx + 2, 4, Z1 + 1, LANTERN)
    fill(bx - 2, 1, Z1 + 1, bx - 2, 3, Z1 + 1, st("dark_oak_fence", waterlogged="false"))
    fill(bx + 2, 1, Z1 + 1, bx + 2, 3, Z1 + 1, st("dark_oak_fence", waterlogged="false"))

# ================= 1階の庇（ひさし） =================
# 2階の壁は内側へ2ブロック下がる
U0, U1, W0, W1 = X0 + 2, X1 - 2, Z0 + 2, Z1 - 2     # 2階の外壁
def ring_roof(x0, x1, z0, z1, ys, mat):
    """x0..x1, z0..z1 の外側に、ys[d] の高さで屋根をめぐらせる（d=0 が外壁のすぐ外）"""
    for d, y in enumerate(ys):
        a0, a1, b0, b1 = x0 - 1 - d, x1 + 1 + d, z0 - 1 - d, z1 + 1 + d
        for x in range(a0, a1 + 1):
            for z in range(b0, b1 + 1):
                if a0 < x < a1 and b0 < z < b1: continue
                # いちばん近い辺に向かって下がる
                dists = {"south": z - b0, "north": b1 - z, "east": x - a0, "west": a1 - x}
                face = min(dists, key=dists.get)
                set_(x, y, z, stairs(mat, face))
# 1階の屋根：2階の壁の外を 4 列（1階の壁の上〜外へ2）
ring_roof(U0, U1, W0, W1, [10, 9, 9, 8], ROOF)
# 軒の四すみを1段はね上げる（反り）
def upturn(x0, x1, z0, z1, d, y, mat):
    a0, a1, b0, b1 = x0 - 1 - d, x1 + 1 + d, z0 - 1 - d, z1 + 1 + d
    for (cx, cz, f1, f2) in ((a0, b0, "south", "east"), (a1, b0, "south", "west"), (a0, b1, "north", "east"), (a1, b1, "north", "west")):
        set_(cx, y + 1, cz, slab(mat, "bottom"))
        for k in (1, 2):
            set_(cx + (k if cx == a0 else -k), y + 1, cz, slab(mat, "bottom")) if k == 1 else None
            set_(cx, y + 1, cz + (k if cz == b0 else -k), slab(mat, "bottom")) if k == 1 else None
upturn(U0, U1, W0, W1, 3, 8, ROOF)
# 軒先の赤い縁取り（一番外の下）
# ================= 2階 =================
fill(X0 + 1, 8, Z0 + 1, X1 - 1, 8, Z1 - 1, FLOOR)      # 2階の床（1階の天井）
AT0, AT1, AZ0, AZ1 = 16, 30, 15, 29                    # 吹き抜け
fill(AT0, 8, AZ0, AT1, 8, AZ1, "air")
for y in range(9, 15):
    for x in range(U0, U1 + 1):
        for z in (W0, W1): set_(x, y, z, WHITE)
    for z in range(W0, W1 + 1):
        for x in (U0, U1): set_(x, y, z, WHITE)
for x in list(range(U0, U1 + 1, 4)) + [U1]:
    for z in (W0, W1): fill(x, 9, z, x, 14, z, PILLAR)
for z in list(range(W0, W1 + 1, 4)) + [W1]:
    for x in (U0, U1): fill(x, 9, z, x, 14, z, PILLAR)
for x0 in range(U0, U1, 4):
    windows(10, 12, range(x0 + 1, x0 + 4), (W0, W1))
for z0 in range(W0, W1, 4):
    windows(10, 12, (U0, U1), range(z0 + 1, z0 + 4))
# 2階の天井
fill(U0 + 1, 15, W0 + 1, U1 - 1, 15, W1 - 1, CEIL)
fill(AT0, 15, AZ0, AT1, 15, AZ1, "air")
# 吹き抜けの手すり（赤）
for x in range(AT0 - 1, AT1 + 2):
    for z in (AZ0 - 1, AZ1 + 1): set_(x, 9, z, RAIL)
for z in range(AZ0 - 1, AZ1 + 2):
    for x in (AT0 - 1, AT1 + 1): set_(x, 9, z, RAIL)

# ================= 2階の屋根（寄棟）と望楼 =================
T0, T1, TZ0, TZ1 = AT0 - 1, AT1 + 1, AZ0 - 1, AZ1 + 1   # 望楼の壁
def hip_ring(x0, x1, z0, z1, y_base, stop, mat, step=2):
    """外側の四角から内側へ、step ブロックごとに1段上がる屋根。stop(x,z) が真の所は作らない"""
    d = 0
    while True:
        a0, a1, b0, b1 = x0 + d, x1 - d, z0 + d, z1 - d
        if a0 > a1 or b0 > b1: break
        y = y_base + d // step
        any_ = False
        for x in range(a0, a1 + 1):
            for z in range(b0, b1 + 1):
                if a0 < x < a1 and b0 < z < b1: continue
                if stop(x, z): continue
                dists = {"south": z - b0, "north": b1 - z, "east": x - a0, "west": a1 - x}
                face = min(dists, key=dists.get)
                set_(x, y, z, stairs(mat, face))
                any_ = True
                # 屋根の下を埋める（すき間ができないように）
                if d % step == step - 1 or d == 0:
                    pass
        if not any_: break
        d += 1
    return
in_tower = lambda x, z: T0 <= x <= T1 and TZ0 <= z <= TZ1
hip_ring(U0 - 1, U1 + 1, W0 - 1, W1 + 1, 15, in_tower, ROOF, step=2)
upturn(U0, U1, W0, W1, 0, 15, ROOF)
# 屋根の下の段差を板でふさぐ（雨もり防止の見た目）
for x in range(U0, U1 + 1):
    for z in range(W0, W1 + 1):
        if in_tower(x, z): continue
        top = None
        for y in range(Y - 1, 15, -1):
            if "stairs" in get(x, y, z): top = y; break
        if top:
            for y in range(16, top):
                if get(x, y, z) == "minecraft:air": set_(x, y, z, CEIL)
# 望楼の壁
TY0, TY1 = 16, 27
for y in range(TY0 - 1, TY1 + 1):
    for x in range(T0, T1 + 1):
        for z in (TZ0, TZ1): set_(x, y, z, WHITE)
    for z in range(TZ0, TZ1 + 1):
        for x in (T0, T1): set_(x, y, z, WHITE)
for x in list(range(T0, T1 + 1, 4)) + [T1]:
    for z in (TZ0, TZ1): fill(x, TY0 - 1, z, x, TY1, z, PILLAR)
for z in list(range(TZ0, TZ1 + 1, 4)) + [TZ1]:
    for x in (T0, T1): fill(x, TY0 - 1, z, x, TY1, z, PILLAR)
for x0 in range(T0, T1, 4):
    windows(22, 25, range(x0 + 1, x0 + 4), (TZ0, TZ1))
for z0 in range(TZ0, TZ1, 4):
    windows(22, 25, (T0, T1), range(z0 + 1, z0 + 4))
# 望楼のまわりの縁側（赤い手すり）
for x in range(T0 - 1, T1 + 2):
    for z in (TZ0 - 1, TZ1 + 1):
        if get(x, 21, z) == "minecraft:air": set_(x, 21, z, RAIL)
for z in range(TZ0 - 1, TZ1 + 2):
    for x in (T0 - 1, T1 + 1):
        if get(x, 21, z) == "minecraft:air": set_(x, 21, z, RAIL)
for x in range(T0 - 1, T1 + 2):
    for z in range(TZ0 - 1, TZ1 + 2):
        if not in_tower(x, z) and get(x, 20, z) == "minecraft:air": set_(x, 20, z, slab("spruce", "top"))
# 望楼の屋根（反りのある寄棟）
ring_roof(T0 + 1, T1 - 1, TZ0 + 1, TZ1 - 1, [TY1 + 2, TY1 + 1, TY1 + 1], ROOF)
upturn(T0 + 1, T1 - 1, TZ0 + 1, TZ1 - 1, 2, TY1 + 1, ROOF)
hip_ring(T0, T1, TZ0, TZ1, TY1 + 3, lambda x, z: False, ROOF, step=1)
# 棟の金の飾り
top_y = max(y for (x, y, z) in B if B[(x, y, z)].startswith("minecraft:deepslate_tile_stairs") and in_tower(x, z))
cx, cz = (T0 + T1) // 2, (TZ0 + TZ1) // 2
for x in range(T0 + 7, T1 - 6):
    set_(x, top_y + 1, cz, slab(ROOF, "bottom"))
set_(T0 + 7, top_y + 1, cz, "gold_block"); set_(T1 - 7, top_y + 1, cz, "gold_block")
set_(T0 + 7, top_y + 2, cz, st("end_rod", facing="up")); set_(T1 - 7, top_y + 2, cz, st("end_rod", facing="up"))
# 望楼の天井（屋根の裏）
fill(T0 + 1, TY1 + 1, TZ0 + 1, T1 - 1, TY1 + 1, TZ1 - 1, CEIL)

# ================= 吹き抜けの光る大木（桜） =================
tx, tz = 23, 22
fill(tx - 3, 0, tz - 3, tx + 3, 0, tz + 3, "moss_block")
for (dx, dz) in ((-3, -3), (3, -3), (-3, 3), (3, 3)): set_(tx + dx, 0, tz + dz, "mossy_stone_bricks")
for x in range(tx - 3, tx + 4):
    for z in (tz - 4, tz + 4): set_(x, 1, z, slab("mossy_stone_brick"))
for z in range(tz - 4, tz + 5):
    for x in (tx - 4, tx + 4): set_(x, 1, z, slab("mossy_stone_brick"))
for (dx, dz) in ((-2, 0), (2, 1), (0, -2), (1, 2), (-1, 2)): set_(tx + dx, 1, tz + dz, random.choice(["pink_tulip", "lily_of_the_valley", "allium"]))
LOG = st("cherry_log", axis="y")
fill(tx, 1, tz, tx + 1, 13, tz + 1, LOG)
# 根
for (dx, dz, ax) in ((-1, 0, "x"), (2, 1, "x"), (0, -1, "z"), (1, 2, "z")):
    set_(tx + dx, 1, tz + dz, st("cherry_log", axis=ax))
# 枝
for (dx, dz, ax, y) in ((-1, 0, "x", 11), (-2, 0, "x", 12), (2, 1, "x", 10), (3, 1, "x", 11), (0, -1, "z", 12), (0, -2, "z", 13), (1, 2, "z", 11), (1, 3, "z", 12)):
    set_(tx + dx, y, tz + dz, st("cherry_log", axis=ax))
LEAF = st("cherry_leaves", distance="1", persistent="true", waterlogged="false")
for x in range(tx - 7, tx + 9):
    for y in range(10, 22):
        for z in range(tz - 7, tz + 9):
            dx, dy, dz = x - tx - 0.5, (y - 15) * 1.4, z - tz - 0.5
            r = math.sqrt(dx * dx + dy * dy + dz * dz)
            if r < 6.8 + random.random() * 0.8 and get(x, y, z) == "minecraft:air" and not (AT0 <= x <= AT1 and AZ0 <= z <= AZ1) is False:
                if r > 5.8 or random.random() < 0.55:
                    set_(x, y, z, LEAF)
                if 2.5 < r < 5.5 and random.random() < 0.06:
                    set_(x, y, z, "shroomlight")
# 葉から垂れる光（ほたる）
for _ in range(14):
    x, z = tx + random.randint(-5, 6), tz + random.randint(-5, 6)
    for y in range(9, 1, -1):
        if get(x, y + 1, z) == M(LEAF) and get(x, y, z) == "minecraft:air":
            set_(x, y, z, st("cave_vines", age="25", berries="true"))
            break

# ================= 吹き抜けのつり灯り =================
for (lx, lz) in ((AT0 + 1, AZ0 + 1), (AT1 - 1, AZ0 + 1), (AT0 + 1, AZ1 - 1), (AT1 - 1, AZ1 - 1)):
    fill(lx, 13, lz, lx, TY1, lz, CHAIN)
    set_(lx, 12, lz, LANTERN_H)

# ================= 1階のなか =================
# 天井のつり灯り
for x in range(X0 + 3, X1 - 1, 6):
    for z in range(Z0 + 3, Z1 - 1, 6):
        if AT0 - 1 <= x <= AT1 + 1 and AZ0 - 1 <= z <= AZ1 + 1: continue
        set_(x, 7, z, LANTERN_H)
# 受付（番台）：奥の真ん中
cz = 33
fill(17, 1, cz, 29, 1, cz, st("spruce_stairs", facing="south", half="top", shape="straight", waterlogged="false"))
fill(17, 1, cz, 17, 1, cz + 3, "spruce_planks"); fill(29, 1, cz, 29, 1, cz + 3, "spruce_planks")
fill(18, 2, cz, 28, 2, cz, st("spruce_slab", type="bottom", waterlogged="false"))
for x in (18, 23, 28): set_(x, 2, cz, LANTERN)
set_(20, 2, cz, "bell" if False else st("spruce_slab", type="bottom", waterlogged="false"))
set_(26, 2, cz, st("lectern", facing="north", has_book="false", powered="false"))
fill(23, 1, cz + 1, 23, 1, cz + 1, "air")
# 受付の後ろの棚
for x in range(17, 30):
    set_(x, 1, Z1 - 1, random.choice(["bookshelf", "barrel", "chiseled_bookshelf" if False else "bookshelf"]) if x % 2 else st("barrel", facing="north", open="false"))
# 依頼の掲示板：受付の後ろの壁（紙の札）
fill(17, 2, Z1 - 1, 29, 6, Z1 - 1, "dark_oak_planks")
fill(17, 7, Z1 - 1, 29, 7, Z1 - 1, beam("x"))
for x in range(18, 29):
    for y in range(3, 6):
        if random.random() < 0.55:
            set_(x, y, Z1 - 2, st("birch_trapdoor", facing="north", half="top", open="true", powered="false", waterlogged="false"))
fill(17, 6, Z1 - 2, 29, 6, Z1 - 2, st("spruce_trapdoor", facing="north", half="top", open="false", powered="false", waterlogged="false"))
set_(23, 6, Z1 - 2, "gold_block")
# 居酒屋：左の手前（小上がり＝畳）
fill(X0 + 1, 1, Z0 + 1, 13, 1, 17, slab("bamboo_mosaic"))
fill(X0 + 1, 1, 18, 13, 1, 18, st("bamboo_mosaic_stairs", facing="south", half="bottom", shape="straight", waterlogged="false"))
for (cx_, cz_) in ((7, 10), (11, 10), (7, 15), (11, 15)):
    set_(cx_, 2, cz_, st("spruce_trapdoor", facing="north", half="bottom", open="false", powered="false", waterlogged="false"))
    for (dx, dz, f) in ((-1, 0, "east"), (1, 0, "west")):
        set_(cx_ + dx, 2, cz_ + dz, st("red_carpet"))
# 居酒屋：テーブル席（左の奥）
for (cx_, cz_) in ((7, 23), (12, 23), (7, 29), (12, 29)):
    set_(cx_, 1, cz_, st("spruce_fence", waterlogged="false"))
    set_(cx_, 2, cz_, st("spruce_pressure_plate", powered="false"))
    set_(cx_ - 1, 1, cz_, stairs("spruce", "east")); set_(cx_ + 1, 1, cz_, stairs("spruce", "west"))
    set_(cx_, 1, cz_ - 1, stairs("spruce", "south")); set_(cx_, 1, cz_ + 1, stairs("spruce", "north"))
# 酒樽のバー：右側
for z in range(Z0 + 2, 28):
    set_(X1 - 1, 1, z, st("barrel", facing="west", open="false"))
    set_(X1 - 1, 2, z, st("barrel", facing="west", open="false"))
    if z % 3 == 0: set_(X1 - 1, 3, z, LANTERN)
fill(X1 - 4, 1, Z0 + 2, X1 - 4, 1, 27, st("spruce_stairs", facing="east", half="top", shape="straight", waterlogged="false"))
fill(X1 - 4, 2, Z0 + 2, X1 - 4, 2, 27, st("spruce_slab", type="bottom", waterlogged="false"))
for z in range(Z0 + 3, 27, 2): set_(X1 - 6, 1, z, stairs("spruce", "east"))
for z in range(Z0 + 4, 27, 6): set_(X1 - 4, 2, z, LANTERN)
# 入口わきの番傘（赤）と植木
for (px, pz) in ((19, Z0 + 2), (27, Z0 + 2)):
    set_(px, 1, pz, "potted_cherry_sapling" if False else st("flower_pot"))
    set_(px, 1, pz, "potted_azalea_bush")

# 2階への階段（奥の左右）
for k in range(1, 9):
    z = Z1 - 1 - (k - 1)
    for x in (X0 + 1, X0 + 2):
        set_(x, k, z, stairs("spruce", "north"))
        for yy in range(k + 1, 9):
            if get(x, yy, z) in (M(FLOOR),): set_(x, yy, z, "air")
    for x in (X1 - 2, X1 - 1):
        set_(x, k, z, stairs("spruce", "north"))
        for yy in range(k + 1, 9):
            if get(x, yy, z) in (M(FLOOR),): set_(x, yy, z, "air")
for z in range(Z1 - 8, Z1):
    for x in (X0 + 1, X0 + 2, X1 - 2, X1 - 1):
        if get(x, 8, z) == M(FLOOR): set_(x, 8, z, "air")
# 2階の床の穴のふち（手すり）
for z in range(Z1 - 8, Z1):
    set_(X0 + 3, 9, z, RAIL); set_(X1 - 3, 9, z, RAIL)
# 階段の上の2階は、壁の内側まで来る（2階の壁は X0+2 なので、階段の穴の外は1階の屋根の下）

# ================= 2階のなか =================
for x in range(U0 + 3, U1 - 1, 6):
    for z in range(W0 + 3, W1 - 1, 6):
        if AT0 - 1 <= x <= AT1 + 1 and AZ0 - 1 <= z <= AZ1 + 1: continue
        set_(x, 14, z, LANTERN_H)
# 部屋の仕切り（障子：白いガラス＋木の枠）。回廊は吹き抜けのまわり2マス
def shoji_x(x, z0, z1):
    for z in range(z0, z1 + 1):
        for y in range(9, 15):
            set_(x, y, z, PILLAR if (z - z0) % 4 == 0 or y == 14 else "white_stained_glass_pane")
def shoji_z(z, x0, x1):
    for x in range(x0, x1 + 1):
        for y in range(9, 15):
            set_(x, y, z, PILLAR if (x - x0) % 4 == 0 or y == 14 else "white_stained_glass_pane")
# 正面側の部屋（吹き抜けの手前）
shoji_z(AZ0 - 3, U0 + 1, U1 - 1)
for x in range(U0 + 6, U1 - 1, 7): shoji_x(x, W0 + 1, AZ0 - 4)
# 入口（各部屋）
for x in range(U0 + 3, U1 - 1, 7): fill(x, 9, AZ0 - 3, x, 10, AZ0 - 3, "air")
# 奥：ギルドマスターの部屋
shoji_z(AZ1 + 3, AT0, AT1)
shoji_x(AT0, AZ1 + 3, W1 - 1); shoji_x(AT1, AZ1 + 3, W1 - 1)
fill(23, 9, AZ1 + 3, 23, 10, AZ1 + 3, "air")
fill(20, 9, W1 - 2, 26, 9, W1 - 2, st("dark_oak_stairs", facing="north", half="top", shape="straight", waterlogged="false"))
set_(23, 9, W1 - 3, stairs("dark_oak", "south"))
fill(AT0 + 1, 9, W1 - 1, AT1 - 1, 11, W1 - 1, "bookshelf")
set_(20, 10, W1 - 2, LANTERN); set_(26, 10, W1 - 2, LANTERN)
fill(AT0 + 1, 9, AZ1 + 4, AT1 - 1, 9, AZ1 + 4, "red_carpet")
set_(23, 12, W1 - 1, "gold_block")
# 左右の奥の部屋（宿）
for (x0, x1) in ((U0 + 1, AT0 - 3), (AT1 + 3, U1 - 1)):
    shoji_z(AZ1 + 3, x0, x1)
    fill((x0 + x1) // 2, 9, AZ1 + 3, (x0 + x1) // 2, 10, AZ1 + 3, "air")
# 左右の部屋（回廊の外）
shoji_x(AT0 - 3, AZ0 - 2, AZ1 + 2); shoji_x(AT1 + 3, AZ0 - 2, AZ1 + 2)
for z in (AZ0 + 2, AZ1 - 2):
    fill(AT0 - 3, 9, z, AT0 - 3, 10, z, "air"); fill(AT1 + 3, 9, z, AT1 + 3, 10, z, "air")
# 部屋のふとん（赤いじゅうたん）とあかり
for (x, z) in ((U0 + 3, AZ0 + 3), (U0 + 3, AZ1 - 3), (U1 - 3, AZ0 + 3), (U1 - 3, AZ1 - 3), (U0 + 3, W0 + 3), (U1 - 3, W0 + 3)):
    fill(x - 1, 9, z - 1, x + 1, 9, z + 1, "white_carpet")
# 階段の上がり口は部屋の仕切りをぬく
for z in range(Z1 - 9, Z1):
    for y in range(9, 12):
        for x in (X0 + 1, X0 + 2, X0 + 3, X1 - 3, X1 - 2, X1 - 1):
            if "glass" in get(x, y, z) or get(x, y, z) == M(PILLAR) and x not in (U0, U1): set_(x, y, z, "air")

# ================= 裏の中庭 =================
G0 = Z1 + 2
fill(1, 0, G0, X - 2, 0, Z - 1, "grass_block")
# 池
for x in range(8, 39):
    for z in range(G0 + 1, Z - 1):
        dx, dz = (x - 23) / 15.0, (z - (G0 + 4)) / 3.6
        r = dx * dx + dz * dz
        if r < 1.0: set_(x, 0, z, st("water", level="0"))
        elif r < 1.35: set_(x, 0, z, random.choice(["mossy_cobblestone", "cobblestone", "andesite"]))
# 裏口からの道と、左右の赤い橋
for bx in BACK_DOORS:
    wet = [z for z in range(Z1 + 1, Z - 1) if any("water" in get(bx + k, 0, z) for k in (-2, -1, 0, 1, 2))]
    for z in range(Z1 + 1, Z - 1):
        if wet and wet[0] - 1 <= z <= wet[-1] + 1:          # 池の上は赤い反り橋
            arch = 1 if wet[0] + 1 <= z <= wet[-1] - 1 else 0
            fill(bx - 1, 0, z, bx + 1, 0, z, "mangrove_planks")
            if arch: fill(bx - 1, 1, z, bx + 1, 1, z, slab("mangrove"))
            set_(bx - 2, 1 + arch, z, RAIL); set_(bx + 2, 1 + arch, z, RAIL)
            set_(bx - 2, arch, z, "mangrove_planks"); set_(bx + 2, arch, z, "mangrove_planks")
        else:
            fill(bx - 1, 0, z, bx + 1, 0, z, "polished_andesite")
# 池の真ん中に小島と灯籠
fill(22, 0, G0 + 3, 24, 0, G0 + 5, "moss_block")
stone_lantern(23, G0 + 4)
# 桜の小さな木（左右）
for (sx, sz) in ((4, G0 + 5), (42, G0 + 5)):
    fill(sx, 1, sz, sx, 4, sz, LOG)
    for x in range(sx - 2, sx + 3):
        for y in range(4, 7):
            for z in range(sz - 2, sz + 3):
                if abs(x - sx) + abs(z - sz) + abs(y - 5) <= 3 and get(x, y, z) == "minecraft:air": set_(x, y, z, LEAF)
# 外の竹垣（左右と裏）
for z in range(0, Z):
    for x in (0, X - 1):
        set_(x, 1, z, st("bamboo_fence", waterlogged="false")); set_(x, 2, z, st("bamboo_fence", waterlogged="false"))
for x in range(0, X):
    set_(x, 1, Z - 1, st("bamboo_fence", waterlogged="false")); set_(x, 2, Z - 1, st("bamboo_fence", waterlogged="false"))
for bx in BACK_DOORS:
    for x in range(bx - 1, bx + 2): set_(x, 1, Z - 1, "air"); set_(x, 2, Z - 1, "air")

# ================= 保存 =================
def save(id_, name, desc):
    chars = [c for c in "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789#$%&*+-=?@^~<>"]
    pal, inv = {".": "minecraft:air"}, {"minecraft:air": "."}
    i = 0
    for s in sorted(set(B.values())):
        if s == "minecraft:air": continue
        c = chars[i] if i < len(chars) else chr(0x4E00 + i)
        i += 1
        pal[c] = s; inv[s] = c
    layers = [["".join(inv[B.get((x, y, z), "minecraft:air")] for x in range(X)) for z in range(Z)] for y in range(Y)]
    with open(f"{R}/{id_}.json", "w", encoding="utf-8") as f:
        json.dump({"name": name, "description": desc, "size": [X, Y, Z], "palette": pal, "layers": layers}, f, ensure_ascii=False, indent=0)
    n = sum(1 for v in B.values() if v != "minecraft:air")
    print(id_, name, f"{X}x{Y}x{Z}", n, "blocks", len(pal), "kinds")

save("guild", "和風ギルド「月灯り亭」", "楼閣風のギルド。受付・依頼の掲示板・居酒屋・酒樽のバー・光る桜の吹き抜け・2階の宿とギルドマスターの部屋・池のある中庭")
