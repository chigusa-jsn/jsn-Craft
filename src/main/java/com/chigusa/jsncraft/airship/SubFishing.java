package com.chigusa.jsncraft.airship;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * 潜水艦の釣り席：竿を使うと、浮きが船の真下（床の釣り穴の下）の水の中にとどまる。
 * 水面まで浮かんでいかないので、潜ったままの深さで釣れる。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class SubFishing {
    /** 浮きを置く場所（水でなければ null） */
    @Nullable
    private static Vec3 spot(FishingHook hook) {
        if (!(hook.getPlayerOwner() instanceof Player p) || !(p.getVehicle() instanceof Airship a) || !a.submarine()) return null;
        if (a.seatOf(p) == 0 || !a.isInWater()) return null;
        Vec3 seat = a.seatPos(p);
        Vec3 at = new Vec3(seat.x, a.getY() - 1.2, seat.z);
        if (!hook.level().getFluidState(BlockPos.containing(at)).is(FluidTags.WATER)) return null;
        return at;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent e) {
        if (!(e.getEntity() instanceof FishingHook hook)) return;
        Vec3 at = spot(hook);
        if (at == null) return;
        hook.setPos(at);
        hook.setDeltaMovement(Vec3.ZERO);
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof FishingHook hook) || hook.getHookedIn() != null) return;   // 見た目がずれないよう、両方で動かす
        Vec3 at = spot(hook);
        if (at == null) return;
        if (hook.position().distanceToSqr(at) > 0.04) hook.setPos(at);
        hook.setDeltaMovement(Vec3.ZERO);
    }

    private SubFishing() {}
}
