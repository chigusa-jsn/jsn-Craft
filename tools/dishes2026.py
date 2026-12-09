"""
2026/12 に増やした料理のデータ（レシピJSON・言語ファイル・料理の一覧）。
    python3 tools/dishes2026.py
立体の見た目は tools/dish3d/build.py。料理の一覧（Java）は ModCooking.DISHES に手で足す。
"""
import json, os, glob

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
R = os.path.join(ROOT, "src/main/resources/")
J = lambda n: "jsn_craft:" + n
MC = lambda n: "minecraft:" + n
E = lambda e, s, a=0: {"effect": "minecraft:" + e, "amplifier": a, "seconds": s}
def A(a, v, s, op="add_value"):
    a = a if ":" in a else ("jsn_craft:" + a)
    return {"attribute": a, "amount": v, "operation": op, "seconds": s}
HP, ATK, ASPD = "minecraft:generic.max_health", "minecraft:generic.attack_damage", "minecraft:generic.attack_speed"
LUCK, MINE = "minecraft:generic.luck", "minecraft:player.block_break_speed"
RICE = J("cooked_rice")

# 下ごしらえ：id, 日本語, 英語, 材料, Lv, 数
PREPS = [
    ("panko", "パン粉", "Panko", [MC("bread")], 5, 2),
    ("himono", "干物", "Dried Fish", ["#c:foods/raw_fish", J("salt")], 4, 1),
    ("niboshi", "煮干し", "Niboshi", ["#c:foods/raw_fish", MC("water_bucket")], 4, 3),
    ("fish_sauce", "魚醤", "Fish Sauce", [J("fish_fillet"), J("salt"), J("salt")], 10, 2),
]
# 下ごしらえの別の作り方（ファイル名, 結果, 材料, Lv, 数）
PREP_ALT = [
    ("prep_dashi_niboshi", "dashi", [J("niboshi"), J("kombu")], 3, 3),
]

# 料理：id, 日本語, 英語, ランク, Lv, 材料, 満腹度, 持ち, xp, バフ
DISHES = [
    # ---- お肉料理 ----
    ("shogayaki", "生姜焼き", "Ginger Pork", "feast", 14, [MC("porkchop"), J("ginger"), J("soy_sauce"), J("cabbage")], 12, 1.0, 14, [A(ATK, 1.5, 300), A("stamina_regen", 0.4, 300)]),
    ("kakuni", "豚の角煮", "Braised Pork Belly", "feast", 20, [MC("porkchop"), J("ginger"), J("soy_sauce"), MC("sugar")], 13, 1.2, 18, [A(HP, 4, 360), A("hp_regen", 0.3, 360)]),
    ("yakitori", "焼き鳥", "Yakitori", "normal", 8, [MC("chicken"), J("green_onion"), J("soy_sauce")], 9, 0.9, 8, [A("stamina_regen", 0.4, 240), E("speed", 120)]),
    ("gyoza", "餃子", "Gyoza", "feast", 16, [J("dough"), MC("porkchop"), J("garlic"), J("cabbage")], 11, 1.0, 15, [A("crit_chance", 0.05, 300), A(ATK, 1, 300)]),
    ("sukiyaki", "すき焼き", "Sukiyaki", "feast", 24, [MC("beef"), J("green_onion"), J("shiitake"), MC("egg")], 15, 1.2, 22, [A(HP, 6, 360), A(ATK, 1.5, 360)]),
    ("tonkatsu", "とんかつ", "Tonkatsu", "feast", 18, [MC("porkchop"), J("panko"), MC("egg"), J("cabbage")], 13, 1.1, 16, [A(ATK, 2, 300), E("absorption", 120)]),
    ("roast_chicken", "ローストチキン", "Roast Chicken", "feast", 20, [MC("chicken"), J("garlic"), J("herb"), J("butter")], 14, 1.2, 18, [A(HP, 4, 360), E("regeneration", 15)]),
    ("beef_stew", "ビーフシチュー", "Beef Stew", "feast", 26, [MC("beef"), J("drink/wine"), J("onion"), MC("carrot")], 15, 1.3, 24, [A("damage_reduction", 0.06, 360), A(HP, 4, 360)]),
    ("jingisukan", "ジンギスカン", "Genghis Khan Grill", "feast", 18, [MC("mutton"), J("cabbage"), J("onion"), J("soy_sauce")], 13, 1.1, 16, [A("max_stamina", 30, 300), A(ATK, 1, 300)]),
    ("mabo_nasu", "麻婆茄子", "Mapo Eggplant", "feast", 16, [J("eggplant"), MC("porkchop"), J("chili"), J("miso")], 12, 1.0, 15, [A("skill_damage", 0.06, 300), E("fire_resistance", 120)]),
    ("katsudon", "カツ丼", "Katsudon", "feast", 20, [RICE, MC("porkchop"), J("panko"), MC("egg")], 15, 1.2, 18, [A(ATK, 2, 360), A(HP, 2, 360)]),
    ("oyakodon", "親子丼", "Oyakodon", "feast", 16, [RICE, MC("chicken"), MC("egg"), J("onion")], 13, 1.1, 15, [A(HP, 4, 300), A("stamina_regen", 0.3, 300)]),
    ("butadon", "豚丼", "Butadon", "feast", 14, [RICE, MC("porkchop"), J("soy_sauce"), J("onion")], 13, 1.1, 14, [A("max_stamina", 20, 300), A(ATK, 1, 300)]),
    ("negishio_butadon", "ねぎ塩豚丼", "Scallion Salt Pork Bowl", "feast", 18, [RICE, MC("porkchop"), J("green_onion"), J("salt")], 13, 1.1, 16, [E("speed", 180), A("stamina_regen", 0.4, 300)]),
    # ---- 特上（上質なお肉専用） ----
    ("tokujo_rosukatsu", "特上ロースかつ", "Premium Loin Katsu", "fine", 32, [J("premium_pork"), J("panko"), MC("egg"), J("salt")], 16, 1.4, 30, [A(ATK, 3, 480), A("crit_chance", 0.08, 480)]),
    ("shimofuri_sukiyaki", "霜降りすき焼き", "Marbled Sukiyaki", "fine", 36, [J("premium_beef"), J("green_onion"), J("shiitake"), MC("egg")], 18, 1.5, 34, [A(HP, 8, 480), A(ATK, 2, 480)]),
    ("jidori_sumibiyaki", "地鶏の炭火焼き", "Charcoal-Grilled Jidori", "fine", 30, [J("premium_chicken"), J("salt"), J("green_onion"), MC("charcoal")], 15, 1.3, 28, [A("max_stamina", 40, 480), A("stamina_regen", 0.6, 480)]),
    ("lamb_chop_garlic", "ラムチョップのにんにく焼き", "Garlic Lamb Chops", "fine", 32, [J("premium_mutton"), J("garlic"), J("herb"), J("butter")], 16, 1.4, 30, [A("lifesteal", 0.05, 480), A(ATK, 2, 480)]),
    ("gokujo_oyakodon", "極上親子丼", "Supreme Oyakodon", "legend", 40, [RICE, J("premium_chicken"), J("golden_egg"), J("green_onion")], 18, 1.6, 50, [A(HP, 8, 600), A("damage_reduction", 0.08, 600), E("regeneration", 30)]),
    # ---- ご飯もの ----
    ("kuri_gohan", "栗ご飯", "Chestnut Rice", "normal", 10, [RICE, J("chestnut"), J("salt")], 9, 0.9, 10, [A("hp_regen", 0.3, 300), A(LUCK, 0.5, 300)]),
    ("takenoko_gohan", "たけのこご飯", "Bamboo Shoot Rice", "normal", 12, [RICE, J("bamboo_shoot"), J("soy_sauce"), J("dashi")], 10, 1.0, 12, [A("stamina_regen", 0.4, 300), E("speed", 120)]),
    ("matsutake_gohan", "松茸ご飯", "Matsutake Rice", "fine", 30, [RICE, J("matsutake"), J("soy_sauce"), J("dashi")], 12, 1.3, 30, [A(LUCK, 2, 480), A("job_xp_bonus", 0.1, 480)]),
    ("fukagawa_meshi", "深川めし", "Fukagawa Clam Rice", "feast", 16, [RICE, J("clam"), J("miso"), J("green_onion")], 12, 1.1, 16, [A("fishing_zone", 0.1, 300), E("water_breathing", 180)]),
    ("corn_gohan", "とうもろこしご飯", "Corn Rice", "normal", 8, [RICE, J("corn"), J("butter"), J("salt")], 9, 0.9, 8, [A("max_stamina", 20, 300)]),
    ("kombu_onigiri", "昆布おにぎり", "Kombu Onigiri", "normal", 3, [RICE, J("kombu"), J("salt")], 7, 0.8, 5, [A("stamina_regen", 0.4, 240), A(HP, 2, 240)]),
    # ---- 和食・洋食のおかず ----
    ("oden", "おでん", "Oden", "feast", 18, [J("daikon"), MC("egg"), J("kombu"), J("dashi")], 12, 1.1, 16, [A("hp_regen", 0.4, 360), E("fire_resistance", 120)]),
    ("buri_daikon", "ぶり大根", "Yellowtail and Daikon", "feast", 20, ["#c:foods/raw_fish", J("daikon"), J("soy_sauce"), J("ginger")], 12, 1.1, 18, [A("fishing_zone", 0.08, 300), A(HP, 4, 300)]),
    ("furofuki_daikon", "ふろふき大根", "Simmered Daikon with Miso", "normal", 10, [J("daikon"), J("miso"), J("kombu")], 8, 0.9, 10, [A("hp_regen", 0.3, 300)]),
    ("tonjiru", "豚汁", "Pork Miso Soup", "normal", 10, [MC("porkchop"), J("daikon"), J("green_onion"), J("miso")], 10, 1.0, 10, [A("max_stamina", 20, 300), A("hp_regen", 0.2, 300)]),
    ("wakatakeni", "若竹煮", "Bamboo Shoots with Kombu", "normal", 12, [J("bamboo_shoot"), J("kombu"), J("dashi")], 7, 0.8, 10, [E("speed", 180), A("stamina_regen", 0.3, 240)]),
    ("chawanmushi", "茶碗蒸し", "Chawanmushi", "feast", 16, [MC("egg"), J("shiitake"), J("dashi"), MC("chicken")], 9, 1.0, 14, [A("cooldown_reduction", 0.05, 300), A("hp_regen", 0.3, 300)]),
    ("dobinmushi", "土瓶蒸し", "Matsutake Dobinmushi", "fine", 32, [J("matsutake"), J("dashi"), "#c:foods/raw_fish", J("lemon")], 10, 1.2, 28, [A("skill_damage", 0.1, 480), A(LUCK, 1.5, 480)]),
    ("shiitake_butter", "しいたけのバター焼き", "Butter-Grilled Shiitake", "normal", 8, [J("shiitake"), J("butter"), J("soy_sauce")], 6, 0.8, 8, [A(MINE, 0.1, 240, "add_multiplied_base")]),
    ("yaki_matsutake", "焼き松茸", "Grilled Matsutake", "fine", 28, [J("matsutake"), J("salt"), J("lemon")], 7, 1.0, 24, [A(LUCK, 2, 480), A("fishing_treasure", 0.05, 480)]),
    ("yaki_nasu", "焼きなす", "Grilled Eggplant", "normal", 6, [J("eggplant"), J("ginger"), J("soy_sauce")], 6, 0.7, 6, [E("fire_resistance", 90)]),
    ("ratatouille", "ラタトゥイユ", "Ratatouille", "feast", 18, [J("eggplant"), J("tomato"), J("onion"), J("garlic")], 10, 1.0, 16, [A("skill_damage", 0.06, 300), A("hp_regen", 0.3, 300)]),
    ("corn_soup", "コーンスープ", "Corn Soup", "normal", 6, [J("corn"), MC("milk_bucket"), J("butter"), J("onion")], 7, 0.8, 6, [E("regeneration", 10), A("stamina_regen", 0.3, 240)]),
    ("yaki_corn", "焼きとうもろこし", "Grilled Corn", "normal", 4, [J("corn"), J("soy_sauce"), J("butter")], 7, 0.7, 5, [E("speed", 120)]),
    ("clam_chowder", "クラムチャウダー", "Clam Chowder", "feast", 16, [J("clam"), MC("milk_bucket"), MC("potato"), J("onion")], 11, 1.0, 15, [A("fishing_bite", 0.1, 300), A(HP, 4, 300)]),
    ("vongole", "ボンゴレ", "Spaghetti Vongole", "feast", 20, [J("dough"), J("clam"), J("garlic"), J("drink/wine")], 12, 1.1, 18, [A("crit_chance", 0.05, 300), A("fishing_zone", 0.06, 300)]),
    ("asari_sakamushi", "あさりの酒蒸し", "Sake-Steamed Clams", "normal", 12, [J("clam"), J("drink/sake"), J("green_onion")], 7, 0.8, 10, [E("water_breathing", 240), A(LUCK, 0.5, 240)]),
    ("peperoncino", "ペペロンチーノ", "Peperoncino", "feast", 14, [J("dough"), J("garlic"), J("chili"), J("salt")], 11, 1.0, 14, [A(ATK, 1.5, 300), A(ASPD, 0.2, 300)]),
    ("garlic_toast", "ガーリックトースト", "Garlic Toast", "normal", 5, [MC("bread"), J("garlic"), J("butter")], 7, 0.8, 6, [A(ATK, 1, 240)]),
    ("walnut_bread", "くるみパン", "Walnut Bread", "normal", 8, [J("dough"), J("walnut"), J("butter")], 8, 0.9, 8, [A("max_stamina", 15, 300), A(LUCK, 0.5, 300)]),
    ("inferno_ramen", "獄炎ラーメン", "Inferno Ramen", "fine", 35, [J("dough"), J("inferno_cap"), J("dashi"), MC("porkchop")], 14, 1.3, 34, [A(ATK, 3, 480), A("skill_damage", 0.1, 480), E("fire_resistance", 480)]),
    ("inferno_skewer", "獄炎の串焼き", "Inferno Skewers", "fine", 30, [J("inferno_cap"), MC("beef"), J("chili")], 11, 1.1, 26, [A(ATK, 2, 480), E("strength", 60), E("fire_resistance", 300)]),
    # ---- デザート ----
    ("yaki_imo", "焼き芋", "Roasted Sweet Potato", "normal", 2, [J("sweet_potato"), MC("charcoal")], 6, 0.7, 3, [A("hp_regen", 0.2, 180)]),
    ("daigaku_imo", "大学いも", "Candied Sweet Potato", "normal", 8, [J("sweet_potato"), MC("sugar"), MC("honey_bottle")], 7, 0.8, 8, [A("stamina_regen", 0.4, 240)]),
    ("sweet_potato_cake", "スイートポテト", "Sweet Potato Cake", "normal", 12, [J("sweet_potato"), J("butter"), MC("egg"), MC("sugar")], 7, 0.8, 10, [E("haste", 180), A(LUCK, 0.5, 240)]),
    ("strawberry_parfait", "いちごパフェ", "Strawberry Parfait", "feast", 16, [J("strawberry"), MC("milk_bucket"), MC("sugar"), MC("cookie")], 8, 0.9, 14, [E("speed", 240), A("cooldown_reduction", 0.05, 300)]),
    ("ichigo_daifuku", "いちご大福", "Strawberry Daifuku", "feast", 14, [J("strawberry"), RICE, J("soybean"), MC("sugar")], 7, 0.9, 12, [A("max_stamina", 20, 300), A(LUCK, 0.5, 300)]),
    ("shortcake", "ショートケーキ", "Strawberry Shortcake", "feast", 20, [J("flour"), MC("egg"), MC("milk_bucket"), J("strawberry")], 9, 1.0, 18, [A(HP, 4, 360), E("regeneration", 20)]),
    ("melon_pan", "メロンパン", "Melon Pan", "normal", 10, [J("dough"), J("muskmelon_slice"), MC("sugar"), J("butter")], 8, 0.8, 8, [A("stamina_regen", 0.4, 240)]),
    ("melon_kakigori", "メロンかき氷", "Melon Shaved Ice", "normal", 8, [MC("ice"), J("muskmelon_slice"), MC("sugar")], 5, 0.6, 6, [E("fire_resistance", 180), E("speed", 120)]),
    ("mont_blanc", "モンブラン", "Mont Blanc", "feast", 18, [J("chestnut"), MC("milk_bucket"), MC("sugar"), J("flour")], 8, 1.0, 16, [A("skill_damage", 0.05, 300), A(LUCK, 1, 300)]),
    ("kuri_kinton", "栗きんとん", "Kuri Kinton", "normal", 10, [J("chestnut"), J("sweet_potato"), MC("sugar")], 7, 0.8, 8, [A(LUCK, 1, 300)]),
    ("brownie", "ブラウニー", "Walnut Brownie", "feast", 14, [MC("cocoa_beans"), J("walnut"), J("flour"), MC("egg")], 8, 0.9, 12, [A(ATK, 1, 300), E("haste", 180)]),
    ("kurumi_yubeshi", "くるみゆべし", "Walnut Yubeshi", "normal", 10, [J("walnut"), RICE, MC("sugar"), J("soy_sauce")], 6, 0.8, 8, [A("max_stamina", 15, 300)]),
    ("ginger_cookie", "ジンジャークッキー", "Ginger Cookies", "normal", 6, [J("flour"), J("ginger"), MC("sugar"), J("butter")], 5, 0.6, 6, [E("fire_resistance", 120), A("stamina_regen", 0.3, 180)]),
    ("star_tart", "星のタルト", "Star Fruit Tart", "fine", 32, [J("star_fruit"), J("flour"), J("butter"), MC("sugar")], 9, 1.2, 28, [E("slow_falling", 300), E("jump_boost", 300, 1), A("skill_damage", 0.08, 480)]),
    ("stardust_jelly", "星くずゼリー", "Stardust Jelly", "fine", 28, [J("star_fruit"), MC("sugar"), MC("slime_ball"), MC("glowstone_dust")], 7, 1.0, 24, [E("night_vision", 480), E("slow_falling", 240), A("cooldown_reduction", 0.08, 480)]),
    # ---- 魚料理（2026/12） ----
    ("kawazakana_shioyaki", "川魚の塩焼き", "Salt-Grilled River Fish", "normal", 6, ["#jsn_craft:river_fish", J("salt"), MC("stick")], 8, 0.9, 7, [A("fishing_bite", 0.08, 240), E("speed", 120)]),
    ("aozakana_misoni", "青魚の味噌煮", "Miso-Simmered Mackerel", "feast", 14, ["#jsn_craft:sea_fish", J("miso"), J("ginger")], 11, 1.0, 14, [A(HP, 4, 300), A("fishing_zone", 0.06, 300)]),
    ("deep_acqua_pazza", "深海魚のアクアパッツァ", "Deep-Sea Acqua Pazza", "fine", 30, ["#jsn_craft:deep_fish", J("tomato"), J("garlic"), J("clam")], 14, 1.3, 28, [E("water_breathing", 480), E("night_vision", 480), A("skill_damage", 0.08, 480)]),
    ("nether_spice_grill", "ネザー魚のスパイス焼き", "Spicy Nether Fish Grill", "feast", 24, ["#jsn_craft:nether_fish", J("chili"), J("garlic")], 12, 1.1, 22, [E("fire_resistance", 300), A(ATK, 2, 300)]),
    ("end_fish_aspic", "エンド魚のゼリー寄せ", "End Fish Aspic", "fine", 30, ["#jsn_craft:end_fish", MC("slime_ball"), MC("chorus_fruit")], 10, 1.2, 26, [E("slow_falling", 300), A("cooldown_reduction", 0.08, 360)]),
    ("himono_teishoku", "干物定食", "Dried Fish Set Meal", "feast", 12, [J("himono"), RICE, J("miso"), J("dashi")], 13, 1.2, 12, [A("max_stamina", 25, 360), A("hp_regen", 0.3, 360)]),
    ("niboshi_ramen", "煮干しラーメン", "Niboshi Ramen", "feast", 20, [J("dough"), J("niboshi"), J("soy_sauce"), J("green_onion")], 13, 1.2, 18, [A("max_stamina", 30, 360), A("fishing_zone", 0.06, 360)]),
    ("miso_ramen", "味噌ラーメン", "Miso Ramen", "feast", 20, [J("dough"), J("miso"), J("dashi"), J("corn")], 13, 1.2, 18, [A(HP, 4, 360), A("stamina_regen", 0.5, 360)]),
    ("gyosho_fried_rice", "魚醤チャーハン", "Fish Sauce Fried Rice", "normal", 12, [RICE, J("fish_sauce"), MC("egg"), J("green_onion")], 11, 1.0, 12, [A(ATK, 1, 300), A("crit_chance", 0.03, 300)]),
    ("fish_jar", "魚の瓶詰", "Jarred Fish", "normal", 8, ["#c:foods/raw_fish", MC("glass_bottle"), J("salt"), J("fish_sauce")], 10, 1.0, 8, [A("hp_regen", 0.3, 600)]),
    ("deep_fish_jar", "深海魚の瓶詰", "Jarred Deep-Sea Fish", "feast", 22, ["#jsn_craft:deep_fish", MC("glass_bottle"), J("salt"), J("fish_sauce")], 11, 1.1, 20, [E("water_breathing", 600), A("hp_regen", 0.3, 600)]),
]

# お酒・飲み物：id, 日本語, 英語, ランク, Lv, 材料, 満腹度, 持ち, xp, バフ, どこで（brew 醸造樽 / cook 調理台）, 度数（0 はノンアル）, 数, 時間
DRINKS = [
    ("imo_shochu", "芋焼酎", "Sweet Potato Shochu", "feast", 20, [J("sweet_potato"), J("sweet_potato"), J("koji"), MC("water_bucket")], 1, 0.3, 22,
     [A("max_stamina", 40, 360), A("hp_regen", 0.3, 360)], "brew", 3, 3, 12000),
    ("bourbon", "バーボン", "Bourbon", "fine", 32, [J("corn"), J("corn"), J("malt"), MC("oak_log")], 1, 0.3, 40,
     [A(ATK, 2, 360), A("crit_chance", 0.06, 360)], "brew", 4, 3, 24000),
    ("strawberry_liqueur", "いちごのお酒", "Strawberry Liqueur", "feast", 18, [J("strawberry"), J("strawberry"), MC("sugar"), J("drink/shochu")], 2, 0.4, 20,
     [A(LUCK, 1, 360), E("speed", 240)], "brew", 2, 3, 12000),
    ("melon_liqueur", "メロンリキュール", "Melon Liqueur", "feast", 22, [J("muskmelon_slice"), J("muskmelon_slice"), MC("sugar"), J("drink/shochu")], 2, 0.4, 22,
     [A("stamina_regen", 0.5, 360), A("cooldown_reduction", 0.05, 360)], "brew", 2, 3, 12000),
    ("kuri_shochu", "栗焼酎", "Chestnut Shochu", "feast", 24, [J("chestnut"), J("chestnut"), J("koji"), MC("water_bucket")], 1, 0.3, 24,
     [A(LUCK, 1.5, 360), A("job_xp_bonus", 0.05, 360)], "brew", 3, 3, 12000),
    ("inferno_sake", "獄炎酒", "Inferno Sake", "fine", 38, [J("inferno_cap"), J("inferno_cap"), J("drink/sake"), MC("blaze_powder")], 1, 0.4, 44,
     [A(ATK, 3, 480), A("skill_damage", 0.1, 480), E("fire_resistance", 480)], "brew", 4, 3, 24000),
    ("star_champagne", "星のシャンパン", "Star Champagne", "legend", 40, [J("star_fruit"), J("star_fruit"), MC("sugar"), J("drink/wine")], 2, 0.6, 60,
     [E("slow_falling", 480), A(LUCK, 2, 600), A("cooldown_reduction", 0.1, 600)], "brew", 2, 3, 24000),
    ("ginger_ale", "ジンジャーエール", "Ginger Ale", "normal", 6, [J("ginger"), MC("sugar"), J("drink/soda_water"), J("lemon")], 2, 0.3, 6,
     [E("speed", 180), A("stamina_regen", 0.3, 180)], "cook", 0, 2, 60),
    ("melon_soda", "メロンソーダ", "Melon Soda", "normal", 6, [J("muskmelon_slice"), J("drink/soda_water"), MC("sugar")], 2, 0.3, 6,
     [E("jump_boost", 180), A("stamina_regen", 0.3, 180)], "cook", 0, 2, 60),
]


def write():
    rec = os.path.join(R, "data/jsn_craft/jsn_cooking")
    brew = os.path.join(R, "data/jsn_craft/jsn_brewing")
    ours = {d[0] for d in DISHES} | {"drink_" + d[0] for d in DRINKS}
    files = glob.glob(os.path.join(rec, "*.json")) + glob.glob(os.path.join(brew, "*.json"))
    start = max([json.load(open(f)).get("no", 0) for f in files if os.path.basename(f)[:-5] not in ours] + [0]) + 1
    lang = {"ja_jp": {}, "en_us": {}}
    for id_, jn, en, ing, lv, cnt in PREPS:
        json.dump({"result": J(id_), "count": cnt, "ingredients": ing, "level": lv, "time": 40, "xp": 2},
                  open(os.path.join(rec, "prep_" + id_ + ".json"), "w"), indent=2)
        lang["ja_jp"]["item.jsn_craft." + id_] = jn; lang["en_us"]["item.jsn_craft." + id_] = en
    for (fname, res, ing, lv, cnt) in PREP_ALT:
        json.dump({"result": J(res), "count": cnt, "ingredients": ing, "level": lv, "time": 60, "xp": 2},
                  open(os.path.join(rec, fname + ".json"), "w"), indent=2)
    for no, (id_, jn, en, rank, lv, ing, n, s, xp, buffs) in enumerate(DISHES, start):
        assert len(ing) <= 4, id_
        json.dump({"result": J("dish/" + id_), "ingredients": ing, "level": lv, "time": 120 + lv * 3, "xp": xp,
                   "nutrition": n, "saturation": s, "buffs": buffs, "rank": rank, "no": no},
                  open(os.path.join(rec, id_ + ".json"), "w"), indent=2, ensure_ascii=False)
        lang["ja_jp"]["item.jsn_craft.dish." + id_] = jn; lang["en_us"]["item.jsn_craft.dish." + id_] = en
    no = start + len(DISHES)
    for (id_, jn, en, rank, lv, ing, n, s, xp, buffs, where, alc, cnt, time) in DRINKS:
        assert len(ing) <= 4, id_
        d = {"result": J("drink/" + id_), "count": cnt, "ingredients": ing, "level": lv, "time": time, "xp": xp,
             "nutrition": n, "saturation": s, "buffs": buffs, "rank": rank, "no": no}
        if alc: d["alcohol"] = alc
        json.dump(d, open(os.path.join(brew if where == "brew" else rec, "drink_" + id_ + ".json"), "w"), indent=2, ensure_ascii=False)
        lang["ja_jp"]["item.jsn_craft.drink." + id_] = jn; lang["en_us"]["item.jsn_craft.drink." + id_] = en
        no += 1
    for code, vals in lang.items():
        p = os.path.join(R, f"assets/jsn_craft/lang/{code}.json")
        d = json.load(open(p)); d.update(vals)
        json.dump(d, open(p, "w"), indent=2, ensure_ascii=False)
    print("dishes:", ", ".join('"' + d[0] + '"' for d in DISHES))


if __name__ == "__main__":
    write()
