"""お店の人（ショップNPC）のスキンを作る。64x64 のプレイヤースキン形式。

python3 tools/gen_npc_skins.py          -> textures/entity/npc_*.png を書き出す
python3 tools/gen_npc_skins.py preview  -> /tmp/npc_skins_preview.png（前と後ろの一覧）
"""
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src/main/resources/assets/jsn_craft/textures/entity")


def hexc(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def mul(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (c[3],)


# ---------------------------------------------------------------- 箱（UV）

def boxes(slim):
    aw = 3 if slim else 4
    return {
        "head": (0, 0, 8, 8, 8), "hat": (32, 0, 8, 8, 8),
        "body": (16, 16, 8, 12, 4), "jacket": (16, 32, 8, 12, 4),
        "rarm": (40, 16, aw, 12, 4), "rsleeve": (40, 32, aw, 12, 4),
        "larm": (32, 48, aw, 12, 4), "lsleeve": (48, 48, aw, 12, 4),
        "rleg": (0, 16, 4, 12, 4), "rpants": (0, 32, 4, 12, 4),
        "lleg": (16, 48, 4, 12, 4), "lpants": (0, 48, 4, 12, 4),
    }


def faces(box):
    u, v, w, h, d = box
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h), "back": (u + d + w + d, v + d, w, h),
    }


class Skin:
    def __init__(self, slim, seed):
        self.slim = slim
        self.img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        self.px = self.img.load()
        self.B = boxes(slim)
        self.rnd = random.Random(seed)

    def put(self, x, y, c, noise=0.04):
        if c is None:
            return
        if noise and c[3] == 255:
            c = mul(c, 1 + self.rnd.uniform(-noise, noise))
        self.px[x, y] = c

    def paint(self, part, fn, noise=0.04):
        """fn(face, x, y, w, h) -> 色 / None。x,y は面の中の位置（front は見る人から見て左が 0）"""
        for f, (fx, fy, fw, fh) in faces(self.B[part]).items():
            for y in range(fh):
                for x in range(fw):
                    c = fn(f, x, y, fw, fh)
                    if c is not None:
                        self.put(fx + x, fy + y, c, noise)

    def fill(self, part, c, noise=0.04):
        self.paint(part, lambda f, x, y, w, h: c, noise)

    def face_px(self, part, face, x, y, c, noise=0.0):
        fx, fy, fw, fh = faces(self.B[part])[face]
        if 0 <= x < fw and 0 <= y < fh:
            self.put(fx + x, fy + y, c, noise)


# ---------------------------------------------------------------- 部品

def base_body(s, skin):
    for p in ("head", "body", "rarm", "larm", "rleg", "lleg"):
        s.fill(p, skin, 0.02)


def face(s, skin, eye="#2b1d14", brow=None, mouth="#9a4b3c", blush=False, closed=False, beard=None, stubble=False,
         glasses=None, eye_y=4):
    brow = brow or None
    sh = mul(hexc(skin) if isinstance(skin, str) else skin, 0.85)
    E = hexc(eye)
    W = hexc("#f4f1ea")
    if closed:
        for x in (1, 2, 5, 6):
            s.face_px("head", "front", x, eye_y, mul(E, 1.0))
    else:
        for x, c in ((1, W), (2, E), (5, E), (6, W)):
            s.face_px("head", "front", x, eye_y, c)
    if brow:
        for x in (1, 2, 5, 6):
            s.face_px("head", "front", x, eye_y - 1, hexc(brow))
    s.face_px("head", "front", 3, eye_y + 1, sh)   # 鼻の影
    s.face_px("head", "front", 4, eye_y + 1, sh)
    if mouth:
        for x in (3, 4):
            s.face_px("head", "front", x, 6, hexc(mouth))
    if blush:
        for x in (1, 6):
            s.face_px("head", "front", x, 5, hexc("#e89a8e"))
    if stubble:
        for x in range(1, 7):
            for y in (6, 7):
                if (x, y) not in ((3, 6), (4, 6)):
                    s.face_px("head", "front", x, y, mul(sh, 0.8))
    if beard:
        B = hexc(beard)
        for x in range(0, 8):
            s.face_px("head", "front", x, 7, B)
        for x in (0, 1, 2, 5, 6, 7):
            s.face_px("head", "front", x, 6, B)
        for x in (0, 7):
            s.face_px("head", "front", x, 5, B)
        for x in (2, 3, 4, 5):
            s.face_px("head", "front", x, 5 if x in (2, 5) else 5, mul(B, 1.1)) if False else None
        for x in (2, 5):
            s.face_px("head", "front", x, 5, mul(B, 1.1))   # 口ひげ
        for x in range(4):
            for y in range(4, 8):
                s.face_px("head", "right", x, y, B) if x >= 2 or y == 7 else None
                s.face_px("head", "left", 3 - x, y, B) if x >= 2 or y == 7 else None
        for x in range(8):
            for y in range(8):
                s.face_px("head", "bottom", x, y, B)
    if glasses:
        G = hexc(glasses)
        for x in (0, 1, 2, 3, 4, 5, 6, 7):
            if x in (0, 3, 4, 7):
                s.face_px("hat", "front", x, eye_y, G)
        for x in (1, 2, 5, 6):
            s.face_px("hat", "front", x, eye_y - 1, G)
            s.face_px("hat", "front", x, eye_y + 1, G)


def hair(s, color, style="short", length=0):
    """style: short / long / bun / pony / topknot / bald / slick / bob"""
    H = hexc(color)
    D = mul(H, 0.8)

    def head(f, x, y, w, h):
        if f == "top":
            return H if style != "bald" else None
        if f == "bottom":
            return None
        if style == "bald":
            return None
        fringe = {"short": 1, "slick": 1, "long": 2, "bun": 1, "pony": 1, "topknot": 1, "bob": 2}[style]
        if f == "front":
            if y < fringe:
                return H
            if style in ("long", "bob") and (x == 0 or x == 7) and y < 6:
                return D
            if style in ("long", "bob", "short") and y == fringe and x in (0, 7):
                return D
            return None
        if f == "back":
            limit = {"short": 7, "slick": 7, "long": 8, "bun": 8, "pony": 8, "topknot": 7, "bob": 8}[style]
            return (D if y == limit - 1 else H) if y < limit else None
        # 横：前から何マスか（右の面は右はしが前、左の面は左はしが前）
        front = (w - 1 - x) if f == "right" else x
        limit = {"short": 6, "slick": 6, "long": 8, "bun": 7, "pony": 7, "topknot": 6, "bob": 7}[style]
        if y < 2:
            return H
        if style in ("long", "bob") and y < limit:
            return H if front >= 1 else (D if y < 5 else None)
        if y < limit and front >= 3:
            return H if y < limit - 1 or front > 4 else D
        if y < 4 and front == 2:
            return D
        return None

    s.paint("head", head, 0.06)
    # 帽子の層：ふくらみ
    def vol(f, x, y, w, h):
        if style == "bald":
            return None
        if f == "top":
            return H if (x + y) % 3 else D
        if f == "front":
            return H if y == 0 and style not in ("slick",) else None
        if f == "back":
            if style in ("long",):
                return H if y < 8 else None
            if style == "pony" and y >= 2 and 2 <= x <= 5:
                return H if x in (3, 4) else D
            if style == "bun" and y in (1, 2, 3) and 2 <= x <= 5:
                return mul(H, 1.1) if y == 2 else H
            if style == "topknot":
                return None
            return H if y < 2 else None
        if f in ("right", "left"):
            if style in ("long",):
                return H if y < 7 and (x != (0 if f == "left" else 3) or y < 2) else None
            return H if y == 0 else None
        return None

    s.paint("hat", vol, 0.06)
    if style == "topknot":
        for x in (3, 4):
            for y in (2, 3, 4, 5):
                s.face_px("hat", "top", x, y, mul(H, 0.9))


def band(s, color, y=1, knot=True, part="hat"):
    """はちまき（頭のまわりに1本）"""
    C = hexc(color)
    for f in ("front", "back", "left", "right"):
        fx, fy, fw, fh = faces(s.B[part])[f]
        for x in range(fw):
            s.put(fx + x, fy + y, C, 0.05)
    if knot:
        s.face_px(part, "back", 3, y + 1, mul(C, 0.85))
        s.face_px(part, "back", 4, y + 1, mul(C, 0.85))
        s.face_px(part, "back", 2, y + 2, mul(C, 0.85))
        s.face_px(part, "back", 5, y + 2, mul(C, 0.85))


def cap(s, color, rows=2, band_color=None, top=True):
    """帽子・かさ・ずきん：帽子の層の上と、横の上のほう"""
    C = hexc(color)

    def f(face, x, y, w, h):
        if face == "top":
            return C if top else None
        if face in ("front", "back", "left", "right") and y < rows:
            if band_color and y == rows - 1:
                return hexc(band_color)
            return C if y < rows - 1 else mul(C, 0.85)
        return None

    s.paint("hat", f, 0.05)


def torso(s, fn, noise=0.04, overlay=None):
    s.paint("body", fn, noise)
    if overlay:
        s.paint("jacket", overlay, noise)


def arms(s, sleeve, skin, length=12, cuff=None, sleeve_layer=None, hand=2):
    """length: 袖の長さ（12=手首まで）。hand: 手の段数"""
    S = hexc(sleeve) if sleeve else None
    K = hexc(skin) if isinstance(skin, str) else skin

    def f(face, x, y, w, h):
        if face == "top":
            return S or K
        if face == "bottom":
            return K
        if S and y < min(length, 12 - hand):
            if cuff and y == min(length, 12 - hand) - 1:
                return hexc(cuff)
            return S
        return K

    s.paint("rarm", f)
    s.paint("larm", f)
    if sleeve_layer:
        L = hexc(sleeve_layer)

        def g(face, x, y, w, h):
            if face in ("top",):
                return L
            if face == "bottom":
                return None
            return L if y < length else None

        s.paint("rsleeve", g)
        s.paint("lsleeve", g)


def legs(s, pants, shoes, skin=None, shoe_rows=2, pants_rows=12, stripe=None):
    P = hexc(pants) if pants else None
    SH = hexc(shoes)
    K = hexc(skin) if isinstance(skin, str) else skin

    def f(face, x, y, w, h):
        if face == "bottom":
            return SH
        if face == "top":
            return P or K
        if y >= 12 - shoe_rows:
            return SH if not (shoes == "#c9a86a" and y == 12 - shoe_rows and x % 2) else mul(SH, 0.8)
        if P and y < pants_rows:
            if stripe and face in ("right", "left") and x == 2:
                return hexc(stripe)
            return P
        return K

    s.paint("rleg", f)
    s.paint("lleg", f)


def hakama(s, color, shoes, stripe=None):
    """はかま：足の外側（帽子の層）にふくらませる"""
    C = hexc(color)
    legs(s, color, shoes)

    def f(face, x, y, w, h):
        if face == "bottom":
            return None
        if y >= 11:
            return None
        if face == "top":
            return C
        if stripe and y % 4 == 0 and face == "front":
            return mul(C, 0.85)
        return C if (x + y) % 5 else mul(C, 0.9)

    s.paint("rpants", f)
    s.paint("lpants", f)


def kimono_front(base, collar, obi, obi_y=(6, 8), inner=None, pattern=None, obi_knot=None):
    """着物の上：V字のえり、帯"""
    B = hexc(base)
    C = hexc(collar)
    O = hexc(obi)
    I = hexc(inner) if inner else None

    def f(face, x, y, w, h):
        if obi_y[0] <= y < obi_y[1] and face != "top" and face != "bottom":
            if obi_knot and face == "back" and 2 <= x <= 5 and y == obi_y[0]:
                return hexc(obi_knot)
            return O
        if face == "front":
            # 左前ではなく右前（見る人から見て、左のえりが上）
            if y < 3 and y < obi_y[0]:
                if x == 1 + y or x == 6 - y:
                    return C
                if 1 + y < x < 6 - y:
                    return I or hexc("#e8d9c4")
            if y >= obi_y[1] and x == 3:
                return mul(B, 0.8)
        if pattern and face != "top" and pattern(face, x, y):
            return pattern(face, x, y)
        if face == "top" and 2 <= x <= 5:
            return C
        return B

    return f


def apron(color, top=2, bottom=12, string=None, mark=None, bib=False):
    """前かけ：前の面だけ（ひもは横にも）"""
    A = hexc(color)
    S = hexc(string) if string else mul(A, 0.8)

    def f(face, x, y, w, h):
        if face == "front":
            if bib and y < top and 2 <= x <= 5:
                return A
            if top <= y < bottom and 1 <= x <= 6:
                if mark and mark(x, y):
                    return mark(x, y)
                return A
            if bib and y < top and x in (1, 6):
                return S
            return None
        if face in ("left", "right", "back") and y == top:
            return S
        return None

    return f


def overlay_from(fn):
    return fn


# ---------------------------------------------------------------- キャラクター

SKIN_L = "#f3d2b3"
SKIN_M = "#e5b58f"
SKIN_D = "#c98e62"
SKIN_E = "#f6dfc9"


def yatai_master():
    """屋台の大将：ねじりはちまき、はっぴ、無精ひげ"""
    s = Skin(False, 1)
    base_body(s, hexc(SKIN_M))
    hair(s, "#2a211b", "short")
    face(s, SKIN_M, brow="#2a211b", stubble=True, mouth="#7a3b2e")
    band(s, "#f4f1ea", y=1)
    for x in range(0, 8, 2):
        s.face_px("hat", "front", x, 1, hexc("#c43a31"))
    hap = "#2f4f8a"

    def body(face, x, y, w, h):
        if face == "front":
            if x in (3, 4) and y < 10:
                return hexc("#f4f1ea") if y < 6 else hexc("#e0d6c4")   # 中の白い腹かけ
            if x in (2, 5):
                return hexc("#f4f1ea")   # えり
        if face == "back" and 2 <= x <= 5 and 2 <= y <= 5:
            return hexc("#f4f1ea") if (x in (2, 5) and y in (3, 4)) or (y in (2, 5) and x in (3, 4)) or (x, y) in ((3, 3), (4, 4)) else hexc(hap)   # 背中の紋
        if y == 11:
            return hexc("#f4f1ea")
        return hexc(hap)

    torso(s, body)
    arms(s, hap, SKIN_M, length=6, cuff="#f4f1ea")
    legs(s, "#2a2a33", "#c9a86a")   # 黒いもも引き、わらじ
    return s


def teahouse_girl():
    """茶屋の看板娘：桃色の着物、白い前かけ、おだんご頭"""
    s = Skin(True, 2)
    base_body(s, hexc(SKIN_E))
    hair(s, "#3b2a22", "bun")
    face(s, SKIN_E, eye="#4a2e22", blush=True, mouth="#c4605a")
    s.face_px("hat", "back", 5, 1, hexc("#e8c14a"))   # かんざし
    s.face_px("hat", "back", 6, 0, hexc("#d94f6a"))

    def flower(face, x, y):
        if face in ("front", "back") and (x * 3 + y * 5) % 11 == 0:
            return hexc("#fbe3ea")
        return None

    torso(s, kimono_front("#e78fa6", "#f4f1ea", "#7a3e8f", pattern=flower, obi_knot="#e8c14a"),
          overlay=apron("#f7f4ef", top=7, bottom=12, string="#e8e2d6"))
    arms(s, "#e78fa6", SKIN_E, length=10, sleeve_layer="#e78fa6", hand=2)
    s.paint("rsleeve", lambda f, x, y, w, h: (hexc("#e78fa6") if y < 9 and f != "bottom" else None))
    s.paint("lsleeve", lambda f, x, y, w, h: (hexc("#e78fa6") if y < 9 and f != "bottom" else None))
    legs(s, "#e78fa6", "#7a4a2a", pants_rows=10)
    return s


def greengrocer():
    """八百屋：頭に手ぬぐい、緑の前かけ、元気"""
    s = Skin(False, 3)
    base_body(s, hexc(SKIN_D))
    hair(s, "#1f1a17", "short")
    face(s, SKIN_D, brow="#1f1a17", mouth="#7a2e22")
    s.face_px("head", "front", 2, 6, hexc("#f4f1ea"))   # にかっと笑う歯
    s.face_px("head", "front", 5, 6, hexc("#f4f1ea"))
    s.face_px("head", "front", 2, 6, hexc("#7a2e22"))
    s.face_px("head", "front", 5, 6, hexc("#7a2e22"))
    for x in (3, 4):
        s.face_px("head", "front", x, 6, hexc("#f4f1ea"))
    cap(s, "#3f7fbf", rows=2)
    for x in range(8):
        if x % 2:
            s.face_px("hat", "front", x, 1, hexc("#f4f1ea"))

    def body(face, x, y, w, h):
        return hexc("#e9e3d5") if y > 0 or face != "top" else hexc("#e9e3d5")

    torso(s, body, overlay=apron("#3f8a43", top=1, bottom=12, bib=True, string="#2f6a33",
                                 mark=lambda x, y: hexc("#f4f1ea") if (x, y) in ((3, 5), (4, 5), (3, 6), (4, 6), (3, 7)) else None))
    arms(s, "#e9e3d5", SKIN_D, length=4)
    legs(s, "#4a4a52", "#2a2a2a")
    return s


def sweets_maker():
    """菓子屋：白い調理着と帽子、おっとり"""
    s = Skin(False, 4)
    base_body(s, hexc(SKIN_L))
    hair(s, "#6b5a4a", "short")
    face(s, SKIN_L, closed=True, mouth="#b06050", blush=True)
    cap(s, "#f7f6f2", rows=3, band_color="#e9e6de")
    W = hexc("#f7f6f2")

    def body(face, x, y, w, h):
        if face == "front" and x == 5 and y in (2, 5, 8):
            return hexc("#c9b48a")   # ボタン
        if face == "front" and x in (2, 3) and y == 0:
            return hexc("#e9e6de")
        return W

    torso(s, body, overlay=apron("#c98fa0", top=7, bottom=12, string="#b07a8b"))
    arms(s, "#f7f6f2", SKIN_L, length=9, cuff="#e9e6de")
    legs(s, "#5b4a3f", "#3a2e26")
    return s


def clerk():
    """よろず屋の番頭：紺の着物、屋号入りの前かけ、ちょんまげ"""
    s = Skin(False, 5)
    base_body(s, hexc(SKIN_M))
    hair(s, "#1e1a18", "topknot")
    face(s, SKIN_M, brow="#1e1a18", mouth="#8a4a3c", eye="#1e1a18")
    for x in range(1, 7):   # 月代（そり上げ）
        for y in range(1, 6):
            s.face_px("head", "top", x, y, mul(hexc(SKIN_M), 0.95))
    torso(s, kimono_front("#3a4a6b", "#1f2638", "#7a5a3a"),
          overlay=apron("#1f3a5f", top=6, bottom=12, string="#16283f",
                        mark=lambda x, y: hexc("#f4f1ea") if (x, y) in ((3, 8), (4, 8), (2, 9), (5, 9), (3, 10), (4, 10)) else None))
    arms(s, "#3a4a6b", SKIN_M, length=10)
    legs(s, "#3a4a6b", "#c9a86a", pants_rows=10)
    return s


def okami():
    """呉服屋の女将：むらさきの着物、まとめ髪にかんざし、品よく"""
    s = Skin(True, 6)
    base_body(s, hexc(SKIN_E))
    hair(s, "#1d1716", "bun")
    face(s, SKIN_E, eye="#1d1716", mouth="#b23a48", closed=True)
    for (x, y, c) in ((2, 0, "#e8c14a"), (5, 0, "#e8c14a"), (1, 1, "#d94f6a"), (6, 1, "#d94f6a")):
        s.face_px("hat", "back", x, y, hexc(c))

    def asanoha(face, x, y):
        if face in ("front", "back", "left", "right") and y > 8 and (x + y) % 4 == 0:
            return hexc("#9b7ab8")
        return None

    torso(s, kimono_front("#5b3a7a", "#f4f1ea", "#d8b45a", obi_y=(5, 8), pattern=asanoha, obi_knot="#b8923a"))
    arms(s, "#5b3a7a", SKIN_E, length=10, sleeve_layer="#5b3a7a")
    s.paint("rsleeve", lambda f, x, y, w, h: (hexc("#5b3a7a") if f != "bottom" and y < 10 else None))
    s.paint("lsleeve", lambda f, x, y, w, h: (hexc("#5b3a7a") if f != "bottom" and y < 10 else None))
    legs(s, "#5b3a7a", "#f4f1ea", pants_rows=10)
    return s


def blacksmith():
    """鍛冶屋・武器屋：革の前かけ、太い腕、黒いひげ"""
    s = Skin(False, 7)
    base_body(s, hexc(SKIN_D))
    hair(s, "#2a211b", "short")
    face(s, SKIN_D, brow="#1a1411", beard="#2a211b", mouth=None)
    band(s, "#8a3a2a", y=2, knot=True)

    def body(face, x, y, w, h):
        if face == "front" and (x + y * 3) % 7 == 0 and y < 6:
            return mul(hexc(SKIN_D), 0.85)   # すす
        return hexc(SKIN_D)

    torso(s, body, overlay=apron("#6b4a2e", top=0, bottom=12, bib=True, string="#4a3220",
                                 mark=lambda x, y: hexc("#8a8f96") if (x, y) in ((2, 7), (3, 7)) else None))
    arms(s, None, SKIN_D)
    s.paint("rsleeve", lambda f, x, y, w, h: hexc("#4a3220") if 8 <= y < 10 and f != "top" and f != "bottom" else None)   # 革の手甲
    s.paint("lsleeve", lambda f, x, y, w, h: hexc("#4a3220") if 8 <= y < 10 and f != "top" and f != "bottom" else None)
    legs(s, "#4a4a46", "#2a2622")
    return s


def herbalist():
    """薬師：深い緑の作務衣、丸めがね、薬箱の帯"""
    s = Skin(False, 8)
    base_body(s, hexc(SKIN_L))
    hair(s, "#8a8a84", "short")
    face(s, SKIN_L, brow="#8a8a84", mouth="#9a5a4a", glasses="#5a4a3a")
    for x in range(8):
        for y in range(8):
            if 1 <= x <= 6 and 1 <= y <= 6:
                s.face_px("head", "top", x, y, mul(hexc("#8a8a84"), 0.9)) if (x + y) % 2 else None

    def body(face, x, y, w, h):
        if face == "front" and x in (3, 4) and y < 4:
            return hexc("#e8dfc8")
        if face in ("front", "back") and (x - y) % 8 == 0:
            return hexc("#c9a86a")   # たすき（薬箱のひも）
        if y in (7,) and face != "top":
            return hexc("#c9a86a")
        return hexc("#3f5f45")

    torso(s, body)
    arms(s, "#3f5f45", SKIN_L, length=10)
    legs(s, "#3f5f45", "#c9a86a")
    return s


def tekiya():
    """テキ屋：赤いはっぴ、オールバック、ちょっとこわもて"""
    s = Skin(False, 9)
    base_body(s, hexc(SKIN_M))
    hair(s, "#1a1716", "slick")
    face(s, SKIN_M, brow="#1a1716", mouth="#6a2e26", eye="#1a1716")
    for x in (1, 2, 5, 6):   # 色めがね
        s.face_px("hat", "front", x, 4, hexc("#3a2a5a", 230))
    s.face_px("hat", "front", 3, 4, hexc("#c9a86a"))
    s.face_px("hat", "front", 4, 4, hexc("#c9a86a"))
    R = hexc("#c4302b")

    def body(face, x, y, w, h):
        if face == "front" and x in (3, 4):
            return hexc("#1a1716") if y < 10 else R
        if face == "front" and x in (2, 5):
            return hexc("#1a1716") if y < 10 else R
        if face in ("front", "back", "left", "right") and y in (10, 11):
            return hexc("#f4f1ea") if (x + (y == 11)) % 2 else hexc("#1a1716")
        if face == "back" and 2 <= x <= 5 and 2 <= y <= 6:
            return hexc("#1a1716") if (x in (2, 5) and 3 <= y <= 5) or (y in (2, 6) and x in (3, 4)) else R   # 丸い紋
        return R

    torso(s, body)
    arms(s, "#c4302b", SKIN_M, length=7, cuff="#1a1716")
    legs(s, "#1a1716", "#c9a86a")
    return s


def miko():
    """巫女：白い着物に緋袴、長い黒髪"""
    s = Skin(True, 10)
    base_body(s, hexc(SKIN_E))
    hair(s, "#141214", "long")
    face(s, SKIN_E, eye="#3a1e1e", mouth="#c04a4a")
    s.face_px("hat", "back", 3, 5, hexc("#f4f1ea"))   # 髪をしばる白い紙
    s.face_px("hat", "back", 4, 5, hexc("#f4f1ea"))
    s.face_px("hat", "back", 3, 6, hexc("#c43a31"))
    s.face_px("hat", "back", 4, 6, hexc("#c43a31"))
    torso(s, kimono_front("#f7f6f2", "#c43a31", "#c43a31", obi_y=(7, 12), inner="#c43a31"))
    arms(s, "#f7f6f2", SKIN_E, length=10, sleeve_layer="#f7f6f2")
    s.paint("rsleeve", lambda f, x, y, w, h: (hexc("#f7f6f2") if f != "bottom" and y < 10 else None))
    s.paint("lsleeve", lambda f, x, y, w, h: (hexc("#f7f6f2") if f != "bottom" and y < 10 else None))
    hakama(s, "#c43a31", "#f4f1ea")
    return s


def fox_child():
    """きつね面の子：ゆかた、頭の横にきつねのお面"""
    s = Skin(True, 11)
    base_body(s, hexc(SKIN_E))
    hair(s, "#5a3a2a", "bob")
    face(s, SKIN_E, eye="#5a3a2a", blush=True, mouth="#c4605a")
    # きつねの面（頭の左側）
    W = hexc("#f7f6f2")
    for x in range(4):
        for y in range(1, 6):
            s.face_px("hat", "left", x, y, W)
    for (x, y) in ((0, 1), (3, 1)):
        s.face_px("hat", "left", x, y, hexc("#d94f3a"))   # 耳
    for (x, y) in ((1, 3), (2, 3)):
        s.face_px("hat", "left", x, y, hexc("#c43a31"))   # 目のくま
    s.face_px("hat", "left", 1, 5, hexc("#1a1716"))
    s.face_px("hat", "left", 2, 5, hexc("#1a1716"))
    for y in range(1, 6):   # ひも
        s.face_px("hat", "front", 7, 1, hexc("#c43a31"))

    def goldfish(face, x, y):
        if face in ("front", "back") and y > 8 and (x * 5 + y * 3) % 9 == 0:
            return hexc("#e0503a")
        return None

    torso(s, kimono_front("#4a78c4", "#f7f6f2", "#e0b23a", pattern=goldfish))
    arms(s, "#4a78c4", SKIN_E, length=8)
    legs(s, "#4a78c4", "#7a4a2a", pants_rows=10)
    return s


def festival_man():
    """法被の祭り衆：青い法被に白い帯、ねじりはちまき"""
    s = Skin(False, 12)
    base_body(s, hexc(SKIN_D))
    hair(s, "#1a1716", "short")
    face(s, SKIN_D, brow="#1a1716", mouth="#7a2e22")
    for x in (3, 4):
        s.face_px("head", "front", x, 6, hexc("#f4f1ea"))
    band(s, "#f4f1ea", y=1)
    for x in range(1, 8, 2):
        s.face_px("hat", "front", x, 1, hexc("#3f7fbf"))
    B = hexc("#2f6fbf")

    def body(face, x, y, w, h):
        if face == "front" and x in (3, 4):
            return hexc(SKIN_D) if y < 7 else B
        if face == "front" and x in (2, 5):
            return hexc("#f4f1ea")
        if y in (7, 8) and face not in ("top", "bottom"):
            return hexc("#f4f1ea")
        if face == "back" and 2 <= x <= 5 and 1 <= y <= 5:
            return hexc("#f4f1ea") if (x + y) % 2 == 0 else B
        if y >= 10 and face not in ("top", "bottom") and (x + y) % 2:
            return hexc("#f4f1ea")
        return B

    torso(s, body)
    arms(s, "#2f6fbf", SKIN_D, length=5, cuff="#f4f1ea")
    legs(s, "#f4f1ea", "#1a1716", pants_rows=6)   # 白い半だこ（ひざまで）
    return s


def witch():
    """魔道具屋の魔女：むらさきのローブ、とんがり帽子のつば、銀の髪"""
    s = Skin(True, 13)
    base_body(s, hexc(SKIN_E))
    hair(s, "#c8c4d8", "long")
    face(s, SKIN_E, eye="#6a3aa8", mouth="#8a3a6a")
    cap(s, "#2a1f3a", rows=3, band_color="#c9a86a")
    for x in range(3, 5):
        s.face_px("hat", "top", x, 3, hexc("#c9a86a"))
    P = hexc("#4a2f6b")

    def body(face, x, y, w, h):
        if face == "front" and x in (3, 4) and y < 3:
            return hexc("#c9a86a") if y == 2 else hexc("#2a1f3a")
        if face == "front" and x == 3 or face == "front" and x == 4:
            return mul(P, 0.85)
        if y == 6 and face != "top":
            return hexc("#c9a86a") if face != "front" or x not in (3, 4) else hexc("#7ad0e0")   # 宝石の留め具
        if face in ("front", "back", "left", "right") and (x * 7 + y * 3) % 13 == 0:
            return hexc("#9b8ad0")   # 星
        return P

    torso(s, body, overlay=lambda f, x, y, w, h: (hexc("#2a1f3a") if f in ("back", "left", "right") and y < 11 else None))   # マント
    arms(s, "#4a2f6b", SKIN_E, length=10, sleeve_layer="#4a2f6b")
    s.paint("rsleeve", lambda f, x, y, w, h: (hexc("#4a2f6b") if f != "bottom" and y < 10 else None))
    s.paint("lsleeve", lambda f, x, y, w, h: (hexc("#4a2f6b") if f != "bottom" and y < 10 else None))
    legs(s, "#2a1f3a", "#1a1420")
    return s


def peddler():
    """旅の行商人：すげ笠、茶色の合羽、背負い箱のひも"""
    s = Skin(False, 14)
    base_body(s, hexc(SKIN_M))
    hair(s, "#4a3a2e", "short")
    face(s, SKIN_M, brow="#4a3a2e", mouth="#8a4a3c", stubble=True)
    cap(s, "#c9a86a", rows=2, band_color="#8a6a3a")

    def body(face, x, y, w, h):
        if face in ("front",) and x in (1, 6) and y < 9:
            return hexc("#5a3a22")   # 背負い箱のひも
        if face == "back" and 1 <= x <= 6 and 1 <= y <= 9:
            if y in (1, 5, 9) or x in (1, 6):
                return hexc("#5a3a22")
            return hexc("#8a5a32")   # 背負い箱
        if y == 7 and face != "top":
            return hexc("#5a3a22")
        return hexc("#8a6a4a")

    torso(s, body, overlay=lambda f, x, y, w, h: (hexc("#6b5a42") if f in ("left", "right", "top") and y < 6 else
                                                   (hexc("#6b5a42") if f == "front" and y < 3 and x not in (3, 4) else None)))
    arms(s, "#8a6a4a", SKIN_M, length=10, cuff="#5a3a22")
    legs(s, "#6b5a42", "#c9a86a", stripe="#4a3a2e")
    return s


def elf():
    """エルフの雑貨屋：金の長い髪、とがった耳、若葉色の服"""
    s = Skin(True, 15)
    base_body(s, hexc(SKIN_E))
    hair(s, "#e8d27a", "long")
    face(s, SKIN_E, eye="#3f8a5a", mouth="#c4706a")
    K = hexc(SKIN_E)
    # とがった耳（帽子の層の横）
    for f, xs in (("right", (1, 2)), ("left", (1, 2))):
        for (x, y) in ((xs[0], 4), (xs[1], 4), (xs[0], 3), (xs[1] if f == "right" else xs[0], 2)):
            s.face_px("hat", f, x, y, K)
    for x in range(8):   # 葉っぱの冠
        if x % 2 == 0:
            s.face_px("hat", "front", x, 1, hexc("#5aa04a"))
    G = hexc("#6aa84f")

    def body(face, x, y, w, h):
        if face == "front" and x in (3, 4) and y < 3:
            return hexc("#f4eedc")
        if y == 6 and face != "top":
            return hexc("#8a6a3a")
        if face == "front" and y > 6 and x in (3, 4):
            return mul(G, 0.85)
        return G

    torso(s, body)
    arms(s, "#f4eedc", SKIN_E, length=10, cuff="#6aa84f")
    legs(s, "#4a6a3a", "#7a5a3a", shoe_rows=4)
    return s


def dwarf():
    """ドワーフの職人：赤いひげ、鉄のかぶと、がっしり"""
    s = Skin(False, 16)
    base_body(s, hexc(SKIN_M))
    hair(s, "#b8542a", "short")
    face(s, SKIN_M, brow="#b8542a", beard="#b8542a", mouth=None)
    # ひげを胸まで（体の上着の層）
    s.paint("jacket", lambda f, x, y, w, h: (hexc("#b8542a") if f == "front" and 1 <= x <= 6 and y < 4 - (x in (1, 6)) else None))
    cap(s, "#8a8f96", rows=2, band_color="#5a5f66")
    for x in (3, 4):
        s.face_px("hat", "front", x, 2, hexc("#8a8f96"))   # 鼻あて
    for (x, y) in ((1, 1), (6, 1)):
        s.face_px("hat", "front", x, y, hexc("#c9a86a"))

    def body(face, x, y, w, h):
        if y in (7, 8) and face != "top":
            return hexc("#c9a86a") if face == "front" and x in (3, 4) else hexc("#4a3220")
        return hexc("#6b4a8a") if y < 7 else hexc("#4a3a52")

    torso(s, body)
    arms(s, "#6b4a8a", SKIN_M, length=8, cuff="#4a3220")
    legs(s, "#4a3a52", "#3a2a1a", shoe_rows=3)
    return s



def bookseller():
    """本屋の店主：書生風の羽織、丸めがね、手に巻物の色"""
    s = Skin(False, 17)
    base_body(s, hexc(SKIN_L))
    hair(s, "#2e2622", "bob")
    face(s, SKIN_L, eye="#2e2622", mouth="#9a5a4a", glasses="#c9a86a")
    torso(s, kimono_front("#6b5a3a", "#f4f1ea", "#3a2e26", inner="#f4f1ea"),
          overlay=lambda f, x, y, w, h: (hexc("#2e2a3a") if f in ("left", "right", "back", "top") and y < 11 or f == "front" and x in (0, 1, 6, 7) and y < 11 else None))   # 羽織
    arms(s, "#2e2a3a", SKIN_L, length=10, sleeve_layer="#2e2a3a")
    s.paint("rsleeve", lambda f, x, y, w, h: (hexc("#2e2a3a") if f != "bottom" and y < 10 else None))
    s.paint("lsleeve", lambda f, x, y, w, h: (hexc("#2e2a3a") if f != "bottom" and y < 10 else None))
    hakama(s, "#4a4a5a", "#c9a86a", stripe=True)
    return s


def rice_dealer():
    """米屋：力持ち、ねじりはちまき、紺の前かけに「米」"""
    s = Skin(False, 18)
    base_body(s, hexc(SKIN_D))
    hair(s, "#1f1a17", "short")
    face(s, SKIN_D, brow="#1f1a17", mouth="#7a2e22", stubble=True)
    band(s, "#3a4a7a", y=1)
    W = hexc("#e9e3d5")
    torso(s, lambda f, x, y, w, h: W,
          overlay=apron("#22305a", top=5, bottom=12, string="#16203f",
                        mark=lambda x, y: hexc("#f4f1ea") if x == 4 and 7 <= y <= 11 or y == 9 and 2 <= x <= 6 or (x, y) in ((2, 7), (3, 8), (6, 7), (5, 8), (3, 10), (2, 11), (5, 10), (6, 11)) else None))
    arms(s, "#e9e3d5", SKIN_D, length=3)
    legs(s, "#22305a", "#c9a86a")
    return s


def soba_master():
    """そば屋の主人：白い作務衣、紺の頭巾と前かけ"""
    s = Skin(False, 19)
    base_body(s, hexc(SKIN_M))
    hair(s, "#5a5a58", "short")
    face(s, SKIN_M, brow="#3a3a38", mouth="#8a4a3c", closed=True)
    cap(s, "#1f2a4a", rows=2)
    W = hexc("#f2efe6")

    def body(face, x, y, w, h):
        if face == "front" and (x == 1 + y or x == 6 - y) and y < 3:
            return hexc("#c9c2b2")
        return W

    torso(s, body, overlay=apron("#1f2a4a", top=6, bottom=12, string="#141c33",
                                 mark=lambda x, y: hexc("#f2efe6") if (x, y) in ((3, 8), (4, 8), (3, 9)) else None))
    arms(s, "#f2efe6", SKIN_M, length=7, cuff="#c9c2b2")
    legs(s, "#2a2a33", "#c9a86a")
    return s


def antique_dealer():
    """骨董屋のご隠居：白いひげ、茶の羽織、つえの色の帯"""
    s = Skin(False, 20)
    base_body(s, hexc(SKIN_L))
    hair(s, "#e6e2da", "topknot")
    face(s, SKIN_L, brow="#e6e2da", beard="#e6e2da", mouth=None, closed=True)
    for x in range(1, 7):
        for y in range(1, 6):
            s.face_px("head", "top", x, y, mul(hexc(SKIN_L), 0.95))
    torso(s, kimono_front("#3a3a3a", "#d8cfbf", "#6b4a2e"),
          overlay=lambda f, x, y, w, h: (hexc("#6b4a2e") if (f in ("left", "right", "back", "top") or f == "front" and x in (0, 1, 6, 7)) and y < 11 else
                                         (hexc("#e0c070") if f == "front" and x in (1, 6) and y == 4 else None)))   # 羽織とひも
    arms(s, "#6b4a2e", SKIN_L, length=10)
    legs(s, "#3a3a3a", "#d8cfbf", pants_rows=10)
    return s


def gatherer():
    """素材屋：山の採集人。毛皮のえり巻き、腰に袋、緑の頭巾"""
    s = Skin(False, 21)
    base_body(s, hexc(SKIN_M))
    hair(s, "#5a3a22", "short")
    face(s, SKIN_M, brow="#5a3a22", mouth="#8a4a3c")
    s.face_px("head", "front", 6, 5, mul(hexc(SKIN_M), 0.8))   # ほおのきず
    cap(s, "#4a6a3a", rows=2)

    def body(face, x, y, w, h):
        if y < 2 and face != "bottom":
            return hexc("#b89a70") if (x + y) % 2 else hexc("#9a7a52")   # 毛皮
        if y == 7 and face != "top":
            return hexc("#3a2a1a")
        if face == "front" and y in (8, 9) and x in (5, 6):
            return hexc("#8a6a3a")   # 腰の袋
        if face in ("front", "back") and (x - y) % 9 == 0:
            return hexc("#3a2a1a")   # 肩ひも
        return hexc("#6b5a3a")

    torso(s, body)
    arms(s, "#6b5a3a", SKIN_M, length=10, cuff="#3a2a1a")
    legs(s, "#4a4a3a", "#3a2a1a", shoe_rows=4)
    return s


def bath_keeper():
    """銭湯の番台：かっぽう着のおかみさん、手ぬぐい"""
    s = Skin(True, 22)
    base_body(s, hexc(SKIN_E))
    hair(s, "#4a3a3a", "bun")
    face(s, SKIN_E, eye="#3a2a2a", mouth="#b06050", closed=True, blush=True)
    band(s, "#7aaed0", y=0, knot=False)   # 頭に手ぬぐい
    for f in ("front", "back", "left", "right"):
        for x in range(8):
            if x % 3 == 1:
                s.face_px("hat", f, x, 0, hexc("#f7f6f2"))
    torso(s, lambda f, x, y, w, h: hexc("#f7f6f2") if not (f == "front" and x in (3, 4) and y == 0) else hexc("#7a8fb8"))
    arms(s, "#f7f6f2", SKIN_E, length=9, cuff="#e0ddd4")
    s.paint("jacket", lambda f, x, y, w, h: hexc("#7aaed0") if f == "front" and y == 4 and 2 <= x <= 5 else None)   # 首にかけた手ぬぐい…のつもりで胸に
    legs(s, "#7a8fb8", "#4a3a2a", pants_rows=10)
    return s


def dealer():
    """竜宮楼のディーラー：黒いベスト、赤い蝶ネクタイ、きっちり"""
    s = Skin(False, 23)
    base_body(s, hexc(SKIN_L))
    hair(s, "#1a1716", "slick")
    face(s, SKIN_L, brow="#1a1716", mouth="#9a5a4a")

    def body(face, x, y, w, h):
        if face == "front":
            if x in (3, 4) and y == 0:
                return hexc("#c43a31")   # 蝶ネクタイ
            if x in (2, 5) and y == 0:
                return hexc("#a32a22")
            if 2 <= x <= 5 and y < 6 and abs(x - 3.5) <= 0.5 + y * 0.6:
                return hexc("#f7f6f2")
            if x in (3, 4) and y in (6, 8):
                return hexc("#c9a86a")
        if y == 11:
            return hexc("#2a2a2a")
        return hexc("#1a1a22")

    torso(s, body)
    arms(s, "#f7f6f2", SKIN_L, length=10, cuff="#c43a31")
    legs(s, "#1a1a22", "#0e0e12")
    return s

CHARS = [
    # (表示名, テクスチャ名, 作る関数)
    ("屋台の大将", "npc_yatai", yatai_master),
    ("茶屋の看板娘", "npc_teahouse", teahouse_girl),
    ("八百屋", "npc_greengrocer", greengrocer),
    ("菓子職人", "npc_sweets", sweets_maker),
    ("よろず屋の番頭", "npc_clerk", clerk),
    ("呉服屋の女将", "npc_okami", okami),
    ("鍛冶屋", "npc_blacksmith", blacksmith),
    ("薬師", "npc_herbalist", herbalist),
    ("テキ屋", "npc_tekiya", tekiya),
    ("巫女", "npc_miko", miko),
    ("きつね面の子", "npc_fox_child", fox_child),
    ("祭り衆", "npc_festival", festival_man),
    ("魔道具屋の魔女", "npc_witch", witch),
    ("旅の行商人", "npc_peddler", peddler),
    ("エルフの雑貨屋", "npc_elf", elf),
    ("ドワーフの職人", "npc_dwarf", dwarf),
    ("本屋の店主", "npc_bookseller", bookseller),
    ("米屋", "npc_rice", rice_dealer),
    ("そば屋の主人", "npc_soba", soba_master),
    ("骨董屋のご隠居", "npc_antique", antique_dealer),
    ("素材屋（山の採集人）", "npc_gatherer", gatherer),
    ("銭湯の番台", "npc_bath", bath_keeper),
    ("竜宮楼のディーラー", "npc_dealer", dealer),
]


# ---------------------------------------------------------------- プレビュー

def flat_view(s, side):
    """前（front）か後ろ（back）から見た平らな絵 16x32（細い腕は 14x32）"""
    aw = 3 if s.slim else 4
    W = 8 + aw * 2
    im = Image.new("RGBA", (W, 32), (0, 0, 0, 0))

    def blit(part, face, ox, oy):
        fx, fy, fw, fh = faces(s.B[part])[face]
        im.alpha_composite(s.img.crop((fx, fy, fx + fw, fy + fh)), (ox, oy))

    if side == "front":
        layout = [("rarm", 0, 8), ("larm", aw + 8, 8), ("rleg", aw, 20), ("lleg", aw + 4, 20)]
    else:
        layout = [("larm", 0, 8), ("rarm", aw + 8, 8), ("lleg", aw, 20), ("rleg", aw + 4, 20)]
    blit("head", side, aw, 0)
    blit("body", side, aw, 8)
    for p, x, y in layout:
        blit(p, side, x, y)
    blit("hat", side, aw, 0)
    blit("jacket", side, aw, 8)
    over = {"rarm": "rsleeve", "larm": "lsleeve", "rleg": "rpants", "lleg": "lpants"}
    for p, x, y in layout:
        blit(over[p], side, x, y)
    return im


def side_view(s, side):
    im = Image.new("RGBA", (4 + 4, 32), (0, 0, 0, 0))
    face_name = "right" if side == "right" else "left"

    def blit(part, ox, oy, w=None):
        fx, fy, fw, fh = faces(s.B[part])[face_name]
        im.alpha_composite(s.img.crop((fx, fy, fx + fw, fy + fh)), (ox, oy))

    blit("head", 0, 0)
    blit("hat", 0, 0)
    arm = "rarm" if side == "right" else "larm"
    blit(arm, 2, 8)
    blit("rsleeve" if side == "right" else "lsleeve", 2, 8)
    leg = "rleg" if side == "right" else "lleg"
    blit(leg, 2, 20)
    blit("rpants" if side == "right" else "lpants", 2, 20)
    return im


def preview(path):
    K = 6
    cols = 4
    cw, ch = 40 * K + 20, 32 * K + 40
    rows = (len(CHARS) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * cw, rows * ch), (60, 66, 74, 255))
    d = ImageDraw.Draw(sheet)
    font = None
    for f in ("/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc", "/usr/share/fonts/truetype/noto/NotoSansCJK-Regular.ttc",
              "/usr/share/fonts/opentype/ipafont-gothic/ipagp.ttf", "/usr/share/fonts/truetype/fonts-japanese-gothic.ttf"):
        if os.path.exists(f):
            font = ImageFont.truetype(f, 18)
            break
    for i, (name, tex, fn) in enumerate(CHARS):
        s = fn()
        x0, y0 = (i % cols) * cw + 10, (i // cols) * ch + 30
        xx = x0
        for v in (flat_view(s, "front"), side_view(s, "right"), flat_view(s, "back")):
            v = v.resize((v.width * K, v.height * K), Image.NEAREST)
            sheet.alpha_composite(v, (xx, y0))
            xx += v.width + 6
        d.text((x0, y0 - 26), f"{i + 1}. {name}", fill=(255, 255, 255), font=font)
    sheet.save(path)


if __name__ == "__main__":
    if len(sys.argv) > 1 and sys.argv[1] == "preview":
        preview(sys.argv[2] if len(sys.argv) > 2 else "/tmp/npc_skins_preview.png")
    else:
        for name, tex, fn in CHARS:
            sk = fn()
            sk.img.save(os.path.join(OUT, tex + ".png"))
            print(f'            new String[]{{"{name}", "{tex}", "{"slim" if sk.slim else "wide"}"}},')
