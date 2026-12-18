package com.chigusa.jsncraft.fishing.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** 水槽の中の魚（3匹まで） */
public class AquariumBlockEntity extends BlockEntity {
    public static final int MAX = 3;
    private final List<ItemStack> fish = new ArrayList<>();

    public AquariumBlockEntity(BlockPos pos, BlockState state) {
        super(FishDeco.AQUARIUM_BE.get(), pos, state);
    }

    public List<ItemStack> fish() {
        return fish;
    }

    public boolean add(ItemStack s) {
        if (fish.size() >= MAX) return false;
        fish.add(s);
        changed();
        return true;
    }

    public ItemStack takeLast() {
        if (fish.isEmpty()) return ItemStack.EMPTY;
        ItemStack s = fish.remove(fish.size() - 1);
        changed();
        return s;
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        ListTag l = new ListTag();
        for (ItemStack s : fish) { net.minecraft.nbt.CompoundTag st = com.chigusa.jsncraft.util.SafeItems.save(s, reg); if (st != null) l.add(st); }
        tag.put("fish", l);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        fish.clear();
        for (Tag t : tag.getList("fish", 10)) { ItemStack s = com.chigusa.jsncraft.util.SafeItems.parse(reg, t); if (!s.isEmpty()) fish.add(s); }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
        return saveWithoutMetadata(reg);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
