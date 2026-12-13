"""和ファンタジーの町（月灯り亭のまわり）：道キット・商店・屋台・民家・名所。
python3 tools/gen_town.py で data/jsn_craft/houses/*.json を作る。正面（z=0）が道に面する側。"""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from wa_lib import *

# =====================================================================  道キット
RW = 11                                    # 道の幅（月灯り亭の入口と同じ石畳）
def road_base(b, x0, z0, x1, z1):
    b.paving(x0, z0, x1, z1)
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if 3 <= x - x0 <= 7 if (x1 - x0 + 1) == RW else False: b.set(x, 0, z, "polished_andesite")
def clear(b):
    b.fill(0, 1, 0, b.X - 1, b.Y - 1, b.Z - 1, AIR)
def curb(b, side):
    """閉じている側に低い生け垣"""
    n = RW
    for i in range(n):
        x, z = {"north": (i, 0), "south": (i, n - 1), "west": (0, i), "east": (n - 1, i)}[side]
        b.set(x, 1, z, st("azalea_leaves", distance="1", persistent="true", waterlogged="false"))

b = Build(RW, 6, 16, 21); clear(b)
b.paving(0, 0, RW - 1, 15, center=(3, 7))
b.stone_lantern(0, 3); b.stone_lantern(RW - 1, 11)
b.save("road_straight", "道：まっすぐ", "石畳の道（幅11・長さ16）。つなげて使う")

def square(id_, name, closed, lanterns):
    b = Build(RW, 6, RW, 22); clear(b)
    b.paving(0, 0, RW - 1, RW - 1)
    for x in range(3, 8):
        for z in range(3, 8): b.set(x, 0, z, "polished_andesite")
    opened = {"north", "south", "east", "west"} - set(closed)
    for side in opened:                                    # 開いている側へ、真ん中の磨いた石をのばす
        for i in range(3, 8):
            for j in range(0, 3):
                x, z = {"north": (i, j), "south": (i, RW - 1 - j), "west": (j, i), "east": (RW - 1 - j, i)}[side]
                b.set(x, 0, z, "polished_andesite")
    for s in closed: curb(b, s)
    for (x, z) in lanterns: b.stone_lantern(x, z)
    b.save(id_, name, "石畳の道（11×11）。置く向きで回せる")
square("road_corner", "道：曲がり角", ["north", "west"], [(0, 0)])
square("road_t", "道：T字路", ["north"], [(0, 0), (RW - 1, 0)])
square("road_cross", "道：十字路", [], [(0, 0), (RW - 1, 0), (0, RW - 1), (RW - 1, RW - 1)])

# 広場（真ん中に噴水と桜）
b = Build(21, 10, 21, 23); clear(b)
b.paving(0, 0, 20, 20)
for x in range(21):
    for z in range(21):
        if (x - 10) ** 2 + (z - 10) ** 2 <= 20: b.set(x, 0, z, "polished_andesite")
b.fill(8, 1, 8, 12, 1, 12, slab("stone_brick")); b.set(10, 1, 10, "stone_bricks")
b.set(10, 2, 10, F("fountain"))
for (x, z, f) in ((10, 6, "south"), (10, 14, "north"), (6, 10, "east"), (14, 10, "west")): b.set(x, 1, z, F("spruce_bench", f))
for (x, z) in ((2, 2), (18, 2), (2, 18), (18, 18)): b.sakura(x, z, 4, 2)
for (x, z) in ((6, 6), (14, 6), (6, 14), (14, 14)): b.stone_lantern(x, z)
b.save("road_plaza", "道：広場", "噴水と桜のある広場（21×21）。四方に道がつながる")

# =====================================================================  商店
def machiya_front(b, x0, x1, z, y_top, open0, open1, noren_color):
    """店先：開いた間口とのれん"""
    b.fill(open0, 1, z, open1, y_top - 1, z, AIR)
    b.fill(open0, y_top, z, open1, y_top, z, beam("x"))
    b.noren(open0, open1, y_top - 1, z, noren_color)

# ---- 鍛冶屋 ----
b = Build(15, 16, 13, 31); b.ground(); b.paving(0, 0, 14, 1)
b.fill(1, 0, 2, 13, 0, 11, "stone")
b.walls(1, 13, 2, 11, 1, 5, 4)
b.lattice(1, 13, 2, 11, 3, 4)
machiya_front(b, 1, 13, 2, 5, 3, 11, "black")
b.gable(1, 13, 2, 11, 6)
# 炉と煙突
b.fill(2, 1, 9, 5, 2, 10, STONE); b.set(3, 2, 9, "magma_block"); b.set(4, 2, 9, "magma_block")
b.fill(2, 3, 9, 5, 3, 10, STONE)
b.fill(3, 4, 10, 4, 13, 10, "bricks"); b.set(3, 14, 10, st("campfire", lit="true", signal_fire="false", facing="north", waterlogged="false"))
b.set(6, 1, 9, st("blast_furnace", facing="north", lit="false")); b.set(7, 1, 9, st("furnace", facing="north", lit="false"))
b.set(6, 1, 6, st("anvil", facing="east")); b.set(8, 1, 6, "smithing_table")
b.set(10, 1, 6, st("grindstone", face="floor", facing="north")); b.set(11, 1, 9, st("water_cauldron", level="3"))
for z in (4, 5): b.set(12, 1, z, st("barrel", facing="west", open="false")); b.set(12, 2, z, st("barrel", facing="west", open="false"))
b.set(12, 1, 7, F("dark_oak_shelf", "west")) if False else None
for x in (4, 9): b.chochin(x, 5, 5, "white")
b.set(2, 1, 4, F("andon", "east", lit="true"))
b.set(1, 1, 1, st("chain", axis="y", waterlogged="false")) if False else None
b.save("shop_smith", "鍛冶屋", "炉と金床のある鍛冶屋（15×13）。黒いのれん")

# ---- 道具屋（2階建て） ----
b = Build(13, 18, 13, 32); b.ground(); b.paving(0, 0, 12, 1)
b.fill(1, 0, 2, 11, 0, 11, FLOOR)
b.walls(1, 11, 2, 11, 1, 5, 5)
b.fill(1, 6, 2, 11, 6, 11, CEIL)
b.walls(1, 11, 2, 11, 7, 10, 5, lower=None)
b.lattice(1, 11, 2, 11, 3, 4, 5); b.lattice(1, 11, 2, 11, 8, 9, 5)
machiya_front(b, 1, 11, 2, 5, 3, 9, "blue")
b.eave(0, 12, 1, 6)
b.gable(1, 11, 2, 11, 11)
for x in range(3, 10): b.set(x, 1, 8, F("spruce_counter", "north"))
b.set(4, 2, 8, F("cash_register", "north")); b.set(8, 2, 8, F("maneki_neko", "north"))
for z in range(4, 10):
    b.set(2, 3, z, F("dark_oak_shelf", "east")); b.set(10, 3, z, F("dark_oak_shelf", "west"))
for (x, z) in ((3, 4), (9, 4)): b.set(x, 1, z, F("display_case", "north"))
for x in range(3, 10): b.set(x, 1, 10, st("barrel", facing="north", open="false") if x % 2 else "chest")
b.fill(10, 1, 10, 10, 6, 10, st("ladder", facing="west", waterlogged="false")); b.set(10, 6, 10, st("ladder", facing="west", waterlogged="false"))
b.fill(2, 6, 3, 10, 6, 10, CEIL); b.set(10, 6, 10, st("ladder", facing="west", waterlogged="false"))
b.fill(2, 6, 3, 9, 6, 9, TATAMI)
b.futon(3, 7, 4); b.set(6, 7, 6, F("dark_oak_chabudai")); b.set(6, 7, 7, F("red_zabuton", "north"))
b.set(9, 7, 4, F("andon", "south", lit="true"))
b.chochin(6, 5, 5, "white")
b.save("shop_tools", "道具屋", "2階建ての道具屋（13×13）。カウンター・棚・陳列棚・2階に住まい")

# ---- 茶屋 ----
b = Build(15, 12, 14, 33); b.ground(); b.paving(0, 0, 14, 3)
b.fill(1, 0, 4, 13, 0, 12, FLOOR)
b.walls(1, 13, 4, 12, 1, 4, 4)
b.lattice(1, 13, 4, 12, 2, 3)
machiya_front(b, 1, 13, 4, 4, 4, 10, "green")
b.fill(2, 1, 5, 12, 1, 11, TATAMI)
b.fill(4, 1, 5, 10, 1, 5, stairs("spruce", "south"))
b.gable(1, 13, 4, 12, 5, over=2)
# 外の縁台（赤い毛氈）と番傘
for (x0, x1) in ((1, 4), (10, 13)):
    for x in range(x0, x1 + 1):
        b.set(x, 1, 2, slab("spruce")); b.set(x, 2, 2, "red_carpet") if False else b.set(x, 1, 2, slab("spruce"))
    for x in range(x0, x1 + 1): b.set(x, 2, 2, "red_carpet")
b.tall(0, 1, 1, "parasol"); b.tall(14, 1, 1, "parasol")
b.set(7, 1, 1, F("daruma_red", "north"))
for (cx, cz) in ((4, 8), (10, 8)):
    b.set(cx, 2, cz, F("dark_oak_chabudai"))
    for (dx, dz, f) in ((-1, 0, "east"), (1, 0, "west"), (0, 1, "north")): b.set(cx + dx, 2, cz + dz, F("red_zabuton", f))
b.set(7, 2, 10, F("irori", lit="true"))
b.set(12, 2, 11, "cake"); b.set(2, 2, 11, F("bonsai"))
b.set(7, 3, 11, F("kakejiku_koi", "north"))
for x in (4, 10): b.chochin(x, 4, 7, "red")
b.save("shop_tea", "茶屋", "縁台と番傘のある茶屋（15×14）。中は畳と囲炉裏")

# =====================================================================  屋台
def stall(id_, name, colors, goods, desc):
    b = Build(7, 6, 6, len(id_) * 7); b.ground("polished_andesite")
    for (x, z) in ((1, 1), (5, 1), (1, 4), (5, 4)): b.fill(x, 1, z, x, 3, z, fence("spruce"))
    for x in range(0, 7):
        for z in range(0, 6):
            c = colors[(x // 1) % 2]
            y = 4 if z <= 2 else 5
            b.set(x, y, z, c + "_wool" if z not in (2, 3) else c + "_wool")
    for x in range(0, 7): b.set(x, 4, 3, AIR)
    b.fill(0, 4, 3, 6, 4, 3, AIR)
    for x in range(0, 7): b.set(x, 5, 3, colors[x % 2] + "_wool")
    for x in range(2, 5): b.set(x, 1, 1, slab("spruce", "top"))
    goods(b)
    b.set(3, 1, 3, F("spruce_stool"))
    b.save(id_, name, desc)
def g_fish(b):
    b.set(2, 2, 1, "dried_kelp_block"); b.set(3, 2, 1, st("water_cauldron", level="3")); b.set(4, 2, 1, st("barrel", facing="up", open="true"))
    b.set(1, 1, 3, st("barrel", facing="up", open="false")); b.set(5, 1, 3, "blue_ice" if False else st("barrel", facing="up", open="false"))
def g_veg(b):
    b.set(2, 2, 1, "melon"); b.set(3, 2, 1, "pumpkin"); b.set(4, 2, 1, "hay_block")
    b.set(1, 1, 3, st("composter", level="7")); b.set(5, 1, 3, "carved_pumpkin" if False else "hay_block")
def g_sweet(b):
    b.set(2, 2, 1, "cake"); b.set(3, 2, 1, F("bonsai")); b.set(4, 2, 1, "cake")
    b.set(1, 1, 3, "honey_block"); b.set(5, 1, 3, st("barrel", facing="up", open="false"))
def g_lantern(b):
    for x in (2, 3, 4): b.set(x, 2, 1, LANTERN if x != 3 else F("andon", lit="true"))
    for x in (1, 3, 5): b.chochin(x, 3, 2, "red" if x != 3 else "white")
stall("stall_fish", "屋台：魚屋", ["blue", "white"], g_fish, "青い屋根の魚屋の屋台（7×6）")
stall("stall_veg", "屋台：八百屋", ["lime", "white"], g_veg, "緑の屋根の八百屋の屋台（7×6）")
stall("stall_sweets", "屋台：甘味処", ["pink", "white"], g_sweet, "桃色の屋根の甘味の屋台（7×6）")
stall("stall_lantern", "屋台：提灯屋", ["red", "white"], g_lantern, "赤い屋根の提灯屋の屋台（7×6）")

# =====================================================================  民家
# ---- 小 ----
b = Build(11, 10, 11, 41); b.ground()
b.fill(1, 0, 2, 9, 0, 9, FLOOR)
b.walls(1, 9, 2, 9, 1, 4, 4)
b.lattice(1, 9, 2, 9, 2, 3)
b.fill(1, 1, 1, 9, 1, 1, slab("spruce"))                  # 縁側
b.fill(2, 1, 2, 8, 3, 2, AIR); b.fill(2, 4, 2, 8, 4, 2, beam("x"))
for x in (2, 4, 6): b.door(x, 1, 2, "shoji", "north", "left" if x % 4 == 2 else "right")
b.door(8, 1, 2, "shoji", "north", "right"); b.fill(3, 1, 2, 3, 3, 2, "white_stained_glass_pane"); b.fill(5, 1, 2, 5, 3, 2, "white_stained_glass_pane"); b.fill(7, 1, 2, 7, 3, 2, "white_stained_glass_pane")
b.fill(2, 0, 3, 8, 0, 8, TATAMI)
b.futon(2, 1, 6); b.futon(4, 1, 6)
b.set(6, 1, 4, F("dark_oak_chabudai")); b.set(6, 1, 5, F("red_zabuton", "north")); b.set(7, 1, 4, F("red_zabuton", "west"))
b.set(8, 1, 8, F("andon", "north", lit="true")); b.set(2, 1, 3, F("house_plant"))
b.set(5, 2, 8, F("kakejiku_wa", "north"))
b.gable(1, 9, 2, 9, 5)
b.set(0, 1, 0, F("bonsai")); b.set(10, 1, 0, F("bonsai"))
b.save("house_small", "民家（小）", "縁側と障子の小さな和風の家（11×11）。畳・布団2つ")

# ---- 大 ----
b = Build(17, 19, 16, 42); b.ground()
b.paving(7, 0, 9, 2)
b.fill(1, 0, 3, 15, 0, 13, FLOOR)
b.walls(1, 15, 3, 13, 1, 5, 4)
b.lattice(1, 15, 3, 13, 2, 4)
b.fill(1, 1, 2, 15, 1, 2, slab("spruce"))
b.fill(7, 1, 3, 9, 4, 3, AIR); b.door(7, 1, 3, "shoji", "north", "left"); b.door(9, 1, 3, "shoji", "north", "right")
b.set(8, 1, 3, "white_stained_glass_pane"); b.set(8, 2, 3, "white_stained_glass_pane"); b.set(8, 3, 3, "white_stained_glass_pane"); b.fill(7, 4, 3, 9, 4, 3, beam("x"))
b.fill(1, 6, 3, 15, 6, 13, CEIL)
b.walls(1, 15, 3, 13, 7, 10, 4, lower=None)
b.lattice(1, 15, 3, 13, 8, 9)
b.eave(0, 16, 2, 6)
b.gable(1, 15, 3, 13, 11)
# 1階：ふすまで2部屋＋台所
for z in range(4, 13): b.set(8, 1, z, F("fusuma", "east", half="lower", hinge="left", open="false")) if False else None
for z in (6, 10):
    b.door(8, 1, z, "fusuma", "east")
for z in (4, 5, 7, 8, 9, 11, 12): b.fill(8, 1, z, 8, 2, z, CEIL)
b.fill(8, 3, 4, 8, 5, 12, CEIL)
b.fill(2, 0, 4, 7, 0, 12, TATAMI)
b.set(4, 1, 7, F("kotatsu")); b.set(4, 1, 6, F("red_zabuton", "south")); b.set(4, 1, 8, F("red_zabuton", "north"))
b.set(2, 1, 12, F("dark_oak_wardrobe", "east", half="lower")); b.set(2, 2, 12, F("dark_oak_wardrobe", "east", half="upper"))
b.set(5, 3, 12, F("kakejiku_fuji", "north")); b.set(2, 1, 4, F("andon", "east", lit="true"))
# 台所（右）
b.set(14, 1, 12, st("furnace", facing="west", lit="false")); b.set(14, 1, 11, st("smoker", facing="west", lit="false"))
b.set(14, 1, 10, "crafting_table"); b.set(14, 1, 9, st("barrel", facing="west", open="false")); b.set(14, 1, 8, st("water_cauldron", level="3"))
b.set(11, 1, 7, F("dark_oak_table")); b.set(10, 1, 7, F("dark_oak_chair", "east")); b.set(12, 1, 7, F("dark_oak_chair", "west"))
b.set(14, 1, 4, F("house_plant"))
# 2階：寝室
b.fill(2, 6, 4, 14, 6, 12, TATAMI)
b.fill(13, 1, 12, 13, 6, 12, st("ladder", facing="north", waterlogged="false"))
for x in (3, 5, 7): b.futon(x, 7, 9)
b.set(11, 7, 5, F("dark_oak_desk", "north")); b.set(11, 7, 6, F("red_zabuton", "north"))
b.set(2, 7, 4, F("andon", "south", lit="true")); b.set(14, 7, 4, F("andon", "south", lit="true"))
b.chochin(4, 5, 8, "white"); b.chochin(12, 5, 6, "white")
# 前庭
b.set(2, 1, 0, F("bonsai")); b.set(14, 1, 0, F("bonsai")); b.stone_lantern(4, 1); b.stone_lantern(12, 1)
b.save("house_large", "民家（大）", "2階建ての大きな和風の家（17×16）。こたつ・台所・2階に布団3つ")

# =====================================================================  名所
# ---- 神社 ----
b = Build(23, 18, 34, 51); b.ground()
b.paving(8, 0, 14, 21, center=(10, 12))
for px in (6, 16):                                         # 大鳥居
    b.fill(px, 1, 2, px, 10, 2, RED); b.set(px, 1, 2, "black_concrete")
b.fill(5, 9, 2, 17, 9, 2, RED); b.fill(4, 11, 2, 18, 11, 2, "black_concrete"); b.fill(5, 10, 2, 17, 10, 2, RED)
b.set(4, 11, 2, stairs("blackstone", "east")); b.set(18, 11, 2, stairs("blackstone", "west")); b.set(11, 10, 2, "gold_block")
for z in (6, 11, 16): b.stone_lantern(7, z); b.stone_lantern(15, z)
b.set(9, 1, 18, F("kitsune_statue", "east")); b.set(13, 1, 18, F("kitsune_statue", "west"))
b.fill(8, 0, 18, 8, 0, 18, "polished_andesite"); b.fill(14, 0, 18, 14, 0, 18, "polished_andesite")
# 手水舎（左）
b.fill(2, 0, 9, 5, 0, 12, "polished_andesite")
b.fill(3, 1, 10, 4, 1, 11, "stone_bricks"); b.set(3, 1, 10, st("water_cauldron", level="3")); b.set(4, 1, 11, st("water_cauldron", level="3"))
for (x, z) in ((2, 9), (5, 9), (2, 12), (5, 12)): b.fill(x, 1, z, x, 3, z, RED)
b.fill(1, 4, 8, 6, 4, 13, slab(ROOF)); b.fill(2, 5, 9, 5, 5, 12, slab(ROOF))
# 本殿
b.fill(4, 0, 21, 18, 1, 31, STONE)
b.fill(9, 1, 20, 13, 1, 20, stairs("stone_brick", "south"))
b.walls(6, 16, 23, 30, 2, 6, 2, lower=None, wall=CEIL)
for x in range(6, 17, 2): b.fill(x, 2, 23, x, 6, 23, RED)
for z in range(23, 31, 2): b.fill(6, 2, z, 6, 6, z, RED); b.fill(16, 2, z, 16, 6, z, RED)
b.fill(8, 2, 23, 14, 5, 23, AIR)
b.fill(5, 2, 22, 17, 2, 22, slab("spruce", "top")) if False else b.fill(5, 1, 22, 17, 1, 22, slab("spruce", "top"))
for x in range(5, 18): b.set(x, 2, 21, RAIL) if x not in (9, 10, 11, 12, 13) else None
b.fill(7, 2, 24, 15, 2, 29, TATAMI)
b.set(11, 2, 24, st("barrel", facing="up", open="false"))   # 賽銭箱
b.set(11, 5, 23, st("bell", attachment="ceiling", facing="north", powered="false"))
b.fill(8, 5, 22, 14, 5, 22, "white_wool")                 # しめ縄
b.set(11, 3, 29, "gold_block"); b.set(11, 4, 29, F("kitsune_statue", "north"))
b.set(9, 3, 28, F("andon", lit="true")); b.set(13, 3, 28, F("andon", lit="true"))
b.hip(4, 18, 21, 32, 7, step=2)
b.fill(5, 7, 22, 17, 7, 31, CEIL) if False else None
for (x, z) in ((2, 20), (20, 20), (2, 31), (20, 31), (2, 4), (20, 4)): b.sakura(x, z, 4, 2)
b.save("shrine", "神社", "大鳥居・石灯籠・手水舎・狐の像と本殿の神社（23×34）")

# ---- 見張り櫓 ----
b = Build(9, 20, 9, 52); b.ground("polished_andesite")
LOGY = st("spruce_log", axis="y")
for (x, z) in ((1, 1), (7, 1), (1, 7), (7, 7)): b.fill(x, 1, z, x, 15, z, LOGY)
for y in (5, 10):
    for i in range(2, 7):
        for (x, z) in ((i, 1), (i, 7), (1, i), (7, i)): b.set(x, y, z, fence("spruce"))
b.fill(4, 1, 4, 4, 12, 4, LOGY)
b.fill(4, 1, 3, 4, 12, 3, st("ladder", facing="north", waterlogged="false"))
b.fill(0, 12, 0, 8, 12, 8, "spruce_planks"); b.set(4, 12, 3, st("ladder", facing="north", waterlogged="false"))
b.set(4, 12, 4, "spruce_planks")
for i in range(0, 9):
    for (x, z) in ((i, 0), (i, 8), (0, i), (8, i)): b.set(x, 13, z, RAIL)
b.hip(0, 8, 0, 8, 16, step=1)
b.fill(1, 16, 1, 7, 16, 7, AIR); b.hip(0, 8, 0, 8, 16, step=1)
b.set(4, 15, 4, st("bell", attachment="ceiling", facing="north", powered="false"))
b.fill(4, 16, 4, 4, 16, 4, CEIL)
for (x, z) in ((1, 1), (7, 7)): b.set(x, 14, z, LOGY)
b.set(2, 13, 2, LANTERN); b.set(6, 13, 6, LANTERN)
b.chochin(2, 15, 6, "red"); b.chochin(6, 15, 2, "red")
b.fill(2, 15, 2, 6, 15, 6, AIR); b.set(4, 15, 4, st("bell", attachment="ceiling", facing="north", powered="false"))
b.fill(1, 16, 1, 7, 16, 7, CEIL); b.hip(0, 8, 0, 8, 17, step=1)
b.save("watchtower", "見張り櫓", "はしごで登る見張り櫓（9×9・高さ20）。上に鐘")

# ---- 銭湯 ----
b = Build(21, 18, 19, 53); b.ground(); b.paving(0, 0, 20, 1)
b.fill(1, 0, 2, 19, 0, 17, FLOOR)
b.walls(1, 19, 2, 17, 1, 6, 3)
b.lattice(1, 19, 2, 17, 4, 5, 3)
for (x0, c) in ((3, "blue"), (14, "red")):                # 男湯・女湯の入口
    b.fill(x0, 1, 2, x0 + 3, 4, 2, AIR); b.fill(x0, 5, 2, x0 + 3, 5, 2, beam("x")); b.noren(x0, x0 + 3, 4, 2, c)
b.fill(10, 1, 3, 10, 6, 17, CEIL)                          # 真ん中の仕切り
b.set(10, 1, 4, F("dark_oak_counter", "north")); b.set(10, 2, 4, F("cash_register", "north"))   # 番台
b.fill(10, 1, 3, 10, 3, 3, AIR); b.set(10, 3, 3, beam("x"))
for side in ((2, 9), (11, 18)):
    x0, x1 = side
    for x in range(x0, x1 + 1, 2): b.set(x, 1, 7, st("barrel", facing="north", open="false")); b.set(x, 2, 7, st("barrel", facing="north", open="false"))
    b.set(x0 + 1, 1, 5, F("spruce_bench", "south")); b.set(x1 - 1, 1, 5, F("spruce_bench", "south"))
    # 湯船
    b.fill(x0, 0, 10, x1, 0, 16, "smooth_stone")
    b.fill(x0 + 1, 0, 11, x1 - 1, 0, 15, st("water", level="0"))
    b.fill(x0, 1, 10, x1, 1, 10, slab("smooth_stone"))
    b.fill(x0, 1, 10, x0, 1, 16, slab("smooth_stone")); b.fill(x1, 1, 10, x1, 1, 16, slab("smooth_stone"))
    b.set((x0 + x1) // 2, 3, 17, F("kakejiku_fuji", "north")) if False else None
for x in range(2, 19):                                     # 富士の壁画（奥の壁）
    for y in (2, 3, 4):
        if x == 10: continue
        b.set(x, y, 17, "light_blue_concrete" if y < 4 else "white_concrete")
for (x, y) in ((5, 3), (6, 3), (6, 4), (5, 4), (14, 3), (15, 3), (14, 4), (15, 4)): b.set(x, y, 17, "blue_concrete")
b.gable(1, 19, 2, 17, 7)
b.fill(16, 1, 18, 17, 15, 18, "bricks"); b.set(16, 16, 18, st("campfire", lit="true", signal_fire="false", facing="north", waterlogged="false"))
for x in (5, 15): b.chochin(x, 6, 6, "white")
b.save("bathhouse", "銭湯", "男湯・女湯と番台、富士の壁画のある銭湯（21×19）")
