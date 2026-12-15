"""露店：帳場（小・大）と看板（横2マス）の見た目・ドロップ・レシピ・名前"""
import json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
exec(open(os.path.join(os.path.dirname(__file__), "gen_casino_tables.py"), encoding="utf-8").read().split("GOLD, GOLD_D =")[0])
from PIL import Image, ImageDraw
GOLD = hx("#f0c040")

def wood_tex(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#8a5a30"))
    for y in range(0, 32, 4): d.line([0, y, 31, y], fill=hx("#74481f"))
tex("stall", "wood", wood_tex)
def top_tex(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#a87040"))
    for x in range(0, 32, 8): d.line([x, 0, x, 31], fill=hx("#8a5a30"))
tex("stall", "top", top_tex)
def cloth(c1, c2, name):
    def f(d, im):
        d.rectangle([0, 0, 31, 31], fill=hx("#8a5a30"))
        d.rectangle([0, 0, 31, 3], fill=hx("#5a3a1a"))
        for i, x in enumerate(range(1, 31, 10)):
            d.rectangle([x, 4, x + 8, 26], fill=hx(c1)); d.rectangle([x, 4, x + 8, 6], fill=hx(c2))
        d.rectangle([0, 27, 31, 31], fill=hx("#5a3a1a"))
    tex("stall", name, f)
cloth("#b02e26", "#f0e0c0", "front_small"); cloth("#2a3a8a", "#f0e0c0", "front_large")
def board(side):
    def f(d, im):
        d.rectangle([0, 0, 31, 31], fill=hx("#f0e6c8"))
        d.rectangle([0, 0, 31, 1], fill=hx("#5a3a1a")); d.rectangle([0, 30, 31, 31], fill=hx("#5a3a1a"))
        if side == "l": d.rectangle([0, 0, 1, 31], fill=hx("#5a3a1a"))
        else: d.rectangle([30, 0, 31, 31], fill=hx("#5a3a1a"))
    tex("stall", "board_" + side, f)
board("l"); board("r")
for name, front in (("stall_counter", "front_small"), ("stall_counter_large", "front_large")):
    E = [box([0, 0, 1], [16, 13, 15], "front", s="wood", e="wood", w="wood", u="top"),
         box([-0.5, 13, 0], [16.5, 14, 16], "top", s="top", e="top", w="top", u="top"),
         box([1, 14, 10], [5, 16, 13], "wood", u="top"), box([11, 14, 10], [15, 15, 14], "wood", u="top")]
    wj(f"{A}/models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {
        "front": f"jsn_craft:block/stall/{front}", "wood": "jsn_craft:block/stall/wood", "top": "jsn_craft:block/stall/top",
        "particle": "jsn_craft:block/stall/wood"}, "elements": E})
    states_facing(name, f"jsn_craft:block/{name}")
    wj(f"{A}/models/item/{name}.json", {"parent": f"jsn_craft:block/{name}"})
    wj(f"{D}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"jsn_craft:{name}"}],
                                                                               "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for k, side in ((0, "l"), (1, "r")):
    full = [0, 0, 16, 16]
    E = [box([0, 0, 7], [16, 16, 9], "b", s="b", e="w", w="w", u="w", dn="w", uvs={"north": full, "south": full})]
    wj(f"{A}/models/block/stall_sign_{k}.json", {"parent": "minecraft:block/block", "textures": {
        "b": f"jsn_craft:block/stall/board_{side}", "w": "jsn_craft:block/stall/wood", "particle": "jsn_craft:block/stall/wood"}, "elements": E})
v = {}
for part in range(2):
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        v[f"facing={f},part={part}"] = {"model": f"jsn_craft:block/stall_sign_{part}"} | ({"y": y} if y else {})
wj(f"{A}/blockstates/stall_sign.json", {"variants": v})
# ---- 横3マスの看板 ----
for k, side in ((0, "l"), (1, "m"), (2, "r")):
    if side == "m":
        def fm(d, im):
            d.rectangle([0, 0, 31, 31], fill=hx("#f0e6c8")); d.rectangle([0, 0, 31, 1], fill=hx("#5a3a1a")); d.rectangle([0, 30, 31, 31], fill=hx("#5a3a1a"))
        tex("stall", "board_m", fm)
    full = [0, 0, 16, 16]
    wj(f"{A}/models/block/stall_sign_large_{k}.json", {"parent": "minecraft:block/block", "textures": {
        "b": f"jsn_craft:block/stall/board_{side}", "w": "jsn_craft:block/stall/wood", "particle": "jsn_craft:block/stall/wood"},
        "elements": [box([0, 0, 7], [16, 16, 9], "b", s="b", e="w", w="w", u="w", dn="w", uvs={"north": full, "south": full})]})
v = {}
for part in range(3):
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        v[f"facing={f},part={part}"] = {"model": f"jsn_craft:block/stall_sign_large_{part}"} | ({"y": y} if y else {})
wj(f"{A}/blockstates/stall_sign_large.json", {"variants": v})
wj(f"{D}/loot_table/blocks/stall_sign_large.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "jsn_craft:stall_sign_large",
    "conditions": [{"condition": "minecraft:block_state_property", "block": "jsn_craft:stall_sign_large", "properties": {"part": "0"}}]}],
    "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

def sign_item(d):
    d.rectangle([0, 3, 15, 11], fill=hx("#5a3a1a")); d.rectangle([1, 4, 14, 10], fill=hx("#f0e6c8"))
    d.rectangle([3, 6, 12, 7], fill=hx("#b02e26")); d.rectangle([5, 8, 10, 8], fill=hx("#3c44aa"))
    d.line([3, 0, 3, 3], fill=hx("#5a3a1a")); d.line([12, 0, 12, 3], fill=hx("#5a3a1a"))
item_png("stall_sign", sign_item)
def sign_item3(d):
    d.rectangle([0, 4, 15, 10], fill=hx("#5a3a1a")); d.rectangle([1, 5, 14, 9], fill=hx("#f0e6c8"))
    d.rectangle([2, 6, 13, 7], fill=hx("#3c44aa")); d.line([2, 0, 2, 4], fill=hx("#5a3a1a")); d.line([13, 0, 13, 4], fill=hx("#5a3a1a"))
item_png("stall_sign_large", sign_item3)
wj(f"{D}/loot_table/blocks/stall_sign.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "jsn_craft:stall_sign",
    "conditions": [{"condition": "minecraft:block_state_property", "block": "jsn_craft:stall_sign", "properties": {"part": "0"}}]}],
    "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
recipes = {
    "stall_counter": {"pattern": ["RRR", "PCP", "P P"], "key": {"R": {"item": "minecraft:red_wool"}, "P": {"tag": "minecraft:planks"}, "C": {"item": "minecraft:chest"}}},
    "stall_counter_large": {"pattern": ["BBB", "PCP", "PCP"], "key": {"B": {"item": "minecraft:blue_wool"}, "P": {"tag": "minecraft:planks"}, "C": {"item": "minecraft:chest"}}},
    "stall_sign": {"pattern": ["S S", "WWW", "WWW"], "key": {"S": {"item": "minecraft:stick"}, "W": {"item": "minecraft:white_wool"}}},
    "stall_sign_large": {"pattern": ["S S", "WWW", "WSW"], "key": {"S": {"item": "minecraft:stick"}, "W": {"item": "jsn_craft:stall_sign"}}},
}
for b, r in recipes.items():
    wj(f"{D}/recipe/{b}.json", r | {"type": "minecraft:crafting_shaped", "category": "misc", "result": {"id": f"jsn_craft:{b}", "count": 1}})
pk = f"{R}/data/minecraft/tags/block/mineable/axe.json"; dd = json.load(open(pk, encoding="utf-8"))
for b in recipes:
    if f"jsn_craft:{b}" not in dd["values"]: dd["values"].append(f"jsn_craft:{b}")
wj(pk, dd)
names = {"stall_counter": ("露店の帳場（小・9種類）", "Stall Counter (Small)"), "stall_counter_large": ("露店の帳場（大・18種類）", "Stall Counter (Large)"),
         "stall_sign": ("露店の看板（横2マス）", "Stall Sign"), "stall_sign_large": ("露店の看板（横3マス）", "Large Stall Sign")}
for lang, idx in (("ja_jp", 0), ("en_us", 1)):
    p = f"{A}/lang/{lang}.json"; dd = json.load(open(p, encoding="utf-8"))
    for b, n in names.items(): dd[f"block.jsn_craft.{b}"] = n[idx]
    wj(p, dd)
print("stall ok")
