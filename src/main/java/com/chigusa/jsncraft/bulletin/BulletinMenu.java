package com.chigusa.jsncraft.bulletin;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 掲示板の画面。上の6マスは「依頼を出す」タブで報酬を入れるところ（貼るまでは自分の物。閉じたら戻る）。
 * 下は持ち物。
 */
public class BulletinMenu extends AbstractContainerMenu {
    public static final int REWARD_SLOTS = 6;
    public static final int INV_X = 48, INV_Y = 156, REWARD_X = 16, REWARD_Y = 82;
    /** 「依頼を出す」タブを開いているか（報酬のマスはそのときだけ使える）。画面からボタン 0/1 で知らせる */
    public boolean postTab;

    public final SimpleContainer rewards = new SimpleContainer(REWARD_SLOTS);
    private final ContainerLevelAccess access;

    public BulletinMenu(int id, Inventory inv) {
        this(id, inv, ContainerLevelAccess.NULL);
    }

    public BulletinMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(Bulletin.MENU.get(), id);
        this.access = access;
        for (int i = 0; i < REWARD_SLOTS; i++) {
            addSlot(new Slot(rewards, i, REWARD_X + i * 18, REWARD_Y) {
                @Override
                public boolean isActive() {
                    return postTab;
                }
            });
        }
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, INV_X + c * 18, INV_Y + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, INV_X + c * 18, INV_Y + 58));
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((lv, pos) -> lv.getBlockState(pos).getBlock() instanceof BulletinBlock
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64, true);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack s = slot.getItem(), copy = s.copy();
        if (index < REWARD_SLOTS) {
            if (!moveItemStackTo(s, REWARD_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!postTab) return ItemStack.EMPTY;
            if (!moveItemStackTo(s, 0, REWARD_SLOTS, false)) return ItemStack.EMPTY;
        }
        if (s.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0 || id == 1) {
            postTab = id == 1;
            if (!postTab && !player.level().isClientSide) clearContainer(player, rewards);   // 一覧に戻ったら、入れかけの報酬は持ち物へ
            return true;
        }
        return false;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) clearContainer(player, rewards);   // 貼らなかった報酬は持ち物に戻す
    }
}
