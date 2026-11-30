"""パチスロ「黄金神殿」の絵とモデル。gen_casino_art.py の pachi() をそのまま使う。"""
import os
src = open(os.path.join(os.path.dirname(__file__), "gen_casino_art.py"), encoding="utf-8").read().split("\n")
g = {"__file__": __file__}
exec("\n".join(src[0:15] + src[35:40] + src[95:100] + src[146:193]), g)
hx = g["hx"]

def temple_sign(d):
    gold, dark = hx("#f0c040"), hx("#9a7018")
    d.polygon([(6, 12), (16, 5), (26, 12)], fill=gold)                     # 屋根
    d.rectangle([6, 12, 26, 13], fill=dark)
    for x in (8, 13, 18, 23): d.rectangle([x, 14, x + 1, 24], fill=gold)  # 柱
    d.rectangle([5, 25, 27, 27], fill=dark); d.rectangle([5, 25, 27, 25], fill=gold)
    d.ellipse([14, 7, 18, 10], fill=hx("#ff3030"))                          # 神の目
    d.point((16, 8), fill=hx("#ffffff"))
    for x, y in ((4, 5), (28, 6), (4, 19), (28, 20)): d.point((x, y), fill=hx("#ffffa0"))

g["pachi"]("temple", "#2a1240", "#1a0a2a", "#f0c040", "#f0c040", temple_sign)
print("ok")
