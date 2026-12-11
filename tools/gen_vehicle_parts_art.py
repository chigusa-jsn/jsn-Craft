"""飛空艇・潜水艦のアタッチメントと魚雷のアイテムの絵（16×16）。 python3 tools/gen_vehicle_parts_art.py"""
import os
from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(__file__), "../src/main/resources/assets/jsn_craft/textures/item/vehicle")
BR, BRD, IR, IRD, GL = (214, 170, 70, 255), (140, 105, 40, 255), (160, 164, 172, 255), (90, 94, 104, 255), (150, 210, 240, 255)


def new():
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    return im, ImageDraw.Draw(im)


def booster(n):
    im, d = new()
    d.rectangle([4, 3, 11, 11], fill=IR, outline=IRD)
    d.polygon([(4, 3), (8, 0), (11, 3)], fill=BR, outline=BRD)
    d.rectangle([5, 11, 10, 12], fill=IRD)
    fl = [(255, 230, 120, 255), (255, 150, 40, 255), (230, 60, 30, 255)]
    for i in range(n + 1):
        d.line([6 + (i % 2), 13, 7, 13 + min(2, i)], fill=fl[min(i, 2)])
        d.line([9 - (i % 2), 13, 8, 13 + min(2, i)], fill=fl[min(i, 2)])
    for i in range(n):
        d.line([6 + i * 2, 6, 6 + i * 2, 8], fill=(230, 60, 60, 255))
    return im


def searchlight():
    im, d = new()
    d.polygon([(2, 4), (9, 2), (9, 12), (2, 10)], fill=IR, outline=IRD)
    d.ellipse([7, 2, 13, 12], fill=(255, 240, 160, 255), outline=BRD)
    d.ellipse([9, 5, 11, 9], fill=(255, 255, 255, 255))
    d.line([3, 12, 6, 15], fill=IRD); d.line([5, 15, 9, 15], fill=IRD)
    return im


def anchor():
    im, d = new()
    d.ellipse([6, 0, 9, 3], outline=IRD)
    d.line([7, 3, 7, 13], fill=IR, width=2)
    d.line([4, 5, 11, 5], fill=IR, width=1)
    d.arc([2, 6, 13, 15], 20, 160, fill=IR, width=2)
    d.polygon([(1, 10), (3, 8), (4, 11)], fill=IR); d.polygon([(14, 10), (12, 8), (11, 11)], fill=IR)
    return im


def tank():
    im, d = new()
    d.rounded_rectangle([3, 3, 12, 14], 2, fill=(200, 70, 60, 255), outline=(120, 30, 30, 255))
    d.rectangle([6, 1, 9, 3], fill=IR, outline=IRD)
    d.line([5, 7, 10, 7], fill=(250, 200, 80, 255)); d.line([5, 9, 10, 9], fill=(250, 200, 80, 255))
    d.point([4, 5], fill=(255, 180, 170, 255))
    return im


def cargo():
    im, d = new()
    d.rectangle([2, 4, 13, 13], fill=(170, 125, 70, 255), outline=(100, 70, 35, 255))
    d.line([2, 8, 13, 8], fill=(100, 70, 35, 255))
    d.line([7, 4, 7, 13], fill=(100, 70, 35, 255))
    d.rectangle([6, 2, 9, 4], fill=BR, outline=BRD)
    d.text((10, 0), "+", fill=(120, 230, 120, 255))
    return im


def net():
    im, d = new()
    d.ellipse([1, 1, 14, 14], outline=BR)
    for i in range(3, 13, 3):
        d.line([i, 2, i, 13], fill=(200, 190, 160, 255)); d.line([2, i, 13, i], fill=(200, 190, 160, 255))
    d.ellipse([1, 1, 14, 14], outline=BRD)
    return im


def solar():
    im, d = new()
    d.polygon([(1, 12), (8, 1), (14, 12)], fill=(60, 90, 170, 255), outline=(30, 40, 90, 255))
    for x in (5, 8, 11):
        d.line([x, 12, 8, 2], fill=(120, 170, 240, 255))
    d.line([3, 8, 12, 8], fill=(120, 170, 240, 255))
    d.line([8, 12, 8, 15], fill=IRD)
    d.ellipse([11, 0, 15, 4], fill=(255, 220, 80, 255))
    return im


def parachute():
    im, d = new()
    d.pieslice([1, 1, 14, 14], 180, 360, fill=(230, 80, 80, 255), outline=(150, 40, 40, 255))
    d.line([5, 2, 5, 7], fill=(250, 250, 250, 255)); d.line([10, 2, 10, 7], fill=(250, 250, 250, 255))
    for x in (1, 7, 14):
        d.line([x, 7, 7, 13], fill=(200, 190, 160, 255))
    d.rectangle([6, 12, 8, 14], fill=(140, 100, 60, 255))
    return im


def autopilot():
    im, d = new()
    d.ellipse([1, 1, 14, 14], fill=(240, 230, 200, 255), outline=BRD)
    d.ellipse([2, 2, 13, 13], outline=BR)
    d.polygon([(7, 2), (9, 7), (7, 8)], fill=(220, 50, 50, 255))
    d.polygon([(8, 13), (6, 8), (8, 7)], fill=(60, 60, 70, 255))
    d.point([7, 7], fill=BRD)
    return im


def cannon():
    im, d = new()
    d.polygon([(2, 10), (11, 3), (13, 5), (4, 12)], fill=(70, 72, 80, 255), outline=(30, 30, 36, 255))
    d.ellipse([11, 2, 14, 5], fill=(30, 30, 36, 255))
    d.ellipse([2, 9, 8, 15], fill=(140, 100, 60, 255), outline=(80, 55, 30, 255))
    d.point([5, 12], fill=BR)
    return im


def fish_finder():
    im, d = new()
    d.rounded_rectangle([1, 2, 14, 13], 2, fill=(40, 50, 60, 255), outline=IRD)
    d.rectangle([3, 4, 12, 11], fill=(20, 60, 50, 255))
    d.arc([3, 4, 12, 13], 200, 340, fill=(80, 230, 140, 255))
    d.point([6, 7], fill=(255, 230, 80, 255)); d.point([10, 6], fill=(255, 230, 80, 255)); d.point([8, 9], fill=(255, 120, 80, 255))
    return im


def torpedo():
    im, d = new()
    d.polygon([(2, 13), (11, 4), (13, 6), (4, 15)], fill=(150, 154, 165, 255), outline=(70, 72, 80, 255))
    d.polygon([(11, 4), (14, 1), (13, 6)], fill=(220, 70, 60, 255))
    d.line([1, 12, 4, 15], fill=BR); d.line([0, 14, 2, 15], fill=BR)
    return im


def fish_net():
    im, d = new()
    d.polygon([(1, 2), (14, 2), (11, 14), (4, 14)], fill=(0, 0, 0, 0), outline=(200, 190, 160, 255))
    for i in range(3, 14, 3):
        d.line([1 + i // 4, i, 14 - i // 4, i], fill=(200, 190, 160, 255))
    for x in (4, 7, 10):
        d.line([x, 2, x - (x - 7) // 3, 14], fill=(200, 190, 160, 255))
    d.ellipse([5, 8, 10, 11], fill=(120, 170, 220, 255)); d.point([10, 9], fill=(120, 170, 220, 255))
    d.line([1, 2, 14, 2], fill=BR)
    return im


def icebreaker():
    im, d = new()
    d.polygon([(1, 13), (9, 2), (15, 13)], fill=IR, outline=IRD)
    d.line([9, 3, 9, 12], fill=(220, 225, 235, 255))
    d.polygon([(0, 7), (3, 5), (4, 9)], fill=(180, 220, 250, 255)); d.polygon([(13, 4), (15, 2), (15, 6)], fill=(180, 220, 250, 255))
    return im


def ship_lamp():
    im, d = new()
    d.rectangle([7, 0, 8, 2], fill=IRD)
    d.rectangle([4, 2, 11, 3], fill=BRD)
    d.rectangle([5, 4, 10, 12], fill=(255, 210, 110, 255), outline=BRD)
    d.rectangle([7, 6, 8, 10], fill=(255, 250, 220, 255))
    d.rectangle([4, 12, 11, 14], fill=BRD)
    return im


def space_engine():
    im, d = new()
    # 銀色の胴体＋金の縁、下から青白い炎、上に星
    d.rectangle([5, 3, 10, 10], fill=(205, 210, 225, 255), outline=IRD)
    d.polygon([(5, 3), (7, 0), (8, 0), (10, 3)], fill=BR, outline=BRD)
    d.polygon([(4, 10), (11, 10), (12, 12), (3, 12)], fill=IRD)
    d.rectangle([6, 5, 9, 7], fill=(90, 140, 230, 255))
    d.line([7, 13, 7, 15], fill=(160, 220, 255, 255)); d.line([8, 13, 8, 15], fill=(230, 245, 255, 255))
    d.point((6, 13), fill=(120, 190, 255, 255)); d.point((9, 13), fill=(120, 190, 255, 255))
    for x, y in ((1, 2), (13, 1), (14, 6), (2, 7)):
        d.point((x, y), fill=(255, 245, 170, 255))
    return im


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    arts = {"booster_1": booster(1), "booster_2": booster(2), "booster_3": booster(3), "searchlight": searchlight(),
            "anchor": anchor(), "tank": tank(), "cargo": cargo(), "net": net(), "solar": solar(), "parachute": parachute(),
            "autopilot": autopilot(), "cannon": cannon(), "fish_finder": fish_finder(), "torpedo": torpedo(), "fish_net": fish_net(), "icebreaker": icebreaker(), "ship_lamp": ship_lamp(), "space_engine": space_engine()}
    for k, im in arts.items():
        im.save(os.path.join(OUT, k + ".png"))
    print("ok")
