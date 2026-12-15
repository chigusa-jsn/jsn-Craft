package com.chigusa.jsncraft.stall;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 露店の看板（横2マスの板）。近く（4マス以内）の帳場の看板（文字＋ドット絵）を、表と裏に描く。
 * part 0 = 左（置いた所）、1 = 右（正面から見て）
 */
public class StallSignBlock extends BaseEntityBlock {
    public static final MapCodec<StallSignBlock> CODEC = simpleCodec(StallSignBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 1);
    private static final VoxelShape NS = Block.box(0, 0, 7, 16, 16, 9), EW = Block.box(7, 0, 0, 9, 16, 16);

    public StallSignBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, PART);
    }

    public static Direction right(Direction f) {
        return f.getCounterClockWise();
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction f = ctx.getHorizontalDirection().getOpposite();
        if (!ctx.getLevel().getBlockState(ctx.getClickedPos().relative(right(f))).canBeReplaced(ctx)) return null;
        return defaultBlockState().setValue(FACING, f).setValue(PART, 0);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.relative(right(state.getValue(FACING))), state.setValue(PART, 1), 3);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        Direction f = state.getValue(FACING);
        Direction toOther = state.getValue(PART) == 0 ? right(f) : right(f).getOpposite();
        if (dir == toOther && !(neighbor.is(this) && neighbor.getValue(FACING) == f && neighbor.getValue(PART) != state.getValue(PART)))
            return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && state.getValue(PART) == 1) {
            BlockPos base = pos.relative(right(state.getValue(FACING)).getOpposite());
            if (level.getBlockState(base).is(this)) {
                if (player.isCreative()) level.setBlock(base, Blocks.AIR.defaultBlockState(), 35);
                else level.destroyBlock(base, true, player);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? NS : EW;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new StallSignBlockEntity(pos, state) : null;
    }
}
