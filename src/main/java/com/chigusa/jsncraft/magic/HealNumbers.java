package com.chigusa.jsncraft.magic;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.network.DamageNumberPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * ヒーラーの回復量を、ダメージの数字と同じように緑で出す（回復した人に見える）。
 * その場で治した分と、そのあと20秒の「再生」で治った分を数える。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class HealNumbers {
    public static final ThreadLocal<ServerPlayer> CASTER = new ThreadLocal<>();
    private static final String KEY = "jsn_last_healer", UNTIL = "jsn_last_healer_until";

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHeal(LivingHealEvent e) {
        if (e.isCanceled() || e.getAmount() < 0.5F) return;
        LivingEntity t = e.getEntity();
        if (t.level().isClientSide) return;
        float real = Math.min(e.getAmount(), t.getMaxHealth() - t.getHealth());
        ServerPlayer healer = CASTER.get();
        long now = t.level().getGameTime();
        if (healer != null) {
            t.getPersistentData().putUUID(KEY, healer.getUUID());
            t.getPersistentData().putLong(UNTIL, now + 400);
        } else if (t.hasEffect(MobEffects.REGENERATION) && t.getPersistentData().hasUUID(KEY) && t.getPersistentData().getLong(UNTIL) >= now
                && t.getServer() != null) {
            healer = t.getServer().getPlayerList().getPlayer(t.getPersistentData().getUUID(KEY));
        }
        if (healer == null || real < 0.5F) return;
        PacketDistributor.sendToPlayer(healer, new DamageNumberPayload(t.getX(), t.getY() + t.getBbHeight() + 0.3, t.getZ(), real, 3));
    }

    private HealNumbers() {}
}
