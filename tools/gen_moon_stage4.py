"""月の第4段階：洞窟と植物のアセット・データ一式"""
import json, os, random, math
from PIL import Image, ImageDraw
R = "/home/claude/jsn-craft/src/main/resources"
A = R + "/assets/jsn_craft"; D = R + "/data/jsn_craft"
TB = A + "/textures/block/moon"; TI = A + "/textures/item/moon"
os.makedirs(TB, exist_ok=True); os.makedirs(TI, exist_ok=True)
def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
def clamp(v): return max(0, min(255, int(v)))
def new(): im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); return im, ImageDraw.Draw(im)
def noise(base, var, seed, speck=None):
    rnd = random.Random(seed); im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = rnd.uniform(-var, var); c = [clamp(b + v) for b in base]
            if speck and rnd.random() < speck[0]: c = [clamp(b + speck[1]) for b in base]
            im.putpixel((x, y), tuple(c) + (255,))
    return im

# ---------- テクスチャ ----------
# 月光草の株（ふつう／雫つき）
def grass(dew):
    im, d = new(); rnd = random.Random(31)
    for i in range(7):
        x = 2 + i * 2; h = rnd.randint(6, 12)
        d.line([x, 15, x + rnd.choice((-1, 0, 1)), 15 - h], fill=(150, 200, 210, 255))
        d.point((x, 15 - h), fill=(210, 240, 250, 255))
    if dew:
        for x, y in ((4, 6), (9, 4), (12, 8), (6, 10)):
            d.point((x, y), fill=(255, 255, 255, 255)); d.point((x, y + 1), fill=(170, 225, 255, 255))
    return im
grass(False).save(f"{TB}/wild_moonlight_grass.png"); grass(True).save(f"{TB}/wild_moonlight_grass_dew.png")

def bud(stage, c, hi, sh):
    im, d = new()
    if stage == 3:
        for x0, h in ((4, 9), (8, 14), (12, 8), (6, 6), (10, 11)):
            d.polygon([(x0, 15), (x0 - 1, 15 - h + 2), (x0, 15 - h), (x0 + 1, 15 - h + 2)], fill=c, outline=sh); d.point((x0, 14 - h + 3), fill=hi)
    else:
        n, hmax = [(2, 4), (3, 7), (4, 10)][stage]
        for i in range(n):
            x0 = 5 + i * 3 - (n - 2); h = hmax - (i % 2) * 2
            d.polygon([(x0, 15), (x0 - 1, 15 - h + 2), (x0, 15 - h), (x0 + 1, 15 - h + 2)], fill=c, outline=sh)
    return im
names = ["small_{}_bud", "medium_{}_bud", "large_{}_bud", "{}_cluster"]
for key, c, hi, sh in (("eternal_frost", (180, 170, 240, 255), (245, 240, 255, 255), (100, 80, 180, 255)),
                       ("moon_crystal", (215, 228, 255, 255), (255, 255, 255, 255), (120, 140, 200, 255))):
    for i in range(4): bud(i, c, hi, sh).save(f"{TB}/{names[i].format(key)}.png")
noise((170, 200, 235), 8, 32, (0.08, 35)).save(f"{TB}/moon_ice.png")
cb = noise((205, 215, 245), 12, 33, (0.1, 40)); cb.save(f"{TB}/moon_crystal_block.png")
bc = cb.copy(); dr = ImageDraw.Draw(bc)
for x, y in ((3, 3), (11, 4), (6, 11), (12, 12)): dr.rectangle([x, y, x + 1, y + 1], fill=(255, 255, 255, 255))
bc.save(f"{TB}/budding_moon_crystal.png")
# 月の桂
side = Image.new("RGBA", (16, 16)); rnd = random.Random(34)
for y in range(16):
    for x in range(16):
        b = 225 + rnd.uniform(-8, 8) - (25 if x in (3, 4, 9, 13) and rnd.random() < 0.7 else 0)
        side.putpixel((x, y), (clamp(b), clamp(b - 2), clamp(b + 4), 255))
side.save(f"{TB}/moon_katsura_log.png")
top = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        r = math.hypot(x - 7.5, y - 7.5)
        if r > 7: c = (210, 210, 218)
        else: c = (240, 235, 220) if int(r) % 3 else (215, 205, 185)
        top.putpixel((x, y), c + (255,))
top.save(f"{TB}/moon_katsura_log_top.png")
pl = Image.new("RGBA", (16, 16)); rnd = random.Random(35)
for y in range(16):
    for x in range(16):
        b = 232 + rnd.uniform(-5, 5) - (40 if y % 4 == 3 else 0) - (30 if (y // 4 % 2 == 0 and x == 7) or (y // 4 % 2 == 1 and x == 12) else 0)
        pl.putpixel((x, y), (clamp(b), clamp(b - 4), clamp(b - 12), 255))
pl.save(f"{TB}/moon_katsura_planks.png")
lv = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); rnd = random.Random(36)
for y in range(16):
    for x in range(16):
        if rnd.random() < 0.78:
            b = rnd.uniform(170, 235); lv.putpixel((x, y), (clamp(b), clamp(b + 8), clamp(b + 20), 255))
for _ in range(6): lv.putpixel((rnd.randrange(16), rnd.randrange(16)), (250, 252, 255, 255))
lv.save(f"{TB}/moon_katsura_leaves.png")
im, d = new(); d.line([8, 15, 8, 7], fill=(225, 220, 210, 255))
for x, y in ((5, 6), (11, 5), (8, 3), (6, 9), (10, 9)): d.ellipse([x - 2, y - 1, x + 2, y + 1], fill=(200, 215, 235, 255))
im.save(f"{TB}/moon_katsura_sapling.png")
# 竹
def bamboo(c, ring, glow):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            col = ring if y in (4, 12) else c
            if glow and x in (6, 7) and y not in (4, 12): col = glow
            im.putpixel((x, y), col + (255,))
    return im
bamboo((215, 232, 225), (170, 190, 185), None).save(f"{TB}/moon_bamboo.png")
bamboo((240, 245, 215), (200, 190, 140), (255, 255, 235)).save(f"{TB}/shining_moon_bamboo.png")
noise((200, 220, 212), 5, 37).save(f"{TB}/moon_bamboo_top.png"); noise((245, 240, 200), 5, 38).save(f"{TB}/shining_moon_bamboo_top.png")
im, d = new(); d.polygon([(8, 4), (5, 15), (11, 15)], fill=(205, 200, 170, 255), outline=(150, 140, 110, 255)); d.line([8, 6, 8, 14], fill=(235, 230, 200, 255))
im.save(f"{TB}/moon_bamboo_shoot.png")
def mush(cap, spots, stem):
    im, d = new(); d.rectangle([7, 9, 8, 15], fill=stem); d.ellipse([3, 4, 12, 11], fill=cap)
    for x, y in spots: d.point((x, y), fill=(255, 255, 255, 255))
    return im
mush((150, 170, 230, 255), [(6, 6), (9, 7), (7, 9)], (220, 225, 235, 255)).save(f"{TB}/moon_mushroom.png")
mush((240, 200, 90, 255), [(5, 7), (8, 5), (10, 8)], (230, 215, 190, 255)).save(f"{TB}/star_mushroom.png")
# 作物（4段階）
def crop(stage, leaf, fruit):
    im, d = new(); rnd = random.Random(40 + stage)
    h = [4, 7, 10, 13][stage]
    for x in (3, 6, 9, 12):
        d.line([x, 15, x + rnd.choice((-1, 0, 1)), 15 - h], fill=leaf)
    if stage == 3 and fruit:
        for x, y in ((3, 5), (9, 4), (6, 8), (12, 7)): d.ellipse([x - 1, y - 1, x + 1, y + 1], fill=fruit)
    return im
for key, leaf, fruit in (("shiratama_rice", (190, 215, 170, 255), (250, 250, 245, 255)), ("star_potato", (150, 200, 160, 255), (240, 210, 110, 255)),
                         ("moon_melon", (160, 205, 190, 255), (235, 245, 250, 255)), ("full_moon_grass", (170, 190, 220, 255), (255, 230, 120, 255))):
    for s in range(4): crop(s, leaf, fruit).save(f"{TB}/{key}_stage{s}.png")
# アイテム
def save(im, n): im.save(f"{TI}/{n}.png")
im, d = new()
for x, y in ((5, 6), (8, 4), (10, 7), (6, 9), (9, 10), (7, 12)): d.ellipse([x - 1, y - 1, x + 1, y + 1], fill=(250, 250, 245, 255), outline=(200, 200, 190, 255))
d.line([8, 15, 8, 12], fill=(190, 210, 160, 255)); save(im, "shiratama_rice")
im, d = new(); d.polygon([(3, 12), (8, 6), (13, 12)], fill=(250, 250, 250, 255), outline=(210, 210, 215, 255)); d.rectangle([3, 12, 13, 14], fill=(200, 170, 120, 255)); save(im, "shiratama_flour")
im, d = new(); d.ellipse([2, 4, 14, 14], fill=(230, 242, 250, 255), outline=(140, 180, 200, 255))
for x in (5, 8, 11): d.line([x, 5, x, 13], fill=(180, 215, 230, 255))
d.line([8, 1, 8, 4], fill=(120, 160, 110, 255)); save(im, "moon_melon")
im, d = new(); d.line([8, 15, 8, 8], fill=(150, 180, 140, 255))
for a in range(8):
    ang = a * math.pi / 4; d.line([8, 6, 8 + 4 * math.cos(ang), 6 + 4 * math.sin(ang)], fill=(255, 232, 140, 255))
d.ellipse([7, 5, 9, 7], fill=(255, 250, 220, 255)); save(im, "full_moon_grass")
im, d = new(); d.ellipse([3, 4, 13, 14], fill=(225, 232, 248, 255), outline=(150, 160, 200, 255)); d.line([8, 1, 8, 5], fill=(150, 120, 90, 255))
d.ellipse([9, 1, 13, 4], fill=(200, 220, 240, 255)); d.point((6, 7), fill=(255, 255, 255, 255)); save(im, "moon_apple")
im, d = new(); d.ellipse([3, 3, 12, 12], fill=(255, 250, 225, 255), outline=(230, 200, 120, 255)); d.ellipse([5, 5, 8, 8], fill=(255, 255, 255, 255))
for x, y in ((1, 2), (14, 4), (13, 13), (2, 12)): d.point((x, y), fill=(255, 240, 170, 255))
save(im, "moon_light_orb")
def powder(n, c1, c2):
    im, d = new(); rnd = random.Random(hash(n) % 100)
    for _ in range(45):
        x, y = rnd.randint(3, 12), rnd.randint(6, 14)
        if (x - 8) ** 2 / 25 + (y - 10) ** 2 / 16 <= 1: im.putpixel((x, y), rnd.choice((c1, c2)))
    save(im, n)
powder("moon_bone_meal", (240, 242, 250, 255), (190, 205, 235, 255))
powder("moon_fish_meal", (215, 225, 245, 255), (150, 175, 220, 255))
im, d = new(); d.polygon([(8, 1), (13, 5), (13, 11), (8, 15), (3, 11), (3, 5)], fill=(200, 235, 255, 200), outline=(120, 170, 220, 255))
d.polygon([(8, 3), (11, 6), (8, 9), (5, 6)], fill=(245, 252, 255, 230)); save(im, "helium_crystal")
def seedimg(n, c):
    im, d = new()
    for x, y in ((5, 9), (9, 7), (10, 11), (6, 12)): d.ellipse([x - 1, y - 1, x + 1, y], fill=c)
    save(im, n)
seedimg("shiratama_rice_seeds", (235, 230, 210, 255)); seedimg("moon_melon_seeds", (210, 225, 240, 255)); seedimg("full_moon_grass_seeds", (240, 215, 120, 255))
im, d = new(); d.ellipse([3, 5, 13, 13], fill=(215, 170, 110, 255), outline=(150, 110, 60, 255))
pts = [(8 + 3 * math.cos(-math.pi / 2 + i * math.pi / 5) * (1 if i % 2 == 0 else 0.45), 9 + 3 * math.sin(-math.pi / 2 + i * math.pi / 5) * (1 if i % 2 == 0 else 0.45)) for i in range(10)]
d.polygon(pts, fill=(255, 230, 130, 255)); save(im, "star_potato")
Image.open(f"{TB}/moon_bamboo_shoot.png").save(f"{TI}/moon_bamboo_shoot.png")

# ---------- モデル・状態 ----------
def model(n, parent, tex, rt=None):
    o = {"parent": parent, "textures": tex}
    if rt: o["render_type"] = rt
    w(f"{A}/models/block/{n}.json", o)
def bs(n, variants): w(f"{A}/blockstates/{n}.json", {"variants": variants})
def itemgen(n, tex): w(f"{A}/models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": tex}})
def itemblock(n, m=None): w(f"{A}/models/item/{n}.json", {"parent": f"jsn_craft:block/{m or n}"})
B = "jsn_craft:block/moon/"
# 月光草
model("wild_moonlight_grass", "minecraft:block/cross", {"cross": B + "wild_moonlight_grass"}, "minecraft:cutout")
model("wild_moonlight_grass_dew", "minecraft:block/cross", {"cross": B + "wild_moonlight_grass_dew"}, "minecraft:cutout")
bs("wild_moonlight_grass", {"dew=false": {"model": "jsn_craft:block/wild_moonlight_grass"}, "dew=true": {"model": "jsn_craft:block/wild_moonlight_grass_dew"}})
itemgen("wild_moonlight_grass", B + "wild_moonlight_grass")
# 芽
FACE = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180}, "east": {"x": 90, "y": 90}, "west": {"x": 90, "y": 270}}
buds = []
for key in ("eternal_frost", "moon_crystal"):
    for i in range(4):
        n = names[i].format(key); buds.append(n)
        model(n, "minecraft:block/cross", {"cross": B + n}, "minecraft:cutout")
        bs(n, {f"facing={f}": dict({"model": f"jsn_craft:block/{n}"}, **r) for f, r in FACE.items()})
        itemgen(n, B + n)
for n in ("moon_ice", "moon_crystal_block", "budding_moon_crystal", "moon_katsura_planks"):
    model(n, "minecraft:block/cube_all", {"all": B + n}); bs(n, {"": {"model": f"jsn_craft:block/{n}"}}); itemblock(n)
# 原木
model("moon_katsura_log", "minecraft:block/cube_column", {"end": B + "moon_katsura_log_top", "side": B + "moon_katsura_log"})
model("moon_katsura_log_horizontal", "minecraft:block/cube_column_horizontal", {"end": B + "moon_katsura_log_top", "side": B + "moon_katsura_log"})
bs("moon_katsura_log", {"axis=y": {"model": "jsn_craft:block/moon_katsura_log"}, "axis=z": {"model": "jsn_craft:block/moon_katsura_log_horizontal", "x": 90},
                        "axis=x": {"model": "jsn_craft:block/moon_katsura_log_horizontal", "x": 90, "y": 90}})
itemblock("moon_katsura_log")
model("moon_katsura_leaves", "minecraft:block/leaves", {"all": B + "moon_katsura_leaves"}, "minecraft:cutout_mipped")
bs("moon_katsura_leaves", {"": {"model": "jsn_craft:block/moon_katsura_leaves"}}); itemblock("moon_katsura_leaves")
model("moon_katsura_sapling", "minecraft:block/cross", {"cross": B + "moon_katsura_sapling"}, "minecraft:cutout")
bs("moon_katsura_sapling", {"": {"model": "jsn_craft:block/moon_katsura_sapling"}}); itemgen("moon_katsura_sapling", B + "moon_katsura_sapling")
# 階段・ハーフ・柵・柵のゲート
P = B + "moon_katsura_planks"; st = "moon_katsura_stairs"; sl = "moon_katsura_slab"
for suf, par in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
    model(st + suf, f"minecraft:block/{par}", {"bottom": P, "top": P, "side": P})
yrot = {"east": 0, "south": 90, "west": 180, "north": 270}; var = {}
for facing in ("east", "north", "south", "west"):
    for half in ("bottom", "top"):
        for shape in ("inner_left", "inner_right", "outer_left", "outer_right", "straight"):
            m = f"jsn_craft:block/{st}" + ("_inner" if shape.startswith("inner") else "_outer" if shape.startswith("outer") else "")
            y = yrot[facing]
            if half == "bottom" and shape in ("inner_left", "outer_left"): y = (y + 270) % 360
            if half == "top" and shape in ("inner_right", "outer_right"): y = (y + 90) % 360
            v = {"model": m}
            if half == "top": v["x"] = 180
            if y: v["y"] = y
            if y or half == "top": v["uvlock"] = True
            var[f"facing={facing},half={half},shape={shape}"] = v
bs(st, var); itemblock(st)
model(sl, "minecraft:block/slab", {"bottom": P, "top": P, "side": P}); model(sl + "_top", "minecraft:block/slab_top", {"bottom": P, "top": P, "side": P})
bs(sl, {"type=bottom": {"model": f"jsn_craft:block/{sl}"}, "type=top": {"model": f"jsn_craft:block/{sl}_top"}, "type=double": {"model": "jsn_craft:block/moon_katsura_planks"}}); itemblock(sl)
fe = "moon_katsura_fence"
model(fe + "_post", "minecraft:block/fence_post", {"texture": P}); model(fe + "_side", "minecraft:block/fence_side", {"texture": P}); model(fe + "_inventory", "minecraft:block/fence_inventory", {"texture": P})
w(f"{A}/blockstates/{fe}.json", {"multipart": [{"apply": {"model": f"jsn_craft:block/{fe}_post"}}] + [
    {"when": {d: "true"}, "apply": dict({"model": f"jsn_craft:block/{fe}_side", "uvlock": True}, **({"y": r} if r else {}))} for d, r in (("north", 0), ("east", 90), ("south", 180), ("west", 270))]})
itemblock(fe, fe + "_inventory")
gt = "moon_katsura_fence_gate"
for suf, par in (("", "template_fence_gate"), ("_open", "template_fence_gate_open"), ("_wall", "template_fence_gate_wall"), ("_wall_open", "template_fence_gate_wall_open")):
    model(gt + suf, f"minecraft:block/{par}", {"texture": P})
gy = {"south": 0, "west": 90, "north": 180, "east": 270}; var = {}
for f, y in gy.items():
    for wall in ("false", "true"):
        for op in ("false", "true"):
            m = f"jsn_craft:block/{gt}" + ("_wall" if wall == "true" else "") + ("_open" if op == "true" else "")
            v = {"model": m, "uvlock": True}
            if y: v["y"] = y
            var[f"facing={f},in_wall={wall},open={op}"] = v
bs(gt, var); itemblock(gt)
# 竹（細い柱）
def pole(n, side, topt):
    w(f"{A}/models/block/{n}.json", {"parent": "minecraft:block/block", "textures": {"particle": side, "side": side, "top": topt},
        "elements": [{"from": [6, 0, 6], "to": [10, 16, 10], "faces": {
            "north": {"uv": [6, 0, 10, 16], "texture": "#side"}, "south": {"uv": [6, 0, 10, 16], "texture": "#side"},
            "east": {"uv": [6, 0, 10, 16], "texture": "#side"}, "west": {"uv": [6, 0, 10, 16], "texture": "#side"},
            "up": {"uv": [6, 6, 10, 10], "texture": "#top"}, "down": {"uv": [6, 6, 10, 10], "texture": "#top"}}},
            {"from": [9, 9, 8], "to": [13, 13, 8], "faces": {"north": {"uv": [0, 0, 4, 4], "texture": "#top"}, "south": {"uv": [0, 0, 4, 4], "texture": "#top"}}}]})
pole("moon_bamboo", B + "moon_bamboo", B + "moon_bamboo_top"); pole("shining_moon_bamboo", B + "shining_moon_bamboo", B + "shining_moon_bamboo_top")
for n in ("moon_bamboo", "shining_moon_bamboo"): bs(n, {"": {"model": f"jsn_craft:block/{n}"}}); itemgen(n, B + n)
for n in ("moon_bamboo_shoot", "moon_mushroom", "star_mushroom"):
    model(n, "minecraft:block/cross", {"cross": B + n}, "minecraft:cutout"); bs(n, {"": {"model": f"jsn_craft:block/{n}"}})
itemgen("moon_mushroom", B + "moon_mushroom"); itemgen("star_mushroom", B + "star_mushroom"); itemgen("moon_bamboo_shoot", "jsn_craft:item/moon/moon_bamboo_shoot")
# 作物
for key in ("shiratama_rice", "star_potato", "moon_melon", "full_moon_grass"):
    for s in range(4): model(f"{key}_stage{s}", "minecraft:block/crop", {"crop": B + f"{key}_stage{s}"}, "minecraft:cutout")
    bs(f"{key}_crop", {f"age={a}": {"model": f"jsn_craft:block/{key}_stage{min(3, a // 2)}"} for a in range(8)})
for n in ("shiratama_rice", "shiratama_flour", "moon_melon", "full_moon_grass", "moon_apple", "moon_light_orb", "moon_bone_meal", "moon_fish_meal",
          "helium_crystal", "shiratama_rice_seeds", "moon_melon_seeds", "full_moon_grass_seeds", "star_potato"):
    itemgen(n, f"jsn_craft:item/moon/{n}")

# ---------- ドロップ ----------
SILK = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
SHEARS = {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}}
def selfdrop(n): return {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"jsn_craft:{n}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]}
L = D + "/loot_table/blocks"
for n in ("moon_ice", "moon_crystal_block", "moon_katsura_log", "moon_katsura_planks", st, fe, gt, "moon_katsura_sapling", "moon_bamboo_shoot",
          "moon_mushroom", "star_mushroom", "wild_moonlight_grass", "moon_bamboo"):
    w(f"{L}/{n}.json", selfdrop(n))
w(f"{L}/{sl}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"jsn_craft:{sl}",
    "functions": [{"function": "minecraft:set_count", "count": 2, "add": False, "conditions": [{"condition": "minecraft:block_state_property", "block": f"jsn_craft:{sl}", "properties": {"type": "double"}}]}, {"function": "minecraft:explosion_decay"}]}]}]})
w(f"{L}/budding_moon_crystal.json", {"type": "minecraft:block", "pools": []})
for key, item, mn, mx in (("eternal_frost", "eternal_dew", 1, 2), ("moon_crystal", "moon_crystal", 2, 2)):
    for i in range(3):
        n = names[i].format(key)
        w(f"{L}/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "conditions": [SILK], "entries": [{"type": "minecraft:item", "name": f"jsn_craft:{n}"}]}]})
    n = names[3].format(key)
    w(f"{L}/{n}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"jsn_craft:{n}", "conditions": [SILK]},
        {"type": "minecraft:item", "name": f"jsn_craft:{item}", "conditions": [{"condition": "minecraft:match_tool", "predicate": {"items": "#minecraft:cluster_max_harvestables"}}],
         "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": mn, "max": mx} if mn != mx else mn, "add": False},
                       {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}]},
        {"type": "minecraft:item", "name": f"jsn_craft:{item}", "functions": [{"function": "minecraft:explosion_decay"}]}]}]}]})
w(f"{L}/shining_moon_bamboo.json", {"type": "minecraft:block", "pools": [
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "jsn_craft:moon_bamboo"}], "conditions": [{"condition": "minecraft:survives_explosion"}]},
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "jsn_craft:moon_light_orb"}],
     "conditions": [{"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.3, 0.36, 0.43, 0.55]}]}]})
w(f"{L}/moon_katsura_leaves.json", {"type": "minecraft:block", "pools": [
    {"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": "jsn_craft:moon_katsura_leaves", "conditions": [{"condition": "minecraft:any_of", "terms": [SHEARS, SILK]}]},
        {"type": "minecraft:item", "name": "jsn_craft:moon_katsura_sapling", "conditions": [{"condition": "minecraft:survives_explosion"},
            {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.05, 0.0625, 0.083, 0.1]}]}]}]},
    {"rolls": 1, "conditions": [{"condition": "minecraft:inverted", "term": {"condition": "minecraft:any_of", "terms": [SHEARS, SILK]}}],
     "entries": [{"type": "minecraft:item", "name": "minecraft:stick", "conditions": [{"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.02, 0.022, 0.025, 0.033, 0.1]}],
                  "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}, "add": False}, {"function": "minecraft:explosion_decay"}]}]},
    {"rolls": 1, "conditions": [{"condition": "minecraft:inverted", "term": {"condition": "minecraft:any_of", "terms": [SHEARS, SILK]}}],
     "entries": [{"type": "minecraft:item", "name": "jsn_craft:moon_apple", "conditions": [{"condition": "minecraft:survives_explosion"},
        {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.03, 0.035, 0.045, 0.06, 0.12]}]}]}]})
def croploot(key, produce, seed, pmin, pmax):
    mature = {"condition": "minecraft:block_state_property", "block": f"jsn_craft:{key}_crop", "properties": {"age": "7"}}
    pools = [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
                {"type": "minecraft:item", "name": f"jsn_craft:{produce}", "conditions": [mature],
                 "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": pmin, "max": pmax}, "add": False}]},
                {"type": "minecraft:item", "name": f"jsn_craft:{seed}"}]}]}]
    if produce != seed:
        pools.append({"rolls": 1, "conditions": [mature], "entries": [{"type": "minecraft:item", "name": f"jsn_craft:{seed}",
            "functions": [{"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:binomial_with_bonus_count", "parameters": {"extra": 2, "probability": 0.5714286}}]}]})
    w(f"{L}/{key}_crop.json", {"type": "minecraft:block", "functions": [{"function": "minecraft:explosion_decay"}], "pools": pools})
croploot("shiratama_rice", "shiratama_rice", "shiratama_rice_seeds", 2, 3)
croploot("star_potato", "star_potato", "star_potato", 2, 4)
croploot("moon_melon", "moon_melon", "moon_melon_seeds", 1, 2)
croploot("full_moon_grass", "full_moon_grass", "full_moon_grass_seeds", 1, 2)

# ---------- タグ ----------
def addtag(path, vals):
    d = json.load(open(path)) if os.path.exists(path) else {"replace": False, "values": []}
    for v in vals:
        if v not in d["values"]: d["values"].append(v)
    w(path, d)
J = lambda *ns: ["jsn_craft:" + n for n in ns]
TBK = R + "/data/minecraft/tags/block"; TIT = R + "/data/minecraft/tags/item"
for t in ("logs", "logs_that_burn"): addtag(f"{TBK}/{t}.json", J("moon_katsura_log")); addtag(f"{TIT}/{t}.json", J("moon_katsura_log"))
for t, n in (("planks", "moon_katsura_planks"), ("wooden_stairs", st), ("wooden_slabs", sl), ("wooden_fences", fe), ("fence_gates", gt),
             ("leaves", "moon_katsura_leaves"), ("saplings", "moon_katsura_sapling")):
    addtag(f"{TBK}/{t}.json", J(n)); addtag(f"{TIT}/{t}.json", J(n))
addtag(f"{TBK}/crops.json", J("shiratama_rice_crop", "star_potato_crop", "moon_melon_crop", "full_moon_grass_crop"))
addtag(f"{TBK}/mineable/axe.json", J("moon_katsura_log", "moon_katsura_planks", st, sl, fe, gt, "moon_bamboo", "shining_moon_bamboo"))
addtag(f"{TBK}/mineable/hoe.json", J("moon_katsura_leaves"))
addtag(f"{TBK}/mineable/pickaxe.json", J("moon_ice", "moon_crystal_block", "budding_moon_crystal", *buds))
addtag(f"{TBK}/climbable.json", [])
addtag(D + "/tags/block/moon_carver_replaceables.json", J("moon_rock", "moon_basalt", "moon_regolith", "moon_dark_regolith", "geppaku_ore", "full_moon_vein", "silence_crystal_ore"))

# ---------- レシピ ----------
RC = D + "/recipe"
def shaped(n, pat, key, out, cnt):
    w(f"{RC}/{n}.json", {"type": "minecraft:crafting_shaped", "category": "building", "pattern": pat, "key": {k: {"item": v} if not v.startswith("#") else {"tag": v[1:]} for k, v in key.items()}, "result": {"id": out, "count": cnt}})
def shapeless(n, ings, out, cnt):
    w(f"{RC}/{n}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": i} for i in ings], "result": {"id": out, "count": cnt}})
K = "jsn_craft:"
shapeless("moon_katsura_planks", [K + "moon_katsura_log"], K + "moon_katsura_planks", 4)
shaped(st, ["P  ", "PP ", "PPP"], {"P": K + "moon_katsura_planks"}, K + st, 4)
shaped(sl, ["PPP"], {"P": K + "moon_katsura_planks"}, K + sl, 6)
shaped(fe, ["PSP", "PSP"], {"P": K + "moon_katsura_planks", "S": "minecraft:stick"}, K + fe, 3)
shaped(gt, ["SPS", "SPS"], {"P": K + "moon_katsura_planks", "S": "minecraft:stick"}, K + gt, 1)
shaped("moon_crystal_block", ["CC", "CC"], {"C": K + "moon_crystal"}, K + "moon_crystal_block", 1)
shapeless("shiratama_flour", [K + "shiratama_rice", K + "shiratama_rice"], K + "shiratama_flour", 1)
shapeless("moon_bone_meal", ["minecraft:bone_meal", K + "silver_sand"], K + "moon_bone_meal", 2)
w(f"{RC}/helium_crystal.json", {"type": "minecraft:smelting", "category": "misc", "ingredient": {"item": K + "moon_ice"}, "result": {"id": K + "helium_crystal"}, "experience": 0.5, "cookingtime": 200})

# ---------- 生成 ----------
WG = D + "/worldgen"
w(f"{WG}/configured_carver/moon_cave.json", {"type": "minecraft:cave", "config": {"probability": 0.1,
    "y": {"type": "minecraft:uniform", "min_inclusive": {"above_bottom": 8}, "max_inclusive": {"absolute": 60}},
    "yScale": {"type": "minecraft:uniform", "min_inclusive": 0.1, "max_inclusive": 0.9}, "lava_level": {"above_bottom": 0},
    "replaceable": "#jsn_craft:moon_carver_replaceables",
    "horizontal_radius_multiplier": {"type": "minecraft:uniform", "min_inclusive": 0.8, "max_inclusive": 1.5},
    "vertical_radius_multiplier": {"type": "minecraft:uniform", "min_inclusive": 0.8, "max_inclusive": 1.4},
    "floor_level": {"type": "minecraft:uniform", "min_inclusive": -1.0, "max_inclusive": -0.4}}})
def simple(n, feat_type, count, lo, hi, rarity=None):
    w(f"{WG}/configured_feature/{n}.json", {"type": feat_type, "config": {}})
    pl = [{"type": "minecraft:count", "count": count}] if count else [{"type": "minecraft:rarity_filter", "chance": rarity}]
    pl += [{"type": "minecraft:in_square"}]
    pl += [{"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}}] if lo is not None else [{"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"}]
    pl += [{"type": "minecraft:biome"}]
    w(f"{WG}/placed_feature/{n}.json", {"feature": f"jsn_craft:{n}", "placement": pl})
simple("moonlight_ceiling", "jsn_craft:moonlight_ceiling", 8, -50, 60)
simple("moon_mushroom_floor", "jsn_craft:moon_mushroom_floor", 4, -50, 60)
simple("moon_bamboo_grove", "jsn_craft:moon_bamboo_grove", None, None, None, rarity=45)
def geode(n, inner, alt, middle, outer, placements, rarity):
    sp = lambda name, props=None: {"type": "minecraft:simple_state_provider", "state": dict({"Name": name}, **({"Properties": props} if props else {}))}
    w(f"{WG}/configured_feature/{n}.json", {"type": "minecraft:geode", "config": {
        "blocks": {"filling_provider": sp("minecraft:air"), "inner_layer_provider": sp(inner), "alternate_inner_layer_provider": sp(alt),
                   "middle_layer_provider": sp(middle), "outer_layer_provider": sp(outer),
                   "inner_placements": [{"Name": p, "Properties": {"facing": "up", "waterlogged": "false"}} for p in placements],
                   "cannot_replace": "#minecraft:features_cannot_replace", "invalid_blocks": "#minecraft:geode_invalid_blocks"},
        "layers": {"filling": 1.7, "inner_layer": 2.2, "middle_layer": 3.2, "outer_layer": 4.2},
        "crack": {"generate_crack_chance": 0.0, "base_crack_size": 2.0, "crack_point_offset": 2},
        "use_potential_placements_chance": 0.35, "use_alternate_layer0_chance": 0.12, "placements_require_layer0_alternate": True,
        "outer_wall_distance": {"type": "minecraft:uniform", "min_inclusive": 4, "max_inclusive": 6},
        "distribution_points": {"type": "minecraft:uniform", "min_inclusive": 3, "max_inclusive": 4},
        "point_offset": {"type": "minecraft:uniform", "min_inclusive": 1, "max_inclusive": 2},
        "min_gen_offset": -16, "max_gen_offset": 16, "noise_multiplier": 0.05, "invalid_blocks_threshold": 1}})
    w(f"{WG}/placed_feature/{n}.json", {"feature": f"jsn_craft:{n}", "placement": [{"type": "minecraft:rarity_filter", "chance": rarity}, {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"above_bottom": 8}, "max_inclusive": {"absolute": 30}}}, {"type": "minecraft:biome"}]})
geode("moon_crystal_geode", K + "moon_crystal_block", K + "budding_moon_crystal", K + "polished_moon_rock", K + "moon_basalt", [K + n for n in buds[4:]], 18)
geode("eternal_frost_geode", K + "moon_ice", K + "moon_ice", K + "moon_rock_bricks", K + "moon_basalt", [K + n for n in buds[:4]], 24)
def patch(n, state, tries, spread, rarity):
    w(f"{WG}/configured_feature/{n}.json", {"type": "minecraft:random_patch", "config": {"tries": tries, "xz_spread": spread, "y_spread": 2, "feature": {
        "feature": {"type": "minecraft:simple_block", "config": {"to_place": {"type": "minecraft:simple_state_provider", "state": state}}},
        "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
            {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"}, {"type": "minecraft:would_survive", "state": state}]}}]}}})
    w(f"{WG}/placed_feature/{n}.json", {"feature": f"jsn_craft:{n}", "placement": [{"type": "minecraft:rarity_filter", "chance": rarity}, {"type": "minecraft:in_square"},
        {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"}, {"type": "minecraft:biome"}]})
patch("wild_moonlight_grass_patch", {"Name": K + "wild_moonlight_grass", "Properties": {"dew": "false"}}, 24, 5, 3)
patch("wild_shiratama_rice", {"Name": K + "shiratama_rice_crop", "Properties": {"age": "7"}}, 16, 3, 22)
patch("wild_star_potato", {"Name": K + "star_potato_crop", "Properties": {"age": "7"}}, 16, 3, 22)
patch("wild_moon_melon", {"Name": K + "moon_melon_crop", "Properties": {"age": "7"}}, 12, 3, 26)
patch("wild_full_moon_grass", {"Name": K + "full_moon_grass_crop", "Properties": {"age": "7"}}, 16, 4, 14)
w(f"{WG}/configured_feature/moon_katsura.json", {"type": "minecraft:tree", "config": {
    "trunk_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": K + "moon_katsura_log", "Properties": {"axis": "y"}}},
    "trunk_placer": {"type": "minecraft:fancy_trunk_placer", "base_height": 6, "height_rand_a": 3, "height_rand_b": 0},
    "foliage_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": K + "moon_katsura_leaves", "Properties": {"distance": "7", "persistent": "false", "waterlogged": "false"}}},
    "foliage_placer": {"type": "minecraft:fancy_foliage_placer", "radius": 2, "offset": 4, "height": 4},
    "minimum_size": {"type": "minecraft:two_layers_feature_size", "limit": 0, "lower_size": 0, "upper_size": 0, "min_clipped_height": 4},
    "dirt_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": K + "moon_regolith"}},
    "decorators": [], "ignore_vines": True, "force_dirt": False}})
w(f"{WG}/placed_feature/moon_katsura.json", {"feature": K + "moon_katsura", "placement": [{"type": "minecraft:rarity_filter", "chance": 30}, {"type": "minecraft:in_square"},
    {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"},
    {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive", "state": {"Name": K + "moon_katsura_sapling", "Properties": {"stage": "0"}}}},
    {"type": "minecraft:biome"}]})
veg_high = [K + "wild_moonlight_grass_patch", K + "wild_shiratama_rice", K + "wild_star_potato", K + "wild_moon_melon", K + "wild_full_moon_grass", K + "moon_katsura", K + "moon_bamboo_grove"]
veg_mare = [K + "wild_moonlight_grass_patch", K + "wild_full_moon_grass"]
for b, veg in (("moon_highlands", veg_high), ("moon_mare", veg_mare)):
    p = f"{WG}/biome/{b}.json"; d = json.load(open(p))
    d["carvers"] = {"air": [K + "moon_cave"]}
    d["features"][3] = [K + "moon_crystal_geode", K + "eternal_frost_geode"]
    d["features"][7] = [K + "moonlight_ceiling", K + "moon_mushroom_floor"]
    d["features"][9] = veg
    w(p, d)

# ---------- 名前 ----------
ja = {"wild_moonlight_grass": "月光草の株", "small_eternal_frost_bud": "永夜の霜（小）", "medium_eternal_frost_bud": "永夜の霜（中）", "large_eternal_frost_bud": "永夜の霜（大）",
      "eternal_frost_cluster": "永夜の霜の結晶", "moon_ice": "月の氷", "small_moon_crystal_bud": "月のクリスタルの芽（小）", "medium_moon_crystal_bud": "月のクリスタルの芽（中）",
      "large_moon_crystal_bud": "月のクリスタルの芽（大）", "moon_crystal_cluster": "月のクリスタルの結晶", "moon_crystal_block": "月のクリスタルブロック",
      "budding_moon_crystal": "芽吹く月のクリスタル", "moon_katsura_log": "月の桂の原木", "moon_katsura_planks": "月の桂の板材", "moon_katsura_stairs": "月の桂の階段",
      "moon_katsura_slab": "月の桂のハーフブロック", "moon_katsura_fence": "月の桂の柵", "moon_katsura_fence_gate": "月の桂の柵のゲート", "moon_katsura_leaves": "月の桂の葉",
      "moon_katsura_sapling": "月の桂の苗木", "moon_bamboo": "月光の竹", "shining_moon_bamboo": "光る竹", "moon_bamboo_shoot": "月光の筍", "moon_mushroom": "月の茸",
      "star_mushroom": "星の茸", "shiratama_rice_crop": "白玉稲", "star_potato_crop": "星芋", "moon_melon_crop": "月瓜", "full_moon_grass_crop": "満月草"}
ja_items = {"moon_bamboo_shoot": "月光の筍", "shiratama_rice_seeds": "白玉稲の種", "star_potato": "星芋", "moon_melon_seeds": "月瓜の種", "full_moon_grass_seeds": "満月草の種",
            "shiratama_rice": "白玉稲", "shiratama_flour": "白玉粉", "moon_melon": "月瓜", "full_moon_grass": "満月草", "moon_apple": "月りんご", "moon_light_orb": "月の光珠",
            "moon_bone_meal": "月骨粉", "moon_fish_meal": "月魚粉", "helium_crystal": "ヘリウム結晶"}
en = {k: k.replace("_", " ").title() for k in ja}
en_items = {k: k.replace("_", " ").title() for k in ja_items}
for lang, bl, it in (("ja_jp", ja, ja_items), ("en_us", en, en_items)):
    p = f"{A}/lang/{lang}.json"; d = json.load(open(p, encoding="utf-8"))
    for k, v in bl.items(): d[f"block.jsn_craft.{k}"] = v
    for k, v in it.items(): d[f"item.jsn_craft.{k}"] = v
    w(p, d)
print("ok")
