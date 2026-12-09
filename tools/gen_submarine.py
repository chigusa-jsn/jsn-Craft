"""
潜水艦（小型・中型・大型）の立体の形（Java の LayerDefinition）と絵、アイテムの絵を作る。
    python3 tools/gen_submarine.py
作り方は gen_airship.py と同じ（座標は 1 = 1/16 ブロック、y 上が＋、z 前が＋）。部品の名前の頭：
  hull_    船体（木材で色を変えられる。灰色の鉄板に色を掛ける）
  balloon_ 帯・ひれ・塔（染料の色を掛ける）
  fixed_   色を変えない部品（金具・丸窓・ライト）
  prop_    スクリュー（回る）
"""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
import gen_airship as G
from PIL import Image, ImageDraw

ROOT = G.ROOT
TEX = os.path.join(ROOT, "src/main/resources/assets/jsn_craft/textures/entity/submarine")
ITEM = os.path.join(ROOT, "src/main/resources/assets/jsn_craft/textures/item/submarine")
JAVA = os.path.join(ROOT, "src/main/java/com/chigusa/jsncraft/airship/SubmarineModels.java")
Part, sym = G.Part, G.sym

_orig_fill = G.fill_face


def fill_face(img, x0, y0, w, h, mat, r, vertical):
    """鉄板（plate）を足す。灰色で塗り、あとで木材の色を掛ける"""
    if mat in ("plate", "plate_dark") and w > 0 and h > 0:
        base = 215 if mat == "plate" else 150
        step = 6 * G.S
        for yy in range(h):
            for xx in range(w):
                v = base + int((r.random() - 0.5) * 8) - (yy * 25 // max(1, h))
                if xx % step == 0 or yy % step == 0:
                    v -= 35
                img.putpixel((x0 + xx, y0 + yy), (v, v, v, 255))
        d = ImageDraw.Draw(img)
        for yy in range(G.S * 2, h, step):        # びょう
            for xx in range(G.S * 2, w, step):
                d.point((x0 + xx, y0 + yy), fill=(250, 250, 250, 255))
        return
    _orig_fill(img, x0, y0, w, h, mat, r, vertical)


G.fill_face = fill_face


def sub(tier):
    k = [1.0, 1.45, 1.9][tier - 1]
    P = []
    W = round(12 * k) // 2 * 2; L = round(26 * k) // 2 * 2; Hh = round(8 * k)
    hw, hl = W // 2, L // 2
    yc = Hh / 2 + 0.5                       # 船の高さのまん中
    steps = 2 + tier                        # 船首・船尾のまるみの段の数
    hull = Part("hull_0"); P.append(hull)
    # 船底と床。まん中に細長い釣り穴（ムーンプール）をあける
    ph, pz0, pz1 = 1.5, -hl + 3, hl - 4                                   # 穴の半分の幅・前後の端
    for (y, h, x0, mat) in ((-1, 1, hw - 2, "plate_dark"), (0, 2, hw - 1, "plate_dark"), (2, 0.5, hw - 1, "deck")):
        sym(hull, ph, y, pz0, x0 - ph, h, pz1 - pz0, mat)                 # 穴の左右
        hull.box(-x0, y, -hl + (1 if y < 0 else 0), 2 * x0, h, pz0 + hl - (1 if y < 0 else 0), mat)      # 穴の後ろ
        hull.box(-x0, y, pz1, 2 * x0, h, hl - pz1 - (1 if y < 0 else 0), mat)                             # 穴の前
    sym(hull, hw - 1, 1, -hl, 1, Hh - 2, L, "plate")                     # 左右の壁
    sym(hull, hw - 2, Hh - 1, -hl, 1.5, 1, L, "plate")                   # 壁の上（まるく内側へ）
    # 船首と船尾：まん中に向かって細くなる（まるい）
    for i in range(steps):
        t = (i + 1) / (steps + 1)
        ww = max(2, (W - 2) * (1 - t * t))
        hh = max(2, (Hh - 1) * (1 - t * t))
        d = 2 * k / 1.2
        hull.box(-ww / 2, yc - hh / 2, hl + i * d, ww, hh, d, "plate")
        hull.box(-ww / 2, yc - hh / 2, -hl - (i + 1) * d, ww, hh, d, "plate")
    tip = hl + steps * 2 * k / 1.2
    tail = -hl - steps * 2 * k / 1.2
    # 塔（染料の色）：船首の上
    tw, td, th = round(5 * k), round(6 * k), round(6 * k)
    tz = hl - td / 2
    tower = Part("balloon_0"); P.append(tower)
    tower.box(-tw / 2, Hh - 1, tz, tw, th, td, "fabric")
    tower.box(-tw / 2 + 0.5, Hh - 1 + th, tz + 0.5, tw - 1, 1, td - 1, "fabric")
    sym(tower, tw / 2, Hh + th / 2, tz + 1, round(3 * k), 0.8, 3, "fabric")       # 塔の横の潜舵
    tower.box(-0.5, yc, tail - 1 - round(5 * k), 1, round(5 * k), 1 + round(4 * k), "fabric")   # 上の尾びれ
    tower.box(-0.5, yc - round(4 * k), tail - 1 - round(4 * k), 1, round(4 * k), round(4 * k), "fabric")   # 下の尾びれ
    sym(tower, 0, yc - 0.5, tail - 1 - round(4 * k), round(5 * k), 1, round(4 * k), "fabric")   # 横の尾びれ
    sym(tower, hw - 0.3, 3, -hl + 2, 0.6, 1.2, L - 4, "fabric")                  # 横の帯
    fx = Part("fixed_0"); P.append(fx)
    sym(fx, ph, 2.5, pz0, 0.5, 0.6, pz1 - pz0, "brass")                  # 釣り穴のふち
    fx.box(-ph, 2.5, pz0 - 0.5, 2 * ph, 0.6, 0.5, "brass")
    fx.box(-ph, 2.5, pz1, 2 * ph, 0.6, 0.5, "brass")
    n = 2 + tier
    for i in range(n):                                                           # 丸窓
        z = -hl + 3 + i * (L - 10) / max(1, n - 1)
        sym(fx, hw - 0.1, yc - 1, z, 0.3, 2, 2, "glass")
    sym(fx, tw / 2 - 0.1, Hh + th / 2 - 1, tz + td / 2 - 1, 0.3, 2, 2, "glass")   # 塔の窓
    fx.box(-tw / 2 + 1, Hh + th / 2 - 1, tz - 0.1, tw - 2, 2, 0.3, "glass")       # 塔の後ろの窓（操縦席から見える）
    fx.box(-1.5, yc - 1.5, tip, 3, 3, 0.6, "lamp")                              # 船首のライト
    fx.box(-0.5, Hh - 1 + th, tz + td / 2, 1, round(5 * k), 1, "iron")           # 潜望鏡
    fx.box(-0.5, Hh - 2 + th + round(5 * k), tz + td / 2, 1, 1, 2.5, "iron")
    fx.box(-1, yc - 1, tail - 1.5, 2, 2, 1.5, "iron")                            # スクリューの軸
    prop = Part("prop_0", (0, yc, tail - 2)); P.append(prop)
    pl = round(3.5 * k)
    prop.box(-0.6, -pl, -0.3, 1.2, pl * 2, 0.6, "brass")
    prop.box(-pl, -0.6, -0.3, pl * 2, 1.2, 0.6, "brass")
    prop.box(-1, -1, -0.8, 2, 2, 1.6, "brass")
    if tier >= 2:
        for side, nm, fn in ((1, "prop_1", "fixed_1"), (-1, "prop_2", "fixed_2")):   # 左右のスクリュー
            x = side * (hw + 1.5)
            pod = Part(fn); P.append(pod)
            pod.box(x - 1.5, 1, -hl + 2, 3, 3, 8, "iron")
            pod.box(x - 1, 1.5, -hl + 10, 2, 2, 1, "brass")
            pr = Part(nm, (x, 2.5, -hl + 1.5)); P.append(pr)
            sl = round(2.5 * k)
            pr.box(-0.5, -sl, -0.25, 1, sl * 2, 0.5, "brass")
            pr.box(-sl, -0.5, -0.25, sl * 2, 1, 0.5, "brass")
    if tier >= 3:
        lamp = Part("fixed_3"); P.append(lamp)
        sym(lamp, hw - 0.5, Hh, -hl + 3, 1, 2, 1, "lamp")
        sym(lamp, hw - 0.5, Hh, 0, 1, 2, 1, "lamp")
        lamp.box(-1, Hh - 1 + th + 1, tz + 1, 2, 2, 2, "star")
    return P


def java(all_parts):
    out, names = [], []
    for tier, parts in enumerate(all_parts, 1):
        lines = [f"    public static LayerDefinition tier{tier}() {{",
                 "        MeshDefinition mesh = new MeshDefinition();",
                 "        PartDefinition root = mesh.getRoot();"]
        for p in parts:
            px_, py_, pz = p.pivot
            cb = "CubeListBuilder.create()"
            for b in p.boxes:
                bx, by_, bz = b.x - px_, -(b.y + b.h) + py_, b.z - pz
                cb += f".texOffs({int(b.u)}, {int(b.v)}).addBox({G.java_num(bx)}, {G.java_num(by_)}, {G.java_num(bz)}, {G.java_num(b.w)}, {G.java_num(b.h)}, {G.java_num(b.d)})"
            lines.append(f'        root.addOrReplaceChild("{p.name}", {cb}, PartPose.offset({G.java_num(px_)}, {G.java_num(-py_)}, {G.java_num(pz)}));')
        lines.append(f"        return LayerDefinition.create(mesh, {G.TW}, {G.TW});")
        lines.append("    }")
        out.append("\n".join(lines))
        names.append("{" + ", ".join(f'"{p.name}"' for p in parts) + "}")
    nl = "\n"
    src = f"""package com.chigusa.jsncraft.airship;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** 潜水艦の形（tools/gen_submarine.py が作る。手で直さない） */
public final class SubmarineModels {{
    /** 段階ごとの部品の名前（頭で色の付け方が決まる：hull_ 木の色 / balloon_ 染料の色 / fixed_ そのまま / prop_ 回る） */
    public static final String[][] PARTS = {{
            {(", " + nl + "            ").join(names)}}};

{nl.join(out)}

    private SubmarineModels() {{}}
}}
"""
    open(JAVA, "w").write(src)


def item_icon(tier):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    body = [(150, 160, 170), (120, 150, 175), (200, 170, 90)][tier - 1]
    dk = tuple(int(c * 0.6) for c in body)
    d.ellipse([1, 6, 14, 12], fill=body + (255,), outline=dk + (255,))
    d.rectangle([6, 3, 9, 7], fill=(230, 200, 80, 255), outline=(150, 120, 40, 255))
    d.line([8, 1, 8, 3], fill=(120, 120, 130, 255))
    for x in (4, 8, 11):
        d.point([x, 9], fill=(150, 210, 240, 255))
    d.line([0, 8, 0, 10], fill=(200, 160, 60, 255))
    d.point([15, 9], fill=(255, 220, 120, 255))
    if tier >= 2:
        d.point([2, 12], fill=(90, 90, 100, 255)); d.point([13, 12], fill=(90, 90, 100, 255))
    if tier >= 3:
        d.line([5, 5, 5, 6], fill=(230, 80, 80, 255))
    return im


if __name__ == "__main__":
    os.makedirs(TEX, exist_ok=True); os.makedirs(ITEM, exist_ok=True)
    allp = []
    for t in (1, 2, 3):
        parts = sub(t)
        G.pack(parts)
        G.paint(parts, t + 10).save(os.path.join(TEX, f"submarine_{t}.png"))
        item_icon(t).save(os.path.join(ITEM, f"submarine_{t}.png"))
        allp.append(parts)
    java(allp)
    print("ok")
