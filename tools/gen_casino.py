"""竜宮城風のカジノ「竜宮楼」。池と赤い橋→楼門→中庭→大広間の御殿。
屋根は緑青の銅（青緑の瓦）＋金の飾り、軒に赤提灯。中は柱と灯りだけの広いホール（内装は自由に）。"""
import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from wa_lib import *

TEAL = "waxed_oxidized_cut_copper"
GOLD = "gold_block"
X, Y, Z = 45, 34, 48
b = Build(X, Y, Z, 71)
b.ground()
CX = X // 2                                              # 22

# ---------------- 池と赤い橋 ----------------
b.paving(CX - 4, 0, CX + 4, 1)
for x in range(1, X - 1):
    for z in range(2, 9):
        edge = z in (2, 8) or x in (1, X - 2)
        b.set(x, 0, z, b.r.choice(["mossy_stone_bricks", "stone_bricks"]) if edge else st("water", level="0"))
for x in range(4, X - 4, 6):                              # 蓮っぽい葉
    b.set(x, 1, 5, "lily_pad") if b.get(x, 0, 5).startswith("minecraft:water") else None
for z in range(2, 9):
    arch = 1 if 4 <= z <= 6 else 0
    b.fill(CX - 3, 0, z, CX + 3, 0, z, "mangrove_planks")
    if arch: b.fill(CX - 3, 1, z, CX + 3, 1, z, slab("mangrove"))
    b.set(CX - 4, 1 + arch, z, RAIL); b.set(CX + 4, 1 + arch, z, RAIL)
    b.set(CX - 4, arch, z, "mangrove_planks"); b.set(CX + 4, arch, z, "mangrove_planks")
for x in (CX - 4, CX + 4):
    b.set(x, 2, 2, F("chochin_red", lit="true")) if False else None
    b.fill(x, 1, 1, x, 2, 1, RED); b.chochin(x, 3, 1, "red") if False else b.set(x, 3, 1, LANTERN)

# ---------------- 楼門（2階建ての門） ----------------
G0, G1, GZ0, GZ1 = CX - 7, CX + 7, 9, 13
b.paving(1, 9, X - 2, 19)
b.fill(G0, 0, GZ0, G1, 0, GZ1, "polished_andesite")
for x in (G0, G0 + 4, G1 - 4, G1):
    for z in (GZ0, GZ1): b.fill(x, 1, z, x, 6, z, RED)
for x in range(G0, G1 + 1):                               # 左右の白壁（真ん中は通り道）
    if G0 < x < G0 + 4 or G1 - 4 < x < G1:
        for z in range(GZ0, GZ1 + 1): b.fill(x, 1, z, x, 6, z, WHITE)
for z in range(GZ0 + 1, GZ1):
    for x in (G0, G1): b.fill(x, 1, z, x, 6, z, WHITE)
b.fill(G0, 7, GZ0, G1, 7, GZ1, CEIL)                      # 1層目の天井
b.hip(G0 - 2, G1 + 2, GZ0 - 2, GZ1 + 2, 8, mat=TEAL, step=1, stop=lambda x, z: G0 <= x <= G1 and GZ0 <= z <= GZ1)
for x in range(G0 - 2, G1 + 3):                           # 1層目の屋根の下の段差を埋める
    for z in range(GZ0 - 2, GZ1 + 3):
        if b.get(x, 8, z) == AIR and not (G0 <= x <= G1 and GZ0 <= z <= GZ1): pass
# 2層目（縁側つき）
U0, U1 = G0 + 1, G1 - 1
for x in range(G0 - 1, G1 + 2):
    for z in range(GZ0 - 1, GZ1 + 2):
        if b.get(x, 8, z) == AIR or not (G0 - 1 <= x <= G1 + 1 and GZ0 - 1 <= z <= GZ1 + 1): pass
b.fill(G0, 8, GZ0, G1, 8, GZ1, "spruce_planks")
for x in range(G0, G1 + 1):
    for z in (GZ0, GZ1): b.set(x, 9, z, RAIL)
for z in range(GZ0, GZ1 + 1):
    for x in (G0, G1): b.set(x, 9, z, RAIL)
for x in (U0 + 1, U1 - 1):
    for z in (GZ0 + 1, GZ1 - 1): b.fill(x, 9, z, x, 12, z, RED)
b.fill(U0 + 2, 9, GZ0 + 1, U1 - 2, 12, GZ0 + 1, WHITE); b.fill(U0 + 2, 9, GZ1 - 1, U1 - 2, 12, GZ1 - 1, WHITE)
b.fill(U0 + 1, 10, GZ0 + 1, U1 - 1, 11, GZ0 + 1, "glass_pane") if False else None
for x in range(U0 + 3, U1 - 2, 2): b.fill(x, 10, GZ0 + 1, x, 11, GZ0 + 1, "glass_pane")
b.hip(G0 - 1, G1 + 1, GZ0 - 1, GZ1 + 1, 13, mat=TEAL, step=1)
for x in (G0 - 1, G1 + 1): b.set(x, 14, GZ0 - 1, slab(TEAL)); b.set(x, 14, GZ1 + 1, slab(TEAL))
ridge = max(y for (x, y, z), v in b.B.items() if TEAL in v and GZ0 <= z <= GZ1)
b.set(G0 + 2, ridge + 1, (GZ0 + GZ1) // 2, GOLD); b.set(G1 - 2, ridge + 1, (GZ0 + GZ1) // 2, GOLD)
b.sign(CX - 3, CX + 3, 7, GZ0 - 1)                        # 門の額
b.set(CX, 6, GZ0 - 1, GOLD)
for x in range(G0 - 1, G1 + 2, 2): b.chochin(x, 7, GZ0 - 2, "red") if b.get(x, 8, GZ0 - 2) != AIR else None

# ---------------- 中庭 ----------------
for (x, z) in ((6, 16), (X - 7, 16)): b.stone_lantern(x, z)
for (x, z) in ((3, 12), (X - 4, 12)): b.sakura(x, z, 4, 2)
for (x, f) in ((CX - 5, "south"), (CX + 5, "south")): b.set(x, 1, 18, F("kitsune_statue", f))

# ---------------- 御殿（大広間） ----------------
H0, H1, HZ0, HZ1 = 4, X - 5, 20, Z - 4
b.fill(H0 - 1, 0, HZ0 - 1, H1 + 1, 0, HZ1 + 1, STONE)
b.fill(H0, 0, HZ0, H1, 0, HZ1, "dark_oak_planks")
b.fill(H0 - 1, 1, HZ0 - 1, H1 + 1, 1, HZ0 - 1, slab("stone_brick"))           # 基壇の縁
for y in range(1, 11):
    for x in range(H0, H1 + 1):
        for z in (HZ0, HZ1): b.set(x, y, z, WHITE)
    for z in range(HZ0, HZ1 + 1):
        for x in (H0, H1): b.set(x, y, z, WHITE)
for x in list(range(H0, H1 + 1, 4)) + [H1]:
    for z in (HZ0, HZ1): b.fill(x, 1, z, x, 10, z, RED)
for z in list(range(HZ0, HZ1 + 1, 4)) + [HZ1]:
    for x in (H0, H1): b.fill(x, 1, z, x, 10, z, RED)
for x in range(H0, H1 + 1):                               # 金の帯
    for z in (HZ0, HZ1):
        if b.get(x, 10, z) == M(WHITE): b.set(x, 10, z, "yellow_concrete")
for z in range(HZ0, HZ1 + 1):
    for x in (H0, H1):
        if b.get(x, 10, z) == M(WHITE): b.set(x, 10, z, "yellow_concrete")
b.lattice(H0, H1, HZ0, HZ1, 4, 7)
# 正面の大きな入口（金の枠）
b.fill(CX - 4, 1, HZ0, CX + 4, 7, HZ0, AIR)
b.fill(CX - 5, 1, HZ0 - 1, CX - 5, 8, HZ0 - 1, GOLD); b.fill(CX + 5, 1, HZ0 - 1, CX + 5, 8, HZ0 - 1, GOLD)
b.fill(CX - 5, 8, HZ0 - 1, CX + 5, 8, HZ0 - 1, GOLD)
b.noren(CX - 4, CX + 4, 7, HZ0, "red")
b.fill(CX - 4, 0, HZ0 - 3, CX + 4, 0, HZ0 - 1, "polished_andesite")
b.fill(CX - 3, 0, HZ0, CX + 3, 0, HZ1 - 2, "red_carpet") if False else b.fill(CX - 3, 1, HZ0, CX + 3, 1, HZ1 - 4, "red_carpet")
# 中の柱（2列）と天井
b.fill(H0 + 1, 11, HZ0 + 1, H1 - 1, 11, HZ1 - 1, CEIL)
for x in (CX - 8, CX + 8):
    for z in range(HZ0 + 4, HZ1 - 1, 5): b.fill(x, 1, z, x, 10, z, RED); b.set(x, 1, z, GOLD)
for x in range(H0 + 4, H1 - 2, 6):                        # シャンデリア
    for z in range(HZ0 + 4, HZ1 - 2, 6): b.fill(x, 10, z, x, 10, z, CHAIN); b.set(x, 9, z, F("chandelier", lit="true"))
for z in range(HZ0 + 3, HZ1 - 1, 4):
    for x in (H0 + 1, H1 - 1): b.set(x, 1, z, F("andon", "east" if x == H0 + 1 else "west", lit="true"))
# 屋根（2重の青緑の寄棟）と軒の赤提灯
b.fill(H0, 11, HZ0, H1, 11, HZ1, beam("x")) if False else None
for x in range(H0, H1 + 1):
    for z in (HZ0, HZ1): b.set(x, 11, z, beam("x"))
for z in range(HZ0, HZ1 + 1):
    for x in (H0, H1): b.set(x, 11, z, beam("z"))
inner = lambda x, z: H0 + 4 <= x <= H1 - 4 and HZ0 + 4 <= z <= HZ1 - 4
b.hip(H0 - 3, H1 + 3, HZ0 - 3, HZ1 + 3, 12, mat=TEAL, step=2, stop=inner)
for (x, z) in ((H0 - 3, HZ0 - 3), (H1 + 3, HZ0 - 3), (H0 - 3, HZ1 + 3), (H1 + 3, HZ1 + 3)): b.set(x, 13, z, slab(TEAL))
# 上の層（白壁と赤い柱の小さな殿）
I0, I1, IZ0, IZ1 = H0 + 4, H1 - 4, HZ0 + 4, HZ1 - 4
top0 = 12 + 4
for y in range(top0 - 1, top0 + 4):
    for x in range(I0, I1 + 1):
        for z in (IZ0, IZ1): b.set(x, y, z, WHITE)
    for z in range(IZ0, IZ1 + 1):
        for x in (I0, I1): b.set(x, y, z, WHITE)
for x in list(range(I0, I1 + 1, 4)) + [I1]:
    for z in (IZ0, IZ1): b.fill(x, top0 - 1, z, x, top0 + 3, z, RED)
for z in list(range(IZ0, IZ1 + 1, 4)) + [IZ1]:
    for x in (I0, I1): b.fill(x, top0 - 1, z, x, top0 + 3, z, RED)
b.lattice(I0, I1, IZ0, IZ1, top0, top0 + 2)
for x in range(I0 + 1, I1):                               # 屋根の裏をふさぐ
    for z in range(IZ0 + 1, IZ1):
        for y in range(12, top0 + 4):
            pass
b.fill(I0 + 1, top0 + 4, IZ0 + 1, I1 - 1, top0 + 4, IZ1 - 1, CEIL)
b.hip(I0 - 2, I1 + 2, IZ0 - 2, IZ1 + 2, top0 + 4, mat=TEAL, step=1)
for (x, z) in ((I0 - 2, IZ0 - 2), (I1 + 2, IZ0 - 2), (I0 - 2, IZ1 + 2), (I1 + 2, IZ1 + 2)): b.set(x, top0 + 5, z, slab(TEAL))
ridge = max(y for (x, y, z), v in b.B.items() if TEAL in v and z > HZ0)
rz = [z for (x, y, z), v in b.B.items() if TEAL in v and y == ridge and z > HZ0]
rx = [x for (x, y, z), v in b.B.items() if TEAL in v and y == ridge and z > HZ0]
for x in (min(rx), max(rx)):                              # 金のしゃちほこ
    b.set(x, ridge + 1, rz[0], GOLD); b.set(x, ridge + 2, rz[0], st("end_rod", facing="up"))
for x in range(min(rx) + 1, max(rx)): b.set(x, ridge + 1, rz[0], slab(TEAL))
# 屋根の下の空き（大広間の天井〜屋根）をふさぐ
for x in range(H0, H1 + 1):
    for z in range(HZ0, HZ1 + 1):
        if inner(x, z): continue
        top = next((y for y in range(12, Y) if TEAL in b.get(x, y, z)), None)      # 下の屋根まで
        if top:
            for y in range(12, top):
                if b.get(x, y, z) == AIR: b.set(x, y, z, CEIL)
# 軒の赤提灯（大広間のまわり）
for x in range(H0 - 1, H1 + 2, 2):
    for z in (HZ0 - 1, HZ1 + 1):
        if b.get(x, 12, z) != AIR: b.chochin(x, 11, z, "red")
for z in range(HZ0 + 1, HZ1, 2):
    for x in (H0 - 1, H1 + 1):
        if b.get(x, 12, z) != AIR: b.chochin(x, 11, z, "red")
# 裏の桜
for (x, z) in ((2, Z - 2), (X - 3, Z - 2)): b.sakura(x, z, 4, 2)
b.save("casino", "竜宮楼（カジノ）", "竜宮城風のカジノ（45×48）。池と赤い橋・楼門・青緑の瓦と金の飾り・軒に赤提灯。中は広いホール")
