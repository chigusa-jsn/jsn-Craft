"""カードマシン（縦2マス）：下が台（パックの取り出し口・コイン口・ボタン）、上が光る看板とカードの見本。
gen_cards.py からも呼ばれる。"""
import json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
import pixfont
from PIL import Image, ImageDraw
ROOT = os.path.join(os.path.dirname(__file__), "..")
R = f"{ROOT}/src/main/resources"; A = f"{R}/assets/jsn_craft"; D = f"{R}/data/jsn_craft"
def hx(s): s = s.lstrip("#"); return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f: json.dump(obj, f, ensure_ascii=False, indent=2); f.write("\n")
FR = ["#a0a0a8", "#40a0f0", "#b060e0", "#f0a030", "#f05080", "#f0e060"]
BODY, EDGE, DARK = hx("#2a3a8a"), hx("#5a7af0"), hx("#101020")
def tex(name, draw):
    im = Image.new("RGBA", (32, 32), (0, 0, 0, 0)); d = ImageDraw.Draw(im); d.im_pixels = im.load(); draw(d)
    p = f"{A}/textures/block/gacha/{name}.png"; os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p)
def lower(d):
    d.rectangle([0, 0, 31, 31], fill=BODY); d.rectangle([0, 0, 31, 31], outline=EDGE)
    d.rectangle([4, 3, 27, 12], fill=hx("#14183a")); d.rectangle([5, 4, 26, 11], fill=hx("#1e2a6a"))   # 案内の小窓
    pixfont.draw(d.im_pixels, 16, 5, "PACK", hx("#f0e060"))
    d.rectangle([22, 15, 27, 19], fill=hx("#c0c0d0")); d.rectangle([24, 16, 25, 18], fill=DARK)        # コイン口
    d.ellipse([4, 14, 10, 20], fill=hx("#f04040")); d.ellipse([5, 15, 8, 17], fill=hx("#ff9090"))      # ボタン
    d.rectangle([5, 23, 26, 29], fill=DARK); d.rectangle([6, 24, 25, 25], fill=hx("#303050"))          # 取り出し口
    d.rectangle([12, 26, 19, 28], fill=hx("#f0d040"))                                                  # 出てきたパック
def upper(d):
    d.rectangle([0, 0, 31, 31], fill=BODY); d.rectangle([0, 0, 31, 31], outline=EDGE)
    d.rectangle([2, 2, 29, 9], fill=hx("#f0f0ff")); pixfont.draw(d.im_pixels, 16, 3, "CARDS", hx("#2a3a8a"))  # 光る看板
    for i, c in enumerate(FR):                                                                          # カードの見本（6枚）
        x = 3 + (i % 3) * 9; y = 12 + (i // 3) * 9
        d.rectangle([x, y, x + 6, y + 7], fill=hx(c)); d.rectangle([x + 1, y + 1, x + 5, y + 6], fill=hx("#20202a"))
        d.point((x + 3, y + 3), fill=hx(c)); d.point((x + 2, y + 4), fill=hx(c)); d.point((x + 4, y + 4), fill=hx(c))
    for x in (1, 30): d.line([x, 11, x, 30], fill=hx("#f0e060"))                                      # 両わきのランプ
def side(d):
    d.rectangle([0, 0, 31, 31], fill=BODY); d.rectangle([0, 0, 31, 31], outline=EDGE, width=2)
def top(d):
    d.rectangle([0, 0, 31, 31], fill=EDGE); d.rectangle([3, 3, 28, 28], fill=BODY)
tex("card_lower", lower); tex("card_upper", upper); tex("card_side", side); tex("card_top", top)
def face(t): return {"texture": "#" + t, "uv": [0, 0, 16, 16]}
for half, fr in (("lower", "card_lower"), ("upper", "card_upper")):
    els = [{"from": [1, 0, 2], "to": [15, 16 if half == "lower" else 15, 15],
            "faces": {"north": face("front"), "south": face("side"), "east": face("side"), "west": face("side"), "up": face("top"), "down": face("side")}}]
    if half == "lower": els.append({"from": [2, 13, 0.5], "to": [14, 15, 2], "faces": {f: face("side") for f in ("north", "south", "east", "west", "up", "down")}})
    if half == "upper": els.append({"from": [0, 14, 1], "to": [16, 16, 16], "faces": {f: face("top" if f in ("up", "down") else "side") for f in ("north", "south", "east", "west", "up", "down")}})
    wj(f"{A}/models/block/card_machine_{half}.json", {"parent": "minecraft:block/block",
        "textures": {"front": f"jsn_craft:block/gacha/{fr}", "side": "jsn_craft:block/gacha/card_side", "top": "jsn_craft:block/gacha/card_top", "particle": "jsn_craft:block/gacha/card_side"},
        "elements": els})
wj(f"{A}/blockstates/card_machine.json", {"variants": {f"facing={f},half={h}": ({"model": f"jsn_craft:block/card_machine_{h}"} | ({"y": y} if y else {}))
                                                       for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)) for h in ("lower", "upper")}})
# アイテムの絵：2マスを縮めて1枚に
im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
up = Image.open(f"{A}/textures/block/gacha/card_upper.png").resize((16, 16), Image.LANCZOS)
lo = Image.open(f"{A}/textures/block/gacha/card_lower.png").resize((16, 16), Image.LANCZOS)
im.paste(up, (8, 0)); im.paste(lo, (8, 16))
im.save(f"{A}/textures/item/card_machine.png")
wj(f"{A}/models/item/card_machine.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "jsn_craft:item/card_machine"}})
wj(f"{D}/loot_table/blocks/card_machine.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "jsn_craft:card_machine",
    "conditions": [{"condition": "minecraft:block_state_property", "block": "jsn_craft:card_machine", "properties": {"half": "lower"}}]}],
    "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
print("card machine ok")
