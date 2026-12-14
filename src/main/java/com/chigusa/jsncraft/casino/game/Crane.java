package com.chigusa.jsncraft.casino.game;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.CasinoLuck;
import com.chigusa.jsncraft.casino.Chips;
import com.chigusa.jsncraft.gacha.FigureItem;
import com.chigusa.jsncraft.gacha.GachaKind;
import com.chigusa.jsncraft.gacha.GachaPool;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * クレーンゲーム：上から見た 160×100 の箱に、フィギュアが9こ。アームを → と ↑ で動かして落とす。
 * つかめる確率はレア度と、真ん中からのずれで決まる。途中で落ちたら、その場所に景品が移る（だんだん出口に近づく）。
 * 左下の出口（穴）に入ったら、その景品がもらえる。
 */
public final class Crane {
    public static final int PRICE = 20, FW = 160, FH = 100, COUNT = 9;
    public static final double GRAB_R = 14, CHUTE_X = 14, CHUTE_Y = 88, CHUTE_R = 13;
    /** レア度ごとの、真ん中をつかんだときの成功率 */
    static final double[] BASE = {0.40, 0.30, 0.20, 0.10, 0.05};

    static final class Prize {
        String id;
        int tier;
        double x, y;
    }

    static final class Field {
        final List<Prize> prizes = new ArrayList<>();
        boolean paid;
    }

    private static final Map<UUID, Field> FIELDS = new ConcurrentHashMap<>();

    static void open(ServerPlayer p) {
        Field f = field(p);
        CompoundTag d = new CompoundTag();
        d.putString("ev", "open");
        d.put("field", save(f));
        d.putBoolean("paid", f.paid);
        MiniGames.send(p, CasinoGame.CRANE, d);
    }

    static Field field(ServerPlayer p) {
        Field f = FIELDS.computeIfAbsent(p.getUUID(), u -> new Field());
        while (f.prizes.size() < COUNT) f.prizes.add(newPrize(p, f));
        return f;
    }

    private static Prize newPrize(ServerPlayer p, Field f) {
        RandomSource r = p.getRandom();
        GachaPool pool = GachaPool.get(p.server, GachaKind.FIGURE);
        Prize z = new Prize();
        z.tier = pool.rollRarity(r, 0);
        ItemStack s = pool.roll(r, z.tier);
        String id = FigureItem.entityId(s);
        z.id = id.isEmpty() ? "minecraft:pig" : id;
        for (int tries = 0; tries < 40; tries++) {
            z.x = 34 + r.nextDouble() * (FW - 46);
            z.y = 12 + r.nextDouble() * (FH - 24);
            boolean ok = true;
            for (Prize o : f.prizes) if (Math.hypot(o.x - z.x, o.y - z.y) < 17) ok = false;
            if (ok) break;
        }
        return z;
    }

    static ListTag save(Field f) {
        ListTag l = new ListTag();
        for (Prize z : f.prizes) {
            CompoundTag t = new CompoundTag();
            t.putString("id", z.id);
            t.putInt("tier", z.tier);
            t.putDouble("x", z.x);
            t.putDouble("y", z.y);
            l.add(t);
        }
        return l;
    }

    static boolean inChute(double x, double y) {
        return Math.hypot(x - CHUTE_X, y - CHUTE_Y) < CHUTE_R;
    }

    /** d: op = "pay" / "drop"(x, y) */
    static void act(ServerPlayer p, CompoundTag d) {
        Field f = field(p);
        String op = d.getString("op");
        CompoundTag out = new CompoundTag();
        if (op.equals("pay")) {
            if (f.paid) return;
            if (!Chips.take(p, PRICE)) {
                out.putString("ev", "noChips");
                MiniGames.send(p, CasinoGame.CRANE, out);
                return;
            }
            f.paid = true;
            out.putString("ev", "paid");
            MiniGames.send(p, CasinoGame.CRANE, out);
            return;
        }
        if (!op.equals("drop") || !f.paid) return;
        f.paid = false;
        double x = Math.max(0, Math.min(FW, d.getDouble("x"))), y = Math.max(0, Math.min(FH, d.getDouble("y")));
        RandomSource r = p.getRandom();
        // いちばん近い景品
        Prize best = null;
        double bd = GRAB_R;
        for (Prize z : f.prizes) {
            double dd = Math.hypot(z.x - x, z.y - y);
            if (dd < bd) {
                bd = dd;
                best = z;
            }
        }
        out.putString("ev", "result");
        out.putDouble("x", x);
        out.putDouble("y", y);
        String outcome = "miss";
        long won = 0;
        if (best != null) {
            out.putInt("target", f.prizes.indexOf(best));
            double acc = 1 - 0.7 * Math.pow(bd / GRAB_R, 2);
            double pGrab = BASE[best.tier] * acc * (1 + CasinoLuck.edge(p));
            if (r.nextDouble() < pGrab) outcome = "win";
            else if (r.nextBoolean()) {
                // すぐにすべった：アームの真ん中のほうに少しずれる
                outcome = "slip";
                double k = Math.min(1, 6 / Math.max(1, bd));
                best.x += (x - best.x) * k + (r.nextDouble() - 0.5) * 4;
                best.y += (y - best.y) * k + (r.nextDouble() - 0.5) * 4;
            } else {
                // 持ち上げたけど、出口へ運ぶとちゅうで落ちた
                outcome = "drop";
                double t = 0.2 + r.nextDouble() * 0.75;
                double nx = x + (CHUTE_X - x) * t + (r.nextDouble() - 0.5) * 6, ny = y + (CHUTE_Y - y) * t + (r.nextDouble() - 0.5) * 6;
                out.putDouble("slipT", t);
                best.x = nx;
                best.y = ny;
                if (inChute(nx, ny)) outcome = "lucky";
            }
            best.x = Math.max(6, Math.min(FW - 6, best.x));
            best.y = Math.max(6, Math.min(FH - 6, best.y));
            if (outcome.equals("win") || outcome.equals("lucky")) {
                ItemStack prize = FigureItem.of(best.id);
                if (!p.getInventory().add(prize)) p.drop(prize, false);
                out.putString("prize", best.id);
                out.putInt("tier", best.tier);
                f.prizes.remove(best);
                won = PRICE * (best.tier + 3L);   // 経験値の計算用（チップは出ない）
                if (best.tier >= 3) p.server.getPlayerList().broadcastSystemMessage(Component.literal(
                        "§d§l🧸 " + p.getName().getString() + " がクレーンゲームで " + GachaPool.RARITY[best.tier] + " のフィギュアをゲット！"), false);
                f.prizes.add(newPrize(p, f));
            }
        }
        CasinoLuck.played(p, PRICE, outcome.equals("win") || outcome.equals("lucky") ? won : 0);
        out.putString("outcome", outcome);
        out.put("field", save(f));
        MiniGames.send(p, CasinoGame.CRANE, out);
    }

    private Crane() {}
}
