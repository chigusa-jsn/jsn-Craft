"""縁日の遊び屋台（4つ）・金魚の袋・水ヨーヨーの見た目・ドロップ・レシピ・名前"""
import json, os, math
exec(open(os.path.join(os.path.dirname(__file__), "gen_casino_tables.py"), encoding="utf-8").read().split("GOLD, GOLD_D =")[0])
from PIL import Image, ImageDraw

def counter_front(name, c1, c2):
    def f(d, im):
        d.rectangle([0, 0, 31, 31], fill=hx("#8a5a30"))
        for x in range(0, 32, 8): d.rectangle([x, 0, x + 3, 31], fill=hx(c1)); d.rectangle([x + 4, 0, x + 7, 31], fill=hx(c2))
        d.rectangle([0, 0, 31, 3], fill=hx("#5a3a1a")); d.rectangle([0, 28, 31, 31], fill=hx("#5a3a1a"))
    tex("festival", name, f)
counter_front("front_red", "#c03030", "#f0e8d0"); counter_front("front_blue", "#3050a0", "#f0e8d0")
counter_front("front_green", "#307a40", "#f0e8d0"); counter_front("front_pink", "#d860a0", "#f8f0f0")
def wood(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#8a5a30"))
    for y in range(0, 32, 4): d.line([0, y, 31, y], fill=hx("#74481f"))
tex("festival", "wood", wood)
def water_fish(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#3a88d0"))
    for (x, y, c) in ((6, 8, "#e84020"), (20, 6, "#202020"), (12, 20, "#e84020"), (24, 22, "#e84020"), (5, 26, "#f0c030")):
        d.ellipse([x, y, x + 4, y + 2], fill=hx(c)); d.point((x - 1, y + 1), fill=hx(c))
    for (x, y) in ((14, 4), (28, 14), (2, 16)): d.line([x, y, x + 3, y], fill=hx("#80c0f0"))
tex("festival", "water_fish", water_fish)
def water_yoyo(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#3a88d0"))
    for (x, y, c) in ((4, 4, "#e04040"), (18, 6, "#4070e0"), (10, 16, "#f0d040"), (22, 20, "#40c060"), (4, 24, "#4070e0")):
        d.ellipse([x, y, x + 7, y + 7], fill=hx(c)); d.point((x + 2, y + 2), fill=hx("#ffffff"))
tex("festival", "water_yoyo", water_yoyo)
def tub(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#2a5a9a")); d.rectangle([0, 0, 31, 2], fill=hx("#6aa0e0"))
tex("festival", "tub", tub)
def prizes(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#5a1a1a"))
    d.rectangle([0, 14, 31, 15], fill=hx("#8a5a30")); d.rectangle([0, 30, 31, 31], fill=hx("#8a5a30"))
    for (x, y, w_, h_, c) in ((2, 6, 7, 8, "#e04060"), (12, 4, 7, 10, "#4070e0"), (22, 7, 7, 7, "#40b060"), (3, 21, 6, 9, "#f0b030"), (13, 22, 8, 8, "#a050d0"), (23, 20, 6, 10, "#40c0c0")):
        d.rectangle([x, y, x + w_, y + h_], fill=hx(c)); d.line([x + w_ // 2, y, x + w_ // 2, y + h_], fill=hx("#f8f0c0"))
tex("festival", "prizes", prizes)
def mat(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#4a7a3a"))
    for y in range(0, 32, 3): d.line([0, y, 31, y], fill=hx("#3f6a30"))
    for (x, y) in ((8, 8), (22, 12), (14, 24)): d.ellipse([x - 3, y - 2, x + 3, y + 2], outline=hx("#f0c030"))
tex("festival", "mat", mat)
def gold(d, im): d.rectangle([0, 0, 31, 31], fill=hx("#f0c040")); d.rectangle([0, 0, 31, 31], outline=hx("#9a7018"), width=2)
tex("festival", "gold", gold)
def peg(d, im): d.rectangle([0, 0, 31, 31], fill=hx("#c08040"))
tex("festival", "peg", peg)

T = {"wood": "jsn_craft:block/festival/wood", "tub": "jsn_craft:block/festival/tub", "gold": "jsn_craft:block/festival/gold", "particle": "jsn_craft:block/festival/wood"}
base = lambda front: [box([0, 0, 1], [16, 12, 15], "front", s="wood", e="wood", w="wood", u="wood", uvs={"north": [0, 0, 16, 16]}),
                      box([-0.5, 12, 0.5], [16.5, 13, 15.5], "wood")]
games = {
    "goldfish_scooping": ("金魚すくい", "Goldfish Scooping", "front_blue",
        [box([1, 13, 1.5], [15, 15.5, 14.5], "tub", u="water", uvs={"up": [0, 0, 16, 16]})], {"water": "jsn_craft:block/festival/water_fish"}),
    "yoyo_fishing": ("ヨーヨー釣り", "Yo-yo Fishing", "front_pink",
        [box([1, 13, 1.5], [15, 15.5, 14.5], "tub", u="water", uvs={"up": [0, 0, 16, 16]}),
         box([3, 15.5, 4], [6, 18, 7], "r"), box([9, 15.5, 8], [12, 18, 11], "b"), box([6, 15.5, 10], [9, 17.5, 13], "y")],
        {"water": "jsn_craft:block/festival/water_yoyo", "r": "minecraft:block/red_concrete", "b": "minecraft:block/blue_concrete", "y": "minecraft:block/yellow_concrete"}),
    "shooting_gallery": ("射的", "Shooting Gallery", "front_red",
        [box([1, 13, 9], [15, 26, 15], "prizes", s="wood", e="wood", w="wood", u="wood", uvs={"north": [0, 0, 16, 16]}),
         box([3, 13, 3], [5, 14.5, 8], "gun"), box([4, 12.5, 6], [5, 13, 7], "gun")],
        {"prizes": "jsn_craft:block/festival/prizes", "gun": "minecraft:block/dark_oak_planks"}),
    "ring_toss": ("輪投げ", "Ring Toss", "front_green",
        [box([0.5, 13, 0.5], [15.5, 13.5, 15.5], "mat", u="mat", uvs={"up": [0, 0, 16, 16]}),
         box([3.5, 13.5, 9.5], [4.5, 18, 10.5], "peg"), box([11.5, 13.5, 4.5], [12.5, 17, 5.5], "peg"), box([7.5, 13.5, 12], [8.5, 19, 13], "peg"),
         box([2.5, 13.5, 2], [6.5, 14, 6], "gold")],
        {"mat": "jsn_craft:block/festival/mat", "peg": "jsn_craft:block/festival/peg"}),
}
for b, (ja, en, front, extra, tx) in games.items():
    E = base(front) + extra
    wj(f"{A}/models/block/{b}.json", {"parent": "minecraft:block/block", "textures": T | {"front": f"jsn_craft:block/festival/{front}"} | tx, "elements": E})
    states_facing(b, f"jsn_craft:block/{b}")
    wj(f"{A}/models/item/{b}.json", {"parent": f"jsn_craft:block/{b}"})
    wj(f"{D}/loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"jsn_craft:{b}"}],
                                                                             "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
recipes = {
    "goldfish_scooping": ["P", "WCW", "PPP", {"P": {"tag": "minecraft:planks"}, "W": {"item": "minecraft:water_bucket"}, "C": {"item": "minecraft:paper"}}],
    "yoyo_fishing": ["S", "WCW", "PPP", {"S": {"item": "minecraft:string"}, "P": {"tag": "minecraft:planks"}, "W": {"item": "minecraft:water_bucket"}, "C": {"item": "minecraft:slime_ball"}}],
    "shooting_gallery": ["G", "BCB", "PPP", {"G": {"item": "minecraft:crossbow"}, "P": {"tag": "minecraft:planks"}, "B": {"item": "minecraft:barrel"}, "C": {"item": "minecraft:cork" if False else "minecraft:oak_button"}}],
    "ring_toss": ["S", "RCR", "PPP", {"S": {"item": "minecraft:stick"}, "P": {"tag": "minecraft:planks"}, "R": {"item": "minecraft:string"}, "C": {"item": "minecraft:green_carpet"}}],
}
for b, (top, mid, bot, key) in recipes.items():
    wj(f"{D}/recipe/{b}.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": [" " + top + " ", mid, bot],
                                 "key": {k: v for k, v in key.items() if k in (top + mid + bot)}, "result": {"id": f"jsn_craft:{b}", "count": 1}})
pk = f"{R}/data/minecraft/tags/block/mineable/axe.json"; dd = json.load(open(pk, encoding="utf-8"))
for b in games:
    if f"jsn_craft:{b}" not in dd["values"]: dd["values"].append(f"jsn_craft:{b}")
wj(pk, dd)

# ---- 金魚の袋 ----
BAGS = {"red": ("#e84020", "赤い金魚", "Goldfish"), "black": ("#202020", "出目金", "Black Moor"), "gold": ("#f0c030", "金の金魚", "Golden Goldfish")}
for k, (c, ja, en) in BAGS.items():
    def bag(d, im, c=c):
        d.rectangle([0, 0, 31, 31], fill=hx("#c8e8f8"))
        d.rectangle([0, 10, 31, 31], fill=hx("#70b8e8"))
        d.ellipse([9, 16, 21, 24], fill=hx(c)); d.polygon([(21, 20), (27, 16), (27, 24)], fill=hx(c)); d.point((12, 18), fill=hx("#ffffff"))
        d.line([0, 10, 31, 10], fill=hx("#ffffff"))
    tex("festival", "bag_" + k, bag)
    name = f"goldfish_bag_{k}"
    wj(f"{A}/models/block/{name}.json", {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": {
        "b": f"jsn_craft:block/festival/bag_{k}", "t": "minecraft:block/red_wool", "particle": f"jsn_craft:block/festival/bag_{k}"}, "elements": [
        box([5, 0, 5], [11, 7, 11], "b", uvs={q: [0, 4, 16, 16] for q in ("north", "south", "east", "west")}),
        box([6, 7, 6], [10, 8.5, 10], "b", uvs={q: [0, 0, 16, 4] for q in ("north", "south", "east", "west")}),
        box([7, 8.5, 7], [9, 10, 9], "t")]})
    wj(f"{A}/blockstates/{name}.json", {"variants": {"": {"model": f"jsn_craft:block/{name}"}}})
    def bag_item(d, c=c):
        d.rectangle([4, 4, 11, 14], fill=hx("#c8e8f8")); d.rectangle([4, 7, 11, 14], fill=hx("#70b8e8"))
        d.rectangle([6, 9, 8, 11], fill=hx(c)); d.point((9, 10), fill=hx(c)); d.rectangle([6, 2, 9, 3], fill=hx("#d03030"))
    item_png(name, bag_item)
    wj(f"{D}/loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"jsn_craft:{name}"}]}]})
# ---- 水ヨーヨー ----
YOS = {"red": ("#e04040", "赤"), "blue": ("#4070e0", "青"), "yellow": ("#f0d040", "黄"), "green": ("#40c060", "緑")}
for k, (c, ja) in YOS.items():
    def yo(d, c=c):
        d.ellipse([3, 5, 13, 15], fill=hx(c)); d.line([4, 9, 12, 11], fill=hx("#ffffff")); d.point((6, 7), fill=hx("#ffffff"))
        d.line([8, 5, 8, 1], fill=hx("#f0f0f0")); d.rectangle([7, 0, 9, 1], fill=hx("#f0f0f0"))
    item_png(f"water_yoyo_{k}", yo)
names = {b: (v[0], v[1]) for b, v in games.items()}
for k, (c, ja, en) in BAGS.items(): names[f"goldfish_bag_{k}"] = ("金魚の袋（" + ja + "）", "Goldfish Bag (" + en + ")")
items = {f"water_yoyo_{k}": ("水ヨーヨー（" + v[1] + "）", "Water Yo-yo") for k, v in YOS.items()}
for lang, idx in (("ja_jp", 0), ("en_us", 1)):
    p = f"{A}/lang/{lang}.json"; dd = json.load(open(p, encoding="utf-8"))
    for b, n in names.items(): dd[f"block.jsn_craft.{b}"] = n[idx]
    for b, n in items.items(): dd[f"item.jsn_craft.{b}"] = n[idx]
    wj(p, dd)
print("festival ok")
