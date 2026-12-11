package com.chigusa.jsncraft.moon;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 月の飾り（臼と杵・うさぎの置物・屏風・竹灯籠）。置いた人のほうを向く。thin＝屏風のように薄い */
public class MoonDecorBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<MoonDecorBlock> CODEC = simpleCodec(p -> new MoonDecorBlock(p, Block.box(0, 0, 0, 16, 16, 16), false));
    private final VoxelShape shape;
    private final boolean thin;
    private static final VoxelShape THIN_NS = Block.box(0, 0, 6.5, 16, 16, 9.5), THIN_EW = Block.box(6.5, 0, 0, 9.5, 16, 16);

    public MoonDecorBlock(Properties p, VoxelShape shape, boolean thin) {
        super(p);
        this.shape = shape;
        this.thin = thin;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (!thin) return shape;
        return s.getValue(FACING).getAxis() == Direction.Axis.Z ? THIN_NS : THIN_EW;
    }
}
