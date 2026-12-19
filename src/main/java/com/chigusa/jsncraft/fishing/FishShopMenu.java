package com.chigusa.jsncraft.fishing;

import com.chigusa.jsncraft.cooking.ModCooking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** 魚屋の画面：上の27枠に魚を入れて「売る」。閉じると売らなかった物は戻る。data 0 合計（チップ×10） */
public class FishShopMenu extends AbstractContainerMenu {
    private final SimpleContainer box = new SimpleContainer(27);
    private final ContainerData data;
    private final Player player;

    public FishShopMenu(int id, Inventory inv) {
        super(FishShopReg.MENU.get(), id);
        this.player = inv.player;
        this.data = player.level().isClientSide ? new SimpleContainerData(2) : new ContainerData() {
            @Override
            public int get(int i) {
                double t = 0;
                for (int k = 0; k < box.getContainerSize(); k++) t += FishShop.price(box.getItem(k));
                long v = Math.min(Integer.MAX_VALUE, Math.round(t * 10));
                return i == 0 ? (int) (v & 0xFFFF) : (int) ((v >> 16) & 0xFFFF);
            }

            @Override
            public void set(int i, int v) {
            }

            @Override
            public int getCount() {
                return 2;
            }
        };
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(box, c + r * 9, 8 + c * 18, 30 + r * 18) {
                    @Override
                    public boolean mayPlace(ItemStack s) {
                        return FishShop.unitPrice(s) > 0;
                    }
                });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 102 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 160));
        addDataSlots(data);
    }

    /** 合計（チップ。小数第1位まで） */
    public double total() {
        return ((data.get(0) & 0xFFFF) | ((data.get(1) & 0xFFFF) << 16)) / 10.0;
    }

    @Override
    public boolean clickMenuButton(Player p, int id) {
        if (id != 0 || !(p instanceof ServerPlayer sp)) return false;
        List<ItemStack> list = new ArrayList<>();
        for (int k = 0; k < box.getContainerSize(); k++) if (!box.getItem(k).isEmpty()) list.add(box.getItem(k));
        long got = FishShop.sell(sp, list);
        if (got <= 0) {
            sp.displayClientMessage(Component.literal("売れる物が入っていない（合計が10円に満たない）").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        box.clearContent();
        sp.level().playSound(null, sp.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.2F);
        sp.displayClientMessage(Component.literal("毎度あり！ " + com.chigusa.jsncraft.casino.Money.text(got) + " 受け取った").withStyle(ChatFormatting.GOLD), true);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack s = slot.getItem();
        ItemStack copy = s.copy();
        if (index < 27) {
            if (!moveItemStackTo(s, 27, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (FishShop.unitPrice(s) <= 0 || !moveItemStackTo(s, 0, 27, false)) return ItemStack.EMPTY;
        }
        if (s.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        if (!p.level().isClientSide) clearContainer(p, box);
    }

    @Override
    public boolean stillValid(Player p) {
        return true;
    }
}
