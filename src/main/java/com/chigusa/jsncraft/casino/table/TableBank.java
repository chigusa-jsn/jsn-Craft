package com.chigusa.jsncraft.casino.table;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.casino.Chips;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 卓のチップを持ち主に返す。いない人の分は保存しておいて、次に入ったときに渡す。 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class TableBank extends SavedData {
    final Map<UUID, Long> map = new HashMap<>();

    public static void refund(MinecraftServer server, UUID u, long amount, String why) {
        if (u == null || amount <= 0) return;
        ServerPlayer p = server.getPlayerList().getPlayer(u);
        if (p != null) {
            Chips.give(p, amount);
            p.displayClientMessage(Component.literal("§6" + why + "：チップ " + amount + "枚をもどした"), false);
        } else {
            TableBank b = get(server);
            b.map.merge(u, amount, Long::sum);
            b.setDirty();
        }
    }

    static TableBank get(MinecraftServer s) {
        return s.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(TableBank::new, TableBank::load), "jsn_craft_tables");
    }

    static TableBank load(CompoundTag t, HolderLookup.Provider reg) {
        TableBank b = new TableBank();
        for (String k : t.getAllKeys()) b.map.put(UUID.fromString(k), t.getLong(k));
        return b;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider reg) {
        for (var e : map.entrySet()) t.putLong(e.getKey().toString(), e.getValue());
        return t;
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        TableBank b = get(p.server);
        Long v = b.map.remove(p.getUUID());
        if (v != null && v > 0) {
            b.setDirty();
            Chips.give(p, v);
            p.sendSystemMessage(Component.literal("§6卓に残っていたチップ " + v + "枚をもどした"));
        }
    }

    public TableBank() {}
}
