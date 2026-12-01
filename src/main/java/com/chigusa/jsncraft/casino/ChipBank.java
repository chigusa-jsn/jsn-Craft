package com.chigusa.jsncraft.casino;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/** スマホの中のチップ（ワールドに保存）。auto=勝ったチップをスマホに入れる */
public final class ChipBank extends SavedData {
    private CompoundTag data = new CompoundTag();

    public static ChipBank get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(ChipBank::new, ChipBank::load), "jsn_chip_bank");
    }

    private static ChipBank load(CompoundTag tag, HolderLookup.Provider reg) {
        ChipBank b = new ChipBank();
        b.data = tag.copy();
        return b;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        for (String k : data.getAllKeys()) tag.put(k, data.get(k).copy());
        return tag;
    }

    private CompoundTag of(UUID id) {
        String k = id.toString();
        if (!data.contains(k)) data.put(k, new CompoundTag());
        return data.getCompound(k);
    }

    public long balance(UUID id) {
        return data.contains(id.toString()) ? of(id).getLong("chips") : 0;
    }

    public void set(UUID id, long v) {
        of(id).putLong("chips", Math.max(0, v));
        setDirty();
    }

    public boolean auto(UUID id) {
        return data.contains(id.toString()) && of(id).getBoolean("auto");
    }

    public void setAuto(UUID id, boolean v) {
        of(id).putBoolean("auto", v);
        setDirty();
    }
}
