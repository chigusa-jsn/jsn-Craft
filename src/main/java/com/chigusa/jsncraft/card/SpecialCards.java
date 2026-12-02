package com.chigusa.jsncraft.card;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;

/** 特別なカード（スティーブ）をもらった人の記録。1人1回まで */
public final class SpecialCards extends SavedData {
    private final Set<String> claimed = new HashSet<>();

    private static SpecialCards get(ServerPlayer p) {
        return p.server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(SpecialCards::new, SpecialCards::load), "jsn_card_special");
    }

    private static SpecialCards load(CompoundTag tag, HolderLookup.Provider reg) {
        SpecialCards d = new SpecialCards();
        ListTag l = tag.getList("steve", Tag.TAG_STRING);
        for (int i = 0; i < l.size(); i++) d.claimed.add(l.getString(i));
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
        ListTag l = new ListTag();
        for (String s : claimed) l.add(StringTag.valueOf(s));
        tag.put("steve", l);
        return tag;
    }

    /** まだもらっていなければ記録して true */
    public static boolean claim(ServerPlayer p) {
        SpecialCards d = get(p);
        if (!d.claimed.add(p.getUUID().toString())) return false;
        d.setDirty();
        return true;
    }
}
