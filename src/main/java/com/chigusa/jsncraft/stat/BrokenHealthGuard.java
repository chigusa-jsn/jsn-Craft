package com.chigusa.jsncraft.stat;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * 「体力が 0 なのに死なない」を防ぐ安全装置。
 * ダメージの計算がどこかで「数でない値（NaN）」になると、体力が NaN になって、0 に見えるのに死ななくなる。
 * いろいろなMOD（特殊個体・ダメージ倍率など）が重なると起きることがあるので、最後に見張る。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class BrokenHealthGuard {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void incoming(LivingIncomingDamageEvent e) {
        if (Float.isNaN(e.getAmount())) e.setAmount(0);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void damage(LivingDamageEvent.Pre e) {
        if (Float.isNaN(e.getNewDamage())) e.setNewDamage(0);
    }

    @SubscribeEvent
    static void tick(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof LivingEntity le) || le.level().isClientSide || le.tickCount % 10 != 0) return;
        if (Float.isNaN(le.getAbsorptionAmount())) le.setAbsorptionAmount(0);
        float hp = le.getHealth();
        if (Float.isNaN(hp) || Float.isInfinite(hp)) {
            // 体力が壊れている：いったん 1 にしてから倒す（ドロップも出る）
            JsnCraft.LOGGER.warn("[jsn-Craft] 体力が壊れていた {} を倒しました（{}）", le.getType(), hp);
            le.setHealth(1);
            le.kill();
        } else if (hp <= 0 && le.isAlive() && !le.isDeadOrDying()) {
            le.kill();
        }
    }

    private BrokenHealthGuard() {}
}
