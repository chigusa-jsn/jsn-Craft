package com.chigusa.jsncraft.skill;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.network.DamageNumberPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** プレイヤーが与えたダメージを、数字で見せる。 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class CombatFeedback {

    /** ダメージの処理が始まるとき、前の会心の目印を消しておく */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onIncoming(LivingIncomingDamageEvent event) {
        HitFlags.CRIT.set(false);
        HitFlags.CRIT_BONUS.set(0.0);
        com.chigusa.jsncraft.combat.Affinity.RESULT.set(0);
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        boolean crit = HitFlags.CRIT.get();
        HitFlags.CRIT.set(false);
        int aff = com.chigusa.jsncraft.combat.Affinity.RESULT.get();
        com.chigusa.jsncraft.combat.Affinity.RESULT.set(0);
        // ため中に大きなダメージを受けたら、ためが止まる
        if (event.getEntity() instanceof ServerPlayer hurt && event.getNewDamage() > 0) SkillService.interrupt(hurt, event.getNewDamage());
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        LivingEntity victim = event.getEntity();
        if (victim == player || event.getNewDamage() <= 0) return;
        int style = aff > 0 ? 4 : aff < 0 ? 5 : HitFlags.SKILL.get() ? 2 : crit ? 1 : 0;
        PacketDistributor.sendToPlayer(player, new DamageNumberPayload(
                victim.getX(), victim.getY() + victim.getBbHeight() + 0.3, victim.getZ(), event.getNewDamage(), style));
    }

    private CombatFeedback() {}
}
