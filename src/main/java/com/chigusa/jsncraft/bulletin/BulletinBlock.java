package com.chigusa.jsncraft.bulletin;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 掲示板：右クリックで依頼の一覧を見たり、依頼を貼ったりできる */
public class BulletinBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<BulletinBlock> CODEC = simpleCodec(BulletinBlock::new);

    public BulletinBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    private static final VoxelShape NS = Shapes.or(Block.box(0, 4, 6, 16, 16, 10), Block.box(1, 0, 7, 3, 4, 9), Block.box(13, 0, 7, 15, 4, 9));
    private static final VoxelShape EW = Shapes.or(Block.box(6, 4, 0, 10, 16, 16), Block.box(7, 0, 1, 9, 4, 3), Block.box(7, 0, 13, 9, 4, 15));

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        Direction d = state.getValue(FACING);
        return d == Direction.NORTH || d == Direction.SOUTH ? NS : EW;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) Bulletin.open(sp, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
