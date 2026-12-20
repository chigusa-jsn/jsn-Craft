package com.chigusa.jsncraft.weapon.evo;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.magic.MageSpells;
import com.chigusa.jsncraft.skill.SkillEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * 分岐ツリーの刀の、当てたときの効果。段階が上がるほど発動しやすい。
 * 火：燃やす／光：アンデッドに強い・ときどき回復／地：強くふっとばす・ときどき足止め／闇：吸血
 * 水：濡らす／氷：遅くする・ときどき凍らせる／風：ときどきかまいたち（まわりも切る）／雷：ときどき落雷（まわりにも）
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class EvoEffects {

    /** 効果の中で当てたダメージで、また効果が出ないように */
    private static final ThreadLocal<Boolean> BUSY = ThreadLocal.withInitial(() -> false);

    private static double chance(EvoTree.Node n) {
        return 0.08 + 0.03 * Math.max(0, n.tier() - 3);
    }

    public static String describe(EvoTree.Node n) {
        int pct = (int) Math.round(chance(n) * 100);
        return switch (n.elem()) {
            case FIRE -> "火：当てると燃やす";
            case LIGHT -> "光：アンデッドに +25%・" + pct + "% で少し回復";
            case EARTH -> "地：強くふっとばす・" + pct + "% で足止め";
            case DARK -> "闇：与えたダメージの " + (3 + n.tier()) + "% を吸収";
            case WATER -> "水：" + Math.min(100, pct * 3) + "% で濡らす（雷・地の魔法と組み合わせ技）";
            case ICE -> "氷：遅くする・" + pct + "% で凍らせる";
            case WIND -> "風：" + pct + "% でかまいたち（まわりの敵も切る）";
            case THUNDER -> "雷：" + pct + "% で落雷（まわりの敵にも）";
            default -> null;
        };
    }

    /** 当てた武器：手に持った武器か、投げた三叉槍（大盾は防いだときだけなので、ここでは使わない） */
    private static EvoTree.Node weapon(net.minecraft.world.damagesource.DamageSource src) {
        if (src.getDirectEntity() instanceof ServerPlayer p) {
            if (p.getMainHandItem().isEmpty())   // 素手：はめている籠手
                return com.chigusa.jsncraft.weapon.GauntletItem.equipped(p).getItem() instanceof EvoGauntletItem g ? g.node() : null;
            return p.getMainHandItem().getItem() instanceof EvoItem k && !(k instanceof EvoShieldItem) && !(k instanceof EvoGauntletItem)
                    && !(k instanceof EvoMagic) && !(k instanceof EvoBowItem) ? k.node() : null;
        }
        if (src.getDirectEntity() instanceof net.minecraft.world.entity.projectile.ThrownTrident tr && tr.getOwner() instanceof ServerPlayer)
            return tr.getPickupItemStackOrigin().getItem() instanceof EvoItem k ? k.node() : null;
        if (src.getDirectEntity() instanceof net.minecraft.world.entity.projectile.AbstractArrow ar && ar.getOwner() instanceof ServerPlayer
                && ar.getWeaponItem() != null)   // 分岐ツリーの長弓で撃った矢
            return ar.getWeaponItem().getItem() instanceof EvoBowItem b ? b.node() : null;
        return null;
    }

    /** 当たる前：光のアンデッド特効・魔法の武器の同じ属性の魔法 */
    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent e) {
        if (BUSY.get() || !(e.getSource().getEntity() instanceof ServerPlayer pl)) return;
        MageSpells.Elem cast = com.chigusa.jsncraft.combat.Affinity.currentMagic();
        if (cast != null && cast != MageSpells.Elem.NONE && pl.getMainHandItem().getItem() instanceof EvoMagic m
                && EvoMagic.elem(m.node()) == cast) {
            e.setAmount(e.getAmount() * (float) (1 + EvoMagic.boost(m.node())));
            return;
        }
        EvoTree.Node n = weapon(e.getSource());
        if (n == null || n.elem() != MageSpells.Elem.LIGHT || n.kind() == EvoTree.Kind.START) return;
        if (e.getEntity().getType().is(EntityTypeTags.UNDEAD)) e.setAmount(e.getAmount() * 1.25F);
    }

    /** 当たったあと：属性の効果 */
    @SubscribeEvent
    public static void onHit(LivingDamageEvent.Post e) {
        if (BUSY.get() || !(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        EvoTree.Node n = weapon(e.getSource());
        if (n == null || n.kind() == EvoTree.Kind.START) return;
        apply(p, e.getEntity(), n, e.getNewDamage());
    }

    /** 大盾で防いだとき：相手に属性の効果、反の盾はダメージを返す */
    @SubscribeEvent
    public static void onBlock(net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent e) {
        if (BUSY.get() || !(e.getEntity() instanceof ServerPlayer p) || !e.getBlocked()) return;
        if (!(p.getUseItem().getItem() instanceof EvoShieldItem sh)) return;
        if (!(e.getDamageSource().getEntity() instanceof LivingEntity attacker) || attacker == p || !SkillEffects.isEnemy(p, attacker)) return;
        if (e.getDamageSource().is(net.minecraft.world.damagesource.DamageTypes.THORNS)) return;
        EvoTree.Node n = sh.node();
        float blocked = e.getBlockedDamage();
        if (blocked <= 0) return;
        double r = EvoShieldItem.reflect(n);
        BUSY.set(true);
        try {
            if (r > 0) {
                SkillEffects.hit(p, attacker, blocked * (float) r);
                if (p.level() instanceof ServerLevel level)
                    level.sendParticles(ParticleTypes.CRIT, attacker.getX(), attacker.getY() + attacker.getBbHeight() / 2, attacker.getZ(), 8, 0.3, 0.3, 0.3, 0.2);
            }
        } finally {
            BUSY.set(false);
        }
        apply(p, attacker, n, blocked * 0.6F);
    }

    /** 属性の効果（dmg は「当てたダメージ」。吸収・かまいたち・落雷の強さに使う） */
    private static void apply(ServerPlayer p, LivingEntity t, EvoTree.Node n, float dmg) {
        if (t == p || !(t.level() instanceof ServerLevel level)) return;
        if (n.elem() == MageSpells.Elem.NONE || !SkillEffects.isEnemy(p, t)) return;
        double c = chance(n);
        boolean proc = p.getRandom().nextDouble() < c;
        BUSY.set(true);
        try {
            switch (n.elem()) {
                case FIRE -> t.igniteForSeconds(2 + n.tier() / 2F);
                case LIGHT -> {
                    if (proc) {
                        p.heal(1 + n.tier() / 3F);
                        level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 6, 0.3, 0.5, 0.3, 0.02);
                    }
                }
                case EARTH -> {
                    Vec3 d = t.position().subtract(p.position()).multiply(1, 0, 1);
                    if (d.lengthSqr() > 1e-4) {
                        d = d.normalize().scale(0.35 + 0.03 * n.tier());
                        t.push(d.x, 0.08, d.z);
                        t.hurtMarked = true;
                    }
                    if (proc) t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 2));
                }
                case DARK -> {
                    float heal = dmg * (0.03F + 0.01F * n.tier());
                    if (heal > 0.05F) p.heal(heal);
                }
                case WATER -> {
                    if (p.getRandom().nextDouble() < c * 3) {
                        MageSpells.wet(t, 100);
                        level.sendParticles(ParticleTypes.SPLASH, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(), 10, 0.3, 0.4, 0.3, 0.1);
                    }
                }
                case ICE -> {
                    t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0));
                    if (proc) MageSpells.freeze(t, 30, false);
                }
                case WIND -> {
                    if (proc) {
                        float d = dmg * 0.5F;
                        level.sendParticles(ParticleTypes.SWEEP_ATTACK, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(), 3, 1.2, 0.2, 1.2, 0);
                        level.playSound(null, t.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.4F);
                        for (LivingEntity o : level.getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(3)))
                            if (o != t && o != p && SkillEffects.isEnemy(p, o)) SkillEffects.hit(p, o, d);
                    }
                }
                case THUNDER -> {
                    if (proc) {
                        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                        if (bolt != null) {
                            bolt.moveTo(t.getX(), t.getY(), t.getZ());
                            bolt.setVisualOnly(true);
                            level.addFreshEntity(bolt);
                        }
                        float d = dmg * 0.6F;
                        for (LivingEntity o : level.getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(2.5)))
                            if (o != p && SkillEffects.isEnemy(p, o)) SkillEffects.hit(p, o, o == t ? d * 0.5F : d);
                    }
                }
                default -> {}
            }
        } finally {
            BUSY.set(false);
        }
    }

    private EvoEffects() {}
}
