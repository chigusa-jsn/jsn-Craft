package com.chigusa.jsncraft.moon;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * 月の氷の「氷の穴」。氷穴の錐で月の氷に穴を開けると水がわき、5分たつと凍って閉じる。
 * 穴（まわりが月の氷の水）でだけ、月の魚が釣れる。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class IceHoles {
    public static final int LIFE = 6000;
    private static final Map<ResourceKey<Level>, Map<Long, Long>> HOLES = new HashMap<>();

    /** 穴を開けられる氷か */
    public static boolean isIce(net.minecraft.world.level.block.state.BlockState s) {
        return s.is(ModMoon.LAKE_ICE.get()) || s.is(ModMoon.MOON_ICE.get());
    }

    /** 氷に穴を開ける（水がわく）。5分たつと、元の氷に戻る */
    public static void open(ServerLevel level, BlockPos pos) {
        boolean geode = level.getBlockState(pos).is(ModMoon.MOON_ICE.get());
        level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
        HOLES.computeIfAbsent(level.dimension(), k -> new HashMap<>()).put(pos.asLong(), (level.getGameTime() + LIFE) * 2 + (geode ? 1 : 0));
    }

    /** 釣り針のある水が、月の氷に囲まれた穴か（横4方向と下のうち、4つ以上が氷）。geode＝晶洞の月の氷だけで数える */
    public static boolean isHole(ServerLevel level, BlockPos pos, boolean geode) {
        BlockPos water = level.getFluidState(pos).isEmpty() ? pos.below() : pos;
        if (level.getFluidState(water).isEmpty()) return false;
        int ice = 0;
        for (Direction d : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN}) {
            var s = level.getBlockState(water.relative(d));
            if (geode ? s.is(ModMoon.MOON_ICE.get()) : isIce(s)) ice++;
        }
        return ice >= 4;
    }

    @SubscribeEvent
    public static void onTick(LevelTickEvent.Post e) {
        if (!(e.getLevel() instanceof ServerLevel level) || level.getGameTime() % 100 != 0) return;
        Map<Long, Long> m = HOLES.get(level.dimension());
        if (m == null || m.isEmpty()) return;
        long now = level.getGameTime();
        for (Iterator<Map.Entry<Long, Long>> it = m.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            if (now < en.getValue() / 2) continue;
            boolean geode = (en.getValue() & 1) == 1;
            BlockPos p = BlockPos.of(en.getKey());
            if (!level.isLoaded(p)) continue;
            it.remove();
            if (level.getBlockState(p).is(Blocks.WATER) && level.getFluidState(p).isSource()) {
                level.setBlock(p, (geode ? ModMoon.MOON_ICE : ModMoon.LAKE_ICE).get().defaultBlockState(), 3);
                level.playSound(null, p, net.minecraft.sounds.SoundEvents.GLASS_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 0.6F);
            }
        }
    }

    private IceHoles() {}
}
