package com.chigusa.jsncraft.bulletin;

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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 掲示板：横2×縦2の大きな板。右クリックで依頼の一覧を見たり、依頼を貼ったりできる。
 * part：0=左下（置いた所・アイテムが出る所）1=右下 2=左上 3=右上（左右は正面から見て）
 */
public class BulletinBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<BulletinBlock> CODEC = simpleCodec(BulletinBlock::new);
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);

    public BulletinBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, PART);
    }

    /** 正面から見て右の方向 */
    private static Direction right(Direction facing) {
        return facing.getCounterClockWise();
    }

    /** 左下（part 0）の位置 */
    public static BlockPos basePos(BlockState s, BlockPos pos) {
        int part = s.getValue(PART);
        return pos.relative(right(s.getValue(FACING)).getOpposite(), part & 1).below(part >> 1);
    }

    private static BlockPos partPos(BlockPos base, Direction facing, int part) {
        return base.relative(right(facing), part & 1).above(part >> 1);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction facing = ctx.getHorizontalDirection().getOpposite();
        BlockPos base = ctx.getClickedPos();
        Level level = ctx.getLevel();
        if (base.getY() >= level.getMaxBuildHeight() - 1) return null;
        for (int part = 1; part < 4; part++)
            if (!level.getBlockState(partPos(base, facing, part)).canBeReplaced(ctx)) return null;
        return defaultBlockState().setValue(FACING, facing).setValue(PART, 0);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        for (int part = 1; part < 4; part++) level.setBlock(partPos(pos, state.getValue(FACING), part), state.setValue(PART, part), 3);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        int part = state.getValue(PART);
        Direction facing = state.getValue(FACING);
        Direction side = (part & 1) == 0 ? right(facing) : right(facing).getOpposite();
        Direction vert = (part >> 1) == 0 ? Direction.UP : Direction.DOWN;
        int want = dir == side ? part ^ 1 : dir == vert ? part ^ 2 : -1;
        if (want >= 0 && !(neighbor.is(this) && neighbor.getValue(FACING) == facing && neighbor.getValue(PART) == want))
            return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, dir, neighbor, level, pos, neighborPos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide) {
            BlockPos base = basePos(state, pos);
            Direction facing = state.getValue(FACING);
            for (int part = 0; part < 4; part++) {
                BlockPos p = partPos(base, facing, part);
                if (p.equals(pos) || !level.getBlockState(p).is(this)) continue;
                if (part == 0 && !player.isCreative()) level.destroyBlock(p, true, player);   // アイテムは左下から出る
                else level.setBlock(p, Blocks.AIR.defaultBlockState(), 35);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    private static final VoxelShape NS_LOW = Block.box(0, 0, 6, 16, 16, 10), NS_UP = Block.box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape EW_LOW = Block.box(6, 0, 0, 10, 16, 16), EW_UP = Block.box(6, 0, 0, 10, 16, 16);

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        Direction d = state.getValue(FACING);
        boolean up = state.getValue(PART) >= 2;
        return d == Direction.NORTH || d == Direction.SOUTH ? (up ? NS_UP : NS_LOW) : (up ? EW_UP : EW_LOW);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) Bulletin.open(sp, basePos(state, pos));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
