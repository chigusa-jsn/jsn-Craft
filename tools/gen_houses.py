"""家キットの設計図（data/jsn_craft/houses/*.json）。
座標：x=左右、y=高さ（0=床。地面と同じ高さ）、z=0 が正面（ドアの側）。正面は北向きで作る（置くときに回す）。"""
import json, os
R = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/data/jsn_craft/houses")
os.makedirs(R, exist_ok=True)

class House:
    def __init__(self, X, Y, Z):
        self.X, self.Y, self.Z = X, Y, Z
        self.b = {}
        for x in range(X):
            for y in range(Y):
                for z in range(Z):
                    self.b[(x, y, z)] = "minecraft:air"
    def set(self, x, y, z, s): self.b[(x, y, z)] = s
    def fill(self, x0, y0, z0, x1, y1, z1, s):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1): self.b[(x, y, z)] = s
    def save(self, id_, name, desc):
        chars = iter("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789#$%&*+-=?@^~<>")
        pal, inv = {}, {}
        for s in sorted(set(self.b.values())):
            c = "." if s == "minecraft:air" else next(chars)
            pal[c] = s; inv[s] = c
        layers = [["".join(inv[self.b[(x, y, z)]] for x in range(self.X)) for z in range(self.Z)] for y in range(self.Y)]
        with open(f"{R}/{id_}.json", "w", encoding="utf-8") as f:
            json.dump({"name": name, "description": desc, "size": [self.X, self.Y, self.Z], "palette": pal, "layers": layers}, f, ensure_ascii=False, indent=1)
        n = sum(1 for v in self.b.values() if v != "minecraft:air")
        print(id_, name, f"{self.X}x{self.Y}x{self.Z}", n, "blocks")

def gable_roof(h, y0, stair, slab_mat, wall):
    """切妻屋根（棟は x 方向）。y0 から上へ、前後から1段ずつ内側へ"""
    X, Z = h.X, h.Z
    for i in range((Z + 1) // 2):
        y = y0 + i
        zf, zb = i, Z - 1 - i
        for x in range(X):
            if zf == zb:
                h.set(x, y, zf, slab_mat)
            else:
                h.set(x, y, zf, f"{stair}[facing=south,half=bottom,shape=straight]")
                h.set(x, y, zb, f"{stair}[facing=north,half=bottom,shape=straight]")
        # 妻壁（左右の三角）
        for z in range(zf + 1, zb):
            h.set(0, y, z, wall); h.set(X - 1, y, z, wall)

def door(h, x, y, z, kind):
    h.set(x, y, z, f"minecraft:{kind}_door[facing=south,half=lower,hinge=left,open=false,powered=false]")
    h.set(x, y + 1, z, f"minecraft:{kind}_door[facing=south,half=upper,hinge=left,open=false,powered=false]")

def bed(h, x, y, z, color, facing="south"):
    dz = {"south": 1, "north": -1}[facing]
    h.set(x, y, z, f"minecraft:{color}_bed[facing={facing},part=foot,occupied=false]")
    h.set(x, y, z + dz, f"minecraft:{color}_bed[facing={facing},part=head,occupied=false]")

def two_story(id_, name, desc, wall, corner, floor1, floor2, band, found, roof_stair, roof_slab, door_kind, bed_color, window="minecraft:glass_pane"):
    X, Z = 9, 8
    h = House(X, 12, Z)
    # 床（1階）
    h.fill(0, 0, 0, X - 1, 0, Z - 1, found)
    h.fill(1, 0, 1, X - 2, 0, Z - 2, floor1)
    # 1階の壁
    for y in range(1, 4):
        for x in range(X):
            h.set(x, y, 0, wall); h.set(x, y, Z - 1, wall)
        for z in range(Z):
            h.set(0, y, z, wall); h.set(X - 1, y, z, wall)
        for (cx, cz) in ((0, 0), (X - 1, 0), (0, Z - 1), (X - 1, Z - 1)): h.set(cx, y, cz, corner)
    # 2階の床（外周は帯）
    h.fill(0, 4, 0, X - 1, 4, Z - 1, band)
    h.fill(1, 4, 1, X - 2, 4, Z - 2, floor2)
    # 2階の壁
    for y in range(5, 8):
        for x in range(X):
            h.set(x, y, 0, wall); h.set(x, y, Z - 1, wall)
        for z in range(Z):
            h.set(0, y, z, wall); h.set(X - 1, y, z, wall)
        for (cx, cz) in ((0, 0), (X - 1, 0), (0, Z - 1), (X - 1, Z - 1)): h.set(cx, y, cz, corner)
    # 窓
    for y in (2, 6):
        for x in (2, 6):
            h.set(x, y, 0, window); h.set(x, y, Z - 1, window)
        for z in (3, 4):
            h.set(0, y, z, window); h.set(X - 1, y, z, window)
    h.set(4, 6, 0, window)
    # 屋根
    gable_roof(h, 8, roof_stair, roof_slab, wall)
    # ドアと、前のランタン
    door(h, 4, 1, 0, door_kind)
    # 中：1階
    h.set(1, 1, 1, "minecraft:crafting_table")
    h.set(2, 1, 1, "minecraft:furnace[facing=south,lit=false]")
    h.set(7, 1, 1, "minecraft:chest[facing=south,type=single,waterlogged=false]")
    h.set(7, 1, 2, "minecraft:barrel[facing=up,open=false]")
    h.set(5, 1, 5, "minecraft:oak_fence"); h.set(5, 2, 5, "minecraft:oak_pressure_plate")  # テーブル
    h.set(4, 1, 5, "minecraft:oak_stairs[facing=east,half=bottom,shape=straight]")
    h.set(6, 1, 5, "minecraft:oak_stairs[facing=west,half=bottom,shape=straight]")
    h.set(4, 3, 3, "minecraft:lantern[hanging=true,waterlogged=false]")
    # はしご（奥の壁ぞい）と、2階の床の穴
    for y in range(1, 5): h.set(1, y, Z - 2, "minecraft:ladder[facing=north,waterlogged=false]")
    # 中：2階
    bed(h, 6, 5, 4, bed_color); bed(h, 7, 5, 4, bed_color)
    h.set(1, 5, 1, "minecraft:bookshelf"); h.set(2, 5, 1, "minecraft:bookshelf")
    h.set(7, 5, 1, "minecraft:chest[facing=south,type=single,waterlogged=false]")
    h.set(3, 5, 6, "minecraft:potted_red_tulip" if bed_color == "red" else "minecraft:potted_blue_orchid")
    h.set(4, 7, 3, "minecraft:lantern[hanging=true,waterlogged=false]")
    # 屋根裏の明かり
    h.set(4, 10, 3, "minecraft:lantern[hanging=true,waterlogged=false]")
    h.save(id_, name, desc)

two_story("brick", "レンガの家", "赤レンガの2階建て。1階は作業台・かまど・チェスト、2階はベッド2つと本棚",
          wall="minecraft:bricks", corner="minecraft:stone_bricks", floor1="minecraft:oak_planks", floor2="minecraft:spruce_planks",
          band="minecraft:stone_bricks", found="minecraft:stone_bricks", roof_stair="minecraft:dark_oak_stairs", roof_slab="minecraft:dark_oak_slab[type=bottom,waterlogged=false]",
          door_kind="oak", bed_color="red")
two_story("wood", "木の家", "丸太の柱と板材の2階建て。あたたかい雰囲気",
          wall="minecraft:oak_planks", corner="minecraft:oak_log[axis=y]", floor1="minecraft:spruce_planks", floor2="minecraft:spruce_planks",
          band="minecraft:stripped_oak_log[axis=x]", found="minecraft:cobblestone", roof_stair="minecraft:spruce_stairs", roof_slab="minecraft:spruce_slab[type=bottom,waterlogged=false]",
          door_kind="spruce", bed_color="light_blue")

# 小さな小屋（平屋）
X, Z = 7, 6
h = House(X, 7, Z)
h.fill(0, 0, 0, X - 1, 0, Z - 1, "minecraft:cobblestone"); h.fill(1, 0, 1, X - 2, 0, Z - 2, "minecraft:oak_planks")
for y in range(1, 4):
    for x in range(X): h.set(x, y, 0, "minecraft:spruce_planks"); h.set(x, y, Z - 1, "minecraft:spruce_planks")
    for z in range(Z): h.set(0, y, z, "minecraft:spruce_planks"); h.set(X - 1, y, z, "minecraft:spruce_planks")
    for (cx, cz) in ((0, 0), (X - 1, 0), (0, Z - 1), (X - 1, Z - 1)): h.set(cx, y, cz, "minecraft:spruce_log[axis=y]")
for x in (1, 5): h.set(x, 2, 0, "minecraft:glass_pane"); h.set(x, 2, Z - 1, "minecraft:glass_pane")
h.set(0, 2, 2, "minecraft:glass_pane"); h.set(X - 1, 2, 2, "minecraft:glass_pane")
gable_roof(h, 4, "minecraft:oak_stairs", "minecraft:oak_slab[type=bottom,waterlogged=false]", "minecraft:spruce_planks")
door(h, 3, 1, 0, "oak")
bed(h, 1, 1, 3, "yellow")
h.set(5, 1, 1, "minecraft:crafting_table"); h.set(5, 1, 4, "minecraft:chest[facing=west,type=single,waterlogged=false]")
h.set(5, 1, 3, "minecraft:furnace[facing=west,lit=false]")
h.set(3, 3, 2, "minecraft:lantern[hanging=true,waterlogged=false]")
h.save("cabin", "小さな小屋", "ベッド・作業台・かまど・チェストがそろった平屋。はじめての家に")
