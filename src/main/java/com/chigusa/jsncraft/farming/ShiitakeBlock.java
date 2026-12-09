package com.chigusa.jsncraft.farming;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.state.BlockState;

/** しいたけ：原木（どの木の丸太でも）の横に付けて育てる。ココアと同じ3段階。 */
public class ShiitakeBlock extends CocoaBlock {
    public ShiitakeBlock(Properties p) {
        super(p);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.relative(state.getValue(FACING))).is(BlockTags.LOGS);
    }
}
