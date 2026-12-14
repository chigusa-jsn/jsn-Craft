package com.chigusa.jsncraft.wheel;

import com.chigusa.jsncraft.casino.TallMachineBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

/** ビッグホイールのかけ台：近く（12マス以内）のホイールにかける（縦2マス） */
public class WheelTerminalBlock extends TallMachineBlock {
    public static final MapCodec<WheelTerminalBlock> CODEC = simpleCodec(WheelTerminalBlock::new);

    public WheelTerminalBlock(Properties p) {
        super(p);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void open(ServerPlayer player, BlockPos base) {
        WheelService.open(player, base);
    }
}
