package com.chigusa.jsncraft.stat;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.buff.BuffEffects;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.entity.vehicle.MinecartTNT;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 火と爆発の「強さ」と、段階のある耐性。
 * <pre>
 * 火：1 弱火（燃えている・たき火・マグマブロック） 2 強火（溶岩・ブレイズ・ネザー） 3 業火（ボスの炎）
 * 爆発：1 小（クリーパー・花火） 2 中（TNT・ガスト・帯電クリーパー） 3 大（ボス・ウィザー・隕石）
 * 耐性 I：1 は無効・2 は半分・3 は 1/4 へる ／ II：2 まで無効・3 は半分 ／ III：全部無効
 * </pre>
 * マイクラの「火炎耐性」はどんな火も無効にしてしまうので、プレイヤーについたらこちらの火炎耐性に置きかえる。
 * ダメージそのものは変えないので、耐性のない人が今より不利になることはない。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class HazardWard {
    public static final DeferredHolder<MobEffect, Ward> FIRE = BuffEffects.EFFECTS.register("fire_ward", () -> new Ward(0xF08030));
    public static final DeferredHolder<MobEffect, Ward> BLAST = BuffEffects.EFFECTS.register("blast_ward", () -> new Ward(0x9A8A7A));

    /** ボスあつかいにする最大HP */
    private static final float BOSS_HP = 500F;
    /** 中ボスあつかい（炎の従者など）：燃やされたら強火 */
    private static final float MID_HP = 400F;
    private static final String MID_HIT = "jsn_ward_mid_hit";
    private static final String BOSS_HIT = "jsn_ward_boss_hit", LAVA = "jsn_ward_lava", WARNED = "jsn_ward_warned";

    public static class Ward extends MobEffect {
        public Ward(int color) {
            super(MobEffectCategory.BENEFICIAL, color);
        }
    }

    public static void init() {}

    /** [耐性の段階 1〜3][火や爆発の強さ 1〜3] → 減らす割合 */
    private static final double[][] CUT = {
            {0, 0, 0, 0},
            {0, 1.0, 0.5, 0.25},
            {0, 1.0, 1.0, 0.5},
            {0, 1.0, 1.0, 1.0}};

    public static String levelName(boolean fire, int lv) {
        return fire ? switch (lv) { case 1 -> "弱火"; case 2 -> "強火"; default -> "業火"; }
                : switch (lv) { case 1 -> "小さな爆発"; case 2 -> "爆発"; default -> "大爆発"; };
    }

    private static boolean boss(Entity e) {
        return e instanceof LivingEntity l && (l.getMaxHealth() > BOSS_HP || e instanceof WitherBoss || e instanceof EnderDragon);
    }

    // ---------------------------------------------------------------- マイクラの火炎耐性を置きかえる

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Pre e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        MobEffectInstance v = p.getEffect(MobEffects.FIRE_RESISTANCE);
        if (v != null) {
            p.removeEffect(MobEffects.FIRE_RESISTANCE);
            give(p, FIRE, v.getDuration(), v.getAmplifier());
        }
        if (p.isInLava()) p.getPersistentData().putLong(LAVA, p.level().getGameTime());
    }

    /** 耐性をつける（今ついているものより強いか長いときだけ） */
    public static void give(ServerPlayer p, Holder<MobEffect> eff, int ticks, int amp) {
        amp = Math.max(0, Math.min(2, amp));
        MobEffectInstance cur = p.getEffect(eff);
        if (cur != null && cur.getAmplifier() > amp && !cur.endsWithin(ticks)) return;
        if (cur != null && cur.getAmplifier() == amp && (cur.isInfiniteDuration() || cur.getDuration() >= ticks)) return;
        p.addEffect(new MobEffectInstance(eff, ticks, amp, false, true, true));
    }

    // ---------------------------------------------------------------- ダメージ

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onHurt(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        DamageSource src = e.getSource();
        Entity atk = src.getEntity();
        Level level = p.level();
        if (atk != null && boss(atk)) p.getPersistentData().putLong(BOSS_HIT, level.getGameTime());
        else if (atk instanceof LivingEntity l && l.getMaxHealth() >= MID_HP) p.getPersistentData().putLong(MID_HIT, level.getGameTime());
        boolean fire = src.is(DamageTypeTags.IS_FIRE), blast = src.is(DamageTypeTags.IS_EXPLOSION);
        if (!fire && !blast) return;
        int lv = fire ? fireLevel(p, src) : blastLevel(src);
        MobEffectInstance ward = p.getEffect(fire ? FIRE : BLAST);
        double cut = ward == null ? 0 : CUT[Math.min(3, ward.getAmplifier() + 1)][lv];
        // 宝石・宝珠の「火耐性 +○%」「爆発耐性 +○%」（合計 80% まで）
        var gear = p.getAttribute(fire ? com.chigusa.jsncraft.stat.ModAttributes.FIRE_GUARD : com.chigusa.jsncraft.stat.ModAttributes.BLAST_GUARD);
        double g = gear == null ? 0 : Math.min(0.8, Math.max(0, gear.getValue()));
        cut = 1 - (1 - cut) * (1 - g);
        if (cut <= 0) return;
        if (cut >= 1) {
            e.setCanceled(true);
            return;
        }
        e.setAmount((float) (e.getAmount() * (1 - cut)));
        // 耐性が足りないことを、たまに知らせる（10秒に1回）
        long now = level.getGameTime();
        if (ward != null && now - p.getPersistentData().getLong(WARNED) > 200) {
            p.getPersistentData().putLong(WARNED, now);
            p.displayClientMessage(Component.literal("§6" + levelName(fire, lv) + "！ §f" + (fire ? "火炎" : "爆発") + "耐性が足りない（"
                    + (int) Math.round(cut * 100) + "%しか防げない）"), true);
        }
    }

    /** 火の強さ */
    public static int fireLevel(ServerPlayer p, DamageSource src) {
        Entity atk = src.getEntity();
        long now = p.level().getGameTime();
        if (atk != null && boss(atk)) return 3;
        if (src.is(DamageTypes.LAVA)) return 2;
        if (src.is(DamageTypes.FIREBALL) || src.is(DamageTypes.UNATTRIBUTED_FIREBALL)) return 2;
        if (src.is(DamageTypes.ON_FIRE)) {
            // 燃えているとき：だれ・どこで燃えたか
            if (now - p.getPersistentData().getLong(BOSS_HIT) < 200) return 3;   // ボスに燃やされた（10秒以内）
            if (now - p.getPersistentData().getLong(MID_HIT) < 200) return 2;    // 中ボスに燃やされた
            if (now - p.getPersistentData().getLong(LAVA) < 200) return 2;       // 溶岩に入った
            if (p.level().dimension() == Level.NETHER) return 2;
            return 1;
        }
        if (atk != null) return 2;   // 敵の火の攻撃
        return 1;   // 火のブロック・たき火・マグマブロック
    }

    /** 爆発の強さ */
    public static int blastLevel(DamageSource src) {
        Entity d = src.getDirectEntity(), atk = src.getEntity();
        if (d instanceof FireworkRocketEntity || src.is(DamageTypes.FIREWORKS)) return 1;
        if (d instanceof Creeper c) return c.isPowered() ? 2 : 1;
        if (d instanceof WitherSkull || d instanceof EndCrystal || d instanceof WitherBoss) return 3;
        if (atk != null && boss(atk) || d != null && boss(d)) return 3;
        if (d instanceof PrimedTnt || d instanceof MinecartTNT || d instanceof LargeFireball) return 2;
        if (d == null && atk == null) return 3;   // 隕石・ベッドの爆発など、だれのものでもない大きな爆発
        return 2;
    }

    private HazardWard() {}
}
