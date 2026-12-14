package com.chigusa.jsncraft.race;

import com.chigusa.jsncraft.casino.TallMachineBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/** 競馬の台：サーバー全体で1つのレースにかける（縦2マス） */
public class RaceTerminalBlock extends TallMachineBlock {
    public static final MapCodec<RaceTerminalBlock> CODEC = simpleCodec(RaceTerminalBlock::new);

    public RaceTerminalBlock(Properties p) {
        super(p);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void open(ServerPlayer player, BlockPos base) {
        RaceService.open(player, base);
    }
}
