package com.chigusa.jsncraft.combat;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.skill.SkillEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * 挑発（盾騎士の挑発・雄叫び・不落の城塞）。
 *  - 浮いている敵にも届くように、上下も半径ぶん（最低6ブロック）見る
 *  - 挑発している間は、ほかの人に殴られても狙いを変えさせない（LivingChangeTargetEvent で戻す）
 *  - ウォーデンのような「脳みそ」で狙いを決める敵は、狙いの記憶と怒りも書きかえる
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class Taunt {
    private record Lock(UUID player, long until) {}

    private static final WeakHashMap<Mob, Lock> LOCKS = new WeakHashMap<>();

    /** まわりの敵を引きつける。ticks のあいだ狙いを固定。引きつけた数を返す */
    public static int around(ServerPlayer p, Vec3 c, double r, int ticks) {
        int n = 0;
        double v = Math.max(6, r);
        for (Mob mob : p.serverLevel().getEntitiesOfClass(Mob.class, new AABB(c, c).inflate(r, v, r), m -> SkillEffects.isEnemy(p, m))) {
            if (mob.position().distanceTo(c) > Math.max(r, 0.1) + v) continue;
            force(mob, p, ticks);
            n++;
        }
        return n;
    }

    /** 1体を引きつける */
    public static void force(Mob mob, ServerPlayer p, int ticks) {
        LOCKS.put(mob, new Lock(p.getUUID(), mob.level().getGameTime() + ticks));
        mob.setTarget(p);
        if (mob instanceof Warden w) {
            w.increaseAngerAt(p, 150, false);
            w.setAttackTarget(p);
        } else if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
            mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, (LivingEntity) p);
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent e) {
        if (!(e.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
        Lock lock = LOCKS.get(mob);
        if (lock == null) return;
        if (mob.level().getGameTime() > lock.until()) { LOCKS.remove(mob); return; }
        if (!(mob.level().getPlayerByUUID(lock.player()) instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator()) {
            LOCKS.remove(mob);
            return;
        }
        if (e.getNewAboutToBeSetTarget() != p) e.setNewAboutToBeSetTarget(p);
    }

    private Taunt() {}
}
