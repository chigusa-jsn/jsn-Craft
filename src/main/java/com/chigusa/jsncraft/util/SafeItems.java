package com.chigusa.jsncraft.util;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * アイテムを安全に保存・読みこみする。
 * マイクラは 99 個を超える山や、こわれた部品のアイテムを保存できず、例外が出るとまわりのデータごと消えてしまう。
 * ここでは 1 個ずつにして保存し直し、本当の個数を "jsn_count" に覚える。どうしても無理なものだけ捨ててログに残す。
 */
public final class SafeItems {
    private static final String COUNT = "jsn_count";

    /** 保存できなければ null（そのアイテムだけ飛ばす） */
    public static CompoundTag save(ItemStack s, HolderLookup.Provider reg) {
        if (s == null || s.isEmpty()) return null;
        try {
            Tag t = s.save(reg);
            if (t instanceof CompoundTag c) return c;
        } catch (Exception ignored) {
        }
        try {
            Tag t = s.copyWithCount(1).save(reg);
            if (t instanceof CompoundTag c) {
                c.putInt(COUNT, s.getCount());
                return c;
            }
        } catch (Exception e) {
            JsnCraft.LOGGER.error("アイテムを保存できませんでした（このアイテムだけ飛ばします）: {}", s, e);
        }
        return null;
    }

    /** save で保存したものを読む（空なら EMPTY） */
    public static ItemStack parse(HolderLookup.Provider reg, Tag t) {
        if (!(t instanceof CompoundTag c) || c.isEmpty()) return ItemStack.EMPTY;
        ItemStack s = ItemStack.parseOptional(reg, c);
        if (!s.isEmpty() && c.contains(COUNT)) s.setCount(Math.max(1, c.getInt(COUNT)));
        return s;
    }

    private SafeItems() {}
}
