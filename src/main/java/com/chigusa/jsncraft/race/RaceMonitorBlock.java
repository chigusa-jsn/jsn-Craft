package com.chigusa.jsncraft.race;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 競馬の大型モニター：壁に貼る薄い板。同じ向きで縦横に並べると、1つの大きな画面になる。
 * 画面の中身は {@code RaceMonitorRenderer} が、いちばん左下のモニターからまとめて描く。
 */
public class RaceMonitorBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<RaceMonitorBlock> CODEC = simpleCodec(RaceMonitorBlock::new);
    private static final VoxelShape N = Block.box(0, 0, 14, 16, 16, 16), S = Block.box(0, 0, 0, 16, 16, 2),
            W = Block.box(14, 0, 0, 16, 16, 16), E = Block.box(0, 0, 0, 2, 16, 16);

    public RaceMonitorBlock(Properties p) {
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
        Direction face = ctx.getClickedFace();
        Direction f = face.getAxis().isHorizontal() ? face : ctx.getHorizontalDirection().getOpposite();
        // となりのモニターに向きをそろえる
        for (Direction d : Direction.values()) {
            BlockState n = ctx.getLevel().getBlockState(ctx.getClickedPos().relative(d));
            if (n.getBlock() instanceof RaceMonitorBlock && d.getAxis() != n.getValue(FACING).getAxis()) {
                f = n.getValue(FACING);
                break;
            }
        }
        return defaultBlockState().setValue(FACING, f);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> S;
            case WEST -> W;
            case EAST -> E;
            default -> N;
        };
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RaceMonitorBlockEntity(pos, state);
    }
}
