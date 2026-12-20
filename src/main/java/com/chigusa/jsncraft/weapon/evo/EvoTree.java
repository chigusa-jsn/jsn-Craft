package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.magic.MageSpells.Elem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 刀の分岐ツリー（7段階・最終12本）。
 * 1 石刀 → 2 野太刀（剛）／小太刀（迅）→ 3 属性か無 → 4 … → 5 エンドで目覚める・極める → 6 → 7。
 * 進化に要るもの：ひとつ前の刀 ＋ その段階の鉱石 ＋ 属性の素材（無はいらない）。
 */
public final class EvoTree {

    public enum Kind { START, BASE, ELEM, MU, KIWAMI }

    public record Need(String item, int count) {
        public Item resolve() {
            ResourceLocation id = ResourceLocation.tryParse(item);
            return id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        }
    }

    public record Node(String id, String name, int tier, String parent, Elem elem, boolean gou, Kind kind, List<Need> needs) {
        public int damage() {
            int d = new int[]{0, 5, 6, 7, 8, 9, 10, 11}[tier];
            if (gou) d += 1;
            if (kind == Kind.MU && tier >= 5) d -= 1;
            if (kind == Kind.KIWAMI) d += 1;
            return d;
        }

        public float speed() {
            float s = 1.9F + 0.02F * (tier - 1);
            if (tier >= 2) s += gou ? -0.2F : 0.25F;
            return s;
        }

        /** 会心の出やすさ（迅と極） */
        public double crit() {
            double c = 0;
            if (tier >= 2 && !gou) c += 0.04 + 0.01 * tier;
            if (kind == Kind.KIWAMI) c += 0.06;
            return c;
        }

        public double skill() {
            return 0.03 * tier + (kind == Kind.KIWAMI ? 0.03 : 0);
        }

        public int uses() {
            return new int[]{0, 200, 500, 1600, 2100, 2400, 2800, 3400}[tier];
        }

        public Rarity rarity() {
            return tier <= 2 ? Rarity.COMMON : tier == 3 ? Rarity.UNCOMMON : tier <= 5 ? Rarity.RARE : Rarity.EPIC;
        }

        public String style() {
            return tier < 2 ? "" : gou ? "剛" : "迅";
        }
    }

    /** その段階の鉱石 */
    public static Need ore(int tier) {
        return switch (tier) {
            case 2 -> new Need("minecraft:iron_ingot", 3);
            case 3 -> new Need("minecraft:diamond", 2);
            case 4 -> new Need("minecraft:netherite_ingot", 1);
            case 5 -> new Need("minecraft:shulker_shell", 2);   // エンドの新素材ができるまでの代わり
            case 6 -> new Need("jsn_craft:moon_silver_ingot", 2);
            case 7 -> new Need("jsn_craft:star_silver_ingot", 2);
            default -> null;
        };
    }

    public static final Map<String, Node> NODES = new LinkedHashMap<>();
    public static final String START = "stone_katana";

    private static void n(String id, String name, int tier, String parent, Elem e, boolean gou, Kind k, Need... extra) {
        List<Need> needs = new ArrayList<>();
        Need o = ore(tier);
        if (o != null) needs.add(o);
        needs.addAll(List.of(extra));
        NODES.put(id, new Node(id, name, tier, parent, e, gou, k, needs));
    }

    private static Need m(String item, int count) {
        return new Need(item.contains(":") ? item : "minecraft:" + item, count);
    }

    static {
        NODES.put(START, new Node(START, "石刀", 1, null, Elem.NONE, true, Kind.START, List.of()));
        n("katana_g2", "野太刀", 2, "stone_katana", Elem.NONE, true, Kind.BASE, m("iron_block", 1));
        n("katana_j2", "小太刀", 2, "stone_katana", Elem.NONE, false, Kind.BASE, m("feather", 5));

        n("katana_g3_fire", "緋金", 3, "katana_g2", Elem.FIRE, true, Kind.ELEM, m("magma_block", 5), m("charcoal", 5));
        n("katana_g3_mu", "金剛", 3, "katana_g2", Elem.NONE, true, Kind.MU, m("iron_ingot", 5));
        n("katana_j3_water", "水鏡", 3, "katana_j2", Elem.WATER, false, Kind.ELEM, m("prismarine_shard", 5), m("kelp", 5));
        n("katana_j3_mu", "一閃", 3, "katana_j2", Elem.NONE, false, Kind.MU, m("string", 5));

        n("katana_g4_fire", "紅蓮", 4, "katana_g3_fire", Elem.FIRE, true, Kind.ELEM, m("blaze_powder", 5), m("magma_block", 3));
        n("katana_g4_earth", "岩砕", 4, "katana_g3_mu", Elem.EARTH, true, Kind.ELEM, m("amethyst_shard", 5), m("dripstone_block", 5));
        n("katana_g4_mu", "剛鉄丸", 4, "katana_g3_mu", Elem.NONE, true, Kind.MU, m("iron_block", 2));
        n("katana_j4_water", "流水", 4, "katana_j3_water", Elem.WATER, false, Kind.ELEM, m("prismarine_crystals", 5), m("prismarine_shard", 5));
        n("katana_j4_wind", "颯", 4, "katana_j3_mu", Elem.WIND, false, Kind.ELEM, m("feather", 5), m("phantom_membrane", 3));
        n("katana_j4_mu", "無明", 4, "katana_j3_mu", Elem.NONE, false, Kind.MU, m("ender_pearl", 3));

        // 5 エンド：目覚める・極める
        n("katana_g5_fire", "焔", 5, "katana_g4_fire", Elem.FIRE, true, Kind.ELEM, m("magma_cream", 5), m("jsnboss:crimson_shard", 3));
        n("katana_g5_light", "曙光", 5, "katana_g4_fire", Elem.LIGHT, true, Kind.ELEM, m("glowstone_dust", 5), m("jsnboss:foxfire_shard", 3));
        n("katana_g5_earth", "地裂", 5, "katana_g4_earth", Elem.EARTH, true, Kind.ELEM, m("obsidian", 5), m("jsnboss:boulder_shard", 3));
        n("katana_g5_dark", "夜叉", 5, "katana_g4_earth", Elem.DARK, true, Kind.ELEM, m("crying_obsidian", 5), m("jsnboss:abyss_shard", 3));
        n("katana_g5_mu", "古刀", 5, "katana_g4_mu", Elem.NONE, true, Kind.MU, m("jsnboss:spore_shard", 3));
        n("katana_g5_kiwami", "破軍", 5, "katana_g4_mu", Elem.NONE, true, Kind.KIWAMI, m("jsnboss:mecha_shard", 3), m("iron_block", 3));
        n("katana_j5_water", "村雨", 5, "katana_j4_water", Elem.WATER, false, Kind.ELEM, m("nautilus_shell", 3), m("jsnboss:tidal_shard", 3));
        n("katana_j5_ice", "霜月", 5, "katana_j4_water", Elem.ICE, false, Kind.ELEM, m("snow_block", 5), m("jsnboss:frostbloom_shard", 3));
        n("katana_j5_wind", "疾風", 5, "katana_j4_wind", Elem.WIND, false, Kind.ELEM, m("breeze_rod", 3), m("jsnboss:nightwing_shard", 3));
        n("katana_j5_thunder", "雷切", 5, "katana_j4_wind", Elem.THUNDER, false, Kind.ELEM, m("lightning_rod", 3), m("jsnboss:void_shard", 3));
        n("katana_j5_mu", "白刃", 5, "katana_j4_mu", Elem.NONE, false, Kind.MU, m("jsnboss:venom_shard", 3));
        n("katana_j5_kiwami", "無想", 5, "katana_j4_mu", Elem.NONE, false, Kind.KIWAMI, m("jsnboss:shadow_blade_shard", 3), m("ender_pearl", 3));

        // 6 月銀
        n("katana_g6_fire", "紅焔丸", 6, "katana_g5_fire", Elem.FIRE, true, Kind.ELEM, m("jsn_craft:fire_ward_stone", 3), m("magma_cream", 5), m("jsnboss:crimson_shard", 5));
        n("katana_g6_light", "白夜", 6, "katana_g5_light", Elem.LIGHT, true, Kind.ELEM, m("jsn_craft:moonlight_drop", 3), m("glowstone", 5), m("jsnboss:foxfire_shard", 5));
        n("katana_g6_earth", "爆砕刃", 6, "katana_g5_earth", Elem.EARTH, true, Kind.ELEM, m("jsn_craft:blast_ward_stone", 3), m("obsidian", 5), m("jsnboss:boulder_shard", 5));
        n("katana_g6_dark", "宵闇", 6, "katana_g5_dark", Elem.DARK, true, Kind.ELEM, m("crying_obsidian", 5), m("echo_shard", 2), m("jsnboss:abyss_shard", 5));
        n("katana_g6_mu", "飛龍刀", 6, "katana_g5_mu", Elem.NONE, true, Kind.MU, m("jsnboss:spore_shard", 5), m("iron_block", 3));
        n("katana_g6_kiwami", "覇王", 6, "katana_g5_kiwami", Elem.NONE, true, Kind.KIWAMI, m("jsnboss:mecha_shard", 5), m("netherite_scrap", 2), m("iron_block", 3));
        n("katana_j6_water", "蒼波", 6, "katana_j5_water", Elem.WATER, false, Kind.ELEM, m("heart_of_the_sea", 1), m("nautilus_shell", 3), m("jsnboss:tidal_shard", 5));
        n("katana_j6_ice", "氷華", 6, "katana_j5_ice", Elem.ICE, false, Kind.ELEM, m("blue_ice", 3), m("snow_block", 5), m("jsnboss:frostbloom_shard", 5));
        n("katana_j6_wind", "天嵐", 6, "katana_j5_wind", Elem.WIND, false, Kind.ELEM, m("breeze_rod", 5), m("phantom_membrane", 5), m("jsnboss:nightwing_shard", 5));
        n("katana_j6_thunder", "鳴神", 6, "katana_j5_thunder", Elem.THUNDER, false, Kind.ELEM, m("lightning_rod", 5), m("copper_block", 3), m("jsnboss:void_shard", 5));
        n("katana_j6_mu", "朧", 6, "katana_j5_mu", Elem.NONE, false, Kind.MU, m("jsnboss:venom_shard", 5), m("ender_pearl", 3));
        n("katana_j6_kiwami", "無我", 6, "katana_j5_kiwami", Elem.NONE, false, Kind.KIWAMI, m("jsnboss:shadow_blade_shard", 5), m("ender_pearl", 5), m("phantom_membrane", 3));

        // 7 星銀（最終）
        n("katana_g7_fire", "不知火", 7, "katana_g6_fire", Elem.FIRE, true, Kind.ELEM, m("jsnboss:crimson_core", 1), m("jsn_craft:fire_ward_stone", 5), m("jsnboss:crimson_shard", 5));
        n("katana_g7_light", "天照", 7, "katana_g6_light", Elem.LIGHT, true, Kind.ELEM, m("jsnboss:foxfire_core", 1), m("jsn_craft:moonlight_drop", 5), m("jsnboss:foxfire_shard", 5));
        n("katana_g7_earth", "流星", 7, "katana_g6_earth", Elem.EARTH, true, Kind.ELEM, m("jsnboss:boulder_core", 1), m("jsn_craft:blast_ward_stone", 5), m("jsnboss:boulder_shard", 5));
        n("katana_g7_dark", "月喰", 7, "katana_g6_dark", Elem.DARK, true, Kind.ELEM, m("jsnboss:abyss_core", 1), m("echo_shard", 3), m("jsnboss:abyss_shard", 5));
        n("katana_g7_mu", "古龍刀", 7, "katana_g6_mu", Elem.NONE, true, Kind.MU, m("jsnboss:spore_core", 1), m("jsnboss:spore_shard", 5));
        n("katana_g7_kiwami", "天覇", 7, "katana_g6_kiwami", Elem.NONE, true, Kind.KIWAMI, m("jsnboss:mecha_core", 1), m("jsnboss:mecha_shard", 5), m("jsnboss:fallen_shard", 3));
        n("katana_j7_water", "水龍", 7, "katana_j6_water", Elem.WATER, false, Kind.ELEM, m("jsnboss:tidal_core", 1), m("heart_of_the_sea", 1), m("jsnboss:tidal_shard", 5));
        n("katana_j7_ice", "絶氷", 7, "katana_j6_ice", Elem.ICE, false, Kind.ELEM, m("jsnboss:frostbloom_core", 1), m("blue_ice", 5), m("jsnboss:frostbloom_shard", 5));
        n("katana_j7_wind", "天津風", 7, "katana_j6_wind", Elem.WIND, false, Kind.ELEM, m("jsnboss:nightwing_core", 1), m("breeze_rod", 5), m("jsnboss:nightwing_shard", 5));
        n("katana_j7_thunder", "武御雷", 7, "katana_j6_thunder", Elem.THUNDER, false, Kind.ELEM, m("jsnboss:void_core", 1), m("lightning_rod", 5), m("jsnboss:void_shard", 5));
        n("katana_j7_mu", "星影", 7, "katana_j6_mu", Elem.NONE, false, Kind.MU, m("jsnboss:venom_core", 1), m("jsnboss:venom_shard", 5));
        n("katana_j7_kiwami", "明鏡止水", 7, "katana_j6_kiwami", Elem.NONE, false, Kind.KIWAMI, m("jsnboss:shadow_blade_core", 1), m("jsnboss:shadow_blade_shard", 5), m("jsnboss:fallen_shard", 3));
    }

    /** 前の刀（鉄の刀〜星銀の刀）の、新しいツリーでの段階。乗り換えは無料 */
    private static final Map<String, Integer> OLD = Map.of(
            "jsn_craft:iron_katana", 2, "jsn_craft:diamond_katana", 3, "jsn_craft:netherite_katana", 4,
            "jsn_craft:moon_silver_katana", 6, "jsn_craft:star_silver_katana", 7);

    /** 進化台に置いた刀から選べる先。migrate=true なら前の刀からの乗り換え（無料） */
    public record Choices(List<Node> list, boolean migrate) {}

    public static Choices choices(ItemStack stack) {
        if (stack.isEmpty()) return new Choices(List.of(), false);
        String key = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        Integer oldTier = OLD.get(key);
        if (oldTier != null) {
            List<Node> out = new ArrayList<>();
            for (Node n : NODES.values()) if (n.tier() == oldTier) out.add(n);
            return new Choices(out, true);
        }
        String id = key.startsWith("jsn_craft:") ? key.substring(10) : null;
        if (id == null || !NODES.containsKey(id)) return new Choices(List.of(), false);
        List<Node> out = new ArrayList<>();
        for (Node n : NODES.values()) if (id.equals(n.parent())) out.add(n);
        return new Choices(out, false);
    }

    public static Node node(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return id.getNamespace().equals("jsn_craft") ? NODES.get(id.getPath()) : null;
    }

    private EvoTree() {}
}
