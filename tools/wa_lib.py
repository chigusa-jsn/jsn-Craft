"""和風の建物を作るための共通部品（gen_town.py などから使う）。
座標：x=左右、y=高さ（0=床。地面と同じ高さ）、z=0 が正面（道に面した側・北）。置くときに回る。"""
import json, os, math, random
R = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/data/jsn_craft/houses")

def M(s): return s if ":" in s else "minecraft:" + s
def st(name, **p):
    n = M(name)
    return n if not p else n + "[" + ",".join(f"{k}={v}" for k, v in p.items()) + "]"
def F(name, facing="north", **p): return st("jsn_furniture:" + name, facing=facing, **p)
def stairs(mat, facing, half="bottom"): return st(mat + "_stairs", facing=facing, half=half, shape="straight", waterlogged="false")
def slab(mat, t="bottom"): return st(mat + "_slab", type=t, waterlogged="false")
def fence(mat="dark_oak"): return st(mat + "_fence", waterlogged="false")
def beam(axis): return st("stripped_dark_oak_log", axis=axis)
LANTERN_H = st("lantern", hanging="true", waterlogged="false")
LANTERN = st("lantern", hanging="false", waterlogged="false")
CHAIN = st("chain", axis="y", waterlogged="false")
WHITE, STONE, FLOOR, CEIL, ROOF = "white_concrete", "stone_bricks", "spruce_planks", "dark_oak_planks", "deepslate_tile"
PILLAR = st("dark_oak_log", axis="y")
RAIL = st("mangrove_fence", waterlogged="false")
RED = "red_concrete"
TATAMI = F("tatami")
LEAF = st("cherry_leaves", distance="1", persistent="true", waterlogged="false")
AIR = "minecraft:air"

class Build:
    def __init__(self, X, Y, Z, seed=1):
        self.X, self.Y, self.Z = X, Y, Z
        self.B = {}
        self.r = random.Random(seed)
    # ---- 基本 ----
    def set(self, x, y, z, s):
        if 0 <= x < self.X and 0 <= y < self.Y and 0 <= z < self.Z: self.B[(x, y, z)] = M(s)
    def get(self, x, y, z): return self.B.get((x, y, z), AIR)
    def fill(self, x0, y0, z0, x1, y1, z1, s):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1): self.set(x, y, z, s)
    def chochin(self, x, y, z, c="red"): self.set(x, y, z, F("chochin_" + c, lit="true"))
    def tall(self, x, y, z, name, facing="north"):
        self.set(x, y, z, F(name, facing, half="lower")); self.set(x, y + 1, z, F(name, facing, half="upper"))
    def futon(self, x, y, z, facing="south"):
        dz = {"south": 1, "north": -1}[facing]
        self.set(x, y, z, F("futon", facing, part="foot", occupied="false")); self.set(x, y, z + dz, F("futon", facing, part="head", occupied="false"))
    def door(self, x, y, z, name, facing, hinge="left"):
        self.set(x, y, z, F(name, facing, half="lower", hinge=hinge, open="false"))
        self.set(x, y + 1, z, F(name, facing, half="upper", hinge=hinge, open="false"))
    def ground(self, s="grass_block"): self.fill(0, 0, 0, self.X - 1, 0, self.Z - 1, s)
    def paving(self, x0, z0, x1, z1, center=None):
        """石畳（ところどころ割れ・苔）。center=(c0,c1) なら真ん中を磨いた安山岩に"""
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                s = STONE
                if self.r.random() < 0.16: s = self.r.choice(["cracked_stone_bricks", "mossy_stone_bricks", "polished_andesite"])
                if center and center[0] <= x <= center[1]: s = "polished_andesite"
                self.set(x, 0, z, s)
    def stone_lantern(self, x, z, y=1):
        self.set(x, y, z, "polished_andesite")
        self.set(x, y + 1, z, st("andesite_wall", up="true", north="none", south="none", east="none", west="none", waterlogged="false"))
        self.set(x, y + 2, z, "chiseled_stone_bricks"); self.set(x, y + 3, z, LANTERN); self.set(x, y + 4, z, slab("andesite"))
    def sakura(self, sx, sz, h=4, r=3):
        self.fill(sx, 1, sz, sx, h, sz, st("cherry_log", axis="y"))
        for x in range(sx - r, sx + r + 1):
            for y in range(h, h + r + 1):
                for z in range(sz - r, sz + r + 1):
                    if abs(x - sx) + abs(z - sz) + abs(y - h - 1) <= r and self.get(x, y, z) == AIR: self.set(x, y, z, LEAF)
    # ---- 壁・窓・屋根 ----
    def walls(self, x0, x1, z0, z1, y0, y1, step=4, lower=STONE, wall=WHITE):
        for y in range(y0, y1 + 1):
            m = lower if lower and y < y0 + 1 else wall
            for x in range(x0, x1 + 1):
                for z in (z0, z1): self.set(x, y, z, m)
            for z in range(z0, z1 + 1):
                for x in (x0, x1): self.set(x, y, z, m)
        for x in list(range(x0, x1 + 1, step)) + [x1]:
            for z in (z0, z1): self.fill(x, y0, z, x, y1, z, PILLAR)
        for z in list(range(z0, z1 + 1, step)) + [z1]:
            for x in (x0, x1): self.fill(x, y0, z, x, y1, z, PILLAR)
    def windows(self, y0, y1, xs, zs, glass="glass_pane"):
        for x in xs:
            for z in zs:
                for y in range(y0, y1 + 1):
                    if self.get(x, y, z) == M(WHITE): self.set(x, y, z, glass)
    def lattice(self, x0, x1, z0, z1, y0, y1, step=4):
        """柱と柱のあいだに窓（格子っぽく）"""
        for xa in range(x0, x1, step): self.windows(y0, y1, range(xa + 1, min(xa + step, x1)), (z0, z1))
        for za in range(z0, z1, step): self.windows(y0, y1, (x0, x1), range(za + 1, min(za + step, z1)))
    def gable(self, x0, x1, z0, z1, y0, mat=ROOF, over=1, ridge=True):
        """切妻屋根：棟は x 方向。z0 側（正面）と z1 側に下がる。over=軒の出"""
        a0, a1, b0, b1 = x0 - over, x1 + over, z0 - over, z1 + over
        n = b1 - b0 + 1
        for i in range(n):
            z = b0 + i
            k = min(i, n - 1 - i)
            y = y0 + k
            if i < n - 1 - i: s = stairs(mat, "south")
            elif i > n - 1 - i: s = stairs(mat, "north")
            else: s = slab(mat)
            for x in range(a0, a1 + 1): self.set(x, y, z, s)
            # 妻壁（三角の壁）
            for x in (x0, x1):
                for yy in range(y0, y):
                    if self.get(x, yy, z) == AIR and b0 < z < b1: self.set(x, yy, z, WHITE)
        if ridge and n % 2 == 0:
            ym = y0 + n // 2 - 1
            for x in range(a0, a1 + 1): self.set(x, ym + 1, b0 + n // 2 - 1, slab(mat)); self.set(x, ym + 1, b0 + n // 2, slab(mat))
        # 軒の両はしを反らせる
        for (x, z) in ((a0, b0), (a1, b0), (a0, b1), (a1, b1)): self.set(x, y0 + 1, z, slab(mat))
    def hip(self, x0, x1, z0, z1, y_base, mat=ROOF, step=1, stop=lambda x, z: False):
        d = 0
        while True:
            a0, a1, b0, b1 = x0 + d, x1 - d, z0 + d, z1 - d
            if a0 > a1 or b0 > b1: break
            y = y_base + d // step
            for x in range(a0, a1 + 1):
                for z in range(b0, b1 + 1):
                    if (a0 < x < a1 and b0 < z < b1) or stop(x, z): continue
                    dists = {"south": z - b0, "north": b1 - z, "east": x - a0, "west": a1 - x}
                    self.set(x, y, z, stairs(mat, min(dists, key=dists.get)))
            d += 1
    def eave(self, x0, x1, z, y, facing="south", mat=ROOF):
        """壁の前の小さな庇（1列）"""
        for x in range(x0, x1 + 1): self.set(x, y, z, stairs(mat, facing))
    def noren(self, x0, x1, y, z, color="blue", facing="north"):
        for x in range(x0, x1 + 1): self.set(x, y, z, F(color + "_noren", facing))
    def sign(self, x0, x1, y, z, facing="north"):
        self.fill(x0, y, z, x1, y, z, CEIL)
        self.fill(x0 + 1, y, z - 1 if facing == "north" else z + 1, x1 - 1, y, z - 1 if facing == "north" else z + 1, st("dark_oak_wall_sign", facing=facing, waterlogged="false"))
    # ---- 保存 ----
    def save(self, id_, name, desc):
        chars = list("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789#$%&*+-=?@^~<>")
        pal, inv = {".": AIR}, {AIR: "."}
        for i, s in enumerate(sorted(v for v in set(self.B.values()) if v != AIR)):
            c = chars[i] if i < len(chars) else chr(0x4E00 + i)
            pal[c] = s; inv[s] = c
        layers = [["".join(inv[self.B.get((x, y, z), AIR)] for x in range(self.X)) for z in range(self.Z)] for y in range(self.Y)]
        with open(f"{R}/{id_}.json", "w", encoding="utf-8") as f:
            json.dump({"name": name, "description": desc, "size": [self.X, self.Y, self.Z], "palette": pal, "layers": layers}, f, ensure_ascii=False, indent=0)
        print(f"{id_:16s} {name:18s} {self.X}x{self.Y}x{self.Z}", sum(1 for v in self.B.values() if v != AIR), "blocks")
