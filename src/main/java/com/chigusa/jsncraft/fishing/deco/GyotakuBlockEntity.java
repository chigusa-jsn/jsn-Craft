package com.chigusa.jsncraft.fishing.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 魚拓：どの魚か（fish/<名前>）と大きさの等級 */
public class GyotakuBlockEntity extends BlockEntity {
    private String fish = "";
    private int grade = -1;

    public GyotakuBlockEntity(BlockPos pos, BlockState state) {
        super(FishDeco.GYOTAKU_BE.get(), pos, state);
    }

    public String fish() {
        return fish;
    }

    public int grade() {
        return grade;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput in) {
        super.applyImplicitComponents(in);
        CompoundTag t = in.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        fish = t.getString(GyotakuItem.FISH);
        grade = t.contains(GyotakuItem.GRADE) ? t.getInt(GyotakuItem.GRADE) : -1;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder b) {
        super.collectImplicitComponents(b);
        CompoundTag t = new CompoundTag();
        t.putString(GyotakuItem.FISH, fish);
        t.putInt(GyotakuItem.GRADE, grade);
        b.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.putString("fish", fish);
        tag.putInt("grade", grade);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        fish = tag.getString("fish");
        grade = tag.contains("grade") ? tag.getInt("grade") : -1;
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
