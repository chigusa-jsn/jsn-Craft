"""竜宮楼と同じ色合いの家：竜宮の家（小）・竜宮の屋敷（大・2階建て）・竜宮の離れ（池の上）。
白壁・朱の柱・金の帯・緑青の瓦（waxed oxidized copper）・金のしゃちほこ・軒の赤提灯。"""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from wa_lib import *

TEAL = "waxed_oxidized_cut_copper"
GOLD = "gold_block"
BAND = "yellow_concrete"

def palace_walls(b, x0, x1, z0, z1, y0, y1, step=3):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            for z in (z0, z1): b.set(x, y, z, BAND if y == y1 else WHITE)
        for z in range(z0, z1 + 1):
            for x in (x0, x1): b.set(x, y, z, BAND if y == y1 else WHITE)
    for x in list(range(x0, x1 + 1, step)) + [x1]:
        for z in (z0, z1): b.fill(x, y0, z, x, y1, z, RED)
    for z in list(range(z0, z1 + 1, step)) + [z1]:
        for x in (x0, x1): b.fill(x, y0, z, x, y1, z, RED)
def teal_roof(b, x0, x1, z0, z1, y, over=2, step=1, stop=lambda x, z: False, gold=True):
    b.hip(x0 - over, x1 + over, z0 - over, z1 + over, y, mat=TEAL, step=step, stop=stop)
    for (x, z) in ((x0 - over, z0 - over), (x1 + over, z0 - over), (x0 - over, z1 + over), (x1 + over, z1 + over)):
        b.set(x, y + 1, z, slab(TEAL))
    if gold:
        cells = [(x, yy, z) for (x, yy, z), v in b.B.items() if TEAL in v and x0 - over <= x <= x1 + over and z0 - over <= z <= z1 + over]
        top = max(c[1] for c in cells)
        ridge = [c for c in cells if c[1] == top]
        xs = sorted(set(c[0] for c in ridge)); zz = ridge[0][2]
        b.set(xs[0], top + 1, zz, GOLD); b.set(xs[-1], top + 1, zz, GOLD)
        for x in xs[1:-1]: b.set(x, top + 1, zz, slab(TEAL))
def eave_lanterns(b, x0, x1, z0, z1, y, every=2):
    for x in range(x0 - 1, x1 + 2, every):
        for z in (z0 - 1, z1 + 1):
            if b.get(x, y + 1, z) != AIR: b.chochin(x, y, z, "red")
    for z in range(z0 + 1, z1, every):
        for x in (x0 - 1, x1 + 1):
            if b.get(x, y + 1, z) != AIR: b.chochin(x, y, z, "red")
def fill_attic(b, x0, x1, z0, z1, ylo):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            top = next((y for y in range(ylo, b.Y) if TEAL in b.get(x, y, z)), None)
            if top:
                for y in range(ylo, top):
                    if b.get(x, y, z) == AIR: b.set(x, y, z, CEIL)

# ---------------- 竜宮の家（小） ----------------
b = Build(15, 14, 15, 81); b.ground()
b.paving(6, 0, 8, 2, center=(6, 8))
x0, x1, z0, z1 = 2, 12, 3, 12
b.fill(x0 - 1, 0, z0 - 1, x1 + 1, 0, z1 + 1, STONE); b.fill(x0, 0, z0, x1, 0, z1, "dark_oak_planks")
palace_walls(b, x0, x1, z0, z1, 1, 5)
b.lattice(x0, x1, z0, z1, 2, 3, 3)
b.fill(6, 1, z0, 8, 3, z0, AIR); b.noren(6, 8, 3, z0, "red")
b.fill(x0 + 1, 6, z0 + 1, x1 - 1, 6, z1 - 1, CEIL)
teal_roof(b, x0, x1, z0, z1, 6, over=2, step=1)
fill_attic(b, x0, x1, z0, z1, 7)
eave_lanterns(b, x0, x1, z0, z1, 5, 3)
b.fill(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, TATAMI)
b.futon(4, 1, 9); b.futon(6, 1, 9)
b.set(9, 1, 6, F("dark_oak_chabudai")); b.set(9, 1, 7, F("red_zabuton", "north")); b.set(10, 1, 6, F("red_zabuton", "west"))
b.set(11, 1, 11, F("andon", "north", lit="true")); b.set(3, 1, 4, F("andon", "south", lit="true"))
b.set(7, 3, 11, F("kakejiku_koi", "north")); b.set(11, 1, 4, F("maneki_neko_gold", "west"))
for x in (5, 9): b.set(x, 1, 1, F("bonsai"))
b.save("ryugu_house_small", "竜宮の家（小）", "竜宮楼と同じ色の小さな家（15×15）。白壁・朱の柱・青緑の瓦・金のしゃちほこ")

# ---------------- 竜宮の屋敷（大・2階建て） ----------------
b = Build(21, 24, 21, 82); b.ground()
x0, x1, z0, z1 = 3, 17, 6, 17
# 前庭の小さな池と赤い橋
for x in range(1, 20):
    for z in range(0, 5):
        if 0.0 + ((x - 10) / 9.5) ** 2 + ((z - 2) / 2.4) ** 2 < 1: b.set(x, 0, z, st("water", level="0"))
for z in range(0, 5):
    arch = 1 if 1 <= z <= 3 else 0
    b.fill(9, 0, z, 11, 0, z, "mangrove_planks")
    if arch: b.fill(9, 1, z, 11, 1, z, slab("mangrove"))
    b.set(8, 1 + arch, z, RAIL); b.set(12, 1 + arch, z, RAIL); b.set(8, arch, z, "mangrove_planks"); b.set(12, arch, z, "mangrove_planks")
b.fill(9, 0, 5, 11, 0, 5, "polished_andesite")
b.fill(x0 - 1, 0, z0 - 1, x1 + 1, 0, z1 + 1, STONE); b.fill(x0, 0, z0, x1, 0, z1, "dark_oak_planks")
palace_walls(b, x0, x1, z0, z1, 1, 5)
b.lattice(x0, x1, z0, z1, 2, 3, 3)
b.fill(9, 1, z0, 11, 3, z0, AIR); b.noren(9, 11, 3, z0, "red")
b.fill(8, 1, z0 - 1, 8, 4, z0 - 1, GOLD); b.fill(12, 1, z0 - 1, 12, 4, z0 - 1, GOLD); b.fill(8, 4, z0 - 1, 12, 4, z0 - 1, GOLD)
b.fill(x0, 6, z0, x1, 6, z1, CEIL)
# 下の屋根（ひさし）と2階
inner = lambda x, z: x0 + 2 <= x <= x1 - 2 and z0 + 2 <= z <= z1 - 2
teal_roof(b, x0, x1, z0, z1, 6, over=2, step=2, stop=inner, gold=False)
U0, U1, W0, W1 = x0 + 2, x1 - 2, z0 + 2, z1 - 2
fill_attic(b, x0, x1, z0, z1, 7)
for x in range(U0, U1 + 1):
    for z in range(W0, W1 + 1):
        for y in range(7, 9):
            if b.get(x, y, z) == M(CEIL) and not (x in (U0, U1) or z in (W0, W1)): b.set(x, y, z, AIR)
palace_walls(b, U0, U1, W0, W1, 8, 12)
b.lattice(U0, U1, W0, W1, 9, 11, 3)
b.fill(U0 + 1, 7, W0 + 1, U1 - 1, 7, W1 - 1, TATAMI)
b.fill(U0 + 1, 13, W0 + 1, U1 - 1, 13, W1 - 1, CEIL)
teal_roof(b, U0, U1, W0, W1, 13, over=2, step=1)
fill_attic(b, U0, U1, W0, W1, 14)
eave_lanterns(b, x0, x1, z0, z1, 5, 3); eave_lanterns(b, U0, U1, W0, W1, 12, 3)
# 1階：広間
b.fill(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, TATAMI)
b.fill(9, 0, z0 + 1, 11, 0, z1 - 4, "red_carpet") if False else b.fill(9, 1, z0 + 1, 11, 1, z0 + 3, "red_carpet")
for (cx, cz) in ((6, 11), (14, 11)):
    b.set(cx, 1, cz, F("dark_oak_chabudai"))
    for (dx, dz, f) in ((-1, 0, "east"), (1, 0, "west"), (0, 1, "north"), (0, -1, "south")): b.set(cx + dx, 1, cz + dz, F("red_zabuton", f))
b.set(10, 1, 15, F("irori", lit="true"))
b.set(10, 3, 16, F("kakejiku_fuji", "north"))
for (x, z) in ((4, 7), (16, 7), (4, 16), (16, 16)): b.set(x, 1, z, F("andon", lit="true"))
b.tall(16, 1, 12, "grandfather_clock", "west")
b.fill(4, 1, 16, 4, 7, 16, st("ladder", facing="east", waterlogged="false")) if False else None
# 2階へのはしご（2階の部屋の中に出る。柱にかける）
LX, LZ = U0 + 1, W1 - 1
b.fill(LX, 1, LZ + 1, LX, 6, LZ + 1, st("dark_oak_log", axis="y"))
b.fill(LX, 1, LZ, LX, 7, LZ, st("ladder", facing="north", waterlogged="false"))
b.set(LX, 7, LZ + 1, CEIL)
# 2階：寝室
for x in (7, 9, 11): b.futon(x, 8, 13)
b.set(13, 8, 10, F("dark_oak_desk", "north")); b.set(13, 8, 11, F("red_zabuton", "north"))
b.set(U0 + 1, 8, W0 + 1, F("andon", "south", lit="true")); b.set(U1 - 1, 8, W0 + 1, F("andon", "south", lit="true"))
b.set(10, 10, W1 - 1, F("kakejiku_wa", "north"))
for (x, z) in ((1, 19), (19, 19)): b.sakura(x, z, 4, 2)
b.save("ryugu_house_large", "竜宮の屋敷（大）", "竜宮楼と同じ色の2階建ての屋敷（21×21）。前庭に池と赤い橋・二重の青緑の屋根")

# ---------------- 竜宮の離れ（池の上） ----------------
b = Build(19, 14, 21, 83); b.ground()
for x in range(1, 18):
    for z in range(3, 20):
        edge = x in (1, 17) or z in (3, 19)
        b.set(x, 0, z, b.r.choice(["mossy_stone_bricks", "stone_bricks"]) if edge else st("water", level="0"))
for x in range(3, 16, 5): b.set(x, 1, 17, "lily_pad"); b.set(x + 1, 1, 5, "lily_pad")
x0, x1, z0, z1 = 5, 13, 8, 16
for x in list(range(x0, x1 + 1, 4)) + [x1]:
    for z in (z0, z1): b.fill(x, 0, z, x, 0, z, RED)
b.fill(x0, 1, z0, x1, 1, z1, "dark_oak_planks")            # 水の上の床
for x in range(x0 - 1, x1 + 2):
    for z in (z0 - 1, z1 + 1): b.set(x, 1, z, "dark_oak_planks"); b.set(x, 2, z, RAIL)
for z in range(z0 - 1, z1 + 2):
    for x in (x0 - 1, x1 + 1): b.set(x, 1, z, "dark_oak_planks"); b.set(x, 2, z, RAIL)
palace_walls(b, x0, x1, z0, z1, 2, 6, 4)
b.lattice(x0, x1, z0, z1, 3, 5, 4)
b.fill(8, 2, z0, 10, 4, z0, AIR); b.noren(8, 10, 4, z0, "red"); b.fill(8, 2, z0 - 1, 10, 2, z0 - 1, AIR)
b.fill(x0 + 1, 7, z0 + 1, x1 - 1, 7, z1 - 1, CEIL)
teal_roof(b, x0, x1, z0, z1, 7, over=2, step=1)
fill_attic(b, x0, x1, z0, z1, 8)
eave_lanterns(b, x0, x1, z0, z1, 6, 2)
b.fill(x0 + 1, 1, z0 + 1, x1 - 1, 1, z1 - 1, TATAMI)
b.set(9, 2, 12, F("dark_oak_chabudai")); b.set(9, 2, 13, F("red_zabuton", "north")); b.set(8, 2, 12, F("red_zabuton", "east")); b.set(10, 2, 12, F("red_zabuton", "west"))
b.set(9, 4, z1 - 1, F("kakejiku_koi", "north")); b.set(x0 + 1, 2, z1 - 1, F("andon", lit="true")); b.set(x1 - 1, 2, z1 - 1, F("andon", lit="true"))
b.set(x1 - 1, 2, z0 + 1, F("bonsai", "west"))
# 正面の赤い橋（地面→離れ）
b.paving(7, 0, 11, 2)
for z in range(3, z0 - 1):
    b.fill(8, 1, z, 10, 1, z, "mangrove_planks"); b.set(7, 2, z, RAIL); b.set(11, 2, z, RAIL)
    b.set(7, 1, z, "mangrove_planks"); b.set(11, 1, z, "mangrove_planks")
b.fill(8, 1, 2, 10, 1, 2, stairs("mangrove", "south"))
for (x, z) in ((2, 1), (16, 1)): b.stone_lantern(x, z)
b.save("ryugu_pavilion", "竜宮の離れ", "池の上に浮かぶ竜宮楼と同じ色の離れ（19×21）。赤い橋でわたる")
