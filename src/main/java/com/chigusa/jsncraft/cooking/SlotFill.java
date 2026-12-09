package com.chigusa.jsncraft.cooking;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/** 台の枠に、持ち物から材料を入れる（錬金台・細工台・釣り竿台の自動配置） */
public final class SlotFill {
    /**
     * slot に、match する物を count 個まで入れる。ちがう物が入っていたら持ち物に戻す。
     * 足りなければ入るだけ入れて false。
     */
    public static boolean fill(ServerPlayer p, Container box, int slot, Predicate<ItemStack> match, int count, String name) {
        Inventory inv = p.getInventory();
        ItemStack cur = box.getItem(slot);
        if (!cur.isEmpty() && !match.test(cur)) {
            if (!inv.add(cur)) p.drop(cur, false);
            box.setItem(slot, ItemStack.EMPTY);
            cur = ItemStack.EMPTY;
        }
        int need = count - cur.getCount();
        for (int i = 0; i < inv.getContainerSize() && need > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty() || !match.test(s)) continue;
            if (!cur.isEmpty() && !ItemStack.isSameItemSameComponents(cur, s)) continue;
            int max = Math.min(need, (cur.isEmpty() ? s.getMaxStackSize() : cur.getMaxStackSize()) - cur.getCount());
            if (max <= 0) break;
            ItemStack took = s.split(max);
            if (cur.isEmpty()) cur = took;
            else cur.grow(took.getCount());
            need -= took.getCount();
        }
        box.setItem(slot, cur);
        box.setChanged();
        inv.setChanged();
        if (need > 0 && name != null) p.displayClientMessage(Component.literal("「" + name + "」があと " + need + " 個たりない").withStyle(ChatFormatting.GRAY), true);
        return need <= 0;
    }

    private SlotFill() {}
}
