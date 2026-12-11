"""月のディメンション・地形・バイオームのデータ"""
import json, os
D = "/home/claude/jsn-craft/src/main/resources/data/jsn_craft"
def w(path, obj):
    path = f"{D}/{path}"
    os.makedirs(os.path.dirname(path), exist_ok=True)
    json.dump(obj, open(path, "w", encoding="utf-8"), indent=2, ensure_ascii=False)

w("dimension_type/moon.json", {
    "ultrawarm": False, "natural": False, "coordinate_scale": 1.0,
    "has_skylight": True, "has_ceiling": False, "ambient_light": 0.0,
    "fixed_time": 6000,
    "monster_spawn_light_level": {"type": "minecraft:uniform", "min_inclusive": 0, "max_inclusive": 7},
    "monster_spawn_block_light_limit": 0,
    "piglin_safe": False, "bed_works": False, "respawn_anchor_works": False, "has_raids": False,
    "logical_height": 384, "min_y": -64, "height": 384,
    "infiniburn": "#minecraft:infiniburn_overworld", "effects": "jsn_craft:moon"})

# ノイズ：丘（256ブロックくらいのうねり）・海（大きなまだら）・岩肌（小さなでこぼこ）
w("worldgen/noise/moon_hills.json", {"firstOctave": -8, "amplitudes": [1.0, 1.0, 0.5, 0.25]})
w("worldgen/noise/moon_mare.json", {"firstOctave": -10, "amplitudes": [1.0, 0.5]})
w("worldgen/noise/moon_rough.json", {"firstOctave": -4, "amplitudes": [1.0, 0.5]})

def noise(n, y=0.0): return {"type": "minecraft:noise", "noise": f"jsn_craft:{n}", "xz_scale": 1.0, "y_scale": y}
mare01 = {"type": "minecraft:clamp", "input": noise("moon_mare"), "min": 0.0, "max": 1.0}
# 高さ：y=90あたりが地面。丘で±25、海は低く平らに、小さなでこぼこ少し
final = {"type": "minecraft:interpolated", "argument": {"type": "minecraft:add",
    "argument1": {"type": "minecraft:y_clamped_gradient", "from_y": 40, "to_y": 140, "from_value": 1.0, "to_value": -1.0},
    "argument2": {"type": "minecraft:add",
        "argument1": {"type": "minecraft:mul",
            "argument1": {"type": "minecraft:mul", "argument1": noise("moon_hills"), "argument2": 0.5},
            "argument2": {"type": "minecraft:add", "argument1": 1.0, "argument2": {"type": "minecraft:mul", "argument1": mare01, "argument2": -0.8}}},
        "argument2": {"type": "minecraft:add",
            "argument1": {"type": "minecraft:mul", "argument1": mare01, "argument2": -0.35},
            "argument2": {"type": "minecraft:mul", "argument1": noise("moon_rough", 1.0), "argument2": 0.06}}}}}

def block(n): return {"type": "minecraft:block", "result_state": {"Name": n}}
def depth(off): return {"type": "minecraft:stone_depth", "offset": off, "add_surface_depth": False, "secondary_depth_range": 0, "surface_type": "floor"}
surface = {"type": "minecraft:sequence", "sequence": [
    {"type": "minecraft:condition", "if_true": {"type": "minecraft:vertical_gradient", "random_name": "jsn_craft:moon_bedrock",
        "true_at_and_below": {"above_bottom": 0}, "false_at_and_above": {"above_bottom": 5}}, "then_run": block("minecraft:bedrock")},
    {"type": "minecraft:condition", "if_true": {"type": "minecraft:biome", "biome_is": ["jsn_craft:moon_mare"]},
        "then_run": {"type": "minecraft:sequence", "sequence": [
            {"type": "minecraft:condition", "if_true": depth(2), "then_run": block("jsn_craft:moon_dark_regolith")},
            {"type": "minecraft:condition", "if_true": depth(12), "then_run": block("jsn_craft:moon_basalt")}]}},
    {"type": "minecraft:condition", "if_true": depth(2), "then_run": block("jsn_craft:moon_regolith")}]}

w("worldgen/noise_settings/moon.json", {
    "sea_level": -64, "disable_mob_generation": True, "aquifers_enabled": False, "ore_veins_enabled": False,
    "legacy_random_source": False,
    "default_block": {"Name": "jsn_craft:moon_rock"}, "default_fluid": {"Name": "minecraft:air"},
    "noise": {"min_y": -64, "height": 384, "size_horizontal": 1, "size_vertical": 2},
    "noise_router": {"barrier": 0.0, "fluid_level_floodedness": 0.0, "fluid_level_spread": 0.0, "lava": 0.0,
        "temperature": noise("moon_mare"), "vegetation": 0.0, "continents": 0.0, "erosion": 0.0, "depth": 0.0, "ridges": 0.0,
        "initial_density_without_jaggedness": 0.0, "final_density": final,
        "vein_toggle": 0.0, "vein_ridged": 0.0, "vein_gap": 0.0},
    "spawn_target": [], "surface_rule": surface})

full = [-1.0, 1.0]
def params(t): return {"temperature": t, "humidity": full, "continentalness": full, "erosion": full, "weirdness": full, "depth": 0.0, "offset": 0.0}
w("dimension/moon.json", {"type": "jsn_craft:moon", "generator": {"type": "minecraft:noise", "settings": "jsn_craft:moon",
    "biome_source": {"type": "minecraft:multi_noise", "biomes": [
        {"biome": "jsn_craft:moon_highlands", "parameters": params([-1.0, 0.1])},
        {"biome": "jsn_craft:moon_mare", "parameters": params([0.1, 1.0])}]}}})

w("worldgen/configured_feature/crater.json", {"type": "jsn_craft:crater", "config": {}})
def placed(chance): return {"feature": "jsn_craft:crater", "placement": [
    {"type": "minecraft:rarity_filter", "chance": chance}, {"type": "minecraft:in_square"},
    {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"}, {"type": "minecraft:biome"}]}
w("worldgen/placed_feature/crater.json", placed(4))
w("worldgen/placed_feature/crater_mare.json", placed(9))

def biome(feats):
    steps = [[] for _ in range(11)]
    steps[2] = feats   # local_modifications
    return {"has_precipitation": False, "temperature": 0.5, "downfall": 0.0,
        "effects": {"fog_color": 0, "sky_color": 0, "water_color": 4159204, "water_fog_color": 329011},
        "spawners": {}, "spawn_costs": {}, "carvers": {}, "features": steps}
w("worldgen/biome/moon_highlands.json", biome(["jsn_craft:crater"]))
w("worldgen/biome/moon_mare.json", biome(["jsn_craft:crater_mare"]))
print("ok")
