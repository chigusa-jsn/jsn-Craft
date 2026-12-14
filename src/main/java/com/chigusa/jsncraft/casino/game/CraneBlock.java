package com.chigusa.jsncraft.casino.game;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.TallCasinoBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * クレーンゲームの台（縦2マス）。下のブロックに景品の在庫（27マス）がある。
 * 管理者（OP）が手ぶらでスニーク＋右クリックすると、在庫の画面が開く。
 */
public class CraneBlock extends TallCasinoBlock implements EntityBlock {
    public static final MapCodec<CraneBlock> CODEC = simpleCodec(CraneBlock::new);

    public CraneBlock(Properties props) {
        super(props, CasinoGame.CRANE);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new CraneBlockEntity(pos, state) : null;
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
