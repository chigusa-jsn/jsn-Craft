package com.chigusa.jsncraft.casino.prize;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.CasinoService;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** 景品交換所のカウンター（横2マス）。part 0=左（置いた所・景品の設定がある所）1=右 */
public class PrizeCounterBlock extends BaseEntityBlock {
    public static final MapCodec<PrizeCounterBlock> CODEC = simpleCodec(PrizeCounterBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 1);
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    public PrizeCounterBlock(Properties p) {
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

    private static Direction right(Direction f) {
        return f.getCounterClockWise();
    }

    static BlockPos basePos(BlockState s, BlockPos pos) {
        return s.getValue(PART) == 1 ? pos.relative(right(s.getValue(FACING)).getOpposite()) : pos;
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
            BlockPos base = basePos(state, pos);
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
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new PrizeCounterBlockEntity(pos, state) : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) CasinoService.open(sp, CasinoGame.PRIZE, basePos(state, pos));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
