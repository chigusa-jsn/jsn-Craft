"""家キットの絵（アイコン）を作る：設計図から小さな見下ろし図を描いて、アイテムの絵にする。
- textures/item/house/<id>.png（64×64）と models/item/house/<id>.json
- models/item/house_kit.json の overrides（jsn_craft:house = 番号）
- house/HouseCatalog.java（番号と名前の一覧。クリエイティブのタブと絵の切り替えに使う）
設計図を足したら CATALOG に書いて、python3 tools/house_icons.py をもう一度。"""
import json, os
from PIL import Image, ImageDraw
ROOT = os.path.join(os.path.dirname(__file__), "..")
HOUSES = f"{ROOT}/src/main/resources/data/jsn_craft/houses"
TEX = f"{ROOT}/src/main/resources/assets/jsn_craft/textures/item/house"
MOD = f"{ROOT}/src/main/resources/assets/jsn_craft/models/item"
JAVA = f"{ROOT}/src/main/java/com/chigusa/jsncraft/house/HouseCatalog.java"

CATALOG = [
    ("guild", "和風ギルド「月灯り亭」"), ("casino", "竜宮楼（カジノ）"), ("shrine", "神社"), ("watchtower", "見張り櫓"), ("bathhouse", "銭湯"),
    ("shop_tools", "道具屋"), ("shop_smith", "鍛冶屋"), ("shop_tea", "茶屋"), ("shop_medicine", "薬屋"), ("shop_books", "本屋"),
    ("shop_kimono", "呉服屋"), ("shop_rice", "米屋"), ("shop_soba", "そば屋"), ("shop_antique", "骨董屋"), ("shop_materials", "素材屋"),
    ("house_small", "民家（小）"), ("house_large", "民家（大）"), ("house_large_earth", "民家（大）土壁"), ("house_large_dark", "民家（大）焼杉"),
    ("house_large_blue", "民家（大）青瓦"), ("house_large_red", "民家（大）赤壁"),
    ("ryugu_house_small", "竜宮の家（小）"), ("ryugu_house_large", "竜宮の屋敷（大）"), ("ryugu_pavilion", "竜宮の離れ"),
    ("stall_small", "露店（2×2）"), ("stall_large", "露店（3×3）"),
    ("cabin", "小さな小屋"), ("brick", "レンガの家"), ("wood", "木の家"),
    ("road_straight", "道：まっすぐ"), ("road_corner", "道：曲がり角"), ("road_t", "道：T字路"), ("road_cross", "道：十字路"), ("road_plaza", "道：広場"),
]

C = [("stall_sign", (240, 230, 200)), ("stall_counter", (168, 112, 64)), ("red_wool", (200, 50, 45)), ("blue_wool", (50, 70, 170)), ("white_wool", (240, 240, 240)), ("barrel", (120, 85, 50)), ("white_terracotta", (210, 180, 160)), ("black_terracotta", (45, 32, 28)), ("minecraft:terracotta", (155, 90, 65)), ("mud_brick", (150, 110, 80)), ("dark_prismarine", (50, 95, 85)), ("stripped_spruce", (120, 90, 55)), ("oxidized_cut_copper", (80, 165, 145)), ("yellow_concrete", (240, 190, 40)), ("gold", (245, 200, 60)), ("water", (60, 110, 220)), ("lily_pad", (60, 120, 40)),
     ("minecraft:bricks", (160, 80, 65)), ("light_blue_concrete", (120, 180, 230)), ("blue_concrete", (50, 70, 160)), ("tatami", (200, 190, 110)),
     ("chochin_red", (230, 60, 50)), ("chochin_white", (250, 240, 220)), ("noren", (200, 40, 40)), ("glass_pane", (170, 210, 230)), ("white_stained", (235, 235, 240)),
     ("white_concrete", (236, 236, 232)), ("deepslate_tile", (62, 64, 72)), ("stripped_dark_oak", (95, 70, 45)), ("dark_oak", (70, 48, 30)), ("spruce", (115, 85, 52)),
     ("stripped_oak", (180, 145, 90)), ("oak", (160, 125, 75)), ("mangrove", (155, 50, 45)), ("red_concrete", (180, 35, 30)), ("red", (185, 45, 40)), ("black", (30, 30, 35)),
     ("cherry_leaves", (240, 170, 200)), ("cherry_log", (90, 40, 50)), ("azalea", (80, 130, 50)), ("moss", (90, 130, 50)), ("grass", (95, 150, 70)),
     ("mossy", (110, 125, 95)), ("stone_brick", (128, 128, 128)), ("andesite", (140, 140, 138)), ("cobble", (115, 115, 115)), ("stone", (128, 128, 128)),
     ("bamboo", (200, 180, 90)), ("barrel", (130, 95, 55)), ("bookshelf", (150, 110, 70)), ("lantern", (255, 200, 90)), ("chain", (60, 60, 70)),
     ("wool", (220, 220, 220)), ("hay", (210, 180, 60)), ("cake", (240, 230, 220)), ("ladder", (150, 120, 70)), ("bed", (200, 60, 60)), ("", (150, 150, 150))]
def col(s):
    for k, c in C:
        if k in s: return c

def render(path, size=64, pad=2):
    d = json.load(open(path)); X, Y, Z = d["size"]; pal = d["palette"]
    cells = []
    for y, layer in enumerate(d["layers"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch == ".": continue
                s = pal[ch].split("[")[0]
                if s.endswith(("grass_block", "_carpet")) and y == 0: s = s   # 地面もうすく描く
                cells.append((X - 1 - x, y, Z - 1 - z, col(s)))       # 正面（入口）を手前に
    S = 12
    W, H = (X + Z) * S + 4, (X + Z) * S // 2 + Y * S + 4
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0)); dr = ImageDraw.Draw(im)
    def P(x, y, z): return (W // 2 + (x - z) * S, 2 + (x + z) * S // 2 + (Y - y) * S)
    for (x, y, z, rgb) in sorted(cells, key=lambda c: (c[0] + c[2], c[1])):
        top = [P(x, y + 1, z), P(x + 1, y + 1, z), P(x + 1, y + 1, z + 1), P(x, y + 1, z + 1)]
        left = [P(x, y + 1, z + 1), P(x + 1, y + 1, z + 1), P(x + 1, y, z + 1), P(x, y, z + 1)]
        right = [P(x + 1, y + 1, z), P(x + 1, y + 1, z + 1), P(x + 1, y, z + 1), P(x + 1, y, z)]
        sh = lambda k: tuple(min(255, int(v * k)) for v in rgb) + (255,)
        dr.polygon(top, fill=sh(1.08)); dr.polygon(left, fill=sh(0.78)); dr.polygon(right, fill=sh(0.6))
    bb = im.getbbox(); im = im.crop(bb)
    w, h = im.size; k = (size - pad * 2) / max(w, h)
    im = im.resize((max(1, round(w * k)), max(1, round(h * k))), Image.LANCZOS)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    out.paste(im, ((size - im.width) // 2, (size - im.height) // 2 + (size - im.height) // 4 if im.height < size * 0.7 else (size - im.height) // 2), im)
    # 縁取り（暗い背景でも見えるように）
    a = out.split()[3]
    edge = Image.new("RGBA", out.size, (0, 0, 0, 0))
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        sh_ = Image.new("RGBA", out.size, (0, 0, 0, 0)); sh_.paste((20, 20, 26, 200), (dx, dy), a)
        edge = Image.alpha_composite(edge, sh_)
    return Image.alpha_composite(edge, out)

# 角の小さな札（のれんの色＋1文字）：小さく表示しても見分けやすいように
BADGE = {"stall_small": ("店", (200, 60, 40)), "stall_large": ("店", (50, 70, 160)), "guild": ("ギ", (190, 40, 40)), "casino": ("賭", (40, 150, 130)), "shrine": ("社", (190, 40, 40)), "watchtower": ("櫓", (110, 80, 50)),
         "bathhouse": ("湯", (50, 90, 190)), "shop_tools": ("道", (50, 90, 190)), "shop_smith": ("鍛", (30, 30, 35)), "shop_tea": ("茶", (60, 140, 60)),
         "shop_medicine": ("薬", (60, 140, 60)), "shop_books": ("本", (120, 80, 45)), "shop_kimono": ("呉", (130, 60, 170)), "shop_rice": ("米", (200, 200, 200)),
         "shop_soba": ("蕎", (190, 40, 40)), "shop_antique": ("骨", (30, 30, 35)), "shop_materials": ("素", (220, 120, 30)),
         "road_straight": ("┃", (90, 90, 95)), "road_corner": ("┏", (90, 90, 95)), "road_t": ("┳", (90, 90, 95)), "road_cross": ("╋", (90, 90, 95)), "road_plaza": ("広", (90, 90, 95))}
from PIL import ImageFont
FONT = ImageFont.truetype("/usr/share/fonts/opentype/noto/NotoSansCJK-Black.ttc", 20, index=0)
def badge(img, ch, rgb):
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, 25, 25], 5, fill=rgb + (255,), outline=(255, 255, 255, 255), width=2)
    light = sum(rgb) > 500
    tw = d.textlength(ch, font=FONT)
    d.text((13 - tw / 2, 0), ch, font=FONT, fill=(30, 30, 30, 255) if light else (255, 255, 255, 255))
    return img

os.makedirs(TEX, exist_ok=True); os.makedirs(f"{MOD}/house", exist_ok=True)
overrides = []
for i, (id_, name) in enumerate(CATALOG):
    ic = render(f"{HOUSES}/{id_}.json")
    if id_ in BADGE: ic = badge(ic, *BADGE[id_])
    ic.save(f"{TEX}/{id_}.png")
    json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"jsn_craft:item/house/{id_}"}}, open(f"{MOD}/house/{id_}.json", "w"), indent=2)
    overrides.append({"predicate": {"jsn_craft:house": i + 1}, "model": f"jsn_craft:item/house/{id_}"})
json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "jsn_craft:item/house_kit"}, "overrides": overrides}, open(f"{MOD}/house_kit.json", "w"), indent=2)

rows = ",\n".join(f'            {{"{i}", "{n}"}}' for i, n in CATALOG)
open(JAVA, "w").write(f'''package com.chigusa.jsncraft.house;

/** MOD に入っている家の一覧（クリエイティブの「設計図」タブの並びと、家キットの絵の番号）。tools/house_icons.py が作る */
public final class HouseCatalog {{
    public static final String[][] LIST = {{
{rows}
    }};

    /** 家キットの絵の番号（1から。一覧にない家は 0 = ふつうの家キットの絵） */
    public static int index(String id) {{
        for (int i = 0; i < LIST.length; i++) if (LIST[i][0].equals(id)) return i + 1;
        return 0;
    }}

    private HouseCatalog() {{}}
}}
''')
# 一覧の絵（確認用）
sheet = Image.new("RGBA", (64 * 7 + 8 * 8, 64 * ((len(CATALOG) + 6) // 7) + 8 * 5), (40, 42, 50, 255))
for i, (id_, _) in enumerate(CATALOG):
    ic = Image.open(f"{TEX}/{id_}.png").convert("RGBA")
    sheet.alpha_composite(ic, (8 + (i % 7) * 72, 8 + (i // 7) * 72))
sheet.save("/tmp/house_icons.png")
print(len(CATALOG), "icons")
