"""
船（小型＝漁船・中型＝帆船・大型＝ガレオン船）の形と絵、アイテムの絵を作る。
    python3 tools/gen_ship.py
部品の頭：hull_ 船体（木材の色）／balloon_ 帆（染料の色）／fixed_ そのまま／prop_ 回る
"""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
import gen_airship as G
import gen_submarine as GS   # 鉄板の塗り方を使う
from PIL import Image, ImageDraw

ROOT = G.ROOT
TEX = os.path.join(ROOT, "src/main/resources/assets/jsn_craft/textures/entity/ship")
ITEM = os.path.join(ROOT, "src/main/resources/assets/jsn_craft/textures/item/ship")
JAVA = os.path.join(ROOT, "src/main/java/com/chigusa/jsncraft/airship/ShipModels.java")
Part, sym = G.Part, G.sym


def hull_shape(P, k, W, L, low, rail):
    """とがった船首と四角い船尾の船体。low 船底の高さ（マイナス）、rail ふちの高さ"""
    hw, hl = W // 2, L // 2
    h = Part("hull_0"); P.append(h)
    h.box(-hw + 2, low, -hl + 2, W - 4, 1, L - 3, "wood_dark")               # 竜骨のあたり
    h.box(-hw + 1, low + 1, -hl + 1, W - 2, 2 - low - 1, L - 2, "wood")       # 船底
    h.box(-hw + 1, 2, -hl + 1, W - 2, 0.5, L - 2, "deck")                     # 甲板
    sym(h, hw - 1, 0, -hl + 1, 1, rail, L - 2, "wood")                        # 舷
    sym(h, hw - 1.5, rail, -hl + 1, 1.5, 0.6, L - 2, "wood_dark")             # 手すり
    h.box(-hw + 1, 0, -hl, W - 2, rail, 1, "wood")                            # 船尾
    # 船首：だんだん細く・高く
    steps = 3 + round(k)
    for i in range(steps):
        t = (i + 1) / (steps + 1)
        ww = max(1.5, (W - 2) * (1 - t))
        hh = rail + i * 0.6
        bot = low + 1 + i * (1 - low) / steps
        h.box(-ww / 2, bot, hl - 1 + i * 1.6, ww, hh - bot, 1.6, "wood")
    bow = hl - 1 + steps * 1.6
    h.box(-0.5, rail, bow - 1, 1, 1, round(4 * k), "wood_dark")              # 船首の棒（バウスプリット）
    return h, hw, hl, bow


def ship(tier):
    k = [1.0, 1.45, 1.9][tier - 1]
    P = []
    W = round(12 * k) // 2 * 2; L = round(26 * k) // 2 * 2
    low, rail = -round(3 * k), round(5 * k)
    h, hw, hl, bow = hull_shape(P, k, W, L, low, rail)
    fx = Part("fixed_0"); P.append(fx)
    sail = Part("balloon_0"); P.append(sail)
    if tier == 1:
        # 漁船：後ろに小さな操舵室、前に1本マストと三角の帆
        fx.box(-3, 2.5, -hl + 1.5, 6, 6, 5, "wood_dark")
        fx.box(-3.5, 8.5, -hl + 1, 7, 1, 6, "wood")
        fx.box(-2, 5, -hl + 6.4, 4, 2, 0.3, "glass")
        fx.box(-0.5, 2.5, hl - 4, 1, 18, 1, "wood_dark")                       # マスト
        for i in range(7):                                                    # 三角の帆
            hh = 15 - i * 2
            sail.box(-0.25, 4 + i * 0.3, hl - 4 + 1 + i * 1.3, 0.5, hh, 1.3, "fabric")
        fx.box(-1, rail, -hl - 2, 2, 2, 2, "iron")                             # エンジン
        fx.box(-0.5, 3, -hl - 2.5, 1, 1, 0.5, "brass")
    else:
        masts = [(0, 1.0)] if tier == 2 else [(round(14 * k) - hl // 2 + 1, 0.8), (0, 1.0), (-round(12 * k) + 2, 0.75)]
        if tier == 2: masts = [(2, 1.0)]
        for mz, sc in masts:
            mh = round(34 * k * sc)
            fx.box(-0.75, 2.5, mz - 0.75, 1.5, mh, 1.5, "wood_dark")
            sw = round(18 * k * sc)                                            # 四角い帆を2段
            for j, (yy, ww) in enumerate(((mh * 0.35, sw), (mh * 0.68, sw * 0.8))):
                sh = mh * 0.28
                fx.box(-ww / 2 - 1, 2.5 + yy + sh, mz + 0.8, ww + 2, 0.8, 0.8, "wood_dark")   # 帆げた
                sail.box(-ww / 2, 2.5 + yy, mz + 0.9, ww, sh, 0.5, "fabric")
            fx.box(-1.5, 2.5 + mh, mz - 1.5, 3, 1, 3, "wood")                   # 見張り台
        # 船首の三角帆
        for i in range(5):
            sail.box(-0.25, rail + 2 + i * 0.5, hl + 1 + i * 1.6 * k, 0.5, round(12 * k) - i * 2.2 * k, 1.6 * k, "fabric")
        if tier == 3:
            # 船尾楼（高い後ろの部屋）と、舷側の大砲
            cz = -hl + 1
            h.box(-hw + 1, rail, cz, W - 2, round(5 * k), round(9 * k), "wood")
            sym(h, hw - 1.5, rail + round(5 * k), cz, 1.5, 0.6, round(9 * k), "wood_dark")
            fx.box(-hw + 2, rail + 1.5, cz - 0.3, W - 4, 2, 0.3, "glass")
            fx.box(-hw + 2, rail + 1, cz - 0.6, W - 4, 0.6, 0.6, "brass")
            for z in (-8, 0, 8):
                sym(fx, hw - 0.5, 0.5, z, 1.5, 1.5, 1.5, "iron")                 # 大砲
            fx.box(-1, rail + round(5 * k), cz + 2, 2, 3, 2, "lamp")           # 船尾の灯り
        else:
            fx.box(-2.5, 2.5, -hl + 1.5, 5, 5, 5, "wood_dark")                 # 操舵室
            fx.box(-3, 7.5, -hl + 1, 6, 1, 6, "wood")
        fx.box(-1, 0, -hl - 1.5, 2, 2, 1.5, "iron")                            # スクリューの軸
    prop = Part("prop_0", (0, low + 2.5, -hl - 1.8)); P.append(prop)
    pl = round(2.5 * k)
    prop.box(-0.5, -pl, -0.25, 1, pl * 2, 0.5, "brass")
    prop.box(-pl, -0.5, -0.25, pl * 2, 1, 0.5, "brass")
    fx.box(-0.5, low + 1.5, -hl - 1.6, 1, 2, 1.6, "iron")
    fx.box(-0.5, low, -hl - 2.5, 1, round(5 * k), 1, "wood_dark")              # 舵
    return P


def java(all_parts):
    src = open(GS.JAVA).read()   # 書き方は潜水艦と同じ
    import re
    out, names = [], []
    for tier, parts in enumerate(all_parts, 1):
        lines = [f"    public static LayerDefinition tier{tier}() {{", "        MeshDefinition mesh = new MeshDefinition();", "        PartDefinition root = mesh.getRoot();"]
        for p in parts:
            px_, py_, pz = p.pivot
            cb = "CubeListBuilder.create()"
            for b in p.boxes:
                cb += f".texOffs({int(b.u)}, {int(b.v)}).addBox({G.java_num(b.x - px_)}, {G.java_num(-(b.y + b.h) + py_)}, {G.java_num(b.z - pz)}, {G.java_num(b.w)}, {G.java_num(b.h)}, {G.java_num(b.d)})"
            lines.append(f'        root.addOrReplaceChild("{p.name}", {cb}, PartPose.offset({G.java_num(px_)}, {G.java_num(-py_)}, {G.java_num(pz)}));')
        lines.append(f"        return LayerDefinition.create(mesh, {G.TW}, {G.TW});")
        lines.append("    }")
        out.append("\n".join(lines))
        names.append("{" + ", ".join(f'"{p.name}"' for p in parts) + "}")
    nl = "\n"
    open(JAVA, "w").write(f"""package com.chigusa.jsncraft.airship;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** 船の形（tools/gen_ship.py が作る。手で直さない） */
public final class ShipModels {{
    /** 段階ごとの部品の名前（頭で色の付け方が決まる：hull_ 木の色 / balloon_ 帆の色 / fixed_ そのまま / prop_ 回る） */
    public static final String[][] PARTS = {{
            {(", " + nl + "            ").join(names)}}};

{nl.join(out)}

    private ShipModels() {{}}
}}
""")


def item_icon(tier):
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.polygon([(1, 10), (15, 10), (13, 14), (3, 14)], fill=(150, 105, 60, 255), outline=(90, 60, 30, 255))
    d.line([3, 11, 13, 11], fill=(190, 140, 80, 255))
    if tier == 1:
        d.line([10, 2, 10, 10], fill=(90, 60, 30, 255)); d.polygon([(10, 3), (10, 9), (14, 9)], fill=(240, 240, 240, 255))
        d.rectangle([3, 7, 6, 10], fill=(110, 75, 40, 255))
    else:
        xs = [8] if tier == 2 else [4, 8, 12]
        for x in xs:
            d.line([x, 1, x, 10], fill=(90, 60, 30, 255))
            d.rectangle([x - 2, 3, x + 2, 5], fill=(240, 240, 240, 255)); d.rectangle([x - 2, 6, x + 2, 8], fill=(240, 240, 240, 255))
        if tier == 3:
            d.rectangle([1, 8, 4, 10], fill=(110, 75, 40, 255)); d.point([6, 12], fill=(40, 40, 40, 255)); d.point([10, 12], fill=(40, 40, 40, 255))
    return im


if __name__ == "__main__":
    os.makedirs(TEX, exist_ok=True); os.makedirs(ITEM, exist_ok=True)
    allp = []
    for t in (1, 2, 3):
        parts = ship(t)
        G.pack(parts)
        G.paint(parts, t + 20).save(os.path.join(TEX, f"ship_{t}.png"))
        item_icon(t).save(os.path.join(ITEM, f"ship_{t}.png"))
        allp.append(parts)
    java(allp)
    print("ok")
