package com.chigusa.jsncraft.stall;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 看板（中身は近くの帳場が持つ。ここは、どの帳場かを画面側で覚えておくだけ） */
public class StallSignBlockEntity extends BlockEntity {
    public BlockPos counter;
    public long searchedAt = -1000;

    public StallSignBlockEntity(BlockPos pos, BlockState state) {
        super(ModStall.SIGN_BE.get(), pos, state);
    }

    /** 近くの帳場を探す（40ティックに1回） */
    public StallBlockEntity counter() {
        if (level == null) return null;
        long now = level.getGameTime();
        if (counter != null && level.getBlockEntity(counter) instanceof StallBlockEntity s) return s;
        if (now - searchedAt < 40 && now >= searchedAt) return null;
        searchedAt = now;
        double best = 1e9;
        counter = null;
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-4, -4, -4), worldPosition.offset(4, 2, 4)))
            if (level.getBlockEntity(p) instanceof StallBlockEntity) {
                double d = p.distSqr(worldPosition);
                if (d < best) {
                    best = d;
                    counter = p.immutable();
                }
            }
        return counter != null && level.getBlockEntity(counter) instanceof StallBlockEntity s ? s : null;
    }
}
