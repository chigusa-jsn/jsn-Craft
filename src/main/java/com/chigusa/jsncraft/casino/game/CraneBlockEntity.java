package com.chigusa.jsncraft.casino.game;

import com.chigusa.jsncraft.casino.ModCasino;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** クレーンゲームの景品の在庫。箱の中の並び（field）は保存しない（読みこむたびに並べなおす） */
public class CraneBlockEntity extends BlockEntity {
    public final SimpleContainer items = new SimpleContainer(27) {
        @Override
        public void setChanged() {
            super.setChanged();
            CraneBlockEntity.this.setChanged();
        }
    };
    /** 在庫から並べた箱の中（みんなで同じ箱を見る） */
    Crane.Field field;

    public CraneBlockEntity(BlockPos pos, BlockState state) {
        super(ModCasino.CRANE_BE.get(), pos, state);
    }

    public boolean stocked() {
        for (int i = 0; i < items.getContainerSize(); i++) if (!items.getItem(i).isEmpty()) return true;
        return false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        NonNullList<ItemStack> l = NonNullList.withSize(27, ItemStack.EMPTY);
        for (int i = 0; i < 27; i++) l.set(i, items.getItem(i));
        ContainerHelper.saveAllItems(tag, l, reg);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        NonNullList<ItemStack> l = NonNullList.withSize(27, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, l, reg);
        for (int i = 0; i < 27; i++) items.setItem(i, l.get(i));
    }
}
