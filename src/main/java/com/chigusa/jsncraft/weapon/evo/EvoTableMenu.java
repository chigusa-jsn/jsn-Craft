package com.chigusa.jsncraft.weapon.evo;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 進化台の画面。欄 0 = 武器、1〜8 = 鉱石と素材（どの欄に入れてもよい）。
 * data 0・1：選べる先のうち「作ったことがある」もの（8個ずつのビット）。ボタン id = 選べる先の番号。
 */
public class EvoTableMenu extends AbstractContainerMenu {
    public static final int WX = 14, WY = 26, MX = 12, MY = 92;
    private final Container container = new SimpleContainer(9) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };
    private final ContainerLevelAccess access;
    private final ContainerData data;

    public EvoTableMenu(int id, Inventory inv) {
        this(id, inv, ContainerLevelAccess.NULL);
    }

    public EvoTableMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(EvoTable.MENU.get(), id);
        this.access = access;
        Player player = inv.player;
        this.data = player instanceof ServerPlayer sp ? new ContainerData() {
            @Override
            public int get(int i) {
                EvoTree.Choices ch = EvoTree.choices(weapon(), sp);
                int mask = 0;
                for (int k = 0; k < 8; k++) {
                    int idx = i * 8 + k;
                    if (idx < ch.list().size() && EvoTable.known(sp, ch.list().get(idx).id())) mask |= 1 << k;
                }
                return mask;
            }

            @Override
            public void set(int i, int v) {}

            @Override
            public int getCount() {
                return 2;
            }
        } : new SimpleContainerData(2);
        addSlot(new Slot(container, 0, WX, WY) {
            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int i = 0; i < 8; i++) addSlot(new Slot(container, 1 + i, MX + i * 18, MY));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, 59 + c * 18, 140 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 59 + c * 18, 198));
        addDataSlots(data);
    }

    public ItemStack weapon() {
        return slots.get(0).getItem();
    }

    public List<ItemStack> materials() {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 1; i <= 8; i++) out.add(slots.get(i).getItem());
        return out;
    }

    /** 選べる先の index 番目を、作ったことがあるか */
    public boolean known(int index) {
        if (index < 0 || index >= 16) return false;
        return (data.get(index / 8) >> (index % 8) & 1) != 0;
    }

    ContainerLevelAccess access() {
        return access;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return player instanceof ServerPlayer sp && EvoTable.evolve(sp, this, id);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 9) {
            if (!moveItemStackTo(stack, 9, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!slots.get(0).hasItem() && (!EvoTree.choices(stack, player).list().isEmpty())) {
            slots.get(0).setByPlayer(stack.split(1));
        } else {
            if (!moveItemStackTo(stack, 1, 9, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        access.execute((level, pos) -> clearContainer(player, container));
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, EvoTable.TABLE.get());
    }
}
