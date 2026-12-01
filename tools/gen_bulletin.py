"""掲示板ブロックの絵・モデル・レシピ・名前"""
import json, os, random
from PIL import Image, ImageDraw

R = os.path.join(os.path.dirname(__file__), "..", "src/main/resources")
A, D = f"{R}/assets/jsn_craft", f"{R}/data/jsn_craft"
def hx(s): s = s.lstrip("#"); return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
def wj(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as f: json.dump(o, f, ensure_ascii=False, indent=2); f.write("\n")
def tex(name, fn):
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0)); fn(ImageDraw.Draw(im)); p = f"{A}/textures/block/bulletin/{name}.png"
    os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p)

rnd = random.Random(7)
WOOD, WOOD_D, WOOD_L = hx("#7a5230"), hx("#4a2e14"), hx("#9a6a40")
def wood(d):
    d.rectangle([0, 0, 31, 31], fill=WOOD)
    for y in range(0, 32, 5): d.line([0, y, 31, y], fill=WOOD_D)
    for _ in range(30): d.point((rnd.randrange(32), rnd.randrange(32)), fill=WOOD_L)
def front(d):
    wood(d)
    d.rectangle([2, 2, 29, 29], fill=hx("#c09060"))                       # コルク
    for _ in range(70): d.point((rnd.randrange(3, 29), rnd.randrange(3, 29)), fill=hx("#a87848"))
    papers = [(4, 4, 13, 14, "#f4ecd8", "#d03030"), (16, 3, 27, 12, "#fff4c0", "#3060d0"), (5, 17, 15, 27, "#e8f0ff", "#30a040"), (18, 15, 27, 27, "#f4ecd8", "#e0a020")]
    for x0, y0, x1, y1, c, pin in papers:
        d.rectangle([x0 + 1, y0 + 1, x1 + 1, y1 + 1], fill=hx("#806040"))
        d.rectangle([x0, y0, x1, y1], fill=hx(c))
        for yy in range(y0 + 3, y1 - 1, 2): d.line([x0 + 2, yy, x1 - 2 - rnd.randrange(3), yy], fill=hx("#8a8070"))
        d.rectangle([(x0 + x1) // 2, y0 - 1, (x0 + x1) // 2 + 1, y0], fill=hx(pin))
    d.rectangle([0, 0, 31, 31], outline=WOOD_D)
tex("front", front)
tex("side", wood)
def back(d):
    wood(d); d.rectangle([0, 0, 31, 31], outline=WOOD_D)
tex("back", back)

def face(t, uv=(0, 0, 16, 16)): return {"texture": "#" + t, "uv": list(uv)}
def box(fr, to, n="side", s="side", e="side", w="side", u="side", dn="side"):
    return {"from": fr, "to": to, "faces": {"north": face(n), "south": face(s), "east": face(e), "west": face(w), "up": face(u), "down": face(dn)}}
model = {"parent": "minecraft:block/block",
         "textures": {"front": "jsn_craft:block/bulletin/front", "back": "jsn_craft:block/bulletin/back", "side": "jsn_craft:block/bulletin/side",
                      "particle": "jsn_craft:block/bulletin/side"},
         "elements": [box([0, 4, 6], [16, 16, 10], n="front", s="back"),
                      box([1, 0, 7], [3, 4, 9]), box([13, 0, 7], [15, 4, 9])]}
wj(f"{A}/models/block/bulletin_board.json", model)
wj(f"{A}/models/item/bulletin_board.json", {"parent": "jsn_craft:block/bulletin_board"})
wj(f"{A}/blockstates/bulletin_board.json", {"variants": {f"facing={f}": ({"model": "jsn_craft:block/bulletin_board"} | ({"y": y} if y else {}))
                                                         for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
wj(f"{D}/loot_table/blocks/bulletin_board.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "jsn_craft:bulletin_board"}],
                                                   "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
wj(f"{D}/recipe/bulletin_board.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["WPW", "WPW", "S S"],
    "key": {"W": {"tag": "minecraft:planks"}, "P": {"item": "minecraft:paper"}, "S": {"item": "minecraft:stick"}},
    "result": {"id": "jsn_craft:bulletin_board", "count": 1}})
p = f"{R}/data/minecraft/tags/block/mineable/axe.json"
t = json.load(open(p, encoding="utf-8")) if os.path.exists(p) else {"replace": False, "values": []}
if "jsn_craft:bulletin_board" not in t["values"]: t["values"].append("jsn_craft:bulletin_board")
wj(p, t)
for lang, name in (("ja_jp", "掲示板"), ("en_us", "Bulletin Board")):
    p = f"{A}/lang/{lang}.json"; s = open(p, encoding="utf-8").read()
    if "bulletin_board" not in s:
        s = s.rstrip().rstrip("}").rstrip() + f',\n  "block.jsn_craft.bulletin_board": "{name}"\n}}\n'
        open(p, "w", encoding="utf-8").write(s)
print("ok")
