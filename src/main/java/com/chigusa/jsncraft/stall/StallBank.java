package com.chigusa.jsncraft.stall;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.casino.Money;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 露店の台帳：だれがどの屋台を借りているか（1人1つまで）と、
 * レンタルが終わったときに返す品物・売上（本人がいなければ、次に入ったときに渡す）。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class StallBank extends SavedData {
    /** 借りている人 → 屋台の場所（"次元|x,y,z"） */
    final Map<UUID, String> rented = new HashMap<>();
    final Map<UUID, List<ItemStack>> items = new HashMap<>();
    final Map<UUID, Long> money = new HashMap<>();

    static StallBank get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(StallBank::new, StallBank::load), "jsn_craft_stalls");
    }

    /** 品物と売上を持ち主にもどす（いなければ預かる） */
    static void giveBack(MinecraftServer server, UUID owner, List<ItemStack> stacks, long earnings, String why) {
        ServerPlayer p = server.getPlayerList().getPlayer(owner);
        if (p != null) {
            for (ItemStack s : stacks) if (!s.isEmpty() && !p.getInventory().add(s.copy())) p.drop(s.copy(), false);
            if (earnings > 0) Money.give(p, earnings);
            if (!stacks.isEmpty() || earnings > 0) p.sendSystemMessage(Component.literal("§6" + why + "：露店の品物と売上をもどした"));
            return;
        }
        StallBank b = get(server);
        List<ItemStack> l = b.items.computeIfAbsent(owner, u -> new ArrayList<>());
        for (ItemStack s : stacks) if (!s.isEmpty()) l.add(s.copy());
        if (earnings > 0) b.money.merge(owner, earnings, Long::sum);
        b.setDirty();
    }

    static StallBank load(CompoundTag t, HolderLookup.Provider reg) {
        StallBank b = new StallBank();
        CompoundTag r = t.getCompound("rented");
        for (String k : r.getAllKeys()) b.rented.put(UUID.fromString(k), r.getString(k));
        CompoundTag it = t.getCompound("items");
        for (String k : it.getAllKeys()) {
            List<ItemStack> l = new ArrayList<>();
            for (Tag x : it.getList(k, Tag.TAG_COMPOUND)) l.add(com.chigusa.jsncraft.util.SafeItems.parse(reg, x));
            b.items.put(UUID.fromString(k), l);
        }
        CompoundTag m = t.getCompound("money");
        for (String k : m.getAllKeys()) b.money.put(UUID.fromString(k), m.getLong(k));
        return b;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider reg) {
        CompoundTag r = new CompoundTag();
        rented.forEach((u, s) -> r.putString(u.toString(), s));
        t.put("rented", r);
        CompoundTag it = new CompoundTag();
        items.forEach((u, l) -> {
            ListTag lt = new ListTag();
            for (ItemStack s : l) { CompoundTag st = com.chigusa.jsncraft.util.SafeItems.save(s, reg); if (st != null) lt.add(st); }
            it.put(u.toString(), lt);
        });
        t.put("items", it);
        CompoundTag m = new CompoundTag();
        money.forEach((u, v) -> m.putLong(u.toString(), v));
        t.put("money", m);
        return t;
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        StallBank b = get(p.server);
        List<ItemStack> l = b.items.remove(p.getUUID());
        Long m = b.money.remove(p.getUUID());
        if (l == null && m == null) return;
        b.setDirty();
        giveBack(p.server, p.getUUID(), l == null ? List.of() : l, m == null ? 0 : m, "レンタルが終わった露店");
    }

    public StallBank() {}
}
