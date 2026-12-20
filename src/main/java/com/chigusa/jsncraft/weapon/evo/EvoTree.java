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
 * 武器の分岐ツリー。刀・大盾・騎士剣は7段階・最終12本、三叉槍は3段目からの短いツリー（最終5本）。
 * 1 石刀 → 2 野太刀（剛）／小太刀（迅）→ 3 属性か無 → 4 … → 5 エンドで目覚める・極める → 6 → 7。
 * 進化に要るもの：ひとつ前の刀 ＋ その段階の鉱石 ＋ 属性の素材（無はいらない）。
 */
public final class EvoTree {

    public enum Kind { START, BASE, ELEM, MU, KIWAMI }

    /** 武器の種類。start はツリーのはじまり（今ある武器） */
    public enum W {
        KATANA("刀", "stone_katana"), SHIELD("大盾", "wood_tower_shield"), SWORD("騎士剣", "stone_job_sword"), TRIDENT("三叉槍", "sea_trident");
        public final String label, start;
        W(String label, String start) { this.label = label; this.start = start; }
    }

    public record Need(String item, int count) {
        public Item resolve() {
            ResourceLocation id = ResourceLocation.tryParse(item);
            return id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        }
    }

    public record Node(W w, String id, String name, int tier, String parent, Elem elem, boolean gou, Kind kind, List<Need> needs) {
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
            if (kind != Kind.START && !gou) c += 0.04 + 0.01 * tier;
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
            if (kind == Kind.START) return "";
            if (w == W.SHIELD) return gou ? "堅" : "反";
            return gou ? "剛" : "迅";
        }
    }

    /** その段階の鉱石 */
    public static Need ore(int tier) {
        return switch (tier) {
            case 2 -> new Need("minecraft:iron_ingot", 5);
            case 3 -> new Need("minecraft:diamond", 5);
            case 4 -> new Need("minecraft:netherite_ingot", 3);
            case 5 -> new Need("minecraft:shulker_shell", 4);   // エンドの新素材ができるまでの代わり
            case 6 -> new Need("jsn_craft:moon_silver_ingot", 3);
            case 7 -> new Need("jsn_craft:star_silver_ingot", 2);
            default -> null;
        };
    }

    public static final Map<String, Node> NODES = new LinkedHashMap<>();
    public static final String START = "stone_katana";

    private static W cur = W.KATANA;

    private static void n(String id, String name, int tier, String parent, Elem e, boolean gou, Kind k, Need... extra) {
        List<Need> needs = new ArrayList<>();
        Need o = ore(tier);
        if (o != null) needs.add(o);
        needs.addAll(List.of(extra));
        NODES.put(id, new Node(cur, id, name, tier, parent, e, gou, k, needs));
    }

    private static Need m(String item, int count) {
        return new Need(item.contains(":") ? item : "minecraft:" + item, count);
    }

    static {
        NODES.put(START, new Node(W.KATANA, START, "石刀", 1, null, Elem.NONE, true, Kind.START, List.of()));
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

    // ---------------- 大盾・騎士剣：刀と同じ形のツリー ----------------

    /** 刀のツリーの並び（katana_ を取ったもの）の順の名前 */
    private static final String[] SUFFIX = {
            "g2", "j2", "g3_fire", "g3_mu", "j3_water", "j3_mu", "g4_fire", "g4_earth", "g4_mu", "j4_water", "j4_wind", "j4_mu",
            "g5_fire", "g5_light", "g5_earth", "g5_dark", "g5_mu", "g5_kiwami", "j5_water", "j5_ice", "j5_wind", "j5_thunder", "j5_mu", "j5_kiwami",
            "g6_fire", "g6_light", "g6_earth", "g6_dark", "g6_mu", "g6_kiwami", "j6_water", "j6_ice", "j6_wind", "j6_thunder", "j6_mu", "j6_kiwami",
            "g7_fire", "g7_light", "g7_earth", "g7_dark", "g7_mu", "g7_kiwami", "j7_water", "j7_ice", "j7_wind", "j7_thunder", "j7_mu", "j7_kiwami"};

    private static final String[] SHIELD_NAMES = {
            "鉄壁", "刃返し", "炎陣", "岩城", "水鏡盾", "迎撃", "紅蓮壁", "不動", "鋼城", "渦潮", "旋風盾", "返し刃",
            "火焔城", "陽光盾", "金剛壁", "黒曜壁", "古城壁", "鬼瓦", "激流", "氷壁", "風車", "雷鼓", "円盾", "反天",
            "炎帝の盾", "日輪", "山岳", "冥府門", "鉄の門", "金城鉄壁", "海門", "霜華盾", "嵐壁", "鳴雷盾", "鏡面", "逆鱗",
            "迦楼羅", "八咫鏡", "須弥山", "常闇", "天守", "難攻不落", "綿津見", "氷輪", "風神", "雷神", "八方睨み", "天邪鬼"};

    private static final String[] SWORD_NAMES = {
            "両手剣", "細剣", "焔剣", "鋼剣", "水剣", "銀剣", "紅炎剣", "地竜剣", "重鋼剣", "流水剣", "風刃剣", "白銀剣",
            "炎帝剣", "光輝剣", "大地剣", "魔剣", "古剣", "覇剣", "激流剣", "氷剣", "疾風剣", "雷光剣", "名もなき剣", "閃剣",
            "灼熱剣", "聖剣", "巌剣", "冥剣", "勇者の剣", "王者の剣", "海王剣", "氷華剣", "天空剣", "轟雷剣", "騎士王の剣", "天剣",
            "レーヴァテイン", "エクスカリバー", "グラム", "ダインスレイフ", "デュランダル", "アロンダイト",
            "フラガラッハ", "アイスブランド", "ティルフィング", "カラドボルグ", "ジョワユーズ", "クラウ・ソラス"};

    /** 刀のツリーを写して、ほかの武器のツリーを作る。swap は素材を差しかえるところ（suffix → 素材） */
    private static void copyTree(W w, String prefix, String startName, String[] names, Map<String, List<Need>> swap) {
        NODES.put(w.start, new Node(w, w.start, startName, 1, null, Elem.NONE, true, Kind.START, List.of()));
        for (int i = 0; i < SUFFIX.length; i++) {
            Node k = NODES.get("katana_" + SUFFIX[i]);
            String parent = k.parent().equals(START) ? w.start : prefix + k.parent().substring(7);
            List<Need> needs = k.needs();
            List<Need> s = swap.get(SUFFIX[i]);
            if (s != null) {
                needs = new ArrayList<>();
                needs.add(ore(k.tier()));
                needs.addAll(s);
            }
            NODES.put(prefix + SUFFIX[i], new Node(w, prefix + SUFFIX[i], names[i], k.tier(), parent, k.elem(), k.gou(), k.kind(), needs));
        }
    }

    static {
        copyTree(W.SHIELD, "tshield_", "木の大盾", SHIELD_NAMES, Map.of(
                "j2", List.of(m("copper_ingot", 8)),
                "g3_mu", List.of(m("stone_bricks", 16)),
                "j3_mu", List.of(m("arrow", 16)),
                "j4_mu", List.of(m("cactus", 8))));
        copyTree(W.SWORD, "ksword_", "石の騎士剣", SWORD_NAMES, Map.of(
                "j2", List.of(m("gold_ingot", 5)),
                "j3_mu", List.of(m("quartz", 8))));

        // ---------------- 三叉槍：海神の三叉槍（3段目）から ----------------
        cur = W.TRIDENT;
        NODES.put(W.TRIDENT.start, new Node(W.TRIDENT, W.TRIDENT.start, "海神の三叉槍", 3, null, Elem.WATER, true, Kind.START, List.of()));
        n("trident_g4", "怒涛", 4, "sea_trident", Elem.WATER, true, Kind.BASE, m("prismarine_crystals", 8), m("heart_of_the_sea", 1));
        n("trident_j4", "潮騒", 4, "sea_trident", Elem.WATER, false, Kind.BASE, m("prismarine_shard", 8), m("nautilus_shell", 2));
        n("trident_g5_water", "大渦", 5, "trident_g4", Elem.WATER, true, Kind.ELEM, m("nautilus_shell", 3), m("jsnboss:tidal_shard", 3));
        n("trident_g5_thunder", "雷鳴槍", 5, "trident_g4", Elem.THUNDER, true, Kind.ELEM, m("lightning_rod", 3), m("jsnboss:void_shard", 3));
        n("trident_j5_ice", "氷河", 5, "trident_j4", Elem.ICE, false, Kind.ELEM, m("snow_block", 5), m("jsnboss:frostbloom_shard", 3));
        n("trident_j5_mu", "凪", 5, "trident_j4", Elem.NONE, false, Kind.MU, m("jsnboss:venom_shard", 3));
        n("trident_g6_water", "海嘯", 6, "trident_g5_water", Elem.WATER, true, Kind.ELEM, m("heart_of_the_sea", 1), m("nautilus_shell", 3), m("jsnboss:tidal_shard", 5));
        n("trident_g6_thunder", "天雷", 6, "trident_g5_thunder", Elem.THUNDER, true, Kind.ELEM, m("lightning_rod", 5), m("copper_block", 3), m("jsnboss:void_shard", 5));
        n("trident_j6_ice", "流氷", 6, "trident_j5_ice", Elem.ICE, false, Kind.ELEM, m("blue_ice", 3), m("snow_block", 5), m("jsnboss:frostbloom_shard", 5));
        n("trident_j6_mu", "満潮", 6, "trident_j5_mu", Elem.NONE, false, Kind.MU, m("jsnboss:venom_shard", 5), m("prismarine_crystals", 8));
        n("trident_j6_kiwami", "海皇", 6, "trident_j5_mu", Elem.NONE, false, Kind.KIWAMI, m("jsnboss:shadow_blade_shard", 5), m("heart_of_the_sea", 1), m("ender_pearl", 5));
        n("trident_g7_water", "ネプチューン", 7, "trident_g6_water", Elem.WATER, true, Kind.ELEM, m("jsnboss:tidal_core", 1), m("heart_of_the_sea", 1), m("jsnboss:tidal_shard", 5));
        n("trident_g7_thunder", "ケラウノス", 7, "trident_g6_thunder", Elem.THUNDER, true, Kind.ELEM, m("jsnboss:void_core", 1), m("lightning_rod", 5), m("jsnboss:void_shard", 5));
        n("trident_j7_ice", "ニヴルヘイム", 7, "trident_j6_ice", Elem.ICE, false, Kind.ELEM, m("jsnboss:frostbloom_core", 1), m("blue_ice", 5), m("jsnboss:frostbloom_shard", 5));
        n("trident_j7_mu", "大海原", 7, "trident_j6_mu", Elem.NONE, false, Kind.MU, m("jsnboss:venom_core", 1), m("jsnboss:venom_shard", 5));
        n("trident_j7_kiwami", "リヴァイアサン", 7, "trident_j6_kiwami", Elem.NONE, false, Kind.KIWAMI, m("jsnboss:shadow_blade_core", 1), m("jsnboss:shadow_blade_shard", 5), m("jsnboss:fallen_shard", 3));
        cur = W.KATANA;
    }

    /** 前の武器（鉄〜星銀）の、新しいツリーでの段階。乗り換えは無料 */
    public record Old(W w, int tier) {}

    public static final Map<String, Old> OLD = new java.util.HashMap<>();

    static {
        String[] mats = {"iron", "diamond", "netherite", "moon_silver", "star_silver"};
        int[] tiers = {2, 3, 4, 6, 7};
        for (int i = 0; i < mats.length; i++) {
            OLD.put("jsn_craft:" + mats[i] + "_katana", new Old(W.KATANA, tiers[i]));
            OLD.put("jsn_craft:" + mats[i] + "_tower_shield", new Old(W.SHIELD, tiers[i]));
            OLD.put("jsn_craft:" + mats[i] + "_job_sword", new Old(W.SWORD, tiers[i]));
        }
        OLD.put("jsn_craft:netherite_sea_trident", new Old(W.TRIDENT, 4));
        OLD.put("jsn_craft:moon_silver_sea_trident", new Old(W.TRIDENT, 6));
        OLD.put("jsn_craft:star_silver_sea_trident", new Old(W.TRIDENT, 7));
    }

    /** 進化台に置いた刀から選べる先。migrate=true なら前の刀からの乗り換え（無料） */
    public record Choices(List<Node> list, boolean migrate) {}

    public static Choices choices(ItemStack stack) {
        if (stack.isEmpty()) return new Choices(List.of(), false);
        String key = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        Old old = OLD.get(key);
        if (old != null) {
            List<Node> out = new ArrayList<>();
            for (Node n : NODES.values()) if (n.w() == old.w() && n.tier() == old.tier() && n.kind() != Kind.START) out.add(n);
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
