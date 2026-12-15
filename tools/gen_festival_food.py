"""屋台の食べ物の絵・モデル・名前、ショップNPCのたまご"""
import json, os
from PIL import Image, ImageDraw
A = os.path.join(os.path.dirname(__file__), "..", "src/main/resources/assets/jsn_craft")
def hx(s, a=255): s = s.lstrip("#"); return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4)) + (a,)
def wj(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as f: json.dump(o, f, ensure_ascii=False, indent=2); f.write("\n")
def icon(name, draw):
    big = Image.new("RGBA", (64, 64), (0, 0, 0, 0)); draw(ImageDraw.Draw(big))
    im = big.resize((16, 16), Image.NEAREST)
    im.save(f"{A}/textures/item/{name}.png")
    wj(f"{A}/models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"jsn_craft:item/{name}"}})
O = hx("#2a1a10")
def takoyaki(d):
    d.polygon([(4, 36), (60, 36), (52, 56), (12, 56)], fill=hx("#d8b070"), outline=O)   # 舟
    for x in (14, 30, 46):
        d.ellipse([x - 9, 18, x + 9, 38], fill=hx("#c88030"), outline=O); d.arc([x - 7, 20, x + 7, 34], 200, 340, fill=hx("#5a2a10"), width=3)
        d.rectangle([x - 2, 22, x + 2, 25], fill=hx("#60a040"))
def yakisoba(d):
    d.polygon([(4, 34), (60, 34), (54, 56), (10, 56)], fill=hx("#f0f0f0"), outline=O)
    for k in range(6): d.arc([6 + k * 8, 18, 22 + k * 8, 40], 180, 360, fill=hx("#8a4a1a"), width=4)
    d.rectangle([20, 22, 26, 26], fill=hx("#e04060")); d.rectangle([38, 20, 42, 24], fill=hx("#60a040"))
def ringo(d):
    d.line([32, 4, 32, 30], fill=hx("#d8c090"), width=4)
    d.ellipse([12, 24, 52, 60], fill=hx("#d81818"), outline=O); d.ellipse([20, 30, 30, 40], fill=hx("#ff8080"))
def wataame(d):
    d.line([32, 40, 32, 62], fill=hx("#d8c090"), width=4)
    for (x, y, r) in ((32, 22, 18), (20, 28, 12), (44, 28, 12), (32, 36, 12)): d.ellipse([x - r, y - r, x + r, y + r], fill=hx("#f8c8e0"))
    d.ellipse([22, 12, 32, 22], fill=hx("#ffe8f4"))
def corn(d):
    d.line([10, 54, 54, 10], fill=hx("#e8c030"), width=18)
    for k in range(6): d.line([14 + k * 7, 50 - k * 7, 18 + k * 7, 54 - k * 7], fill=hx("#8a5010"), width=3)
    d.line([6, 60, 14, 52], fill=hx("#d8c090"), width=4)
def ikayaki(d):
    d.line([32, 44, 32, 63], fill=hx("#d8c090"), width=4)
    d.polygon([(32, 4), (50, 20), (46, 44), (18, 44), (14, 20)], fill=hx("#c06030"), outline=O)
    for x in (20, 28, 36, 44): d.line([x, 44, x - 2, 54], fill=hx("#c06030"), width=3)
    d.line([22, 26, 42, 26], fill=hx("#6a2a10"), width=2)
def kakigori(d):
    d.polygon([(10, 34), (54, 34), (44, 60), (20, 60)], fill=hx("#a0d0f0"), outline=O)
    d.pieslice([8, 6, 56, 54], 180, 360, fill=hx("#f8f8ff")); d.pieslice([14, 10, 50, 48], 200, 300, fill=hx("#f04060"))
def ramune(d):
    d.rectangle([22, 14, 42, 60], fill=hx("#70c0e0"), outline=O); d.rectangle([24, 8, 40, 14], fill=hx("#3070c0"))
    d.ellipse([27, 22, 37, 32], fill=hx("#e0f8ff")); d.rectangle([22, 40, 42, 48], fill=hx("#f0f0f0"))
def choco(d):
    d.line([32, 44, 32, 63], fill=hx("#d8c090"), width=4)
    d.ellipse([18, 4, 46, 50], fill=hx("#4a2a14"), outline=O)
    for (x, y, c) in ((26, 14, "#f04060"), (36, 22, "#f0d040"), (28, 32, "#40c0f0"), (38, 38, "#60d060")): d.rectangle([x, y, x + 3, y + 3], fill=hx(c))
def taiyaki(d):
    d.polygon([(6, 32), (20, 18), (44, 20), (54, 12), (58, 32), (54, 52), (44, 44), (20, 46)], fill=hx("#c8803a"), outline=O)
    d.ellipse([14, 26, 20, 32], fill=O)
    for k in range(4): d.arc([22 + k * 6, 26, 30 + k * 6, 38], 270, 90, fill=hx("#8a4a1a"), width=2)
FOODS = {"takoyaki": ("たこ焼き", "Takoyaki", takoyaki), "yakisoba": ("焼きそば", "Yakisoba", yakisoba), "ringo_ame": ("りんご飴", "Candy Apple", ringo),
         "wataame": ("わたあめ", "Cotton Candy", wataame), "yaki_toumorokoshi": ("焼きとうもろこし", "Grilled Corn", corn), "ikayaki": ("いか焼き", "Grilled Squid", ikayaki),
         "kakigori": ("かき氷", "Shaved Ice", kakigori), "ramune": ("ラムネ", "Ramune", ramune), "choco_banana": ("チョコバナナ", "Choco Banana", choco),
         "taiyaki": ("たい焼き", "Taiyaki", taiyaki)}
for k, (ja, en, f) in FOODS.items(): icon(k, f)
wj(f"{A}/models/item/shop_npc_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
for lang, idx in (("ja_jp", 0), ("en_us", 1)):
    p = f"{A}/lang/{lang}.json"; dd = json.load(open(p, encoding="utf-8"))
    for k, v in FOODS.items(): dd[f"item.jsn_craft.{k}"] = v[idx]
    dd["entity.jsn_craft.shop_npc"] = ("ショップのNPC", "Shop NPC")[idx]
    dd["item.jsn_craft.shop_npc_spawn_egg"] = ("ショップのNPCのスポーンエッグ", "Shop NPC Spawn Egg")[idx]
    wj(p, dd)
print("foods ok")
