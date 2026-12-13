"""町屋の商店（道具屋の仲間）：薬屋・本屋・呉服屋（角地）・米屋・そば屋・骨董屋・素材屋。
python3 tools/gen_shops.py。正面（z=0）が道に面する側。"""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from wa_lib import *

def shell(b, x0, x1, z0, z1, two, noren, op, side=None, floor=FLOOR, roof="gable", over=1):
    """町屋の外側。op=(a,c) 正面の間口、side=(z_a,z_c) 右（x1）側の間口。2階建てなら y=6 が2階の床"""
    b.ground(); b.paving(0, 0, b.X - 1, z0 - 1)
    b.fill(x0, 0, z0, x1, 0, z1, floor)
    b.walls(x0, x1, z0, z1, 1, 5, 4)
    b.lattice(x0, x1, z0, z1, 3, 4)
    b.fill(op[0], 1, z0, op[1], 4, z0, AIR); b.fill(op[0], 5, z0, op[1], 5, z0, beam("x")); b.noren(op[0], op[1], 4, z0, noren)
    if side:
        b.fill(x1, 1, side[0], x1, 4, side[1], AIR); b.fill(x1, 5, side[0], x1, 5, side[1], beam("z"))
        for z in range(side[0], side[1] + 1): b.set(x1, 4, z, F(noren + "_noren", "east"))
    top = 6
    if two:
        b.fill(x0, 6, z0, x1, 6, z1, CEIL)
        b.walls(x0, x1, z0, z1, 7, 10, 4, lower=None)
        b.lattice(x0, x1, z0, z1, 8, 9)
        b.eave(x0 - 1, x1 + 1, z0 - 1, 6)
        if side:
            for z in range(z0 - 1, z1 + 2): b.set(x1 + 1, 6, z, stairs(ROOF, "west"))
        top = 11
    if roof == "gable": b.gable(x0, x1, z0, z1, top, over=over)
    else: b.hip(x0 - over, x1 + over, z0 - over, z1 + over, top, step=1)
    return top

def ladder_up(b, x, z, y1, facing):
    b.fill(x, 1, z, x, y1, z, st("ladder", facing=facing, waterlogged="false"))
def upstairs_room(b, x0, x1, z0, z1, beds=1):
    b.fill(x0 + 1, 6, z0 + 1, x1 - 1, 6, z1 - 1, TATAMI)
    for i in range(beds): b.futon(x0 + 2 + i * 2, 7, z1 - 3)
    b.set(x1 - 2, 7, z0 + 2, F("dark_oak_chabudai")); b.set(x1 - 2, 7, z0 + 3, F("red_zabuton", "north"))
    b.set(x0 + 1, 7, z0 + 1, F("andon", "south", lit="true"))

POT = ["potted_fern", "potted_red_mushroom", "potted_brown_mushroom", "potted_azure_bluet", "potted_blue_orchid", "potted_cornflower", "potted_lily_of_the_valley", "potted_azalea_bush"]

# ---------------- 薬屋 ----------------
b = Build(11, 18, 13, 61)
shell(b, 1, 9, 2, 11, True, "green", (3, 7))
for x in range(2, 9): b.set(x, 1, 7, F("spruce_counter", "north"))
for x in (3, 5, 7): b.set(x, 2, 7, st("brewing_stand", has_bottle_0="false", has_bottle_1="false", has_bottle_2="false"))
for z in range(3, 10):                                    # 薬棚（たんす）
    b.set(2, 1, z, st("barrel", facing="east", open="false")); b.set(2, 2, z, "chiseled_bookshelf" if False else st("barrel", facing="east", open="false"))
    b.set(8, 1, z, st("barrel", facing="west", open="false"))
    b.set(2, 3, z, F("dark_oak_shelf", "east")); b.set(8, 3, z, F("dark_oak_shelf", "west"))
for (i, x) in enumerate(range(3, 8)): b.set(x, 1, 10, "bookshelf" if i % 2 else st("barrel", facing="north", open="false")); b.set(x, 2, 10, POT[i])
b.set(5, 1, 9, st("water_cauldron", level="3"))
for (x, z) in ((0, 1), (10, 1)): b.set(x, 1, z, F("bonsai"))
for (i, x) in enumerate((2, 8)): b.set(x, 1, 1, POT[i + 3])
b.chochin(5, 5, 5, "white")
ladder_up(b, 8, 10, 6, "west"); upstairs_room(b, 1, 9, 2, 11)
b.set(8, 6, 10, st("ladder", facing="west", waterlogged="false"))
b.save("shop_medicine", "薬屋", "醸造台と薬棚の薬屋（11×13）。緑ののれん・2階に住まい")

# ---------------- 本屋 ----------------
b = Build(13, 18, 13, 62)
shell(b, 1, 11, 2, 11, True, "brown", (4, 8))
for z in range(3, 11):
    for y in (1, 2, 3): b.set(2, y, z, "bookshelf"); b.set(10, y, z, "bookshelf")
for x in range(3, 10):
    for y in (1, 2, 3): b.set(x, y, 10, "bookshelf")
b.set(5, 1, 6, st("lectern", facing="north", has_book="false", powered="false")); b.set(7, 1, 6, st("lectern", facing="north", has_book="false", powered="false"))
b.set(6, 1, 8, F("dark_oak_desk", "north")); b.set(6, 1, 9, F("red_zabuton", "north")) if False else None
b.set(6, 4, 10, F("kakejiku_wa", "north"))
b.set(4, 1, 3, F("andon", "south", lit="true")); b.set(8, 1, 3, F("andon", "south", lit="true"))
b.chochin(6, 5, 6, "white")
ladder_up(b, 9, 9, 6, "west"); b.fill(9, 1, 9, 9, 3, 9, st("ladder", facing="west", waterlogged="false"))
upstairs_room(b, 1, 11, 2, 11)
b.set(9, 6, 9, st("ladder", facing="west", waterlogged="false"))
b.save("shop_books", "本屋", "本棚に囲まれた本屋（13×13）。茶色ののれん・書見台")

# ---------------- 呉服屋（角地・入口2つ） ----------------
b = Build(16, 20, 16, 63)
shell(b, 1, 14, 2, 14, True, "purple", (3, 10), side=(5, 11))
b.paving(15, 0, 15, 15)
WOOL = ["red", "orange", "yellow", "lime", "light_blue", "blue", "purple", "magenta", "pink", "white"]
for (i, z) in enumerate(range(4, 14)):
    b.set(2, 1, z, WOOL[i % 10] + "_wool"); b.set(2, 2, z, WOOL[(i + 3) % 10] + "_wool"); b.set(2, 3, z, F("dark_oak_shelf", "east"))
for (i, x) in enumerate(range(3, 13)):
    b.set(x, 1, 13, WOOL[(i + 5) % 10] + "_wool"); b.set(x, 2, 13, WOOL[(i + 7) % 10] + "_wool")
b.set(6, 1, 8, "loom" if False else st("loom", facing="north")); b.set(9, 1, 8, st("loom", facing="north"))
b.fill(5, 0, 5, 10, 0, 10, TATAMI)
for x in range(5, 11): b.set(x, 1, 11, F("dark_oak_counter", "north"))
b.set(7, 2, 11, F("cash_register", "north"))
for x in (4, 11): b.chochin(x, 5, 7, "white")
ladder_up(b, 13, 13, 6, "west")
upstairs_room(b, 1, 14, 2, 14, beds=2)
b.set(13, 6, 13, st("ladder", facing="west", waterlogged="false"))
b.save("shop_kimono", "呉服屋", "角地用の呉服屋（16×16）。正面と右の2か所に入口・色とりどりの反物と機織り")

# ---------------- 米屋（1階建て・寄棟） ----------------
b = Build(13, 14, 13, 64)
shell(b, 1, 11, 2, 11, False, "white", (3, 9), roof="hip")
for (x, z) in ((2, 4), (2, 5), (2, 6), (3, 4), (3, 5), (10, 4), (10, 5), (9, 4)):
    b.set(x, 1, z, "hay_block")
b.set(2, 2, 4, "hay_block"); b.set(10, 2, 4, "hay_block")
for x in range(3, 10): b.set(x, 1, 10, st("barrel", facing="north", open="false"))
b.set(5, 1, 8, st("smoker", facing="north", lit="false")); b.set(7, 1, 8, st("furnace", facing="north", lit="false"))
b.set(6, 1, 8, st("water_cauldron", level="3"))
b.set(9, 1, 7, st("composter", level="7"))
for x in (0, 12): b.set(x, 1, 1, "hay_block"); b.set(x, 2, 1, "hay_block")
b.chochin(6, 5, 5, "white")
b.save("shop_rice", "米屋", "米俵が積まれた米屋（13×13）。白いのれん・かまど")

# ---------------- そば屋 ----------------
b = Build(13, 14, 14, 65)
shell(b, 1, 11, 3, 12, False, "red", (4, 8), over=2)
b.paving(0, 0, 12, 2)
for x in range(3, 10): b.set(x, 1, 8, F("dark_oak_counter", "north"))
for x in (3, 5, 7, 9): b.set(x, 1, 7, F("dark_oak_stool", "north"))
b.set(4, 1, 10, st("smoker", facing="north", lit="false")); b.set(5, 1, 10, st("water_cauldron", level="3")); b.set(6, 1, 10, st("furnace", facing="north", lit="false"))
b.set(8, 1, 10, st("barrel", facing="north", open="false")); b.set(9, 1, 10, st("barrel", facing="north", open="false"))
b.fill(2, 0, 4, 3, 0, 6, TATAMI); b.set(2, 1, 5, F("dark_oak_chabudai")); b.set(3, 1, 5, F("red_zabuton", "west"))
b.fill(9, 0, 4, 10, 0, 6, TATAMI); b.set(10, 1, 5, F("dark_oak_chabudai")); b.set(9, 1, 5, F("red_zabuton", "east"))
for x in (2, 10): b.chochin(x, 4, 1, "red") if False else None
b.fill(0, 5, 1, 12, 5, 1, CEIL)                           # 軒の梁と赤提灯
for x in (1, 4, 8, 11): b.chochin(x, 4, 1, "red")
b.set(6, 3, 12, F("kakejiku_koi", "north"))
b.save("shop_soba", "そば屋", "カウンター席のそば屋（13×14）。赤いのれん・軒に赤提灯")

# ---------------- 骨董屋 ----------------
b = Build(11, 19, 13, 66)
shell(b, 1, 9, 2, 11, True, "black", (4, 6), roof="hip")
for (x, z) in ((3, 5), (7, 5), (3, 8), (7, 8)): b.set(x, 1, z, F("display_case", "north"))
b.set(5, 1, 10, "gold_block"); b.set(5, 2, 10, F("maneki_neko_gold", "north"))
b.set(3, 1, 10, F("daruma_red", "north")); b.set(7, 1, 10, F("daruma_white", "north"))
b.tall(2, 1, 10, "grandfather_clock", "east")
b.set(8, 1, 10, F("kitsune_statue", "west"))
b.set(5, 3, 10, F("kakejiku_fuji", "north"))
for z in (4, 7): b.set(2, 3, z, F("dark_oak_shelf", "east")); b.set(8, 3, z, F("dark_oak_shelf", "west"))
b.chochin(5, 5, 6, "white")
ladder_up(b, 8, 10, 6, "west"); upstairs_room(b, 1, 9, 2, 11)
b.set(8, 6, 10, st("ladder", facing="west", waterlogged="false"))
b.save("shop_antique", "骨董屋", "掛け軸と陳列棚の骨董屋（11×13）。黒いのれん・柱時計")

# ---------------- 素材屋（間口の広い蔵） ----------------
b = Build(17, 14, 14, 67)
shell(b, 1, 15, 2, 12, False, "orange", (2, 14), floor="stone")
b.fill(2, 5, 2, 14, 5, 2, beam("x"))
ORE = ["raw_iron_block", "raw_copper_block", "raw_gold_block", "coal_block", "iron_block", "copper_block"]
for (i, x) in enumerate(range(3, 14, 2)): b.set(x, 1, 5, ORE[i]); b.set(x, 2, 5, st("barrel", facing="up", open="true"))
for z in range(4, 12):                                    # 丸太の山（左）と石材（右）
    for y in (1, 2): b.set(2, y, z, st("oak_log" if z % 2 else "spruce_log", axis="z"))
    for y in (1, 2): b.set(14, y, z, "stone_bricks" if (y + z) % 2 else "polished_andesite")
for x in range(4, 13): b.set(x, 1, 11, st("barrel", facing="north", open="false") if x % 2 else "chest")
b.set(6, 1, 8, "crafting_table"); b.set(8, 1, 8, st("stonecutter", facing="north")); b.set(10, 1, 8, st("anvil", facing="east"))
b.set(8, 1, 9, F("spruce_counter", "north")); b.set(8, 2, 9, F("cash_register", "north"))
for x in (5, 11): b.chochin(x, 4, 7, "white")
for x in (0, 16): b.set(x, 1, 1, st("barrel", facing="up", open="false")); b.set(x, 2, 1, st("barrel", facing="up", open="false"))
b.save("shop_materials", "素材屋", "鉱石・丸太・石材がならぶ素材屋（17×14）。間口が広い蔵・橙ののれん")
