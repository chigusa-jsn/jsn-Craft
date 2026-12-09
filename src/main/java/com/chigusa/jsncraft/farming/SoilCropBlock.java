package com.chigusa.jsncraft.farming;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/**
 * 畑ではない土に植える作物：獄炎茸（ナイリウム・ソウルソイル）、星の実（エンドストーン）、まつたけ（ポドゾル）。
 * 暗くても育つ。slow 回に1回の割合で育つ。
 */
public class SoilCropBlock extends JsnCropBlock {
    public enum Soil { NETHER, END, PODZOL }

    private final Soil soil;
    private final int slow;

    public SoilCropBlock(Properties props, Supplier<? extends ItemLike> seed, Supplier<? extends ItemLike> fruit, boolean perennial, Soil soil, int slow) {
        super(props, seed, fruit, perennial);
        this.soil = soil;
        this.slow = slow;
    }

    @Override
    protected boolean mayPlaceOn(BlockState st, BlockGetter level, BlockPos pos) {
        return switch (soil) {
            case NETHER -> st.is(BlockTags.NYLIUM) || st.is(Blocks.SOUL_SOIL) || st.is(Blocks.SOUL_SAND);
            case END -> st.is(Blocks.END_STONE);
            case PODZOL -> st.is(Blocks.PODZOL);
        };
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = getAge(state);
        if (age < getMaxAge() && random.nextInt(slow) == 0) level.setBlock(pos, getStateForAge(age + 1), 2);
    }
}
