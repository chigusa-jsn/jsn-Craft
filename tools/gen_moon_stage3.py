"""月の第3段階：鉱石ブロック・素材アイテムの絵、モデル、ドロップ、レシピ、鉱石の生成、名前"""
import json, os, random, math
from PIL import Image, ImageDraw
R = "/home/claude/jsn-craft/src/main/resources"
A = R + "/assets/jsn_craft"; D = R + "/data/jsn_craft"
def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
def clamp(v): return max(0, min(255, int(v)))

# ---- 鉱石ブロック：もとの岩の上に色の粒 ----
def ore(name, base, cols, seed, n=6, size=2):
    im = Image.open(f"{A}/textures/block/{base}.png").convert("RGBA")
    rnd = random.Random(seed)
    for _ in range(n):
        cx, cy = rnd.randint(1, 14), rnd.randint(1, 14)
        for _ in range(size + 2):
            x, y = cx + rnd.randint(-1, 1), cy + rnd.randint(-1, 1)
            if 0 <= x < 16 and 0 <= y < 16: im.putpixel((x, y), rnd.choice(cols))
    im.save(f"{A}/textures/block/{name}.png")
ore("geppaku_ore", "moon_rock", [(250, 250, 255, 255), (235, 240, 250, 255), (190, 200, 220, 255)], 11)
ore("full_moon_vein", "moon_rock", [(255, 236, 150, 255), (250, 215, 110, 255), (255, 250, 210, 255)], 12)
ore("silence_crystal_ore", "moon_basalt", [(120, 150, 230, 255), (170, 190, 255, 255), (80, 100, 190, 255)], 13, n=5)
# 三日月岩：明るい岩に三日月の模様
im = Image.open(f"{A}/textures/block/moon_rock.png").convert("RGBA"); dr = ImageDraw.Draw(im)
dr.ellipse([3, 3, 12, 12], fill=(250, 240, 190, 255)); dr.ellipse([6, 2, 14, 11], fill=None)
for y in range(16):
    for x in range(16):
        if (x - 10) ** 2 + (y - 6.5) ** 2 < 16 and im.getpixel((x, y))[:3] == (250, 240, 190): im.putpixel((x, y), Image.open(f"{A}/textures/block/moon_rock.png").getpixel((x, y)))
im.save(f"{A}/textures/block/crescent_rock.png")

for n in ["geppaku_ore", "full_moon_vein", "silence_crystal_ore", "crescent_rock"]:
    w(f"{A}/blockstates/{n}.json", {"variants": {"": {"model": f"jsn_craft:block/{n}"}}})
    w(f"{A}/models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"jsn_craft:block/{n}"}})
    w(f"{A}/models/item/{n}.json", {"parent": f"jsn_craft:block/{n}"})

# ---- 素材アイテムの絵 ----
os.makedirs(f"{A}/textures/item/moon", exist_ok=True)
def new(): im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); return im, ImageDraw.Draw(im)
def save(im, n): im.save(f"{A}/textures/item/moon/{n}.png")
def gem(n, c, hi, sh):
    im, d = new()
    d.polygon([(8, 1), (14, 6), (8, 15), (2, 6)], fill=c, outline=sh)
    d.polygon([(8, 1), (11, 6), (8, 12), (5, 6)], fill=hi)
    d.line([2, 6, 14, 6], fill=sh)
    save(im, n)
def crystal(n, c, hi, sh):
    im, d = new()
    for x0, h in ((3, 9), (7, 14), (11, 8)):
        d.polygon([(x0, 15), (x0 - 2, 15 - h + 3), (x0, 15 - h), (x0 + 2, 15 - h + 3)], fill=c, outline=sh)
        d.line([x0, 15 - h + 1, x0, 14], fill=hi)
    save(im, n)
def pile(n, cols, seed):
    im, d = new(); rnd = random.Random(seed)
    for _ in range(40):
        x, y = rnd.randint(3, 12), rnd.randint(7, 14)
        if (x - 8) ** 2 / 30 + (y - 11) ** 2 / 12 <= 1: im.putpixel((x, y), rnd.choice(cols))
    save(im, n)
def nugget(n, c, hi, sh):
    im, d = new()
    for x, y in ((4, 8), (9, 6), (8, 11)):
        d.ellipse([x, y, x + 4, y + 3], fill=c, outline=sh); im.putpixel((x + 1, y + 1), hi)
    save(im, n)
def stone(n, c, hi, sh, seed):
    im, d = new(); rnd = random.Random(seed)
    d.polygon([(3, 5), (7, 2), (12, 4), (14, 9), (11, 14), (5, 13), (2, 9)], fill=c, outline=sh)
    for _ in range(5): im.putpixel((rnd.randint(5, 11), rnd.randint(5, 11)), hi)
    save(im, n)
def drop(n, c, hi, sh):
    im, d = new()
    d.polygon([(8, 1), (12, 8), (8, 4)], fill=c); d.ellipse([3, 6, 13, 15], fill=c, outline=sh)
    d.ellipse([5, 8, 8, 11], fill=hi)
    save(im, n)
def crescent(n):
    im, d = new()
    d.ellipse([1, 1, 14, 14], fill=(250, 232, 160, 255), outline=(200, 170, 90, 255))
    d.ellipse([5, -1, 17, 11], fill=(0, 0, 0, 0))
    save(im, n)
def star(n, c, hi, sh, r1=7, r2=3):
    im, d = new()
    pts = []
    for i in range(10):
        a = -math.pi / 2 + i * math.pi / 5; r = r1 if i % 2 == 0 else r2
        pts.append((8 + r * math.cos(a), 8 + r * math.sin(a)))
    d.polygon(pts, fill=c, outline=sh); d.ellipse([7, 6, 9, 8], fill=hi)
    save(im, n)
def core(n, c, ring, hi):
    im, d = new()
    d.ellipse([2, 2, 13, 13], fill=ring); d.ellipse([4, 4, 11, 11], fill=c); d.ellipse([6, 5, 8, 7], fill=hi)
    save(im, n)
def ingot_chunk(n, c, hi, sh):
    im, d = new()
    d.polygon([(2, 10), (6, 6), (13, 6), (14, 9), (10, 13), (3, 13)], fill=c, outline=sh)
    d.line([6, 7, 12, 7], fill=hi); d.point((4, 10), fill=hi)
    save(im, n)

pile("silver_sand", [(205, 210, 220, 255), (235, 238, 245, 255), (170, 175, 190, 255), (250, 250, 255, 255)], 21)
nugget("moon_silver_grain", (200, 215, 240, 255), (250, 252, 255, 255), (120, 135, 170, 255))
stone("geppaku_stone", (238, 238, 244, 255), (255, 255, 255, 255), (170, 170, 185, 255), 22)
stone("full_moon_ore", (245, 220, 130, 255), (255, 250, 215, 255), (180, 145, 60, 255), 23)
crescent("crescent_shard")
gem("silence_crystal", (110, 140, 225, 255), (190, 210, 255, 255), (50, 70, 150, 255))
star("star_fragment", (255, 225, 120, 255), (255, 255, 230, 255), (190, 150, 50, 255))
ingot_chunk("meteoric_iron", (120, 110, 115, 255), (200, 195, 205, 255), (60, 52, 55, 255))
drop("moonlight_drop", (170, 220, 255, 255), (245, 252, 255, 255), (90, 150, 210, 255))
drop("eternal_dew", (130, 110, 210, 255), (225, 215, 255, 255), (70, 50, 140, 255))
crystal("moon_crystal", (205, 220, 255, 255), (255, 255, 255, 255), (120, 140, 200, 255))
crystal("star_crystal", (255, 215, 140, 255), (255, 250, 220, 255), (190, 140, 60, 255))
gem("stardust_crystal", (200, 150, 245, 255), (250, 230, 255, 255), (120, 70, 180, 255))
core("moon_core", (235, 240, 255, 255), (150, 170, 220, 255), (255, 255, 255, 255))
core("star_core", (255, 225, 140, 255), (170, 110, 210, 255), (255, 255, 230, 255))
mats = ["silver_sand", "moon_silver_grain", "geppaku_stone", "full_moon_ore", "crescent_shard", "silence_crystal", "star_fragment",
        "meteoric_iron", "moonlight_drop", "eternal_dew", "moon_crystal", "star_crystal", "stardust_crystal", "moon_core", "star_core"]
for n in mats:
    w(f"{A}/models/item/{n}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"jsn_craft:item/moon/{n}"}})

# ---- ドロップ ----
SILK = {"condition": "minecraft:match_tool", "predicate": {"predicates": {"minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}}
def ore_loot(block, item, mn=1, mx=1):
    fn = [{"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:ore_drops"}, {"function": "minecraft:explosion_decay"}]
    if mx > 1: fn.insert(0, {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": mn, "max": mx}, "add": False})
    return {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
        {"type": "minecraft:item", "name": f"jsn_craft:{block}", "conditions": [SILK]},
        {"type": "minecraft:item", "name": f"jsn_craft:{item}", "functions": fn}]}]}]}
w(f"{D}/loot_table/blocks/geppaku_ore.json", ore_loot("geppaku_ore", "geppaku_stone"))
w(f"{D}/loot_table/blocks/full_moon_vein.json", ore_loot("full_moon_vein", "full_moon_ore"))
w(f"{D}/loot_table/blocks/silence_crystal_ore.json", ore_loot("silence_crystal_ore", "silence_crystal"))
w(f"{D}/loot_table/blocks/crescent_rock.json", ore_loot("crescent_rock", "crescent_shard", 1, 2))
met = ore_loot("meteorite", "star_fragment", 1, 2)
met["pools"].append({"rolls": 1, "conditions": [{"condition": "minecraft:inverted", "term": SILK}],
    "entries": [{"type": "minecraft:item", "name": "jsn_craft:meteoric_iron"}],
    "functions": [{"function": "minecraft:explosion_decay"}],
    "bonus_rolls": 0})
met["pools"][-1]["conditions"].append({"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.25, 0.33, 0.42, 0.55]})
w(f"{D}/loot_table/blocks/meteorite.json", met)
def sand_loot(block, chances):
    return {"type": "minecraft:block", "pools": [
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"jsn_craft:{block}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]},
        {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "jsn_craft:silver_sand"}],
         "conditions": [{"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": chances}]}]}
w(f"{D}/loot_table/blocks/moon_regolith.json", sand_loot("moon_regolith", [0.08, 0.12, 0.17, 0.25]))
w(f"{D}/loot_table/blocks/moon_dark_regolith.json", sand_loot("moon_dark_regolith", [0.05, 0.08, 0.12, 0.18]))

# ---- 道具の段階 ----
def addtag(path, vals):
    d = json.load(open(path)) if os.path.exists(path) else {"replace": False, "values": []}
    for v in vals:
        if v not in d["values"]: d["values"].append(v)
    w(path, d)
T = R + "/data/minecraft/tags/block"
addtag(f"{T}/mineable/pickaxe.json", ["jsn_craft:geppaku_ore", "jsn_craft:full_moon_vein", "jsn_craft:silence_crystal_ore", "jsn_craft:crescent_rock"])
addtag(f"{T}/needs_iron_tool.json", ["jsn_craft:geppaku_ore", "jsn_craft:full_moon_vein", "jsn_craft:crescent_rock"])
addtag(f"{T}/needs_diamond_tool.json", ["jsn_craft:silence_crystal_ore", "jsn_craft:meteorite"])

# ---- レシピ ----
def shapeless(n, ings, out, count):
    w(f"{D}/recipe/{n}.json", {"type": "minecraft:crafting_shapeless", "category": "misc",
        "ingredients": [{"item": i} for i in ings], "result": {"id": out, "count": count}})
J = lambda n: "jsn_craft:" + n
for kind in ("smelting", "blasting"):
    w(f"{D}/recipe/moon_silver_grain_{kind}.json", {"type": f"minecraft:{kind}", "category": "misc",
        "ingredient": {"item": J("silver_sand")}, "result": {"id": J("moon_silver_grain")}, "experience": 0.3,
        "cookingtime": 200 if kind == "smelting" else 100})
shapeless("moon_core", [J("full_moon_ore")] * 4 + [J("crescent_shard")] * 2, J("moon_core"), 1)
shapeless("star_core", [J("star_fragment")] * 3 + [J("stardust_crystal")], J("star_core"), 1)
shapeless("moon_silver_ingot", [J("moon_silver_grain")] * 3 + [J("geppaku_stone")] * 3 + [J("silence_crystal"), J("moonlight_drop"), J("moon_core")], J("moon_silver_ingot"), 2)
shapeless("star_silver_ingot", [J("moon_silver_ingot")] * 2 + [J("star_core"), J("eternal_dew"), J("meteoric_iron")] + [J("moonlight_stone")] * 2 + [J("moon_crystal"), J("star_crystal")], J("star_silver_ingot"), 1)

# ---- 鉱石の生成 ----
def orefeat(n, target, block, size, count, lo, hi):
    w(f"{D}/worldgen/configured_feature/{n}.json", {"type": "minecraft:ore", "config": {"size": size, "discard_chance_on_air_exposure": 0.0,
        "targets": [{"target": {"predicate_type": "minecraft:block_match", "block": target}, "state": {"Name": block}}]}})
    w(f"{D}/worldgen/placed_feature/{n}.json", {"feature": f"jsn_craft:{n}", "placement": [
        {"type": "minecraft:count", "count": count}, {"type": "minecraft:in_square"},
        {"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"absolute": lo}, "max_inclusive": {"absolute": hi}}},
        {"type": "minecraft:biome"}]})
orefeat("ore_geppaku", "jsn_craft:moon_rock", "jsn_craft:geppaku_ore", 7, 10, -40, 140)
orefeat("ore_full_moon", "jsn_craft:moon_rock", "jsn_craft:full_moon_vein", 5, 7, 0, 130)
orefeat("ore_silence", "jsn_craft:moon_basalt", "jsn_craft:silence_crystal_ore", 4, 10, 40, 120)
for b, ores in (("moon_highlands", ["jsn_craft:ore_geppaku", "jsn_craft:ore_full_moon"]),
                ("moon_mare", ["jsn_craft:ore_geppaku", "jsn_craft:ore_silence"])):
    p = f"{D}/worldgen/biome/{b}.json"; d = json.load(open(p)); d["features"][6] = ores; w(p, d)

# ---- 名前 ----
ja = {"block.jsn_craft.geppaku_ore": "月白石の鉱石", "block.jsn_craft.full_moon_vein": "満月の鉱脈", "block.jsn_craft.silence_crystal_ore": "静寂の結晶の鉱石",
      "block.jsn_craft.crescent_rock": "三日月岩", "item.jsn_craft.silver_sand": "銀砂", "item.jsn_craft.moon_silver_grain": "月銀の粒",
      "item.jsn_craft.geppaku_stone": "月白石", "item.jsn_craft.full_moon_ore": "満月の鉱石", "item.jsn_craft.crescent_shard": "三日月の欠片",
      "item.jsn_craft.silence_crystal": "静寂の結晶", "item.jsn_craft.star_fragment": "星のかけら", "item.jsn_craft.meteoric_iron": "隕鉄",
      "item.jsn_craft.moonlight_drop": "月光の雫", "item.jsn_craft.eternal_dew": "永夜の露", "item.jsn_craft.moon_crystal": "月のクリスタル",
      "item.jsn_craft.star_crystal": "星のクリスタル", "item.jsn_craft.stardust_crystal": "星屑の結晶", "item.jsn_craft.moon_core": "月の核", "item.jsn_craft.star_core": "星の核"}
en = {"block.jsn_craft.geppaku_ore": "Geppaku Ore", "block.jsn_craft.full_moon_vein": "Full Moon Vein", "block.jsn_craft.silence_crystal_ore": "Silence Crystal Ore",
      "block.jsn_craft.crescent_rock": "Crescent Rock", "item.jsn_craft.silver_sand": "Silver Sand", "item.jsn_craft.moon_silver_grain": "Moon Silver Grain",
      "item.jsn_craft.geppaku_stone": "Geppaku Stone", "item.jsn_craft.full_moon_ore": "Full Moon Ore", "item.jsn_craft.crescent_shard": "Crescent Shard",
      "item.jsn_craft.silence_crystal": "Silence Crystal", "item.jsn_craft.star_fragment": "Star Fragment", "item.jsn_craft.meteoric_iron": "Meteoric Iron",
      "item.jsn_craft.moonlight_drop": "Moonlight Drop", "item.jsn_craft.eternal_dew": "Eternal Night Dew", "item.jsn_craft.moon_crystal": "Moon Crystal",
      "item.jsn_craft.star_crystal": "Star Crystal", "item.jsn_craft.stardust_crystal": "Stardust Crystal", "item.jsn_craft.moon_core": "Moon Core", "item.jsn_craft.star_core": "Star Core"}
for lang, v in (("ja_jp", ja), ("en_us", en)):
    p = f"{A}/lang/{lang}.json"; d = json.load(open(p, encoding="utf-8")); d.update(v); w(p, d)
print("ok")
