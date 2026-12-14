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

# ---------------- 横2×縦2の大きな板 ----------------
# 正面の大きな絵（64×64。下の8は板の外）を4つに分けて、それぞれのブロックに貼る
BIG = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); bd = ImageDraw.Draw(BIG)
bd.rectangle([0, 0, 63, 55], fill=WOOD)
for y in range(0, 56, 5): bd.line([0, y, 63, y], fill=WOOD_D)
bd.rectangle([3, 7, 60, 52], fill=hx("#c09060"))                                  # コルク
for _ in range(260): bd.point((rnd.randrange(4, 60), rnd.randrange(8, 52)), fill=hx("#a87848"))
bd.rectangle([0, 0, 63, 5], fill=WOOD_D); bd.rectangle([18, 1, 45, 4], fill=hx("#e8d8a8"))     # 上の看板（依頼）
for x in range(20, 44, 3): bd.line([x, 2, x + 1, 2], fill=hx("#6a4a2a"))
papers = [(6, 10, 17, 22, "#f4ecd8", "#d03030"), (20, 9, 31, 19, "#fff4c0", "#3060d0"), (34, 11, 45, 23, "#e8f0ff", "#30a040"),
          (48, 9, 58, 20, "#f4ecd8", "#e0a020"), (7, 27, 18, 39, "#fff4c0", "#30a040"), (22, 24, 33, 35, "#f4ecd8", "#b040d0"),
          (36, 28, 46, 40, "#ffe0e0", "#d03030"), (49, 25, 58, 37, "#e8f0ff", "#3060d0"), (10, 42, 21, 51, "#e8f0ff", "#e0a020"),
          (27, 39, 38, 50, "#f4ecd8", "#3060d0"), (42, 43, 54, 51, "#fff4c0", "#d03030")]
for x0, y0, x1, y1, c, pin in papers:
    bd.rectangle([x0 + 1, y0 + 1, x1 + 1, y1 + 1], fill=hx("#806040"))
    bd.rectangle([x0, y0, x1, y1], fill=hx(c))
    for yy in range(y0 + 3, y1 - 1, 2): bd.line([x0 + 2, yy, x1 - 2 - rnd.randrange(3), yy], fill=hx("#8a8070"))
    bd.rectangle([(x0 + x1) // 2, y0 - 1, (x0 + x1) // 2 + 1, y0], fill=hx(pin))
bd.rectangle([0, 0, 63, 55], outline=WOOD_D)
for part, (cx, cy) in enumerate(((0, 32), (32, 32), (0, 0), (32, 0))):
    q = BIG.crop((cx, cy, cx + 32, cy + 32)); pth = f"{A}/textures/block/bulletin/front_{part}.png"; q.save(pth)

def face(t, uv=(0, 0, 16, 16)): return {"texture": "#" + t, "uv": list(uv)}
def box(fr, to, n="side", s="side", e="side", w="side", u="side", dn="side", nuv=(0, 0, 16, 16)):
    return {"from": fr, "to": to, "faces": {"north": face(n, nuv), "south": face(s), "east": face(e), "west": face(w), "up": face(u), "down": face(dn)}}
for part in range(4):
    up = part >= 2
    els = []
    if up:
        els.append(box([0, 0, 6], [16, 16, 10], n="front", s="back"))
        els.append(box([0, 16, 4], [16, 17, 12]))                                   # 上の小さな屋根
    else:
        els.append(box([0, 4, 6], [16, 16, 10], n="front", s="back", nuv=(0, 0, 16, 12)))
        lx = [13, 15] if part == 0 else [1, 3]                                       # 脚は外側だけ（正面から見て左下は東側）
        els.append(box([lx[0], 0, 7], [lx[1], 4, 9]))
    wj(f"{A}/models/block/bulletin_board_{part}.json", {"parent": "minecraft:block/block",
        "textures": {"front": f"jsn_craft:block/bulletin/front_{part}", "back": "jsn_craft:block/bulletin/back", "side": "jsn_craft:block/bulletin/side",
                     "particle": "jsn_craft:block/bulletin/side"}, "elements": els})
wj(f"{A}/blockstates/bulletin_board.json", {"variants": {f"facing={f},part={p}": ({"model": f"jsn_craft:block/bulletin_board_{p}"} | ({"y": y} if y else {}))
                                                         for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)) for p in range(4)}})
# アイテムの絵：板全体を縮めて
icon = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
small = BIG.crop((0, 0, 64, 56)).resize((30, 26), Image.LANCZOS); icon.paste(small, (1, 1), small)
d2 = ImageDraw.Draw(icon); d2.rectangle([3, 27, 4, 31], fill=WOOD_D); d2.rectangle([27, 27, 28, 31], fill=WOOD_D)
os.makedirs(f"{A}/textures/item", exist_ok=True); icon.save(f"{A}/textures/item/bulletin_board.png")
wj(f"{A}/models/item/bulletin_board.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "jsn_craft:item/bulletin_board"}})
wj(f"{D}/loot_table/blocks/bulletin_board.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "jsn_craft:bulletin_board",
    "conditions": [{"condition": "minecraft:block_state_property", "block": "jsn_craft:bulletin_board", "properties": {"part": "0"}}]}],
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
