package com.chigusa.jsncraft.affix;

import com.chigusa.jsncraft.armor.ArmorStyle;
import com.chigusa.jsncraft.armor.JobArmorItem;
import com.chigusa.jsncraft.weapon.ModWeapons;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 工房の「生産」：段階2・3・ネザライトの職業装備をいきなり作る（モンハンの生産みたいに、素材多め＋お金）。
 * 1段ずつ上げる「進化」は鍛冶台（鍛冶型）。生産はそれより必ず割高。
 * 素材の書き方："minecraft:iron_ingot*6,#minecraft:logs*16"（# はタグ）
 */
public final class GearProduction {
    /** お金（チップ何枚分）：段階2 / 3 / ネザライト */
    public static final int[] CHIPS = {0, 0, 80, 200, 500};

    public record Need(String key, Ingredient ing, int n) {}

    public record Recipe(List<Need> needs, int chips) {}

    private static final Map<List<? extends DeferredItem<?>>, String[]> WEAPONS = new LinkedHashMap<>();
    private static final Map<ArmorStyle, String[]> ARMOR = new HashMap<>();

    static {
        WEAPONS.put(ModWeapons.STAFFS, new String[]{"jsn_craft:crystal*6,minecraft:lapis_lazuli*10", "jsn_craft:sapphire*4,minecraft:amethyst_shard*8", "minecraft:netherite_ingot*2,jsn_craft:sapphire*4,minecraft:ender_eye*4"});
        WEAPONS.put(ModWeapons.GRIMOIRES, new String[]{"jsn_craft:mandrake*4,minecraft:book*4,minecraft:ink_sac*4", "jsn_craft:spirit_stone*4,minecraft:ender_pearl*4,minecraft:book*4", "minecraft:netherite_ingot*2,jsn_craft:spirit_stone*4,minecraft:ghast_tear*2"});
        WEAPONS.put(ModWeapons.HOLY_STAFFS, new String[]{"jsn_craft:silver_ingot*6,minecraft:gold_ingot*4", "jsn_craft:holy_crystal*4,minecraft:gold_ingot*6,minecraft:golden_apple*2", "minecraft:netherite_ingot*2,jsn_craft:holy_crystal*4,minecraft:ghast_tear*2"});
        WEAPONS.put(ModWeapons.JOB_AXES, new String[]{"minecraft:iron_ingot*8,#minecraft:logs*16", "minecraft:diamond*4,minecraft:gold_ingot*4,minecraft:blaze_rod*4", "minecraft:netherite_ingot*2,minecraft:diamond*4,minecraft:magma_cream*8"});
        WEAPONS.put(ModWeapons.JOB_SWORDS, new String[]{"minecraft:iron_ingot*6,minecraft:bone*8", "minecraft:diamond*4,minecraft:gold_ingot*4,minecraft:blaze_rod*4", "minecraft:netherite_ingot*2,minecraft:diamond*4,minecraft:wither_skeleton_skull*1"});
        WEAPONS.put(ModWeapons.KATANAS, new String[]{"minecraft:iron_ingot*6,minecraft:bamboo*16", "minecraft:diamond*4,minecraft:obsidian*4,minecraft:phantom_membrane*4", "minecraft:netherite_ingot*2,minecraft:diamond*4,minecraft:ghast_tear*2"});
        WEAPONS.put(ModWeapons.JOB_BOWS, new String[]{"minecraft:bone_block*3,minecraft:string*12", "minecraft:blaze_rod*4,minecraft:phantom_membrane*4,minecraft:gold_ingot*4", "minecraft:netherite_ingot*2,minecraft:blaze_rod*4,minecraft:ghast_tear*2"});
        WEAPONS.put(ModWeapons.TOWER_SHIELDS, new String[]{"minecraft:iron_block*3,minecraft:leather*8", "minecraft:diamond*5,minecraft:obsidian*8", "minecraft:netherite_ingot*2,minecraft:diamond*4,minecraft:shulker_shell*2"});
        WEAPONS.put(ModWeapons.SPEARS, new String[]{"minecraft:iron_ingot*6,minecraft:feather*8", "minecraft:prismarine_crystals*8,minecraft:prismarine_shard*8", "minecraft:netherite_ingot*2,minecraft:prismarine_crystals*8,minecraft:nautilus_shell*2"});
        WEAPONS.put(ModWeapons.SEA_TRIDENTS, new String[]{null, "minecraft:heart_of_the_sea*1,minecraft:nautilus_shell*4,minecraft:prismarine_crystals*8", "minecraft:netherite_ingot*2,minecraft:heart_of_the_sea*1,minecraft:nautilus_shell*4"});
        WEAPONS.put(ModWeapons.GAUNTLETS, new String[]{"minecraft:iron_ingot*6,minecraft:leather*8", "minecraft:obsidian*8,minecraft:iron_ingot*4,minecraft:blaze_powder*6", "minecraft:netherite_ingot*2,minecraft:obsidian*8,minecraft:magma_cream*6"});
        WEAPONS.put(ModWeapons.DAGGERS, new String[]{"minecraft:iron_ingot*6,minecraft:spider_eye*6", "minecraft:diamond*4,minecraft:ender_pearl*4", "minecraft:netherite_ingot*2,minecraft:diamond*4,minecraft:phantom_membrane*6"});
        WEAPONS.put(ModWeapons.WHIPS, new String[]{"minecraft:iron_ingot*6,minecraft:leather*8,minecraft:string*8", "minecraft:bone_block*4,minecraft:leather*8,minecraft:rabbit_hide*4", "minecraft:netherite_ingot*2,minecraft:bone_block*4,minecraft:leather*12"});
        WEAPONS.put(com.chigusa.jsncraft.weapon.evo.EvoTable.SCYTHES, new String[]{"minecraft:iron_ingot*6,minecraft:bone*12", "minecraft:diamond*4,minecraft:bone_block*4,minecraft:soul_lantern*2", "minecraft:netherite_ingot*2,minecraft:diamond*4,minecraft:wither_skeleton_skull*1"});
        WEAPONS.put(ModWeapons.CARDS, new String[]{"minecraft:iron_ingot*6,minecraft:paper*16", "minecraft:gold_ingot*8,minecraft:paper*16,minecraft:emerald*4", "minecraft:netherite_ingot*2,minecraft:gold_block*2,minecraft:emerald*8"});

        // 防具は胴の分。兜・足は6割、脚は8割（ネザライトインゴットだけはどこでも2個）
        ARMOR.put(ArmorStyle.MAGE, new String[]{"jsn_craft:crystal*6,minecraft:lapis_lazuli*8", "jsn_craft:sapphire*4,minecraft:amethyst_shard*8", "minecraft:netherite_ingot*2,jsn_craft:sapphire*4,minecraft:ender_eye*2"});
        ARMOR.put(ArmorStyle.WARRIOR, new String[]{"minecraft:iron_ingot*8,minecraft:leather*6", "minecraft:diamond*4,minecraft:gold_ingot*4,minecraft:blaze_powder*4", "minecraft:netherite_ingot*2,minecraft:diamond*4,minecraft:ghast_tear*2"});
        ARMOR.put(ArmorStyle.AXEMAN, new String[]{"minecraft:iron_ingot*10,#minecraft:logs*12", "minecraft:diamond*5,minecraft:obsidian*4", "minecraft:netherite_ingot*2,minecraft:diamond*4,minecraft:magma_cream*6"});
        ARMOR.put(ArmorStyle.ARCHER, new String[]{"minecraft:bone_block*3,minecraft:feather*8", "minecraft:blaze_rod*4,minecraft:phantom_membrane*3", "minecraft:netherite_ingot*2,minecraft:blaze_rod*4,minecraft:ghast_tear*1"});
        ARMOR.put(ArmorStyle.LANCER, new String[]{"minecraft:iron_ingot*8,minecraft:prismarine_shard*8", "minecraft:prismarine_crystals*8,minecraft:turtle_scute*2", "minecraft:netherite_ingot*2,minecraft:prismarine_crystals*8,minecraft:nautilus_shell*2"});
        ARMOR.put(ArmorStyle.SHIELD_KNIGHT, new String[]{"minecraft:iron_block*3,minecraft:leather*8", "minecraft:diamond*5,minecraft:obsidian*8", "minecraft:netherite_ingot*2,minecraft:diamond*4,minecraft:shulker_shell*2"});
        ARMOR.put(ArmorStyle.BEAST, new String[]{"minecraft:iron_ingot*6,minecraft:leather*10", "minecraft:bone_block*4,minecraft:rabbit_hide*6", "minecraft:netherite_ingot*2,minecraft:bone_block*4,minecraft:leather*12"});
        ARMOR.put(ArmorStyle.BRAWLER, new String[]{"minecraft:iron_ingot*6,#minecraft:wool*8", "minecraft:obsidian*8,minecraft:blaze_powder*6", "minecraft:netherite_ingot*2,minecraft:obsidian*8,minecraft:magma_cream*6"});
        ARMOR.put(ArmorStyle.ELEMENTALIST, new String[]{"jsn_craft:mandrake*4,minecraft:book*3", "jsn_craft:spirit_stone*4,minecraft:ender_pearl*4", "minecraft:netherite_ingot*2,jsn_craft:spirit_stone*4,minecraft:ghast_tear*1"});
        ARMOR.put(ArmorStyle.HEALER, new String[]{"jsn_craft:silver_ingot*6,#minecraft:wool*8", "jsn_craft:holy_crystal*4,minecraft:gold_ingot*6", "minecraft:netherite_ingot*2,jsn_craft:holy_crystal*4,minecraft:ghast_tear*1"});
        ARMOR.put(ArmorStyle.ASSASSIN, new String[]{"minecraft:iron_ingot*6,#minecraft:wool*6,minecraft:spider_eye*4", "minecraft:diamond*4,minecraft:ender_pearl*4", "minecraft:netherite_ingot*2,minecraft:diamond*4,minecraft:phantom_membrane*4"});
        ARMOR.put(ArmorStyle.NECRO, new String[]{"minecraft:bone_block*3,#minecraft:wool*6", "minecraft:soul_lantern*2,minecraft:bone_block*4,minecraft:soul_soil*8", "minecraft:netherite_ingot*2,minecraft:wither_skeleton_skull*1,minecraft:soul_lantern*2"});
        ARMOR.put(ArmorStyle.GAMBLER, new String[]{"minecraft:iron_ingot*6,minecraft:paper*12", "minecraft:gold_ingot*8,minecraft:emerald*4", "minecraft:netherite_ingot*2,minecraft:gold_block*2,minecraft:emerald*6"});
    }

    /** 生産の段階（見た目の段階。三叉槍は海神＝3から） */
    public static int tierOf(Item item) {
        // 刀は分岐ツリーへ：工房で作れるのは石刀と、2段目の野太刀・小太刀だけ（前の鉄の刀〜星銀の刀は作れない）
        // 大盾・騎士剣も同じ（2段目の鉄壁・刃返し／両手剣・細剣）。三叉槍は海神の三叉槍と、4段目の怒涛・潮騒
        if (item instanceof com.chigusa.jsncraft.weapon.evo.EvoItem k) {
            var n = k.node();
            if (n.w() == com.chigusa.jsncraft.weapon.evo.EvoTree.W.TRIDENT) return n.tier() == 4 ? 4 : 0;
            return n.tier() == 2 ? 2 : 0;
        }
        for (var e : WEAPONS.entrySet()) {
            List<? extends DeferredItem<?>> list = e.getKey();
            boolean evo = list == ModWeapons.KATANAS || list == ModWeapons.TOWER_SHIELDS || list == ModWeapons.JOB_SWORDS || list == ModWeapons.SEA_TRIDENTS
                    || list == ModWeapons.JOB_AXES || list == ModWeapons.SPEARS || list == ModWeapons.DAGGERS
                    || list == ModWeapons.GAUNTLETS || list == ModWeapons.WHIPS || list == ModWeapons.CARDS
                    || list == ModWeapons.JOB_BOWS || list == ModWeapons.STAFFS || list == ModWeapons.GRIMOIRES || list == ModWeapons.HOLY_STAFFS;
            for (int i = 0; i < list.size(); i++)
                if (list.get(i).get() == item) return evo && i > 0 ? 0 : list == ModWeapons.SEA_TRIDENTS ? i + 3 : i + 1;
        }
        if (item instanceof JobArmorItem a) return a.tier;
        return 0;
    }

    /** 職業ごとの武器（並び順つき） */
    public static List<Item> weaponsOf(ArmorStyle style, int tier) {
        List<Item> out = new ArrayList<>();
        for (Affixes.Gear g : Affixes.gear())
            if ("W".equals(g.kind()) && g.style() == style && tierOf(g.item()) == tier) out.add(g.item());
        return out;
    }

    public static List<Item> armorOf(ArmorStyle style, int tier) {
        List<Item> out = new ArrayList<>();
        for (ArmorItem.Type t : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS})
            for (Affixes.Gear g : Affixes.gear())
                if (g.item() instanceof JobArmorItem a && a.style == style && a.tier == tier && a.getType() == t) out.add(g.item());
        return out;
    }

    /** 段階2〜4の生産レシピ。ないなら null */
    public static Recipe recipe(Item item) {
        int tier = tierOf(item);
        if (tier < 2 || tier > 4) return null;
        String spec = null;
        double mul = 1;
        for (var e : WEAPONS.entrySet())
            for (DeferredItem<?> d : e.getKey()) if (d.get() == item) spec = e.getValue()[tier - 2];
        if (item instanceof com.chigusa.jsncraft.weapon.evo.EvoItem k) {
            String[] w = WEAPONS.get(switch (k.node().w()) {
                case KATANA -> ModWeapons.KATANAS;
                case SHIELD -> ModWeapons.TOWER_SHIELDS;
                case SWORD -> ModWeapons.JOB_SWORDS;
                case TRIDENT -> ModWeapons.SEA_TRIDENTS;
                case AXE -> ModWeapons.JOB_AXES;
                case SPEAR -> ModWeapons.SPEARS;
                case DAGGER -> ModWeapons.DAGGERS;
                case GAUNTLET -> ModWeapons.GAUNTLETS;
                case WHIP -> ModWeapons.WHIPS;
                case CARDS -> ModWeapons.CARDS;
                case BOW -> ModWeapons.JOB_BOWS;
                case STAFF -> ModWeapons.STAFFS;
                case GRIMOIRE -> ModWeapons.GRIMOIRES;
                case HOLY -> ModWeapons.HOLY_STAFFS;
                case SCYTHE -> com.chigusa.jsncraft.weapon.evo.EvoTable.SCYTHES;   // 大鎌（解放した人だけ）
            });
            spec = w == null ? null : w[tier - 2];
        }
        if (item instanceof JobArmorItem a) {
            String[] s = ARMOR.get(a.style);
            spec = s == null ? null : s[tier - 2];
            mul = switch (a.getType()) {
                case HELMET, BOOTS -> 0.6;
                case LEGGINGS -> 0.8;
                default -> 1;
            };
        }
        if (spec == null) return null;
        List<Need> needs = new ArrayList<>();
        for (String part : spec.split(",")) {
            String[] kv = part.trim().split("\\*");
            int n = Integer.parseInt(kv[1]);
            String key = kv[0];
            if (!key.equals("minecraft:netherite_ingot")) n = Math.max(1, (int) Math.round(n * mul));
            Ingredient ing;
            if (key.startsWith("#")) {
                ResourceLocation id = ResourceLocation.tryParse(key.substring(1));
                if (id == null) return null;
                ing = Ingredient.of(TagKey.create(Registries.ITEM, id));
            } else {
                ResourceLocation id = ResourceLocation.tryParse(key);
                Item it = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
                if (it == Items.AIR) return null;   // 素材が見つからない（Modが入っていない等）
                ing = Ingredient.of(it);
            }
            needs.add(new Need(key, ing, n));
        }
        int chips = (int) Math.round(CHIPS[tier] * mul / 10.0) * 10;
        return new Recipe(needs, chips);
    }

    private GearProduction() {}
}
