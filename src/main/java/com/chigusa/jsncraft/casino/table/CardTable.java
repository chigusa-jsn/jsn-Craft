package com.chigusa.jsncraft.casino.table;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/** みんなで囲む卓（テキサスホールデム・麻雀）：操作を受けて、その人から見た様子を返す */
public interface CardTable {
    void act(ServerPlayer p, CompoundTag d);

    CompoundTag view(ServerPlayer p);
}
