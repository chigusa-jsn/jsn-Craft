package com.chigusa.jsncraft.skill;

import java.util.Map;

/**
 * 魔法の「ねらい」：どこに・どのくらい届くか。サーバーとクライアントで同じ表を使う。
 * kind：GROUND 地面の円 / WALL 壁 / BLINK 瞬間移動の行き先 / ENEMY 敵をねらう / ALLY 仲間をねらう / SELF 自分のまわり
 * range：届く距離（0 ならスキルの radius）。size：円の大きさ（-1 ならスキルの radius、0 なら円なし）
 */
public record AimSpec(Kind kind, double range, double size) {
    public enum Kind { GROUND, WALL, BLINK, ENEMY, ALLY, SELF }

    private static final Map<String, AimSpec> MAP = Map.ofEntries(
            Map.entry("mage_fire_wall", new AimSpec(Kind.WALL, 4.5, -1)),
            Map.entry("mage_explosion", new AimSpec(Kind.GROUND, 24, -1)),
            Map.entry("mage_inferno", new AimSpec(Kind.GROUND, 24, -1)),
            Map.entry("mage_frost_field", new AimSpec(Kind.GROUND, 20, -1)),
            Map.entry("mage_lightning", new AimSpec(Kind.ENEMY, 24, 0)),
            Map.entry("mage_thunder_cloud", new AimSpec(Kind.GROUND, 20, -1)),
            Map.entry("mage_bolt_step", new AimSpec(Kind.BLINK, 0, 0)),
            Map.entry("mage_chain_lightning", new AimSpec(Kind.ENEMY, 24, 0)),
            Map.entry("mage_gravity", new AimSpec(Kind.GROUND, 20, -1)),
            Map.entry("mage_meteor", new AimSpec(Kind.GROUND, 28, -1)),
            Map.entry("mage_teleport", new AimSpec(Kind.BLINK, 0, 0)),
            Map.entry("mage_blizzard", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("mage_absolute_zero", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("mage_judgment", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("mage_star_light", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("spirit_earth_wall", new AimSpec(Kind.WALL, 3.5, -1)),
            Map.entry("spirit_maelstrom", new AimSpec(Kind.GROUND, 20, -1)),
            Map.entry("spirit_curse", new AimSpec(Kind.ENEMY, 24, -1)),
            Map.entry("spirit_drain", new AimSpec(Kind.ENEMY, 16, 0)),
            Map.entry("spirit_shadow_bind", new AimSpec(Kind.GROUND, 20, -1)),
            Map.entry("spirit_black_hole", new AimSpec(Kind.GROUND, 24, -1)),
            Map.entry("spirit_healing_rain", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("spirit_earthquake", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("spirit_tempest", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("holy_heal", new AimSpec(Kind.ALLY, 0, 0)),
            Map.entry("holy_high_heal", new AimSpec(Kind.ALLY, 0, 0)),
            Map.entry("holy_protect", new AimSpec(Kind.ALLY, 0, 0)),
            Map.entry("holy_guardian", new AimSpec(Kind.ALLY, 0, 0)),
            Map.entry("holy_purify", new AimSpec(Kind.ALLY, 36, -1)),
            Map.entry("holy_heal_circle", new AimSpec(Kind.GROUND, 32, -1)),
            Map.entry("holy_light_pillar", new AimSpec(Kind.GROUND, 32, -1)),
            Map.entry("holy_exorcism", new AimSpec(Kind.ENEMY, 36, 0)),
            Map.entry("holy_barrier", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("holy_turn_undead", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("holy_flash", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("holy_sanctuary", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("holy_sacred_nova", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("holy_aegis", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("holy_revive", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("holy_resurrection", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("holy_regen", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("holy_blessing", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("holy_mana_gift", new AimSpec(Kind.SELF, 0, -1)),
            Map.entry("necro_drain", new AimSpec(Kind.ENEMY, 0, 0)),
            Map.entry("necro_corpse_blast", new AimSpec(Kind.GROUND, 20, -1)),
            Map.entry("necro_curse_fog", new AimSpec(Kind.GROUND, 20, -1)),
            Map.entry("necro_march", new AimSpec(Kind.ENEMY, 24, 0)),
            Map.entry("necro_hell_gate", new AimSpec(Kind.GROUND, 20, -1)),
            Map.entry("necro_death_sentence", new AimSpec(Kind.ENEMY, 24, 0)));

    public static AimSpec of(String effect) {
        return effect == null ? null : MAP.get(effect);
    }

    /** 届く距離（スキルの radius を使うものは radius） */
    public double reach(double radius) {
        return range > 0 ? range : radius;
    }

    /** 円の大きさ */
    public double circle(double radius) {
        return size < 0 ? radius : size;
    }
}
