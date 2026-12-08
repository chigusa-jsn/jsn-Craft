package com.chigusa.jsncraft.tower;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

/**
 * 塔の階ごとの敵（トライアルスポナーの設定）。
 * 下の階・まん中・最上階で顔ぶれを変える。最上階のスポナーだけ宝物庫の鍵を落とす。
 * 不吉な予感（バニラ）を持って近づくと「強化の試練」になり、敵が増えて不吉な鍵が出る。
 */
final class TowerMobs {
    private static final String[][] OVERWORLD = {
            {"minecraft:zombie", "minecraft:skeleton", "jsnboss:moss_zombie", "jsnboss:poison_skeleton"},
            {"jsnboss:thunder_zombie", "jsnboss:frost_creeper", "minecraft:spider", "jsnboss:honey_spider"},
            {"jsnboss:gold_zombie", "jsnboss:ore_zombie", "jsnboss:sky_skeleton", "minecraft:vindicator"}};
    private static final String[][] NETHER = {
            {"jsnboss:magma_spider", "jsnboss:fire_skeleton", "minecraft:magma_cube"},
            {"jsnboss:soul_blaze", "minecraft:wither_skeleton", "minecraft:blaze"},
            {"jsnboss:frost_blaze", "jsnboss:soul_blaze", "minecraft:piglin_brute"}};
    private static final String[][] END = {
            {"minecraft:endermite", "jsnboss:sky_skeleton", "minecraft:enderman"},
            {"jsnboss:sculk_skeleton", "minecraft:phantom", "jsnboss:sky_skeleton"},
            {"jsnboss:sculk_skeleton", "jsnboss:tomb_zombie", "minecraft:evoker"}};

    static CompoundTag spawnerTag(String theme, int size, int floor, int floors) {
        String[][] table = theme.equals("nether") ? NETHER : theme.equals("end") ? END : OVERWORLD;
        boolean last = floor == floors - 1;
        int band = last ? 2 : floor < floors / 2 ? 0 : 1;
        CompoundTag t = new CompoundTag();
        t.put("normal_config", config(table[band], 4 + floor + size, 2 + size / 2, last ? "minecraft:spawners/trial_chamber/key" : "minecraft:spawners/trial_chamber/consumables"));
        CompoundTag om = config(table[Math.min(2, band + 1)], 6 + floor * 2 + size, 3 + size / 2,
                last ? "minecraft:spawners/ominous/trial_chamber/key" : "minecraft:spawners/ominous/trial_chamber/consumables");
        om.putString("items_to_drop_when_ominous", "minecraft:spawners/trial_chamber/items_to_drop_when_ominous");
        t.put("ominous_config", om);
        t.putInt("target_cooldown_length", 36000);   // 30分でまた使える
        t.putInt("required_player_range", 10);
        return t;
    }

    private static CompoundTag config(String[] mobs, int total, int sim, String eject) {
        CompoundTag c = new CompoundTag();
        c.putInt("spawn_range", 3);
        c.putFloat("total_mobs", total);
        c.putFloat("simultaneous_mobs", sim);
        c.putFloat("total_mobs_added_per_player", 2);
        c.putFloat("simultaneous_mobs_added_per_player", 1);
        c.putInt("ticks_between_spawn", 40);
        ListTag pot = new ListTag();
        for (String id : mobs) {
            CompoundTag e = new CompoundTag();
            e.putInt("weight", 1);
            CompoundTag data = new CompoundTag();
            CompoundTag ent = new CompoundTag();
            ent.putString("id", id);
            data.put("entity", ent);
            e.put("data", data);
            pot.add(e);
        }
        c.put("spawn_potentials", pot);
        ListTag ej = new ListTag();
        CompoundTag x = new CompoundTag();
        x.putInt("weight", 1);
        x.put("data", StringTag.valueOf(eject));
        ej.add(x);
        c.put("loot_tables_to_eject", ej);
        return c;
    }

    private TowerMobs() {}
}
