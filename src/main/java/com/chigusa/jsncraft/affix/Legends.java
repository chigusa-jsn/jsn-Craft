package com.chigusa.jsncraft.affix;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.stat.ResourceService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** レジェンド専用の「〜したとき」能力 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class Legends {
    private static final long UNDYING_CD = 5 * 60 * 20, PHOENIX_CD = 10 * 60 * 20;

    private static boolean ready(ServerPlayer p, String key, long cd) {
        long now = p.serverLevel().getGameTime();
        long last = p.getPersistentData().getLong(key);
        if (last != 0 && now - last < cd && now >= last) return false;
        p.getPersistentData().putLong(key, now);
        return true;
    }

    /** 不死鳥：倒れたとき、10分に1回、全回復でその場に復活（ダウンしない） */
    public static boolean tryPhoenix(ServerPlayer p) {
        if (Affixes.sum(p, "phoenix") <= 0 || !ready(p, "jsn_phoenix", PHOENIX_CD)) return false;
        p.setHealth(p.getMaxHealth());
        p.removeAllEffects();
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 4, false, false));
        ServerLevel level = p.serverLevel();
        level.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 80, 0.6, 1.0, 0.6, 0.08);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 0.8, 0.5, 0.3);
        level.playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1F, 1.2F);
        p.displayClientMessage(Component.literal("🔥 【不死鳥】炎の中からよみがえった！（次は10分後）").withStyle(ChatFormatting.GOLD), false);
        return true;
    }

    /** 不屈：倒れるほどの一撃を、HP1で耐える（5分に1回） */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent.Pre e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (e.getNewDamage() < p.getHealth() || p.getHealth() <= 1) return;
        if (Affixes.sum(p, "undying") <= 0 || !ready(p, "jsn_undying", UNDYING_CD)) return;
        e.setNewDamage(Math.max(0, p.getHealth() - 1));
        p.serverLevel().sendParticles(ParticleTypes.ENCHANTED_HIT, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.6, 0.4, 0.2);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.6F, 1.6F);
        p.displayClientMessage(Component.literal("【不屈】ぎりぎりで踏みとどまった！（次は5分後）").withStyle(ChatFormatting.GOLD), true);
    }

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent e) {
        // 魔力暴走：マナ満タンで与えるダメージアップ
        if (e.getSource().getEntity() instanceof ServerPlayer a && e.getEntity() != a) {
            double of = Affixes.sum(a, "overflow");
            if (of > 0 && ResourceService.get(a).mana >= ResourceService.maxMana(a) - 0.5F) e.setAmount((float) (e.getAmount() * (1 + of)));
            // 雷鳴：近接攻撃の5%で雷
            if (e.getSource().getDirectEntity() == a && Affixes.sum(a, "thunder") > 0 && a.getRandom().nextFloat() < 0.05F
                    && a.level() instanceof ServerLevel sl) {
                LivingEntity t = e.getEntity();
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
                if (bolt != null) {
                    bolt.moveTo(t.getX(), t.getY(), t.getZ());
                    bolt.setVisualOnly(true);
                    sl.addFreshEntity(bolt);
                }
                e.setAmount(e.getAmount() + 6F);
            }
        }
        // 反射：近接で受けたダメージの一部を返す
        if (e.getEntity() instanceof ServerPlayer p && e.getSource().getDirectEntity() instanceof LivingEntity att
                && e.getSource().getEntity() == att && att != p && !e.getSource().is(net.minecraft.world.damagesource.DamageTypes.THORNS)) {
            double th = Math.min(AffixCaps.THORNS, Affixes.sum(p, "thorns"));
            if (th > 0) att.hurt(p.damageSources().thorns(p), (float) (e.getAmount() * th));
        }
    }

    /** 倒したとき：疾風・吸魔・黄金律 */
    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || !(e.getEntity() instanceof Enemy)) return;
        if (Affixes.sum(p, "gale") > 0) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1, false, false, true));
        double md = Affixes.sum(p, "mana_drain");
        if (md > 0) {
            var r = ResourceService.get(p);
            r.mana = Math.min(ResourceService.maxMana(p), r.mana + (float) md);
        }
        double gold = Affixes.sum(p, "golden");
        if (gold > 0 && p.getRandom().nextFloat() < 0.15F) {
            int n = 1 + p.getRandom().nextInt((int) Math.max(1, gold));
            com.chigusa.jsncraft.casino.Chips.give(p, n);
            p.displayClientMessage(Component.literal("【黄金律】チップを " + n + " 枚見つけた").withStyle(ChatFormatting.GOLD), true);
        }
    }

    private Legends() {}
}
