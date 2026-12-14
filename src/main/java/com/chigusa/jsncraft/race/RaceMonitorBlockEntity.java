package com.chigusa.jsncraft.race;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 大型モニター（中身は持たない。画面の大きさだけ、画面側で数えておく） */
public class RaceMonitorBlockEntity extends BlockEntity {
    public static final int MAX = 16;
    /** 画面側で使う：左下のモニターか、横と縦のマス数、数えた時間 */
    public boolean master;
    public int width = 1, height = 1;
    public long measuredAt = Long.MIN_VALUE;

    public RaceMonitorBlockEntity(BlockPos pos, BlockState state) {
        super(ModRace.MONITOR_BE.get(), pos, state);
    }

    /** 見ている人から見て「右」 */
    public static Direction right(Direction facing) {
        return facing.getCounterClockWise();
    }

    private static boolean same(Level level, BlockPos p, Direction facing) {
        BlockState s = level.getBlockState(p);
        return s.getBlock() instanceof RaceMonitorBlock && s.getValue(RaceMonitorBlock.FACING) == facing;
    }

    /** 左下かどうかと、画面の大きさを数える（10ティックに1回） */
    public void measure() {
        Level level = getLevel();
        if (level == null) return;
        long now = level.getGameTime();
        if (now - measuredAt < 10 && now >= measuredAt) return;
        measuredAt = now;
        Direction f = getBlockState().getValue(RaceMonitorBlock.FACING), r = right(f);
        BlockPos p = getBlockPos();
        master = !same(level, p.relative(r.getOpposite()), f) && !same(level, p.below(), f);
        if (!master) return;
        int w = 1, h = 1;
        while (w < MAX && same(level, p.relative(r, w), f)) w++;
        // 上へ：左から右まで全部そろっている段だけ数える
        outer:
        while (h < MAX) {
            for (int x = 0; x < w; x++) if (!same(level, p.relative(r, x).above(h), f)) break outer;
            h++;
        }
        width = w;
        height = h;
    }
}
