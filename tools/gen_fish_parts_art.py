"""包丁・鱗・ヒレ・切り身・魚粉と、真珠・黒真珠（丸い粒に描き直す）の絵。
    python3 tools/gen_fish_parts_art.py   ※ gen_jewel_art.py を回したあとにもう一度回す（真珠の絵を上書きするため）"""
import os, math
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ING = os.path.join(ROOT, "src/main/resources/assets/jsn_craft/textures/item/fish_parts")
JEW = os.path.join(ROOT, "src/main/resources/assets/jsn_craft/textures/item/jewelry")
# 地上・深海・ネザー・エンドの色（鱗・ヒレ・切り身・魚粉）
COL = [("#a8c0d0", "#6a8aa0", "#f0a090", "#e8d8b0"),
       ("#4a5aa0", "#2a3070", "#f0c0c0", "#a8b0d8"),
       ("#e05a2a", "#8a2010", "#ff8060", "#e09060"),
       ("#c8a0e0", "#6a3a90", "#e8c0f0", "#c8b0e0")]
PRE = ["", "deep_", "nether_", "end_"]


def rgb(h, a=255):
    h = h.lstrip("#"); return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def dark(c, t): return tuple(int(v * (1 - t)) for v in c[:3]) + (255,)
def light(c, t): return tuple(int(v + (255 - v) * t) for v in c[:3]) + (255,)


def scale(c):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    for (x, y) in ((3, 4), (8, 3), (5, 8), (10, 8), (7, 11)):
        d.ellipse([x, y, x + 5, y + 4], fill=c, outline=dark(c, 0.4))
        d.point([x + 1, y + 1], fill=light(c, 0.6))
    return im


def fin(c):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon([(2, 13), (13, 2), (14, 9), (8, 14)], fill=c, outline=dark(c, 0.3))
    for k in range(4):
        d.line([3 + k, 13 - k, 13 - k * 0.5, 3 + k * 2], fill=light(c, 0.3))
    return im


def fillet(c):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon([(1, 9), (5, 5), (14, 4), (15, 8), (11, 12), (3, 12)], fill=c, outline=dark(c, 0.35))
    for x in (5, 8, 11):
        d.line([x, 6, x - 1, 11], fill=light(c, 0.45))
    d.line([3, 11, 11, 11], fill=(250, 250, 250, 255))
    return im


def powder(c):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rectangle([3, 7, 12, 14], fill=(200, 170, 120, 255), outline=(120, 90, 50, 255))
    d.rectangle([4, 4, 11, 7], fill=(220, 195, 150, 255), outline=(120, 90, 50, 255))
    d.ellipse([4, 8, 11, 12], fill=c)
    for (x, y) in ((5, 9), (8, 10), (10, 9)): d.point([x, y], fill=dark(c, 0.3))
    return im


def knife():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon([(4, 11), (13, 2), (15, 3), (7, 12)], fill=(220, 225, 232, 255), outline=(110, 115, 125, 255))
    d.line([6, 11, 14, 3], fill=(250, 252, 255, 255))
    d.line([1, 14, 5, 10], fill=(110, 70, 40, 255), width=2)
    d.point([3, 12], fill=(200, 170, 80, 255))
    return im


def pearl(base, shine, raw):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    if raw:   # 貝のかけらの上の粒
        d.pieslice([1, 4, 15, 16], 180, 360, fill=(200, 190, 175, 255), outline=(120, 110, 95, 255))
        d.ellipse([5, 5, 11, 11], fill=base, outline=dark(base, 0.4))
        d.point([7, 6], fill=shine)
    else:
        d.ellipse([3, 3, 13, 13], fill=base, outline=dark(base, 0.45))
        d.ellipse([5, 5, 8, 8], fill=shine)
        d.point([10, 10], fill=light(base, 0.2))
    return im


if __name__ == "__main__":
    os.makedirs(ING, exist_ok=True)
    for i, p in enumerate(PRE):
        s, f, fl, pw = (rgb(c) for c in COL[i])
        scale(s).save(os.path.join(ING, p + "fish_scale.png"))
        fin(f).save(os.path.join(ING, p + "fish_fin.png"))
        fillet(fl).save(os.path.join(ING, p + "fish_fillet.png"))
        powder(pw).save(os.path.join(ING, p + "fish_powder.png"))
    knife().save(os.path.join(ING, "kitchen_knife.png"))
    for name, base, sh in (("pearl", rgb("#f4f0e8"), (255, 255, 255, 255)), ("black_pearl", rgb("#3a3a4e"), (180, 170, 220, 255))):
        pearl(base, sh, False).save(os.path.join(JEW, name + ".png"))
        pearl(base, sh, True).save(os.path.join(JEW, "raw_" + name + ".png"))
    print("ok")
