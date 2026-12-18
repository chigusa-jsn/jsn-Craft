package com.chigusa.jsncraft.casino.prize;

import com.chigusa.jsncraft.casino.Chips;
import com.chigusa.jsncraft.casino.ModCasino;
import com.chigusa.jsncraft.casino.table.CardTable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 景品交換所：管理者が景品（アイテム・値段・在庫）を並べ、みんながチップで交換する。
 * 在庫 -1 は無限。景品は27こまで。
 */
public class PrizeCounterBlockEntity extends BlockEntity implements CardTable {
    public static final int SLOTS = 27, MAX_PRICE = 1_000_000, MAX_STOCK = 9999;

    static final class Entry {
        ItemStack item = ItemStack.EMPTY;
        int price, stock = -1;
    }

    final Entry[] entries = new Entry[SLOTS];

    public PrizeCounterBlockEntity(BlockPos pos, BlockState state) {
        super(ModCasino.PRIZE_BE.get(), pos, state);
        for (int i = 0; i < SLOTS; i++) entries[i] = new Entry();
    }

    @Override
    public void act(ServerPlayer p, CompoundTag d) {
        String op = d.getString("op");
        int slot = d.getInt("slot");
        if (slot < 0 || slot >= SLOTS) return;
        Entry e = entries[slot];
        switch (op) {
            case "buy" -> buy(p, e);
            case "set", "edit", "clear" -> {
                if (!p.hasPermissions(2)) return;
                if (op.equals("clear")) {
                    entries[slot] = new Entry();
                } else {
                    if (op.equals("set")) {
                        ItemStack hand = p.getMainHandItem();
                        if (hand.isEmpty()) {
                            p.displayClientMessage(Component.literal("景品にしたいアイテムを手に持ってね"), true);
                            return;
                        }
                        e.item = hand.copy();
                    }
                    if (e.item.isEmpty()) return;
                    e.price = Math.max(1, Math.min(MAX_PRICE, d.getInt("price")));
                    e.stock = d.getInt("stock") < 0 ? -1 : Math.min(MAX_STOCK, d.getInt("stock"));
                }
                setChanged();
            }
            default -> {}
        }
    }

    private void buy(ServerPlayer p, Entry e) {
        if (e.item.isEmpty()) return;
        if (e.stock == 0) {
            p.displayClientMessage(Component.literal("§cその景品は品切れです"), true);
            return;
        }
        if (!Chips.take(p, e.price)) {
            p.displayClientMessage(Component.literal("§cチップが足りないよ（" + e.price + "枚）"), true);
            return;
        }
        ItemStack give = e.item.copy();
        if (!p.getInventory().add(give)) p.drop(give, false);
        if (e.stock > 0) e.stock--;
        setChanged();
        p.level().playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.8F, 1.6F);
        p.displayClientMessage(Component.literal("§a" + e.item.getHoverName().getString() + " と交換した！ §7（チップ -" + e.price + "）"), true);
    }

    @Override
    public CompoundTag view(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        t.putBoolean("op", p.hasPermissions(2));
        t.putLong("chips", Chips.count(p));
        t.put("entries", saveEntries(p.registryAccess()));
        return t;
    }

    private ListTag saveEntries(HolderLookup.Provider reg) {
        ListTag l = new ListTag();
        for (Entry e : entries) {
            CompoundTag c = new CompoundTag();
            if (!e.item.isEmpty()) {
                { CompoundTag it = com.chigusa.jsncraft.util.SafeItems.save(e.item, reg); if (it != null) c.put("item", it); }
                c.putInt("price", e.price);
                c.putInt("stock", e.stock);
            }
            l.add(c);
        }
        return l;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        tag.put("entries", saveEntries(reg));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        ListTag l = tag.getList("entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < SLOTS; i++) {
            entries[i] = new Entry();
            if (i >= l.size()) continue;
            CompoundTag c = l.getCompound(i);
            if (!c.contains("item")) continue;
            entries[i].item = com.chigusa.jsncraft.util.SafeItems.parse(reg, c.getCompound("item"));
            entries[i].price = c.getInt("price");
            entries[i].stock = c.getInt("stock");
        }
    }
}
