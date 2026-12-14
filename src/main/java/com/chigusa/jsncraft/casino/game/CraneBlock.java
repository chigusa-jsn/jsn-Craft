package com.chigusa.jsncraft.casino.game;

import com.chigusa.jsncraft.casino.CasinoBlock;
import com.chigusa.jsncraft.casino.CasinoGame;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * クレーンゲームの台（横2×縦2）。part：0=左下（置いた所・在庫とアイテムが出る所）1=右下 2=左上 3=右上（正面から見て）。
 * 管理者（OP）が手ぶらでスニーク＋右クリックすると、景品の在庫（27マス）が開く。
 */
public class CraneBlock extends CasinoBlock implements EntityBlock {
    public static final MapCodec<CraneBlock> CODEC = simpleCodec(CraneBlock::new);
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);

    public CraneBlock(Properties props) {
        super(props, CasinoGame.CRANE);
        registerDefaultState(defaultBlockState().setValue(PART, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(PART);
    }

    private static Direction right(Direction facing) {
        return facing.getCounterClockWise();
    }

    @Override
    protected BlockPos basePos(BlockState s, BlockPos pos) {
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

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Block.box(0, 0, 0, 16, 16, 16);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == 0 ? new CraneBlockEntity(pos, state) : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown() && player instanceof ServerPlayer sp) {
            if (!sp.hasPermissions(2)) {
                sp.displayClientMessage(Component.literal("景品を入れられるのは管理者だけだよ"), true);
                return InteractionResult.SUCCESS;
            }
            if (level.getBlockEntity(basePos(state, pos)) instanceof CraneBlockEntity be)
                sp.openMenu(new SimpleMenuProvider((id, inv, pl) -> ChestMenu.threeRows(id, inv, be.items),
                        Component.literal("クレーンゲームの景品（1マス＝景品1つ）")));
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) return InteractionResult.SUCCESS;
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CraneBlockEntity be) Containers.dropContents(level, pos, be.items);
        super.onRemove(state, level, pos, newState, moved);
    }
}
