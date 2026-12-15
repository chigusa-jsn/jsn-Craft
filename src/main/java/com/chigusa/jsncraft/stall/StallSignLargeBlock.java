package com.chigusa.jsncraft.stall;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** 露店の看板（横3マス）。ドット絵は真ん中に、両はしは背景色。 */
public class StallSignLargeBlock extends StallSignBlock {
    public static final MapCodec<StallSignLargeBlock> CODEC3 = simpleCodec(StallSignLargeBlock::new);
    public static final IntegerProperty PART3 = IntegerProperty.create("part", 0, 2);

    public StallSignLargeBlock(Properties p) {
        super(p);
    }

    @Override
    public int width() {
        return 3;
    }

    @Override
    protected IntegerProperty part() {
        return PART3;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC3;
    }
}
