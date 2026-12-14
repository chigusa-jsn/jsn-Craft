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
        String id = "";
        int tier, slot = -1;   // slot：台の在庫の何番目か（-1 はフィギュア）
        ItemStack stack = ItemStack.EMPTY;
        double x, y;
    }

    static final class Field {
        final List<Prize> prizes = new ArrayList<>();
        boolean paid;
    }

    private static final Map<UUID, Field> FIELDS = new ConcurrentHashMap<>();
    private static final java.util.Set<UUID> PAID = ConcurrentHashMap.newKeySet();

    static void open(ServerPlayer p, net.minecraft.core.BlockPos pos) {
        Field f = field(p, pos);
        CompoundTag d = new CompoundTag();
        d.putString("ev", "open");
        d.put("field", save(f, p));
        d.putBoolean("paid", PAID.contains(p.getUUID()));
        MiniGames.send(p, CasinoGame.CRANE, d);
    }

    static CraneBlockEntity stock(ServerPlayer p, net.minecraft.core.BlockPos pos) {
        return p.level().getBlockEntity(pos) instanceof CraneBlockEntity be && be.stocked() ? be : null;
    }

    /** 在庫があればその台の箱（みんな共通）、なければその人用のフィギュアの箱 */
    static Field field(ServerPlayer p, net.minecraft.core.BlockPos pos) {
        CraneBlockEntity be = stock(p, pos);
        if (be != null) {
            if (be.field == null) be.field = new Field();
            sync(p, be);
            return be.field;
        }
        Field f = FIELDS.computeIfAbsent(p.getUUID(), u -> new Field());
        while (f.prizes.size() < COUNT) f.prizes.add(newPrize(p, f));
        return f;
    }

    /** 在庫と箱の中をそろえる：なくなった・入れかわった景品は消して、空いた分を在庫から並べる */
    static void sync(ServerPlayer p, CraneBlockEntity be) {
        Field f = be.field;
        f.prizes.removeIf(z -> z.slot < 0 || !ItemStack.matches(be.items.getItem(z.slot), z.stack));
        java.util.Set<Integer> shown = new java.util.HashSet<>();
        for (Prize z : f.prizes) shown.add(z.slot);
        java.util.List<Integer> free = new java.util.ArrayList<>();
        for (int i = 0; i < be.items.getContainerSize(); i++) if (!be.items.getItem(i).isEmpty() && !shown.contains(i)) free.add(i);
        java.util.Collections.shuffle(free, new java.util.Random(p.getRandom().nextLong()));
        for (int i : free) {
            if (f.prizes.size() >= COUNT) break;
            Prize z = new Prize();
            z.slot = i;
            z.stack = be.items.getItem(i).copy();
            z.tier = Math.min(4, z.stack.getRarity().ordinal());
            place(p, f, z);
            f.prizes.add(z);
        }
    }

    private static void place(ServerPlayer p, Field f, Prize z) {
        RandomSource r = p.getRandom();
        for (int tries = 0; tries < 40; tries++) {
            z.x = 34 + r.nextDouble() * (FW - 46);
            z.y = 12 + r.nextDouble() * (FH - 24);
            boolean ok = true;
            for (Prize o : f.prizes) if (Math.hypot(o.x - z.x, o.y - z.y) < 17) ok = false;
            if (ok) break;
        }
    }

    private static Prize newPrize(ServerPlayer p, Field f) {
        RandomSource r = p.getRandom();
        GachaPool pool = GachaPool.get(p.server, GachaKind.FIGURE);
        Prize z = new Prize();
        z.tier = pool.rollRarity(r, 0);
        ItemStack s = pool.roll(r, z.tier);
        String id = FigureItem.entityId(s);
        z.id = id.isEmpty() ? "minecraft:pig" : id;
        z.stack = FigureItem.of(z.id);
        place(p, f, z);
        return z;
    }

    static ListTag save(Field f, ServerPlayer p) {
        ListTag l = new ListTag();
        for (Prize z : f.prizes) {
            CompoundTag t = new CompoundTag();
            t.putString("id", z.id);
            if (!z.stack.isEmpty()) t.put("item", z.stack.save(p.registryAccess()));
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
    static void act(ServerPlayer p, net.minecraft.core.BlockPos pos, CompoundTag d) {
        Field f = field(p, pos);
        String op = d.getString("op");
        CompoundTag out = new CompoundTag();
        if (op.equals("pay")) {
            if (PAID.contains(p.getUUID())) return;
            if (!Chips.take(p, PRICE)) {
                out.putString("ev", "noChips");
                MiniGames.send(p, CasinoGame.CRANE, out);
                return;
            }
            PAID.add(p.getUUID());
            out.putString("ev", "paid");
            MiniGames.send(p, CasinoGame.CRANE, out);
            return;
        }
        if (!op.equals("drop") || !PAID.remove(p.getUUID())) return;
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
                CraneBlockEntity be = best.slot >= 0 ? stock(p, pos) : null;
                ItemStack prize;
                if (best.slot >= 0) {
                    // 在庫の景品：取られたら在庫から減る
                    prize = be == null ? ItemStack.EMPTY : be.items.getItem(best.slot).copy();
                    if (be != null) be.items.setItem(best.slot, ItemStack.EMPTY);
                } else prize = FigureItem.of(best.id);
                out.put("prize", (prize.isEmpty() ? best.stack : prize).save(p.registryAccess()));
                out.putInt("tier", best.tier);
                if (!prize.isEmpty()) {
                    String name = prize.getHoverName().getString();
                    if (best.tier >= 3 || best.slot >= 0 && best.tier >= 2) p.server.getPlayerList().broadcastSystemMessage(Component.literal(
                            "§d§l🧸 " + p.getName().getString() + " がクレーンゲームで " + name + " をゲット！"), false);
                    if (!p.getInventory().add(prize)) p.drop(prize, false);
                }
                f.prizes.remove(best);
                won = PRICE * (best.tier + 3L);   // 経験値の計算用（チップは出ない）
                if (best.slot < 0) f.prizes.add(newPrize(p, f));
                else if (be != null) sync(p, be);
            }
        }
        CasinoLuck.played(p, PRICE, outcome.equals("win") || outcome.equals("lucky") ? won : 0);
        out.putString("outcome", outcome);
        out.put("field", save(field(p, pos), p));
        MiniGames.send(p, CasinoGame.CRANE, out);
    }

    private Crane() {}
}
