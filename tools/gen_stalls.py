"""露店のブループリント（2×2・3×3）。帳場と看板つき。看板の中身は借りた人が作る。"""
from wa_lib import *

def stall_sign(b, x_left, y, z):
    """横2マスの看板（北向き：正面から見て左が part 0、右（西＝x が小さい側）が part 1）"""
    b.set(x_left, y, z, st("jsn_craft:stall_sign", facing="north", part="0"))
    b.set(x_left - 1, y, z, st("jsn_craft:stall_sign", facing="north", part="1"))

def canopy(b, y, w, d, c1="red_wool", c2="white_wool"):
    for x in range(w):
        for z in range(d): b.set(x, y, z, c1 if x % 2 == 0 else c2)

# ---- 2×2 ----
b = Build(2, 5, 2)
b.fill(0, 0, 0, 1, 0, 1, "spruce_planks")
b.set(1, 1, 0, st("jsn_craft:stall_counter", facing="north"))
b.set(0, 1, 0, st("barrel", facing="up", open="false"))
b.set(0, 1, 1, fence("spruce")); b.set(1, 1, 1, fence("spruce"))
b.set(0, 2, 1, fence("spruce")); b.set(1, 2, 1, fence("spruce"))
stall_sign(b, 1, 3, 0)
b.set(0, 3, 1, fence("spruce")); b.set(1, 3, 1, fence("spruce"))
canopy(b, 4, 2, 2)
b.save("stall_small", "露店（2×2）", "小さな露店。帳場（9種類）と看板つき。プレイヤーが借りて店を出せる")

# ---- 3×3 ----
b = Build(3, 6, 3)
b.fill(0, 0, 0, 2, 0, 2, "spruce_planks")
b.set(1, 1, 0, st("jsn_craft:stall_counter_large", facing="north"))
b.set(0, 1, 0, st("barrel", facing="up", open="false")); b.set(2, 1, 0, st("barrel", facing="up", open="false"))
for x in (0, 2):
    for y in (2, 3, 4): b.set(x, y, 0, fence("spruce"))
    for y in (1, 2, 3, 4): b.set(x, y, 2, fence("spruce"))
b.set(1, 1, 2, st("barrel", facing="north", open="false"))
# 横3マスの看板（北向き：正面から見て左＝x の大きい側が part 0）
for k in range(3): b.set(2 - k, 4, 1, st("jsn_craft:stall_sign_large", facing="north", part=str(k)))
canopy(b, 5, 3, 3, "blue_wool", "white_wool")
b.save("stall_large", "露店（3×3）", "大きな露店。帳場（18種類）と看板つき。プレイヤーが借りて店を出せる")
