package com.chigusa.jsncraft.down;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** 墓の中身：持ち主・死んだ時刻・経験値・持ち物（どの枠に入っていたか付き） */
public class GraveBlockEntity extends BlockEntity {
    private UUID owner;
    private String ownerName = "";
    private long deathTime;
    private int xp;
    /** キー："inv:番号"（持ち物・防具・左手）／ "curio:枠:番号:見た目用か" */
    private final Map<String, ItemStack> items = new LinkedHashMap<>();

    public GraveBlockEntity(BlockPos pos, BlockState state) {
        super(ModGraves.GRAVE_BE.get(), pos, state);
    }

    public void fill(UUID owner, String name, long time, int xp, Map<String, ItemStack> items) {
        this.owner = owner;
        this.ownerName = name;
        this.deathTime = time;
        this.xp = xp;
        this.items.clear();
        this.items.putAll(items);
        setChanged();
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public boolean isOwner(Player p) {
        return owner != null && owner.equals(p.getUUID());
    }

    public UUID owner() {
        return owner;
    }

    public String ownerName() {
        return ownerName;
    }

    public long deathTime() {
        return deathTime;
    }

    public int xp() {
        return xp;
    }

    public Map<String, ItemStack> items() {
        return items;
    }

    /** 中身を取り出して空にする */
    public Map<String, ItemStack> take() {
        Map<String, ItemStack> out = new LinkedHashMap<>(items);
        items.clear();
        xp = 0;
        setChanged();
        return out;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        if (owner != null) tag.putUUID("owner", owner);
        tag.putString("name", ownerName);
        tag.putLong("time", deathTime);
        tag.putInt("xp", xp);
        ListTag list = new ListTag();
        for (Map.Entry<String, ItemStack> e : items.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            CompoundTag t = new CompoundTag();
            t.putString("slot", e.getKey());
            ItemStack st = e.getValue();
            try {
                t.put("item", st.save(reg));
            } catch (Exception ex) {
                // 1つでも保存に失敗すると墓ごと消えてしまうので、数を99にして保存し、残りの数は別に覚える
                try {
                    ItemStack small = st.copyWithCount(Math.min(99, st.getCount()));
                    t.put("item", small.save(reg));
                    t.putInt("count", st.getCount());
                } catch (Exception ex2) {
                    com.chigusa.jsncraft.JsnCraft.LOGGER.error("墓のアイテムを保存できませんでした: {} @ {}", st, worldPosition, ex2);
                    continue;
                }
            }
            list.add(t);
        }
        tag.put("items", list);
    }

    /** 持ち主だけクライアントへ送る（壊せるかの判定がクライアントでも行われるため）。中身は送らない */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
        CompoundTag tag = new CompoundTag();
        if (owner != null) tag.putUUID("owner", owner);
        tag.putString("name", ownerName);
        tag.putLong("time", deathTime);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider reg) {
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        ownerName = tag.getString("name");
        deathTime = tag.getLong("time");
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net, net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket pkt, HolderLookup.Provider reg) {
        handleUpdateTag(pkt.getTag(), reg);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        ownerName = tag.getString("name");
        deathTime = tag.getLong("time");
        xp = tag.getInt("xp");
        items.clear();
        for (Tag t : tag.getList("items", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            ItemStack.parse(reg, c.getCompound("item")).ifPresent(s -> {
                if (c.contains("count")) s.setCount(c.getInt("count"));
                items.put(c.getString("slot"), s);
            });
        }
    }
}
