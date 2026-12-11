"""月のブロックのテクスチャ・モデル・状態・ドロップ・タグ・名前をまとめて作る"""
import json, os, random, math
from PIL import Image
R = "/home/claude/jsn-craft/src/main/resources"
A = R + "/assets/jsn_craft"
D = R + "/data/jsn_craft"
os.makedirs(A + "/textures/block", exist_ok=True)

def clamp(v): return max(0, min(255, int(v)))

def noise_tex(name, base, var, speck=None, seed=0, cracks=0):
    rnd = random.Random(seed)
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            v = rnd.uniform(-var, var)
            c = [clamp(b + v) for b in base]
            if speck and rnd.random() < speck[0]:
                c = [clamp(b + speck[1] + rnd.uniform(-6, 6)) for b in base]
            im.putpixel((x, y), tuple(c) + (255,))
    for _ in range(cracks):
        x, y = rnd.randrange(16), rnd.randrange(16)
        for _ in range(rnd.randint(3, 6)):
            px = im.getpixel((x % 16, y % 16))
            im.putpixel((x % 16, y % 16), tuple(clamp(c - 35) for c in px[:3]) + (255,))
            x += rnd.choice((-1, 0, 1)); y += rnd.choice((0, 1))
    im.save(f"{A}/textures/block/{name}.png")
    return im

noise_tex("moon_regolith", (178, 178, 174), 10, speck=(0.08, -30), seed=1)
noise_tex("moon_dark_regolith", (92, 92, 98), 9, speck=(0.07, 30), seed=2)
rock = noise_tex("moon_rock", (206, 205, 198), 8, speck=(0.05, -25), seed=3, cracks=3)
noise_tex("moon_basalt", (58, 58, 66), 7, speck=(0.06, 22), seed=4, cracks=2)

# 磨いた月の岩：なめらか＋縁
im = Image.new("RGBA", (16, 16)); rnd = random.Random(5)
for y in range(16):
    for x in range(16):
        e = x in (0, 15) or y in (0, 15)
        b = 188 if e else 214 + rnd.uniform(-3, 3)
        im.putpixel((x, y), (clamp(b), clamp(b - 1), clamp(b - 6), 255))
im.save(f"{A}/textures/block/polished_moon_rock.png")

# 月の岩レンガ
im = Image.new("RGBA", (16, 16)); rnd = random.Random(6)
for y in range(16):
    for x in range(16):
        row = y // 4
        off = 0 if row % 2 == 0 else 4
        mortar = y % 4 == 3 or (x + off) % 8 == 7
        b = 150 if mortar else 204 + rnd.uniform(-7, 7)
        im.putpixel((x, y), (clamp(b), clamp(b), clamp(b - 6), 255))
im.save(f"{A}/textures/block/moon_rock_bricks.png")

# 月光石：淡い青白＋光の粒
im = Image.new("RGBA", (16, 16)); rnd = random.Random(7)
for y in range(16):
    for x in range(16):
        v = rnd.uniform(-10, 10)
        c = (clamp(170 + v), clamp(200 + v), clamp(235 + v))
        if rnd.random() < 0.15: c = (245, 252, 255)
        im.putpixel((x, y), c + (255,))
im.save(f"{A}/textures/block/moonlight_stone.png")

# メテオライト：黒っぽい＋金属の粒（銀・橙）
im = Image.new("RGBA", (16, 16)); rnd = random.Random(8)
for y in range(16):
    for x in range(16):
        v = rnd.uniform(-8, 8)
        c = (clamp(48 + v), clamp(42 + v), clamp(40 + v))
        q = rnd.random()
        if q < 0.07: c = (200, 200, 210)
        elif q < 0.12: c = (205, 120, 60)
        im.putpixel((x, y), c + (255,))
im.save(f"{A}/textures/block/meteorite.png")

simple = ["moon_regolith", "moon_dark_regolith", "moon_rock", "polished_moon_rock", "moon_rock_bricks", "moon_basalt", "moonlight_stone", "meteorite"]
def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w", encoding="utf-8"), indent=2, ensure_ascii=False)

for n in simple:
    w(f"{A}/blockstates/{n}.json", {"variants": {"": {"model": f"jsn_craft:block/{n}"}}})
    w(f"{A}/models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"jsn_craft:block/{n}"}})
    w(f"{A}/models/item/{n}.json", {"parent": f"jsn_craft:block/{n}"})

# 階段・ハーフ（月の岩レンガ）
tex = "jsn_craft:block/moon_rock_bricks"
st = "moon_rock_brick_stairs"
for suf, par in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
    w(f"{A}/models/block/{st}{suf}.json", {"parent": f"minecraft:block/{par}", "textures": {"bottom": tex, "top": tex, "side": tex}})
w(f"{A}/models/item/{st}.json", {"parent": f"jsn_craft:block/{st}"})
variants = {}
yrot = {"east": 0, "south": 90, "west": 180, "north": 270}
for facing in ("east", "north", "south", "west"):
    for half in ("bottom", "top"):
        for shape in ("inner_left", "inner_right", "outer_left", "outer_right", "straight"):
            model = f"jsn_craft:block/{st}" + ("_inner" if shape.startswith("inner") else "_outer" if shape.startswith("outer") else "")
            y = yrot[facing]
            if shape in ("inner_left", "outer_left"): y = (y + 270) % 360
            v = {"model": model}
            if half == "top":
                v["x"] = 180
                if shape in ("inner_left", "outer_left"): y = (y + 90) % 360
                elif shape in ("inner_right", "outer_right"): y = (y + 90) % 360
            if y: v["y"] = y
            if y or half == "top": v["uvlock"] = True
            variants[f"facing={facing},half={half},shape={shape}"] = v
w(f"{A}/blockstates/{st}.json", {"variants": variants})
sl = "moon_rock_brick_slab"
w(f"{A}/models/block/{sl}.json", {"parent": "minecraft:block/slab", "textures": {"bottom": tex, "top": tex, "side": tex}})
w(f"{A}/models/block/{sl}_top.json", {"parent": "minecraft:block/slab_top", "textures": {"bottom": tex, "top": tex, "side": tex}})
w(f"{A}/models/item/{sl}.json", {"parent": f"jsn_craft:block/{sl}"})
w(f"{A}/blockstates/{sl}.json", {"variants": {"type=bottom": {"model": f"jsn_craft:block/{sl}"}, "type=top": {"model": f"jsn_craft:block/{sl}_top"}, "type=double": {"model": "jsn_craft:block/moon_rock_bricks"}}})

# ドロップ
def selfdrop(n):
    return {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"jsn_craft:{n}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]}
for n in simple + [st]:
    w(f"{D}/loot_table/blocks/{n}.json", selfdrop(n))
w(f"{D}/loot_table/blocks/{sl}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"jsn_craft:{sl}",
    "functions": [{"function": "minecraft:set_count", "count": 2, "add": False, "conditions": [{"condition": "minecraft:block_state_property", "block": f"jsn_craft:{sl}", "properties": {"type": "double"}}]},
                  {"function": "minecraft:explosion_decay"}]}]}]})

# タグ
T = R + "/data/minecraft/tags/block/mineable"
def addtag(path, vals):
    d = json.load(open(path)) if os.path.exists(path) else {"replace": False, "values": []}
    for v in vals:
        if v not in d["values"]: d["values"].append(v)
    w(path, d)
addtag(f"{T}/pickaxe.json", [f"jsn_craft:{n}" for n in ["moon_rock", "polished_moon_rock", "moon_rock_bricks", st, sl, "moon_basalt", "meteorite"]])
addtag(f"{T}/shovel.json", ["jsn_craft:moon_regolith", "jsn_craft:moon_dark_regolith"])
addtag(R + "/data/minecraft/tags/block/stairs.json", [f"jsn_craft:{st}"])
addtag(R + "/data/minecraft/tags/block/slabs.json", [f"jsn_craft:{sl}"])
addtag(R + "/data/minecraft/tags/item/stairs.json", [f"jsn_craft:{st}"])
addtag(R + "/data/minecraft/tags/item/slabs.json", [f"jsn_craft:{sl}"])

# 名前
names = {"moon_regolith": ("月の砂", "Moon Regolith"), "moon_dark_regolith": ("月の暗い砂", "Dark Moon Regolith"),
         "moon_rock": ("月の岩", "Moon Rock"), "polished_moon_rock": ("磨いた月の岩", "Polished Moon Rock"),
         "moon_rock_bricks": ("月の岩レンガ", "Moon Rock Bricks"), st: ("月の岩レンガの階段", "Moon Rock Brick Stairs"),
         sl: ("月の岩レンガのハーフブロック", "Moon Rock Brick Slab"), "moon_basalt": ("月の玄武岩", "Moon Basalt"),
         "moonlight_stone": ("月光石", "Moonlight Stone"), "meteorite": ("メテオライト", "Meteorite")}
for lang, i in (("ja_jp", 0), ("en_us", 1)):
    p = f"{A}/lang/{lang}.json"
    d = json.load(open(p, encoding="utf-8"))
    for k, v in names.items(): d[f"block.jsn_craft.{k}"] = v[i]
    d["itemGroup.jsn_craft.moon"] = "jsn-Craft：月" if i == 0 else "jsn-Craft: Moon"
    d["dimension.jsn_craft.moon"] = "月" if i == 0 else "The Moon"
    w(p, d)
print("ok")
