"""空に浮かぶ地球（満ち欠け8段階）を 4×2 に並べた1枚の絵にする。1つ64×64"""
import math, random
from PIL import Image
S = 64
rnd = random.Random(42)
# 大陸のもと：ランダムな円をいくつか重ねたなめらかな値
blobs = [(rnd.uniform(-1, 1), rnd.uniform(-1, 1), rnd.uniform(-1, 1), rnd.uniform(0.3, 0.6)) for _ in range(26)]
clouds = [(rnd.uniform(-1, 1), rnd.uniform(-1, 1), rnd.uniform(-1, 1), rnd.uniform(0.08, 0.2)) for _ in range(90)]
def field(p, bl):
    return sum(max(0, 1 - math.dist(p, b[:3]) / b[3]) for b in bl)
base = Image.new("RGBA", (S, S))
r0 = S / 2 - 2
for y in range(S):
    for x in range(S):
        dx, dy = (x + 0.5 - S / 2) / r0, (y + 0.5 - S / 2) / r0
        rr = dx * dx + dy * dy
        if rr > 1:
            # うすい大気の光
            if rr < 1.12:
                a = int(120 * (1.12 - rr) / 0.12)
                base.putpixel((x, y), (120, 180, 255, a))
            continue
        dz = math.sqrt(1 - rr)
        p = (dx, dy, dz)
        land = field(p, blobs)
        if land > 0.45:
            g = min(1, (land - 0.45) * 1.5)
            col = (int(70 + 70 * g), int(130 - 20 * g), int(60 - 10 * g))
        else:
            col = (30, 80, 170)
        if abs(dy) > 0.82: col = (235, 240, 245)    # 極の氷
        c = field(p, clouds)
        if c > 0.22: col = tuple(int(v * 0.3 + 240 * 0.7) for v in col)
        light = 0.55 + 0.45 * dz
        base.putpixel((x, y), tuple(int(v * light) for v in col) + (255,))
sheet = Image.new("RGBA", (S * 4, S * 2))
for ph in range(8):
    im = base.copy()
    # 満ち欠け：0=満、4=新。光が当たる向きを横に回す
    ang = ph / 8 * 2 * math.pi
    lx, lz = math.sin(ang), math.cos(ang)
    for y in range(S):
        for x in range(S):
            px = im.getpixel((x, y))
            if px[3] == 0: continue
            dx, dy = (x + 0.5 - S / 2) / r0, (y + 0.5 - S / 2) / r0
            rr = dx * dx + dy * dy
            if rr > 1: 
                if ph in (3, 4, 5): im.putpixel((x, y), px[:3] + (px[3] // 4,))
                continue
            dz = math.sqrt(1 - rr)
            lit = dx * lx + dz * lz
            if lit < 0:
                k = 0.08   # 夜側（街の明かりのような暗さ）
                im.putpixel((x, y), tuple(int(v * k) for v in px[:3]) + (255,))
    sheet.paste(im, ((ph % 4) * S, (ph // 4) * S))
import os
out = "/home/claude/jsn-craft/src/main/resources/assets/jsn_craft/textures/environment"
os.makedirs(out, exist_ok=True)
sheet.save(out + "/earth_phases.png")
sheet.resize((S * 8, S * 4), Image.NEAREST).save("/tmp/earth_preview.png")
print("ok")
