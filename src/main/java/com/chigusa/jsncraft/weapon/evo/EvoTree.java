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
 * 武器の分岐ツリー。刀・大盾・騎士剣・大斧・槍・短剣は7段階・最終12本、三叉槍は3段目からの短いツリー（最終5本）。
 * 1 石刀 → 2 野太刀（剛）／小太刀（迅）→ 3 属性か無 → 4 … → 5 エンドで目覚める・極める → 6 → 7。
 * 進化に要るもの：ひとつ前の刀 ＋ その段階の鉱石 ＋ 属性の素材（無はいらない）。
 */
public final class EvoTree {

    public enum Kind { START, BASE, ELEM, MU, KIWAMI }

    /** 武器の種類。start はツリーのはじまり（今ある武器） */
    public enum W {
        KATANA("刀", "stone_katana"), SHIELD("大盾", "wood_tower_shield"), SWORD("騎士剣", "stone_job_sword"), TRIDENT("三叉槍", "sea_trident"),
        AXE("大斧", "stone_job_axe"), SPEAR("槍", "stone_spear"), DAGGER("短剣", "stone_dagger"),
        GAUNTLET("籠手", "leather_gauntlets"), WHIP("鞭", "leather_whip"), CARDS("勝負札", "paper_cards"),
        BOW("長弓", "wood_job_bow"), STAFF("杖", "wood_staff"), GRIMOIRE("魔導書", "old_grimoire"), HOLY("聖杖", "wood_holy_staff"),
        SCYTHE("大鎌", "rusty_scythe");

        /** かくし職業の武器（解放した人にしか見えない・進化できない） */
        public boolean secret() {
            return this == SCYTHE;
        }

        /** 魔法の武器（杖・魔導書・聖杖） */
        public boolean magic() {
            return this == STAFF || this == GRIMOIRE || this == HOLY;
        }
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
            case 5 -> new Need("jsn_craft:utsuro_silver_ingot", 3);   // エンドの外側の島の虚銀
            case 6 -> new Need("jsn_craft:moon_silver_ingot", 3);
            case 7 -> new Need("jsn_craft:star_silver_ingot", 2);
            default -> null;
        };
    }

    /**
     * どの武器でも、その段階で追加でいるもの：
     * 鍛冶型（2〜7段目）、エンドの虚晶（5・6段目）、虚ろの涙（6・7段目）、常世の羽根（7段目）
     */
    public static List<Need> common(int tier) {
        List<Need> l = new ArrayList<>();
        switch (tier) {
            case 2 -> l.add(new Need("jsn_craft:job_template_2", 1));
            case 3 -> l.add(new Need("jsn_craft:job_template_3", 1));
            case 4 -> l.add(new Need("minecraft:netherite_upgrade_smithing_template", 1));
            case 5 -> {
                l.add(new Need("jsn_craft:utsuro_silver_template", 1));
                l.add(new Need("jsn_craft:utsuro_shard", 4));
            }
            case 6 -> {
                l.add(new Need("jsn_craft:moon_silver_template", 1));
                l.add(new Need("jsn_craft:utsuro_shard", 6));
                l.add(new Need("jsn_craft:utsuro_tear", 3));
            }
            case 7 -> {
                l.add(new Need("jsn_craft:star_silver_template", 1));
                l.add(new Need("jsn_craft:utsuro_tear", 4));
                l.add(new Need("jsn_craft:tokoyo_feather", 1));
            }
            default -> { }
        }
        return l;
    }

    public static final Map<String, Node> NODES = new LinkedHashMap<>();
    public static final String START = "stone_katana";

    private static W cur = W.KATANA;

    private static void n(String id, String name, int tier, String parent, Elem e, boolean gou, Kind k, Need... extra) {
        List<Need> needs = new ArrayList<>();
        Need o = ore(tier);
        if (o != null) needs.add(o);
        needs.addAll(common(tier));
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

    private static final String[] AXE_NAMES = {
            "戦斧", "手斧", "焔斧", "鉄斧", "潮斧", "投げ斧", "業火斧", "岩砕斧", "大鉞", "渦斧", "旋風斧", "双斧",
            "炎斧", "陽光斧", "地割り", "首狩り", "古斧", "破斧", "波斧", "氷斧", "疾風斧", "雷斧", "狩人の斧", "双鬼",
            "紅蓮斧", "天斧", "山砕き", "鬼斧", "仁王斧", "羅刹", "蒼斧", "霜斧", "嵐斧", "鳴神斧", "山姥", "修羅",
            "火之迦具土", "天手力男", "月砕き", "酒呑童子", "金剛力士", "鬼神", "蛟", "氷鬼", "野分", "雷電", "大天狗", "阿修羅"};

    private static final String[] SPEAR_NAMES = {
            "十文字槍", "短槍", "焔槍", "鉄槍", "水槍", "素槍", "炎槍", "岩槍", "大身槍", "流水槍", "風槍", "管槍",
            "火尖槍", "光槍", "地突き", "黒槍", "古槍", "覇槍", "波槍", "氷槍", "疾風槍", "雷槍", "鋭槍", "閃槍",
            "紅焔槍", "聖槍", "岩貫き", "呪槍", "名槍", "天槍", "蒼竜槍", "氷柱槍", "嵐槍", "稲妻槍", "名もなき槍", "神槍",
            "朱雀", "天沼矛", "御手杵", "玄武", "日本号", "天逆鉾", "青龍", "垂氷", "白虎", "麒麟", "蜻蛉切", "人間無骨"};

    private static final String[] DAGGER_NAMES = {
            "山刀", "苦無", "焔刃", "鉈", "水刃", "小柄", "火刃", "岩刃", "厚刃", "流刃", "風刃", "寸鉄",
            "火走り", "光刃", "土竜", "闇刃", "古短刀", "鬼牙", "雫", "氷刃", "疾風刃", "雷刃", "影刃", "無音",
            "業火刃", "陽炎", "岩牙", "黒爪", "守り刀", "骨刃", "水月", "氷牙", "旋風", "紫電", "隠れ刃", "刹那",
            "火車", "八咫烏", "土蜘蛛", "鵺", "宝刀", "骨喰", "水虎", "雪女", "鎌鼬", "雷獣", "影法師", "無影"};

    private static final String[] GAUNTLET_NAMES = {
            "鉄拳", "手甲", "炎拳", "剛拳", "流拳", "疾拳", "爆炎拳", "岩拳", "金剛拳", "渦拳", "旋風拳", "迅拳",
            "烈火拳", "光拳", "砕岩拳", "魔拳", "鉄塊", "覇拳", "激流拳", "氷拳", "疾風拳", "雷拳", "連拳", "閃拳",
            "紅蓮拳", "天拳", "震拳", "鬼拳", "仁王拳", "修羅拳", "蒼拳", "凍拳", "嵐拳", "迅雷拳", "百裂拳", "無拳",
            "火天", "日天", "地天", "閻魔天", "羅王天", "帝釈天", "水天", "月天", "風天", "伊舎那天", "梵天", "羅刹天"};

    private static final String[] WHIP_NAMES = {
            "鎖鞭", "長鞭", "火縄鞭", "鉄鎖", "水鞭", "蔓鞭", "炎鎖", "岩鎖", "重鎖", "潮鞭", "風鞭", "獣革鞭",
            "火蛇", "光鎖", "大地の鎖", "呪鎖", "古鎖", "覇鎖", "水蛇", "氷鞭", "疾風鞭", "雷鞭", "獣王鞭", "閃鞭",
            "炎蛇", "天の鎖", "地縛", "冥鎖", "縛鎖", "天鎖", "渦蛇", "氷蛇", "風蛇", "雷蛇", "百獣", "獣神",
            "火龍", "鳳凰", "大百足", "八岐大蛇", "狛犬", "九尾", "蛟龍", "白蛇", "天馬", "雷鳥", "獏", "白澤"};

    private static final String[] CARDS_NAMES = {
            "花札", "かるた", "紅葉札", "松札", "青札", "早札", "牡丹札", "萩札", "桐札", "菖蒲札", "藤札", "梅札",
            "炎札", "光札", "猪札", "雨札", "菊札", "大札", "水札", "雪札", "風札", "雷札", "芒札", "切り札",
            "紅札", "明光札", "鹿札", "闇札", "盃札", "王札", "波札", "月札", "燕札", "稲妻札", "坊主", "奥の手",
            "赤短", "鳳凰札", "猪鹿蝶", "雨四光", "三光", "五光", "青短", "月氷花", "月見桜", "鬼札", "こいこい", "花鳥風月"};

    private static final String[] BOW_NAMES = {
            "大弓", "短弓", "焔弓", "剛弓", "水弓", "疾弓", "紅弓", "岩弓", "強弓", "潮弓", "風弓", "連弓",
            "炎弓", "光弓", "地鳴弓", "闇弓", "古弓", "覇弓", "波弓", "氷弓", "疾風弓", "雷弓", "狩弓", "閃弓",
            "紅蓮弓", "天弓", "山穿ち", "冥弓", "名弓", "神弓", "蒼弓", "霜弓", "嵐弓", "鳴弓", "千里弓", "天穿ち",
            "天鹿児弓", "天之麻迦古弓", "生弓矢", "破魔弓", "重籐弓", "天羽々矢", "水破", "月弓", "梓弓", "雷上動", "扇落とし", "百発百中"};

    private static final String[] STAFF_NAMES = {
            "長杖", "短杖", "焔杖", "魔杖", "水杖", "輝杖", "紅杖", "岩杖", "賢杖", "潮杖", "風杖", "白杖",
            "炎帝杖", "陽杖", "地母杖", "冥杖", "古杖", "星杖", "波杖", "氷杖", "嵐杖", "雷杖", "銀杖", "星詠み",
            "紅蓮杖", "日輪杖", "大地杖", "魔王杖", "賢者の杖", "星導", "蒼海杖", "氷華杖", "天風杖", "雷霆杖", "白銀杖", "星読み",
            "アンタレス", "シリウス", "アルデバラン", "アルゴル", "カノープス", "ポラリス",
            "フォーマルハウト", "スピカ", "デネブ", "アルタイル", "プロキオン", "プレアデス"};

    private static final String[] GRIMOIRE_NAMES = {
            "禁書", "写本", "火の書", "古書", "水の書", "詩の書", "炎の書", "土の書", "賢者の書", "泉の書", "風の書", "星の書",
            "火精の書", "光精の書", "地精の書", "影の書", "魔導の書", "根源の書", "水精の書", "氷精の書", "風精の書", "雷精の書", "森の書", "時の書",
            "炎霊典", "光霊典", "地霊典", "影霊典", "大魔典", "原典", "水霊典", "氷霊典", "風霊典", "雷霊典", "精霊典", "時霊典",
            "サラマンダー", "ウィル・オ・ウィスプ", "ノーム", "シェイド", "マクスウェル", "オリジン",
            "ウンディーネ", "セルシウス", "シルフ", "ヴォルト", "ドリアード", "ゼクンドゥス"};

    private static final String[] HOLY_NAMES = {
            "錫杖", "御幣", "浄火杖", "法杖", "清水杖", "祈杖", "聖火杖", "霊山杖", "法輪杖", "泉杖", "祓杖", "祝杖",
            "護摩杖", "光明杖", "霊峰杖", "鎮魂杖", "慈悲杖", "星祈杖", "禊杖", "雪華杖", "神風杖", "神鳴杖", "癒杖", "星詠杖",
            "不滅の灯", "後光", "霊峰", "鎮魂", "慈雨", "星の巫女", "清流", "雪華", "神風", "神鳴", "祝詞", "星祭",
            "烏枢沙摩", "大日如来", "地蔵", "月読", "観音", "妙見", "弁財天", "月光菩薩", "級長戸辺", "天神", "薬師", "七星"};

    /** ネクロマンサー（かくし職業）の大鎌 */
    private static final String[] SCYTHE_NAMES = {
            "大鎌", "鎖鎌", "焔鎌", "鉄鎌", "水鎌", "鋭鎌", "業火鎌", "墓守の鎌", "重鎌", "渦鎌", "風切り鎌", "双鎌",
            "鬼火", "三日月", "骨鎌", "魂刈り", "刈穂", "骸鎌", "霧鎌", "霜鎌", "風鎌", "雷鎌", "隠し鎌", "影鎌",
            "狐火", "宵月", "屍山", "黄泉送り", "刈り取り", "修羅鎌", "三途", "氷柩", "旋風鎌", "鳴鎌", "夕闇", "朧月",
            "煉獄", "冥月", "餓者髑髏", "死神", "無常", "閻魔", "奪衣婆", "六花", "凩", "霹靂", "虚無", "冥王"};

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
                needs.addAll(common(k.tier()));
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
        copyTree(W.AXE, "jaxe_", "石の大斧", AXE_NAMES, Map.of(
                "j2", List.of(m("flint", 8)),
                "g3_mu", List.of(m("iron_block", 1), m("oak_log", 16)),
                "j3_mu", List.of(m("flint", 16))));
        copyTree(W.SPEAR, "jspear_", "石の槍", SPEAR_NAMES, Map.of(
                "g2", List.of(m("iron_block", 1), m("stick", 8)),
                "j2", List.of(m("bamboo", 16)),
                "j3_mu", List.of(m("bamboo", 32))));
        copyTree(W.GAUNTLET, "gaunt_", "革の籠手", GAUNTLET_NAMES, Map.of(
                "g2", List.of(m("iron_block", 1), m("leather", 4)),
                "j2", List.of(m("leather", 8)),
                "g3_mu", List.of(m("obsidian", 8)),
                "j3_mu", List.of(m("rabbit_hide", 6))));
        copyTree(W.WHIP, "jwhip_", "革の鞭", WHIP_NAMES, Map.of(
                "g2", List.of(m("chain", 6)),
                "j2", List.of(m("leather", 8), m("string", 8)),
                "g3_mu", List.of(m("chain", 12)),
                "j3_mu", List.of(m("vine", 16)),
                "j4_mu", List.of(m("rabbit_hide", 8), m("leather", 8))));
        copyTree(W.CARDS, "jcards_", "紙の勝負札", CARDS_NAMES, Map.of(
                "g2", List.of(m("paper", 16), m("red_dye", 4)),
                "j2", List.of(m("paper", 16), m("blue_dye", 4)),
                "g3_mu", List.of(m("paper", 16), m("green_dye", 4)),
                "j3_mu", List.of(m("paper", 16), m("sugar", 8)),
                "j4_mu", List.of(m("paper", 16), m("pink_dye", 4))));
        copyTree(W.BOW, "jbow_", "木の長弓", BOW_NAMES, Map.of(
                "g2", List.of(m("bone", 8), m("string", 4)),
                "j2", List.of(m("feather", 8), m("string", 4)),
                "g3_mu", List.of(m("bone_block", 3)),
                "j3_mu", List.of(m("arrow", 32)),
                "j4_mu", List.of(m("spectral_arrow", 16))));
        copyTree(W.STAFF, "jstaff_", "木の杖", STAFF_NAMES, Map.of(
                "g2", List.of(m("amethyst_shard", 8)),
                "j2", List.of(m("lapis_lazuli", 8)),
                "g3_mu", List.of(m("jsn_craft:crystal", 6)),
                "j3_mu", List.of(m("glowstone_dust", 8)),
                "j4_mu", List.of(m("ender_eye", 2))));
        copyTree(W.GRIMOIRE, "jgrim_", "古びた魔導書", GRIMOIRE_NAMES, Map.of(
                "g2", List.of(m("book", 3), m("jsn_craft:mandrake", 4)),
                "j2", List.of(m("book", 3), m("ink_sac", 4)),
                "g3_mu", List.of(m("jsn_craft:spirit_stone", 4)),
                "j3_mu", List.of(m("writable_book", 1), m("feather", 4)),
                "j4_mu", List.of(m("ender_eye", 2))));
        copyTree(W.HOLY, "jholy_", "木の聖杖", HOLY_NAMES, Map.of(
                "g2", List.of(m("jsn_craft:silver_ingot", 6)),
                "j2", List.of(m("paper", 8), m("white_wool", 4)),
                "g3_mu", List.of(m("jsn_craft:holy_crystal", 4)),
                "j3_mu", List.of(m("honey_bottle", 3)),
                "j4_mu", List.of(m("golden_apple", 1))));
        copyTree(W.SCYTHE, "jscythe_", "錆びた大鎌", SCYTHE_NAMES, Map.of(
                "g2", List.of(m("iron_block", 1), m("bone", 8)),
                "j2", List.of(m("chain", 4), m("bone", 4)),
                "g3_mu", List.of(m("bone_block", 4)),
                "j3_mu", List.of(m("soul_sand", 8)),
                "j4_mu", List.of(m("ender_pearl", 2), m("soul_soil", 8))));
        copyTree(W.DAGGER, "jdagger_", "石の短剣", DAGGER_NAMES, Map.of(
                "g2", List.of(m("iron_ingot", 5), m("leather", 4)),
                "j2", List.of(m("spider_eye", 4)),
                "g3_mu", List.of(m("iron_ingot", 8)),
                "j3_mu", List.of(m("spider_eye", 8)),
                "j4_mu", List.of(m("fermented_spider_eye", 4))));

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
        for (int i = 0; i < mats.length; i++) {
            OLD.put("jsn_craft:" + mats[i] + "_job_axe", new Old(W.AXE, tiers[i]));
            OLD.put("jsn_craft:" + (i == 1 ? "prismarine" : mats[i]) + "_spear", new Old(W.SPEAR, tiers[i]));
            OLD.put("jsn_craft:" + mats[i] + "_dagger", new Old(W.DAGGER, tiers[i]));
        }
        for (int i = 0; i < mats.length; i++) {
            OLD.put("jsn_craft:" + (i == 1 ? "obsidian" : mats[i]) + "_gauntlets", new Old(W.GAUNTLET, tiers[i]));
            OLD.put("jsn_craft:" + (i == 1 ? "bone" : mats[i]) + "_whip", new Old(W.WHIP, tiers[i]));
            OLD.put("jsn_craft:" + (i == 0 ? "iron" : i == 1 ? "gold" : mats[i]) + "_cards", new Old(W.CARDS, tiers[i]));
        }
        String[][] magic = {{"bone", "blaze", "_job_bow"}, {"crystal", "orb", "_staff"}, {"mandrake", "spirit", "_grimoire"}, {"silver", "crystal", "_holy_staff"}};
        W[] mw = {W.BOW, W.STAFF, W.GRIMOIRE, W.HOLY};
        for (int k = 0; k < magic.length; k++)
            for (int i = 0; i < mats.length; i++)
                OLD.put("jsn_craft:" + (i == 0 ? magic[k][0] : i == 1 ? magic[k][1] : mats[i]) + magic[k][2], new Old(mw[k], tiers[i]));
        OLD.put("jsn_craft:netherite_sea_trident", new Old(W.TRIDENT, 4));
        OLD.put("jsn_craft:moon_silver_sea_trident", new Old(W.TRIDENT, 6));
        OLD.put("jsn_craft:star_silver_sea_trident", new Old(W.TRIDENT, 7));
    }

    /** 進化台に置いた刀から選べる先。migrate=true なら前の刀からの乗り換え（無料） */
    public record Choices(List<Node> list, boolean migrate) {}

    /** 大鎌（かくし職業の武器）を扱ってよいか：ネクロマンサーを解放した人だけ */
    public static boolean allowed(net.minecraft.world.entity.player.Player p, W w) {
        return !w.secret() || com.chigusa.jsncraft.secret.Secrets.unlocked(p, com.chigusa.jsncraft.secret.Secrets.NECROMANCER);
    }

    public static Choices choices(ItemStack stack, net.minecraft.world.entity.player.Player p) {
        if (stack.isEmpty()) return new Choices(List.of(), false);
        // ネクロマンサーを解放した人：鉄のクワから錆びた大鎌を作れる（大鎌をなくしても大丈夫なように）
        if (stack.is(Items.IRON_HOE)) return allowed(p, W.SCYTHE) ? new Choices(List.of(NODES.get(W.SCYTHE.start)), false) : new Choices(List.of(), false);
        Node here = node(stack.getItem());
        if (here != null && !allowed(p, here.w())) return new Choices(List.of(), false);
        return choices(stack);
    }

    private static Choices choices(ItemStack stack) {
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
