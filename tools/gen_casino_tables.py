"""カジノの台の見た目（作り直し版）：ポーカー台・競馬の台（縦2マス）・ホイールのかけ台（縦2マス）"""
import json, math, os
from PIL import Image, ImageDraw

R = os.path.join(os.path.dirname(__file__), "..", "src/main/resources")
A = f"{R}/assets/jsn_craft"; D = f"{R}/data/jsn_craft"
def hx(s, a=255): s = s.lstrip("#"); return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4)) + (a,)
def save(img, path): os.makedirs(os.path.dirname(path), exist_ok=True); img.save(path)
def wj(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f: json.dump(obj, f, ensure_ascii=False, indent=2); f.write("\n")
def tex(folder, name, draw, size=32, flip=False):
    """flip=True：上向きの面用（前に立った人から見て正しい向きになるように180度回す）"""
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0)); draw(ImageDraw.Draw(im), im)
    if flip: im = im.rotate(180)
    save(im, f"{A}/textures/block/{folder}/{name}.png")

# 小さな数字（3×5）
DIG = {"0": "111101101101111", "1": "010110010010111", "2": "111001111100111", "3": "111001111001111", "4": "101101111001001",
       "5": "111100111001111", "6": "111100111101111", "7": "111001010010010", "8": "111101111101111", "9": "111101111001111",
       "x": "000101010101000"}
def num(d, x, y, s, col):
    for k, ch in enumerate(s):
        g = DIG[ch]
        for i in range(15):
            if g[i] == "1": d.point((x + k * 4 + i % 3, y + i // 3), fill=col)

def face(t, uv=None, rot=0):
    f = {"texture": "#" + t}
    if uv: f["uv"] = list(uv)
    if rot: f["rotation"] = rot
    return f
def box(fr, to, n, s=None, e=None, w=None, u=None, dn=None, rot=None, uvs=None):
    s = s or n; e = e or s; w = w or e; u = u or s; dn = dn or s
    uvs = uvs or {}
    el = {"from": fr, "to": to, "faces": {k: face(t, uvs.get(k)) for k, t in
                                           (("north", n), ("south", s), ("east", e), ("west", w), ("up", u), ("down", dn))}}
    if rot: el["rotation"] = rot
    return el
def states_facing(b, model):
    wj(f"{A}/blockstates/{b}.json", {"variants": {f"facing={f}": ({"model": model} | ({"y": y} if y else {}))
                                                  for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
def states_tall(b):
    v = {}
    for half in ("lower", "upper"):
        for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            v[f"facing={f},half={half}"] = {"model": f"jsn_craft:block/{b}_{half}"} | ({"y": y} if y else {})
    wj(f"{A}/blockstates/{b}.json", {"variants": v})
def loot_tall(b):
    wj(f"{D}/loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"jsn_craft:{b}",
        "conditions": [{"condition": "minecraft:block_state_property", "block": f"jsn_craft:{b}", "properties": {"half": "lower"}}]}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
def item_png(b, draw):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); draw(ImageDraw.Draw(im)); save(im, f"{A}/textures/item/{b}.png")
    wj(f"{A}/models/item/{b}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"jsn_craft:item/{b}"}})

GOLD, GOLD_D = hx("#f0c040"), hx("#9a7018")

# ======================= ポーカー台 =======================
FELT, FELT_D = hx("#0f6a40"), hx("#0b5532")
def pk_felt(d, im):
    d.rectangle([0, 0, 31, 31], fill=FELT)
    for i in range(0, 32, 2):
        for j in range(0, 32, 2):
            if (i * 7 + j * 3) % 5 == 0: d.point((i, j), fill=FELT_D)
    d.ellipse([5, 5, 26, 26], outline=hx("#e6c050", 160))
    # 5まいのカード
    for k in range(5):
        x = 6 + k * 4
        d.rectangle([x, 13, x + 3, 18], fill=hx("#f8f4ea")); d.point((x + 1, 15), fill=hx("#c01818" if k % 2 else "#101010"))
        d.line([x + 3, 13, x + 3, 18], fill=hx("#cfc8b8"))
    # チップの山
    for (x, y, c) in ((9, 22, "#d83030"), (13, 23, "#2a4ad0"), (19, 22, "#1a1a1a")):
        d.ellipse([x, y, x + 3, y + 2], fill=hx(c)); d.point((x + 1, y + 1), fill=hx("#f0f0f0"))
    # ディーラーのボタン
    d.ellipse([20, 7, 23, 10], fill=hx("#f8f8f8")); d.point((21, 8), fill=hx("#202020"))
    d.rectangle([12, 6, 19, 9], fill=hx("#3a1a10")); d.rectangle([13, 7, 18, 8], fill=GOLD)
tex("casino", "pk_felt", pk_felt, flip=True)
def pk_rail(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#5a1414"))
    for y in range(0, 32, 4): d.line([0, y, 31, y], fill=hx("#4a1010"))
    for x in range(1, 32, 3): d.point((x, 1), fill=hx("#c09050")); d.point((x, 30), fill=hx("#c09050"))
tex("casino", "pk_rail", pk_rail)
def pk_wood(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#4a2a14"))
    for y in range(0, 32, 3): d.line([0, y, 31, y], fill=hx("#3c2010"))
    d.rectangle([0, 0, 31, 1], fill=GOLD_D); d.rectangle([0, 30, 31, 31], fill=GOLD_D)
tex("casino", "pk_wood", pk_wood)
def pk_gold(d, im): d.rectangle([0, 0, 31, 31], fill=GOLD); d.rectangle([0, 0, 31, 31], outline=GOLD_D, width=2)
tex("casino", "pk_gold", pk_gold)
E = []
# 天板（八角形）
E += [box([1, 11, 3], [15, 13.5, 13], "wood", u="felt"), box([3, 11.02, 1], [13, 13.48, 15], "wood", u="felt"),
      box([2, 11.04, 2], [14, 13.46, 14], "wood", u="felt")]   # 天板の重なりがちらつかないよう、少しずらす
# まわりのクッション（ふち）
E += [box([3, 13.5, 0.5], [13, 14.8, 2], "rail"), box([3, 13.5, 14], [13, 14.8, 15.5], "rail"),
      box([0.5, 13.5, 3], [2, 14.8, 13], "rail"), box([14, 13.5, 3], [15.5, 14.8, 13], "rail")]
for (x, z) in ((1.2, 1.2), (12.3, 1.2), (1.2, 12.3), (12.3, 12.3)):
    E.append(box([x, 13.48, z], [x + 2.5, 14.83, z + 2.5], "rail"))   # 角は少し高く（重なりのちらつき防止）
# 脚
E += [box([2.5, 10, 2.5], [13.5, 11, 13.5], "wood"), box([6, 1.5, 6], [10, 10, 10], "wood"),
      box([5.5, 6, 5.5], [10.5, 7, 10.5], "gold"), box([3, 0, 3], [13, 1.5, 13], "wood", u="wood")]
wj(f"{A}/models/block/video_poker.json", {"parent": "minecraft:block/block", "textures": {
    "felt": "jsn_craft:block/casino/pk_felt", "rail": "jsn_craft:block/casino/pk_rail", "wood": "jsn_craft:block/casino/pk_wood",
    "gold": "jsn_craft:block/casino/pk_gold", "particle": "jsn_craft:block/casino/pk_rail"}, "elements": E})
for lang, name in (("ja_jp", "ポーカー台"), ("en_us", "Poker Table")):
    p = f"{A}/lang/{lang}.json"; dd = json.load(open(p, encoding="utf-8")); dd["block.jsn_craft.video_poker"] = name; wj(p, dd)

# ======================= 競馬の台（縦2マス） =======================
TURF, TURF_D, TURF_L = hx("#1c5a32"), hx("#123e22"), hx("#2f8a4c")
SILK = ["#f0f0f0", "#303030", "#e03030", "#3060e0", "#f0d030", "#30a050", "#f08020", "#f080b0"]   # RaceNames.COLORS と同じ
def rc_side(d, im):
    d.rectangle([0, 0, 31, 31], fill=TURF)
    for x in range(0, 32, 4): d.line([x, 0, x, 31], fill=TURF_D)
    d.rectangle([0, 0, 31, 31], outline=GOLD_D, width=1); d.rectangle([0, 0, 31, 2], fill=GOLD)
tex("race", "side", rc_side)
def rc_lower(d, im):
    rc_side(d, im)
    d.rectangle([3, 4, 28, 22], fill=hx("#0e2a18")); d.rectangle([3, 4, 28, 22], outline=GOLD)
    # 馬の名前の札（ボタン）
    for i in range(8):
        x, y = 5 + (i % 4) * 6, 7 + (i // 4) * 7
        d.rectangle([x, y, x + 4, y + 4], fill=hx(SILK[i])); num(d, x + 1, y, str(i + 1), hx("#101010") if i in (0, 4, 7) else hx("#ffffff"))
    d.rectangle([6, 25, 25, 28], fill=hx("#101010")); d.rectangle([7, 26, 24, 27], fill=GOLD_D)
tex("race", "lower", rc_lower)
def rc_desk(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#0e2a18")); d.rectangle([0, 0, 31, 31], outline=GOLD, width=2)
    for i in range(8):
        x = 3 + i * 3 + (i >= 4) * 2
        d.rectangle([x, 9, x + 1, 13], fill=hx(SILK[i]))
    d.rectangle([4, 18, 13, 24], fill=hx("#e03030")); d.rectangle([18, 18, 27, 24], fill=hx("#3060e0"))
    d.rectangle([5, 19, 12, 20], fill=hx("#ff7070")); d.rectangle([19, 19, 26, 20], fill=hx("#70a0ff"))
tex("race", "desk", rc_desk, flip=True)
def rc_upper(d, im):
    rc_side(d, im)
    d.rectangle([2, 3, 29, 29], fill=hx("#061008")); d.rectangle([2, 3, 29, 29], outline=GOLD)
    # オッズの表（8頭）
    for i in range(8):
        y = 5 + i * 3
        d.rectangle([4, y, 5, y + 1], fill=hx(SILK[i]))
        w = [9, 4, 12, 6, 15, 3, 7, 10][i]
        d.rectangle([7, y, 7 + w, y + 1], fill=hx("#40e070" if i == 1 else "#2a8a4a"))
        d.rectangle([24, y, 27, y + 1], fill=hx("#f0c040" if i in (1, 3) else "#c08020"))
tex("race", "upper", rc_upper)
def rc_crest(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#2a1a08")); d.rectangle([0, 0, 31, 31], outline=GOLD, width=2)
    # 蹄鉄（大きく描いて縮める）
    big = Image.new("RGBA", (128, 128), (0, 0, 0, 0)); bd = ImageDraw.Draw(big)
    bd.ellipse([28, 14, 100, 96], fill=GOLD); bd.ellipse([46, 32, 82, 78], fill=(0, 0, 0, 0))
    bd.rectangle([50, 60, 78, 112], fill=(0, 0, 0, 0)); bd.rectangle([28, 86, 48, 104], fill=GOLD); bd.rectangle([80, 86, 100, 104], fill=GOLD)
    for (x, y) in ((36, 40), (92, 40), (32, 62), (96, 62)): bd.ellipse([x - 4, y - 4, x + 4, y + 4], fill=hx("#2a1a08"))
    im.alpha_composite(big.resize((32, 32), Image.LANCZOS))
tex("race", "crest", rc_crest)
def rc_top(d, im): d.rectangle([0, 0, 31, 31], fill=TURF_D); d.rectangle([0, 0, 31, 31], outline=GOLD, width=2)
tex("race", "top", rc_top)
def rc_low1(d, im):
    rc_side(d, im)
    d.rectangle([4, 14, 27, 21], fill=hx("#2a1a08")); d.rectangle([4, 14, 27, 21], outline=GOLD)
    d.rectangle([8, 17, 23, 18], fill=hx("#101010"))   # 券の出口
    for i in range(8): d.rectangle([3 + i * 3 + (i >= 4) * 2, 25, 4 + i * 3 + (i >= 4) * 2, 27], fill=hx(SILK[i]))
tex("race", "low1", rc_low1)
rt = {"side": "jsn_craft:block/race/side", "lower": "jsn_craft:block/race/low1", "desk": "jsn_craft:block/race/desk",
      "upper": "jsn_craft:block/race/upper", "crest": "jsn_craft:block/race/crest", "top": "jsn_craft:block/race/top", "gold": "jsn_craft:block/casino/pk_gold",
      "particle": "jsn_craft:block/race/side"}
wj(f"{A}/models/block/race_terminal.json", {"parent": "minecraft:block/block", "textures": rt, "elements": [
    box([1, 0, 2], [15, 8, 15], "lower", s="side", u="top", uvs={"north": [0, 8, 16, 16]}),
    box([0.5, 0, 1.5], [15.5, 1.5, 15.5], "top"),
    box([1, 8, 5], [15, 9.3, 9], "side", u="side"),
    box([1, 9.3, 7.5], [15, 10.3, 9], "side", u="side"),
    box([0.5, 7, 2], [15.5, 8, 9.7], "top", u="desk", rot={"angle": -22.5, "axis": "x", "origin": [8, 8, 2]}, uvs={"up": [0, 0, 16, 16]}),
    box([1, 8, 9], [15, 18, 15], "upper", s="side", e="side", w="side", u="top", uvs={"north": [0, 0, 16, 16]}),
    box([0.5, 18, 8.5], [15.5, 18.8, 15.5], "gold"),
]})
states_facing("race_terminal", "jsn_craft:block/race_terminal")
wj(f"{D}/loot_table/blocks/race_terminal.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "jsn_craft:race_terminal"}],
                                                                                  "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

def rc_item(d):
    d.rectangle([3, 1, 12, 14], fill=TURF); d.rectangle([4, 2, 11, 7], fill=hx("#061008"))
    for i in range(3): d.line([5, 3 + i * 2, 5 + [4, 2, 5][i], 3 + i * 2], fill=hx(SILK[i]))
    d.rectangle([2, 8, 13, 9], fill=GOLD); d.rectangle([5, 11, 10, 12], fill=hx("#e03030")); d.rectangle([3, 15, 12, 15], fill=TURF_D)
item_png("race_terminal", rc_item)

# ======================= ホイールのかけ台（縦2マス） =======================
WCOL = {1: "#b0b0b0", 3: "#40c060", 5: "#4080f0", 10: "#b050e0", 20: "#f0c030"}
WR, WR_D = hx("#a01818"), hx("#6a0e0e")
def wh_side(d, im):
    d.rectangle([0, 0, 31, 31], fill=WR)
    for y in range(0, 32, 4): d.line([0, y, 31, y], fill=hx("#901414"))
    d.rectangle([0, 0, 31, 31], outline=GOLD, width=1)
    for y in range(4, 32, 6): d.ellipse([1, y, 3, y + 2], fill=hx("#fff0a0")); d.ellipse([28, y, 30, y + 2], fill=hx("#fff0a0"))
tex("wheel", "t_side", wh_side)
def wh_lower(d, im):
    d.rectangle([0, 0, 31, 31], fill=WR); d.rectangle([0, 0, 31, 31], outline=GOLD, width=1)
    d.rectangle([4, 4, 27, 20], fill=WR_D); d.rectangle([4, 4, 27, 20], outline=GOLD)
    # ×の倍率の札
    for i, v in enumerate((1, 3, 5, 10, 20)):
        y = 6 + i * 3 - 1
        d.rectangle([6, y, 9, y + 1], fill=hx(WCOL[v]))
    for y in range(6, 20, 3): d.line([12, y, 24, y], fill=hx("#d8a030"))
    d.rectangle([8, 24, 23, 28], fill=hx("#2a0a0a")); d.rectangle([10, 25, 21, 26], fill=GOLD_D)
tex("wheel", "t_lower", wh_lower)
def wh_desk(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#2a0a0a")); d.rectangle([0, 0, 31, 31], outline=GOLD, width=2)
    for i, v in enumerate((1, 3, 5, 10, 20)):
        x = 3 + i * 5 + (1 if i else 0)
        d.ellipse([x, 6, x + 4, 10], fill=hx("#1a0606")); d.ellipse([x, 5, x + 4, 9], fill=hx(WCOL[v]))
        d.point((x + 1, 6), fill=hx("#ffffff", 200))
    for x in range(4, 28, 2): d.point((x, 16), fill=GOLD_D)
    d.rectangle([4, 20, 27, 26], fill=hx("#101010")); num(d, 6, 21, "100", hx("#f0c040")); num(d, 19, 21, "x5", hx("#40e070"))
tex("wheel", "t_desk", wh_desk, flip=True)
def wh_upper(d, im):
    """倍率の表：色の札と ×倍率"""
    d.rectangle([0, 0, 31, 31], fill=hx("#1a0606")); d.rectangle([0, 0, 31, 31], outline=GOLD, width=2)
    for i, v in enumerate((20, 10, 5, 3, 1)):
        y = 3 + i * 5 + (i > 0)
        d.rectangle([4, y, 12, y + 4], fill=hx(WCOL[v])); d.rectangle([4, y, 12, y], fill=hx("#ffffff", 120))
        num(d, 15, y, "x" + str(v), GOLD if v == 20 else hx("#f8f0e0"))
tex("wheel", "t_upper", wh_upper)
def wh_marquee(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#2a0a0a")); d.rectangle([0, 0, 31, 31], outline=GOLD, width=2)
    for x in range(3, 30, 4): d.ellipse([x - 1, 3, x + 1, 5], fill=hx("#fff0a0" if x % 8 == 3 else "#ff8060"))
    for x in range(3, 30, 4): d.ellipse([x - 1, 26, x + 1, 28], fill=hx("#ff8060" if x % 8 == 3 else "#fff0a0"))
    d.polygon([(16, 8), (18, 13), (23, 13), (19, 16), (21, 22), (16, 18), (11, 22), (13, 16), (9, 13), (14, 13)], fill=GOLD)
tex("wheel", "t_marquee", wh_marquee)
def wh_top(d, im): d.rectangle([0, 0, 31, 31], fill=WR_D); d.rectangle([0, 0, 31, 31], outline=GOLD, width=2)
tex("wheel", "t_top", wh_top)
def wh_low1(d, im):
    d.rectangle([0, 0, 31, 31], fill=WR); d.rectangle([0, 0, 31, 31], outline=GOLD, width=1)
    for y in range(0, 32, 4): d.line([1, y, 30, y], fill=hx("#901414"))
    d.rectangle([4, 14, 27, 21], fill=hx("#2a0a0a")); d.rectangle([4, 14, 27, 21], outline=GOLD)
    d.rectangle([8, 17, 23, 18], fill=hx("#101010"))
    for i, v in enumerate((1, 3, 5, 10, 20)): d.rectangle([5 + i * 5, 25, 7 + i * 5, 27], fill=hx(WCOL[v]))
tex("wheel", "t_low1", wh_low1)
wt = {"side": "jsn_craft:block/wheel/t_side", "lower": "jsn_craft:block/wheel/t_low1", "desk": "jsn_craft:block/wheel/t_desk",
      "upper": "jsn_craft:block/wheel/t_upper", "marquee": "jsn_craft:block/wheel/t_marquee", "top": "jsn_craft:block/wheel/t_top",
      "gold": "jsn_craft:block/casino/pk_gold", "particle": "jsn_craft:block/wheel/t_side"}
wj(f"{A}/models/block/wheel_terminal.json", {"parent": "minecraft:block/block", "textures": wt, "elements": [
    box([1, 0, 2], [15, 8, 15], "lower", s="side", u="top", uvs={"north": [0, 8, 16, 16]}),
    box([0.5, 0, 1.5], [15.5, 1.5, 15.5], "top"),
    box([1, 8, 5], [15, 9.3, 9], "side", u="side"),
    box([1, 9.3, 7.5], [15, 10.3, 9], "side", u="side"),
    box([0.5, 7, 2], [15.5, 8, 9.7], "top", u="desk", rot={"angle": -22.5, "axis": "x", "origin": [8, 8, 2]}, uvs={"up": [0, 0, 16, 16]}),
    box([1, 8, 9], [15, 18, 15], "upper", s="side", e="side", w="side", u="top", uvs={"north": [0, 0, 16, 16]}),
    box([0.5, 18, 8.5], [15.5, 18.8, 15.5], "gold"),
]})
states_facing("wheel_terminal", "jsn_craft:block/wheel_terminal")
wj(f"{D}/loot_table/blocks/wheel_terminal.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "jsn_craft:wheel_terminal"}],
                                                                                  "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

def wh_item(d):
    d.rectangle([3, 1, 12, 14], fill=WR); d.ellipse([4, 2, 11, 8], fill=hx("#f0c030")); d.ellipse([5, 3, 10, 7], fill=hx("#4080f0"))
    d.point((7, 5), fill=GOLD); d.rectangle([2, 9, 13, 10], fill=GOLD)
    for i, v in enumerate((1, 3, 5, 10)): d.point((4 + i * 2, 12), fill=hx(WCOL[v]))
    d.rectangle([3, 15, 12, 15], fill=WR_D)
item_png("wheel_terminal", wh_item)
print("tables ok")

# ======================= 競馬の大型モニター =======================
save(Image.new("RGBA", (16, 16), (255, 255, 255, 255)), f"{A}/textures/misc/white.png")
def mon_front(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#050a06"))
    for y in range(0, 32, 2): d.line([0, y, 31, y], fill=hx("#081008"))
tex("race", "monitor_front", mon_front)
def mon_side(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#1a1a1a")); d.rectangle([0, 0, 31, 31], outline=hx("#3a3a3a"))
tex("race", "monitor_side", mon_side)
wj(f"{A}/models/block/race_monitor.json", {"parent": "minecraft:block/block", "textures": {
    "f": "jsn_craft:block/race/monitor_front", "s": "jsn_craft:block/race/monitor_side", "particle": "jsn_craft:block/race/monitor_side"},
    "elements": [box([0, 0, 14], [16, 16, 16], "f", s="s", e="s", u="s")]})
states_facing("race_monitor", "jsn_craft:block/race_monitor")
def mon_item(d):
    d.rectangle([0, 3, 15, 12], fill=hx("#1a1a1a")); d.rectangle([1, 4, 14, 11], fill=hx("#3a8a3a"))
    for i, c in enumerate(("#e03030", "#3060e0", "#f0d030")): d.rectangle([3 + i * 3, 5 + i * 2, 5 + i * 3, 6 + i * 2], fill=hx(c))
    d.line([12, 4, 12, 11], fill=hx("#ffffff")); d.rectangle([6, 13, 9, 14], fill=hx("#3a3a3a"))
item_png("race_monitor", mon_item)
wj(f"{D}/loot_table/blocks/race_monitor.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "jsn_craft:race_monitor"}],
                                                                                    "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
wj(f"{D}/recipe/race_monitor.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["IGI", "GRG", "IGI"],
    "key": {"I": {"item": "minecraft:iron_ingot"}, "G": {"item": "minecraft:glass_pane"}, "R": {"item": "minecraft:redstone"}},
    "result": {"id": "jsn_craft:race_monitor", "count": 4}})
pk = f"{R}/data/minecraft/tags/block/mineable/pickaxe.json"; dd = json.load(open(pk, encoding="utf-8"))
if "jsn_craft:race_monitor" not in dd["values"]: dd["values"].append("jsn_craft:race_monitor")
wj(pk, dd)
for lang, name in (("ja_jp", "競馬の大型モニター"), ("en_us", "Horse Race Monitor")):
    p = f"{A}/lang/{lang}.json"; dd = json.load(open(p, encoding="utf-8")); dd["block.jsn_craft.race_monitor"] = name; wj(p, dd)
print("monitor ok")

def simple_block(b, model_elems, textures, name_ja, name_en, recipe, tool="axe"):
    wj(f"{A}/models/block/{b}.json", {"parent": "minecraft:block/block", "textures": textures, "elements": model_elems})
    states_facing(b, f"jsn_craft:block/{b}")
    wj(f"{A}/models/item/{b}.json", {"parent": f"jsn_craft:block/{b}"})
    wj(f"{D}/loot_table/blocks/{b}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"jsn_craft:{b}"}],
                                                                              "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    if recipe: wj(f"{D}/recipe/{b}.json", recipe | {"type": "minecraft:crafting_shaped", "category": "misc", "result": {"id": f"jsn_craft:{b}", "count": 1}})
    pk = f"{R}/data/minecraft/tags/block/mineable/{tool}.json"
    dd = json.load(open(pk, encoding="utf-8")) if os.path.exists(pk) else {"replace": False, "values": []}
    if f"jsn_craft:{b}" not in dd["values"]: dd["values"].append(f"jsn_craft:{b}")
    wj(pk, dd)
    for lang, name in (("ja_jp", name_ja), ("en_us", name_en)):
        p = f"{A}/lang/{lang}.json"; dd = json.load(open(p, encoding="utf-8")); dd[f"block.jsn_craft.{b}"] = name; wj(p, dd)

# ======================= 福引き（ガラポン） =======================
def gp_face(d, im):
    big = Image.new("RGBA", (128, 128), (0, 0, 0, 0)); bd = ImageDraw.Draw(big)
    bd.rectangle([0, 0, 127, 127], fill=hx("#b01c1c"))
    bd.rectangle([0, 0, 127, 127], outline=GOLD, width=10)
    bd.ellipse([44, 44, 84, 84], fill=GOLD); bd.ellipse([54, 54, 74, 74], fill=hx("#7a1010"))
    for k in range(4):
        a = k * math.pi / 2 + math.pi / 4
        bd.line([64 + math.cos(a) * 24, 64 + math.sin(a) * 24, 64 + math.cos(a) * 56, 64 + math.sin(a) * 56], fill=hx("#e6b836"), width=5)
    im.alpha_composite(big.resize((32, 32), Image.LANCZOS))
tex("casino", "gp_face", gp_face)
def gp_side(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#a01818")); d.rectangle([0, 0, 31, 2], fill=GOLD); d.rectangle([0, 29, 31, 31], fill=GOLD)
    for x in range(4, 32, 8): d.line([x, 3, x, 28], fill=hx("#8a1010"))
tex("casino", "gp_side", gp_side)
def gp_tray(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#3a1a08")); d.rectangle([0, 0, 31, 31], outline=GOLD, width=2)
    for (x, y, c) in ((8, 12, "#f4f4f4"), (16, 18, "#d83030"), (22, 10, "#f0c030")): d.ellipse([x, y, x + 5, y + 5], fill=hx(c))
tex("casino", "gp_tray", gp_tray, flip=True)
E = [box([1, 0, 1], [15, 3, 15], "wood", u="wood"),
     box([2, 3, 7], [3, 11, 9], "gold"), box([13, 3, 7], [14, 11, 9], "gold"),
     box([3.5, 5.5, 5], [12.5, 14.5, 11], "face", s="face", e="side", w="side", u="side", dn="side", uvs={"north": [0, 0, 16, 16], "south": [0, 0, 16, 16]}),
     box([3.5, 5.5, 5.01], [12.5, 14.5, 10.99], "face", s="face", e="side", w="side", u="side", dn="side", uvs={"north": [0, 0, 16, 16], "south": [0, 0, 16, 16]},
         rot={"angle": 45, "axis": "z", "origin": [8, 10, 8]}),
     box([14, 9.5, 7.5], [15.5, 10.5, 8.5], "dark"), box([15, 10, 7], [16, 14, 9], "dark"),
     box([4, 3, 1.5], [12, 4, 5], "tray", u="tray", uvs={"up": [0, 0, 16, 16]}), box([4, 3, 1], [12, 4.5, 1.5], "gold")]
simple_block("garapon", E, {"wood": "jsn_craft:block/casino/pk_wood", "gold": "jsn_craft:block/casino/pk_gold", "face": "jsn_craft:block/casino/gp_face",
                            "side": "jsn_craft:block/casino/gp_side", "tray": "jsn_craft:block/casino/gp_tray", "dark": "jsn_craft:block/casino/pk_rail",
                            "particle": "jsn_craft:block/casino/gp_side"},
             "福引き（ガラポン）", "Lottery Drum",
             {"pattern": ["GRG", "RCR", "PPP"], "key": {"G": {"item": "minecraft:gold_ingot"}, "R": {"item": "minecraft:red_dye"},
                                                       "C": {"item": "minecraft:chest"}, "P": {"tag": "minecraft:planks"}}})

# ======================= ハイ＆ロー台 =======================
def hl_felt(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#1a3a6a"))
    for i in range(0, 32, 2):
        for j in range(0, 32, 2):
            if (i * 7 + j * 3) % 5 == 0: d.point((i, j), fill=hx("#163260"))
    d.rectangle([7, 10, 13, 19], fill=hx("#f8f4ea")); d.text((8, 10), "7", fill=hx("#c01818"))
    d.rectangle([18, 10, 24, 19], fill=hx("#8a1a1a"))
    for x in range(19, 24, 2): d.point((x, 12), fill=hx("#b03030")); d.point((x, 16), fill=hx("#b03030"))
    d.polygon([(15, 6), (17, 6), (16, 4)], fill=GOLD); d.polygon([(15, 23), (17, 23), (16, 25)], fill=GOLD)
    d.ellipse([3, 4, 28, 27], outline=hx("#e6c050", 140))
tex("casino", "hl_felt", hl_felt, flip=True)
E = [box([0.5, 11, 1.5], [15.5, 13.5, 14.5], "wood", u="felt"),
     box([0, 13.5, 1], [16, 14.8, 2.5], "rail"), box([0, 13.5, 13.5], [16, 14.8, 15], "rail"),
     box([0, 13.5, 2.5], [1.5, 14.8, 13.5], "rail"), box([14.5, 13.5, 2.5], [16, 14.8, 13.5], "rail"),
     box([2, 10, 3], [14, 11, 13], "wood"),
     box([3, 1.5, 6], [6, 10, 10], "wood"), box([10, 1.5, 6], [13, 10, 10], "wood"),
     box([2.5, 6, 5.5], [6.5, 7, 10.5], "gold"), box([9.5, 6, 5.5], [13.5, 7, 10.5], "gold"),
     box([1.5, 0, 4], [14.5, 1.5, 12], "wood", u="wood")]
simple_block("highlow_table", E, {"felt": "jsn_craft:block/casino/hl_felt", "rail": "jsn_craft:block/casino/pk_rail", "wood": "jsn_craft:block/casino/pk_wood",
                                  "gold": "jsn_craft:block/casino/pk_gold", "particle": "jsn_craft:block/casino/pk_rail"},
             "ハイ＆ロー台", "High-Low Table",
             {"pattern": ["GWG", "PBP", " P "], "key": {"G": {"item": "minecraft:gold_ingot"}, "W": {"item": "minecraft:blue_carpet"},
                                                       "P": {"tag": "minecraft:planks"}, "B": {"item": "minecraft:paper"}}})
print("lottery/highlow ok")

# ======================= クレーンゲーム（縦2マス） =======================
PINK, PINK_D, PURP = hx("#e868a8"), hx("#b04080"), hx("#6a3aa0")
def cr_side(d, im):
    d.rectangle([0, 0, 31, 31], fill=PINK)
    for y in range(0, 32, 4): d.line([0, y, 31, y], fill=hx("#dc5c9c"))
    d.rectangle([0, 0, 31, 31], outline=hx("#f8f0a0"), width=1)
    for y in range(3, 32, 6): d.ellipse([1, y, 3, y + 2], fill=hx("#fff0a0")); d.ellipse([28, y, 30, y + 2], fill=hx("#a0f0ff"))
tex("crane", "side", cr_side)
def cr_lower(d, im):
    d.rectangle([0, 0, 31, 31], fill=PINK); d.rectangle([0, 0, 31, 31], outline=hx("#f8f0a0"))
    d.rectangle([3, 4, 14, 18], fill=hx("#201018")); d.rectangle([3, 4, 14, 18], outline=hx("#f0c030"))   # 景品の取り出し口
    d.rectangle([5, 14, 12, 17], fill=hx("#3a2030"))
    d.rectangle([18, 6, 28, 12], fill=hx("#101010")); d.rectangle([19, 7, 27, 8], fill=hx("#40e070"))   # コイン
    d.rectangle([21, 14, 25, 17], fill=hx("#303030")); d.rectangle([22, 15, 24, 16], fill=hx("#f0c030"))
    for x in range(2, 30, 4): d.rectangle([x, 24, x + 1, 27], fill=hx("#fff0a0") if x % 8 == 2 else hx("#a0f0ff"))
tex("crane", "lower", cr_lower)
def cr_desk(d, im):
    d.rectangle([0, 0, 31, 31], fill=PURP); d.rectangle([0, 0, 31, 31], outline=hx("#f0c030"), width=2)
    d.ellipse([6, 9, 14, 17], fill=hx("#701010")); d.ellipse([6, 8, 14, 16], fill=hx("#e04040"))
    d.ellipse([18, 9, 26, 17], fill=hx("#102070")); d.ellipse([18, 8, 26, 16], fill=hx("#4070e0"))
    d.polygon([(8, 12), (12, 10), (12, 14)], fill=hx("#ffffff")) if False else d.polygon([(12, 12), (8, 10), (8, 14)], fill=hx("#ffffff"))
    d.polygon([(22, 9), (19, 14), (25, 14)], fill=hx("#ffffff"))
tex("crane", "desk", cr_desk, flip=True)
def cr_glass(d, im):
    big = Image.new("RGBA", (128, 128), (0, 0, 0, 0)); bd = ImageDraw.Draw(big)
    bd.rectangle([0, 0, 127, 127], fill=hx("#f6d8e6"))
    for (x, y) in ((0, 64), (32, 96), (64, 64), (96, 96)): bd.rectangle([x, y, x + 31, y + 31], fill=hx("#f0ccdc"))
    # ぬいぐるみの山
    for (x, y, c, e) in ((14, 92, "#f0d060", "#202020"), (44, 98, "#80c0f0", "#202020"), (78, 92, "#f09090", "#202020"),
                         (104, 100, "#a0e090", "#202020"), (30, 74, "#d0a0f0", "#202020"), (66, 70, "#f0f0f0", "#202020"), (96, 76, "#f0a050", "#202020")):
        bd.ellipse([x - 14, y - 14, x + 14, y + 14], fill=hx(c)); bd.ellipse([x - 13, y - 22, x - 5, y - 10], fill=hx(c)); bd.ellipse([x + 5, y - 22, x + 13, y - 10], fill=hx(c))
        bd.ellipse([x - 6, y - 4, x - 2, y], fill=hx(e)); bd.ellipse([x + 2, y - 4, x + 6, y], fill=hx(e))
    # アーム
    bd.rectangle([62, 0, 66, 30], fill=hx("#8a8a9a"))
    bd.rectangle([50, 28, 78, 36], fill=hx("#5a5a6a"))
    bd.line([52, 36, 44, 54], fill=hx("#8a8a9a"), width=5); bd.line([76, 36, 84, 54], fill=hx("#8a8a9a"), width=5)
    bd.line([44, 54, 50, 60], fill=hx("#8a8a9a"), width=5); bd.line([84, 54, 78, 60], fill=hx("#8a8a9a"), width=5)
    # ガラスの光
    bd.polygon([(8, 0), (28, 0), (0, 40), (0, 12)], fill=(255, 255, 255, 90))
    bd.polygon([(100, 0), (108, 0), (70, 127), (62, 127)], fill=(255, 255, 255, 60))
    im.alpha_composite(big.resize((32, 32), Image.LANCZOS))
tex("crane", "glass", cr_glass)
def cr_marquee(d, im):
    d.rectangle([0, 0, 31, 31], fill=PURP); d.rectangle([0, 0, 31, 31], outline=hx("#f0c030"), width=2)
    for x in range(3, 30, 4): d.ellipse([x - 1, 3, x + 1, 5], fill=hx("#fff0a0" if x % 8 == 3 else "#ff80c0")); d.ellipse([x - 1, 26, x + 1, 28], fill=hx("#ff80c0" if x % 8 == 3 else "#fff0a0"))
    big = Image.new("RGBA", (128, 128), (0, 0, 0, 0)); bd = ImageDraw.Draw(big)
    bd.ellipse([40, 36, 88, 92], fill=hx("#f0d060")); bd.ellipse([38, 26, 58, 48], fill=hx("#f0d060")); bd.ellipse([70, 26, 90, 48], fill=hx("#f0d060"))
    bd.ellipse([52, 54, 58, 60], fill=hx("#202020")); bd.ellipse([70, 54, 76, 60], fill=hx("#202020")); bd.ellipse([58, 64, 70, 72], fill=hx("#e06070"))
    im.alpha_composite(big.resize((32, 32), Image.LANCZOS))
tex("crane", "marquee", cr_marquee)
def cr_top(d, im): d.rectangle([0, 0, 31, 31], fill=PINK_D); d.rectangle([0, 0, 31, 31], outline=hx("#f0c030"), width=2)
tex("crane", "top", cr_top)
ct = {"side": "jsn_craft:block/crane/side", "lower": "jsn_craft:block/crane/lower", "desk": "jsn_craft:block/crane/desk",
      "glass": "jsn_craft:block/crane/glass", "marquee": "jsn_craft:block/crane/marquee", "top": "jsn_craft:block/crane/top",
      "gold": "jsn_craft:block/casino/pk_gold", "particle": "jsn_craft:block/crane/side"}
# ---- 横2×縦2：横長の絵を作って左右に分ける ----
def wide(name, draw, flip=False):
    big = Image.new("RGBA", (256, 128), (0, 0, 0, 0)); draw(ImageDraw.Draw(big), big)
    im = big.resize((64, 32), Image.LANCZOS)
    for k, (x0, x1) in enumerate(((0, 32), (32, 64))):
        half = im.crop((x0, 0, x1, 32))
        if flip: half = half.rotate(180)
        save(half, f"{A}/textures/block/crane/{name}_{'lr'[k]}.png")
def w_glass(d, im):
    d.rectangle([0, 0, 255, 127], fill=hx("#f6d8e6"))
    for x in range(0, 256, 32):
        for y in range(64, 128, 32):
            if (x // 32 + y // 32) % 2 == 0: d.rectangle([x, y, x + 31, y + 31], fill=hx("#f0ccdc"))
    cols = ["#f0d060", "#80c0f0", "#f09090", "#a0e090", "#d0a0f0", "#f0f0f0", "#f0a050", "#90e0e0"]
    import random as _r
    rr = _r.Random(5)
    for i in range(13):
        x = 30 + (i * 37) % 200 + rr.randint(-6, 6); y = 92 + (i % 3) * 10 - (8 if i % 4 == 0 else 0); c = cols[i % len(cols)]
        if 18 < x < 52 and y > 80: continue   # 出口のところは空ける
        d.ellipse([x - 14, y - 14, x + 14, y + 14], fill=hx(c)); d.ellipse([x - 13, y - 22, x - 5, y - 10], fill=hx(c)); d.ellipse([x + 5, y - 22, x + 13, y - 10], fill=hx(c))
        d.ellipse([x - 6, y - 4, x - 2, y], fill=hx("#202020")); d.ellipse([x + 2, y - 4, x + 6, y], fill=hx("#202020"))
    d.rectangle([14, 96, 58, 127], fill=hx("#e6b836")); d.rectangle([18, 100, 54, 127], fill=hx("#201018"))   # 出口
    d.rectangle([0, 0, 255, 6], fill=hx("#8a8a9a"))
    d.rectangle([150, 0, 154, 34], fill=hx("#8a8a9a")); d.rectangle([138, 32, 166, 40], fill=hx("#5a5a6a"))
    d.line([140, 40, 132, 58], fill=hx("#8a8a9a"), width=5); d.line([164, 40, 172, 58], fill=hx("#8a8a9a"), width=5)
    d.line([132, 58, 138, 64], fill=hx("#8a8a9a"), width=5); d.line([172, 58, 166, 64], fill=hx("#8a8a9a"), width=5)
    d.polygon([(10, 0), (34, 0), (0, 50), (0, 16)], fill=(255, 255, 255, 90))
    d.polygon([(200, 0), (210, 0), (160, 127), (150, 127)], fill=(255, 255, 255, 60))
wide("glass", w_glass)
def w_marquee(d, im):
    d.rectangle([0, 0, 255, 127], fill=PURP); d.rectangle([0, 0, 255, 127], outline=hx("#f0c030"), width=8)
    for x in range(16, 250, 16):
        d.ellipse([x - 5, 12, x + 5, 22], fill=hx("#fff0a0" if x % 32 == 16 else "#ff80c0"))
        d.ellipse([x - 5, 106, x + 5, 116], fill=hx("#ff80c0" if x % 32 == 16 else "#fff0a0"))
    for cx0, c in ((70, "#f0d060"), (128, "#f09090"), (186, "#80c0f0")):
        d.ellipse([cx0 - 26, 40, cx0 + 26, 96], fill=hx(c)); d.ellipse([cx0 - 28, 30, cx0 - 8, 52], fill=hx(c)); d.ellipse([cx0 + 8, 30, cx0 + 28, 52], fill=hx(c))
        d.ellipse([cx0 - 12, 58, cx0 - 6, 64], fill=hx("#202020")); d.ellipse([cx0 + 6, 58, cx0 + 12, 64], fill=hx("#202020")); d.ellipse([cx0 - 6, 68, cx0 + 6, 76], fill=hx("#e06070"))
wide("marquee", w_marquee)
def w_lower(d, im):
    d.rectangle([0, 0, 255, 127], fill=PINK)
    for y in range(0, 128, 12): d.line([0, y, 255, y], fill=hx("#dc5c9c"), width=2)
    d.rectangle([0, 0, 255, 127], outline=hx("#f8f0a0"), width=4)
    d.rectangle([16, 24, 72, 84], fill=hx("#201018")); d.rectangle([16, 24, 72, 84], outline=hx("#f0c030"), width=4)   # 取り出し口
    d.rectangle([24, 64, 64, 80], fill=hx("#3a2030"))
    d.rectangle([184, 28, 232, 52], fill=hx("#101010")); d.rectangle([190, 34, 226, 40], fill=hx("#40e070"))   # コイン
    d.rectangle([196, 60, 220, 76], fill=hx("#303030")); d.rectangle([202, 66, 214, 70], fill=hx("#f0c030"))
    for x in range(8, 250, 16): d.rectangle([x, 100, x + 6, 112], fill=hx("#fff0a0") if x % 32 == 8 else hx("#a0f0ff"))
wide("lower", w_lower)
def w_desk(d, im):
    d.rectangle([0, 0, 255, 127], fill=PURP); d.rectangle([0, 0, 255, 127], outline=hx("#f0c030"), width=8)
    d.ellipse([150, 30, 190, 74], fill=hx("#701010")); d.ellipse([150, 26, 190, 68], fill=hx("#e04040"))
    d.ellipse([200, 30, 240, 74], fill=hx("#102070")); d.ellipse([200, 26, 240, 68], fill=hx("#4070e0"))
    d.polygon([(184, 47), (160, 36), (160, 58)], fill=hx("#ffffff")); d.polygon([(220, 32), (206, 58), (234, 58)], fill=hx("#ffffff"))
    d.rectangle([30, 40, 120, 70], fill=hx("#101010")); d.rectangle([36, 48, 114, 62], fill=hx("#f0c030"))
wide("desk", w_desk, flip=True)
ct2 = dict(ct)
for k, side in ((0, "l"), (1, "r")):
    t = dict(ct2, glass=f"jsn_craft:block/crane/glass_{side}", marquee=f"jsn_craft:block/crane/marquee_{side}",
             lower=f"jsn_craft:block/crane/lower_{side}", desk=f"jsn_craft:block/crane/desk_{side}")
    out_x = 16 if side == "l" else 0    # 外側のふち（北向きで、正面から見て左は +x）
    px = [14.5, 16.03] if side == "l" else [-0.03, 1.5]
    full = [0, 0, 16, 16]
    wj(f"{A}/models/block/crane_game_{k}.json", {"parent": "minecraft:block/block", "textures": t, "elements": [
        box([0, 0, 1], [16, 16, 15], "lower", s="side", u="top", uvs={"north": full}),
        box([-0.03, 0, 0.5], [16.03, 1.5, 15.5], "top"),   # 横の面が本体と重ならないよう、少しはみ出す
        box([0, 13, -2], [16, 14, 4], "desk", s="top", e="top", u="desk", dn="top",
            rot={"angle": -22.5, "axis": "x", "origin": [8, 13, 4]}, uvs={"up": full})]})
    wj(f"{A}/models/block/crane_game_{k + 2}.json", {"parent": "minecraft:block/block", "textures": t, "elements": [
        box([0, 0, 1.5], [16, 12, 14.5], "glass", s="glass", e="glass", w="glass", u="top", uvs={q: full for q in ("north", "south", "east", "west")}),
        box([px[0], 0, 1], [px[1], 12, 2.5], "gold"), box([px[0], 0, 13.5], [px[1], 12, 15], "gold"),
        box([0, 12, 0.5], [16, 16, 15.5], "marquee", s="marquee", e="marquee", w="marquee", u="top", uvs={q: full for q in ("north", "south", "east", "west")})]})
v = {}
for part in range(4):
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        v[f"facing={f},part={part}"] = {"model": f"jsn_craft:block/crane_game_{part}"} | ({"y": y} if y else {})
wj(f"{A}/blockstates/crane_game.json", {"variants": v})
wj(f"{D}/loot_table/blocks/crane_game.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "jsn_craft:crane_game",
    "conditions": [{"condition": "minecraft:block_state_property", "block": "jsn_craft:crane_game", "properties": {"part": "0"}}]}],
    "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
def cr_item(d):
    d.rectangle([3, 0, 12, 3], fill=PURP); d.rectangle([3, 4, 12, 9], fill=hx("#f6d8e6")); d.point((7, 4), fill=hx("#8a8a9a")); d.point((7, 5), fill=hx("#8a8a9a"))
    d.ellipse([4, 6, 7, 9], fill=hx("#f0d060")); d.ellipse([8, 6, 11, 9], fill=hx("#80c0f0"))
    d.rectangle([3, 10, 12, 15], fill=PINK); d.rectangle([4, 11, 6, 13], fill=hx("#201018")); d.point((10, 12), fill=hx("#e04040"))
item_png("crane_game", cr_item)
wj(f"{D}/recipe/crane_game.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["PGP", "GWG", "IRI"],
    "key": {"P": {"item": "minecraft:pink_dye"}, "G": {"item": "minecraft:glass"}, "W": {"tag": "minecraft:wool"},
            "I": {"item": "minecraft:iron_ingot"}, "R": {"item": "minecraft:redstone"}}, "result": {"id": "jsn_craft:crane_game", "count": 1}})
pk = f"{R}/data/minecraft/tags/block/mineable/pickaxe.json"; dd = json.load(open(pk, encoding="utf-8"))
if "jsn_craft:crane_game" not in dd["values"]: dd["values"].append("jsn_craft:crane_game")
wj(pk, dd)
for lang, name in (("ja_jp", "クレーンゲーム"), ("en_us", "Crane Game")):
    p = f"{A}/lang/{lang}.json"; dd = json.load(open(p, encoding="utf-8")); dd["block.jsn_craft.crane_game"] = name; wj(p, dd)
print("crane ok")

# ======================= テキサスホールデムの卓 =======================
def he_felt(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#0b5a3a"))
    for i in range(0, 32, 2):
        for j in range(0, 32, 2):
            if (i * 5 + j * 3) % 7 == 0: d.point((i, j), fill=hx("#094e32"))
    d.ellipse([3, 6, 28, 25], outline=hx("#e6c050", 170))
    for k in range(5):
        x = 6 + k * 4
        d.rectangle([x, 13, x + 3, 18], fill=hx("#f8f4ea")); d.point((x + 1, 15), fill=hx("#c01818" if k in (1, 2) else "#101010"))
    for (x, y, c) in ((5, 22, "#d83030"), (14, 24, "#2a4ad0"), (23, 22, "#1a1a1a"), (8, 6, "#d83030"), (21, 6, "#2a4ad0")):
        d.ellipse([x, y, x + 3, y + 2], fill=hx(c)); d.point((x + 1, y + 1), fill=hx("#f0f0f0"))
    d.ellipse([14, 7, 17, 10], fill=hx("#f8f8f8")); d.point((15, 8), fill=hx("#202020"))
tex("casino", "he_felt", he_felt, flip=True)
E = [box([0, 11, 2], [16, 13.5, 14], "wood", u="felt"), box([2, 11.02, 0.5], [14, 13.48, 15.5], "wood", u="felt"),
     box([1, 11.04, 1], [15, 13.46, 15], "wood", u="felt"),
     box([2, 13.5, 0], [14, 14.8, 1.5], "rail"), box([2, 13.5, 14.5], [14, 14.8, 16], "rail"),
     box([-0.5, 13.5, 2], [1, 14.8, 14], "rail"), box([15, 13.5, 2], [16.5, 14.8, 14], "rail"),
     box([0.3, 13.48, 0.3], [2.5, 14.83, 2.5], "rail"), box([13.5, 13.48, 0.3], [15.7, 14.83, 2.5], "rail"),
     box([0.3, 13.48, 13.5], [2.5, 14.83, 15.7], "rail"), box([13.5, 13.48, 13.5], [15.7, 14.83, 15.7], "rail"),
     box([2, 10, 2], [14, 11, 14], "wood"), box([5.5, 1.5, 5.5], [10.5, 10, 10.5], "wood"),
     box([5, 5, 5], [11, 6, 11], "gold"), box([2.5, 0, 2.5], [13.5, 1.5, 13.5], "wood", u="wood")]
simple_block("holdem_table", E, {"felt": "jsn_craft:block/casino/he_felt", "rail": "jsn_craft:block/casino/pk_rail", "wood": "jsn_craft:block/casino/pk_wood",
                                 "gold": "jsn_craft:block/casino/pk_gold", "particle": "jsn_craft:block/casino/pk_rail"},
             "テキサスホールデムの卓", "Texas Hold'em Table",
             {"pattern": ["GWG", "PCP", "P P"], "key": {"G": {"item": "minecraft:gold_ingot"}, "W": {"item": "minecraft:green_carpet"},
                                                       "P": {"tag": "minecraft:planks"}, "C": {"item": "jsn_craft:video_poker"}}})
print("holdem ok")

# ======================= 麻雀卓 =======================
def mj_felt(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#16804a"))
    for i in range(0, 32, 2):
        for j in range(0, 32, 2):
            if (i * 3 + j * 5) % 7 == 0: d.point((i, j), fill=hx("#137040"))
    d.rectangle([12, 12, 19, 19], fill=hx("#2a2a2a")); d.rectangle([13, 13, 18, 18], fill=hx("#3a3a3a"))
    d.point((14, 14), fill=hx("#f0f0f0")); d.point((17, 17), fill=hx("#e03030"))
tex("casino", "mj_felt", mj_felt)
def mj_tile(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#f6f0e0"))
    for x in range(0, 32, 4): d.line([x, 0, x, 31], fill=hx("#d8d0c0"))
    d.rectangle([0, 0, 31, 9], fill=hx("#e8a83a"))
tex("casino", "mj_tile", mj_tile)
def mj_tile_top(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#e8a83a"))
    for x in range(0, 32, 4): d.line([x, 0, x, 31], fill=hx("#c88820"))
tex("casino", "mj_tile_top", mj_tile_top)
def mj_wood(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#3a2414"))
    for y in range(0, 32, 3): d.line([0, y, 31, y], fill=hx("#2e1c0e"))
tex("casino", "mj_wood", mj_wood)
E = [box([0, 11, 0], [16, 13, 16], "wood", u="felt"),
     box([0, 13, 0], [16, 13.8, 1], "wood"), box([0, 13, 15], [16, 13.8, 16], "wood"),
     box([0, 13, 1], [1, 13.8, 15], "wood"), box([15, 13, 1], [16, 13.8, 15], "wood"),
     box([3, 13, 2.5], [13, 14.3, 3.7], "tile", u="ttop"), box([3, 13, 12.3], [13, 14.3, 13.5], "tile", u="ttop"),
     box([2.5, 13, 3], [3.7, 14.3, 13], "tile", u="ttop"), box([12.3, 13, 3], [13.5, 14.3, 13], "tile", u="ttop"),
     box([1, 0, 1], [3, 11, 3], "wood"), box([13, 0, 1], [15, 11, 3], "wood"), box([1, 0, 13], [3, 11, 15], "wood"), box([13, 0, 13], [15, 11, 15], "wood"),
     box([1.5, 10, 1.5], [14.5, 11, 14.5], "wood")]
simple_block("mahjong_table", E, {"felt": "jsn_craft:block/casino/mj_felt", "wood": "jsn_craft:block/casino/mj_wood", "tile": "jsn_craft:block/casino/mj_tile",
                                  "ttop": "jsn_craft:block/casino/mj_tile_top", "particle": "jsn_craft:block/casino/mj_wood"},
             "麻雀卓（東風戦）", "Mahjong Table",
             {"pattern": ["BBB", "WGW", "P P"], "key": {"B": {"item": "minecraft:bone_block"}, "W": {"item": "minecraft:green_carpet"},
                                                       "G": {"item": "minecraft:gold_ingot"}, "P": {"tag": "minecraft:planks"}}})
print("mahjong ok")

# ======================= 景品交換所（横2マス） =======================
from PIL import ImageFont
def pz_front(d, big):
    d.rectangle([0, 0, 255, 127], fill=hx("#a01818"))
    d.rectangle([0, 0, 255, 10], fill=GOLD); d.rectangle([0, 118, 255, 127], fill=hx("#3a1a08"))
    for x in range(0, 256, 64): d.rectangle([x, 10, x + 3, 118], fill=hx("#7a1010"))
    # 看板「景品交換所」
    d.rectangle([40, 30, 216, 92], fill=hx("#2a1006")); d.rectangle([40, 30, 216, 92], outline=GOLD, width=5)
    f = ImageFont.truetype("/usr/share/fonts/opentype/noto/NotoSansCJK-Black.ttc", 34, index=0)
    d.text((128, 61), "景品交換所", font=f, fill=GOLD, anchor="mm")
    for x in (20, 236): d.ellipse([x - 9, 52, x + 9, 70], fill=hx("#f0c040")); d.ellipse([x - 5, 56, x + 5, 66], fill=hx("#fff0a0"))
wide_pz = Image.new("RGBA", (256, 128), (0, 0, 0, 0)); pz_front(ImageDraw.Draw(wide_pz), wide_pz)
small = wide_pz.resize((64, 32), Image.LANCZOS)
for k, (x0, x1) in enumerate(((0, 32), (32, 64))): save(small.crop((x0, 0, x1, 32)), f"{A}/textures/block/casino/pz_front_{'lr'[k]}.png")
def pz_top(d, im):
    d.rectangle([0, 0, 31, 31], fill=hx("#5a2a10"))
    for y in range(0, 32, 4): d.line([0, y, 31, y], fill=hx("#4a200a"))
    d.rectangle([0, 0, 31, 31], outline=GOLD)
tex("casino", "pz_top", pz_top)
def gift(c1, c2):
    def f(d, im):
        d.rectangle([0, 0, 31, 31], fill=hx(c1)); d.rectangle([13, 0, 18, 31], fill=hx(c2)); d.rectangle([0, 13, 31, 18], fill=hx(c2))
    return f
tex("casino", "gift_a", gift("#e04060", "#f0d040")); tex("casino", "gift_b", gift("#4070e0", "#f0f0f0")); tex("casino", "gift_c", gift("#40b060", "#e03030"))
for k, side in ((0, "l"), (1, "r")):
    E = [box([0, 0, 2], [16, 13, 15], "front", s="top", e="top", w="top", u="top", uvs={"north": [0, 0, 16, 16]}),
         box([0, 13, 1], [16, 14.5, 15.5], "gold"),
         box([-0.03, 0, 1.5], [16.03, 1, 15.5], "top")]
    if side == "l":
        E += [box([2, 14.5, 7], [7, 19, 12], "ga", s="ga", e="ga", w="ga", u="ga"), box([8.5, 14.5, 8], [12, 17, 11.5], "gb", s="gb", e="gb", w="gb", u="gb"),
              box([2.5, 19, 8], [6.5, 21.5, 11], "gc", s="gc", e="gc", w="gc", u="gc")]
    else:
        E += [box([3, 14.5, 6], [9, 18, 12], "gb", s="gb", e="gb", w="gb", u="gb"), box([10, 14.5, 8], [14, 20, 12], "gc", s="gc", e="gc", w="gc", u="gc"),
              box([4, 18, 7], [8, 20, 11], "ga", s="ga", e="ga", w="ga", u="ga")]
    wj(f"{A}/models/block/prize_counter_{k}.json", {"parent": "minecraft:block/block", "textures": {
        "front": f"jsn_craft:block/casino/pz_front_{side}", "top": "jsn_craft:block/casino/pz_top", "gold": "jsn_craft:block/casino/pk_gold",
        "ga": "jsn_craft:block/casino/gift_a", "gb": "jsn_craft:block/casino/gift_b", "gc": "jsn_craft:block/casino/gift_c",
        "particle": "jsn_craft:block/casino/pz_top"}, "elements": E})
v = {}
for part in range(2):
    for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        v[f"facing={f},part={part}"] = {"model": f"jsn_craft:block/prize_counter_{part}"} | ({"y": y} if y else {})
wj(f"{A}/blockstates/prize_counter.json", {"variants": v})
def pz_item(d):
    d.rectangle([0, 6, 15, 15], fill=hx("#a01818")); d.rectangle([0, 6, 15, 7], fill=GOLD); d.rectangle([4, 9, 11, 12], fill=hx("#2a1006"))
    d.rectangle([2, 1, 6, 5], fill=hx("#e04060")); d.rectangle([4, 1, 4, 5], fill=hx("#f0d040")); d.rectangle([9, 2, 13, 5], fill=hx("#4070e0"))
item_png("prize_counter", pz_item)
wj(f"{D}/loot_table/blocks/prize_counter.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "jsn_craft:prize_counter",
    "conditions": [{"condition": "minecraft:block_state_property", "block": "jsn_craft:prize_counter", "properties": {"part": "0"}}]}],
    "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
wj(f"{D}/recipe/prize_counter.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["CGC", "RER", "PPP"],
    "key": {"C": {"item": "minecraft:chest"}, "G": {"item": "minecraft:gold_ingot"}, "R": {"item": "minecraft:red_dye"},
            "E": {"item": "minecraft:emerald"}, "P": {"tag": "minecraft:planks"}}, "result": {"id": "jsn_craft:prize_counter", "count": 1}})
pk = f"{R}/data/minecraft/tags/block/mineable/axe.json"; dd = json.load(open(pk, encoding="utf-8"))
if "jsn_craft:prize_counter" not in dd["values"]: dd["values"].append("jsn_craft:prize_counter")
wj(pk, dd)
for lang, name in (("ja_jp", "景品交換所"), ("en_us", "Prize Counter")):
    p = f"{A}/lang/{lang}.json"; dd = json.load(open(p, encoding="utf-8")); dd["block.jsn_craft.prize_counter"] = name; wj(p, dd)
print("prize ok")
