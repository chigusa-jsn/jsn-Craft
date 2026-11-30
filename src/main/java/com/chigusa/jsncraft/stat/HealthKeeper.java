package com.chigusa.jsncraft.stat;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * ログインし直すと体力が20に切られる問題の対策。
 * マイクラは読み込みのとき、職業や装飾品で増えた最大体力がまだ付いていない（20のまま）ので、体力を20までに切ってしまう。
 * 抜けるときの体力を覚えておいて、ログインしてボーナスが付いたあとに戻す。
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class HealthKeeper {
    private static final String KEY = "jsn_saved_health";
    private static final Map<UUID, Float> PENDING = new HashMap<>();

    private static void remember(ServerPlayer p) {
        if (p.isAlive() && p.getHealth() > 0) p.getPersistentData().putFloat(KEY, p.getHealth());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) remember(p);
        PENDING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        if (p.getPersistentData().contains(KEY)) PENDING.put(p.getUUID(), p.getPersistentData().getFloat(KEY));
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        // 落ちたとき（強制終了など）にそなえて、ときどき覚えておく
        if (p.tickCount % 100 == 0 && !PENDING.containsKey(p.getUUID())) remember(p);
        Float saved = PENDING.get(p.getUUID());
        if (saved == null) return;
        // 装飾品などのボーナスは少しおくれて付くので、何回かに分けて戻す
        if (p.tickCount == 5 || p.tickCount == 20 || p.tickCount == 60 || p.tickCount >= 120) {
            if (p.isAlive() && p.getHealth() < saved) p.setHealth(Math.min(saved, p.getMaxHealth()));
            if (p.tickCount >= 120) PENDING.remove(p.getUUID());
        }
    }

    private HealthKeeper() {}
}
