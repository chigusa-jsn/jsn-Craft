package com.chigusa.jsncraft.casino.holdem;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.ModCasino;
import com.chigusa.jsncraft.casino.table.TableBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** テキサスホールデムの卓 */
public class HoldemTableBlock extends TableBlock {
    public static final MapCodec<HoldemTableBlock> CODEC = simpleCodec(HoldemTableBlock::new);

    public HoldemTableBlock(Properties p) {
        super(p, CasinoGame.HOLDEM);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HoldemTableBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModCasino.HOLDEM_BE.get(), HoldemTableBlockEntity::serverTick);
    }
}
