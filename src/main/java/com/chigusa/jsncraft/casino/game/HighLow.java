package com.chigusa.jsncraft.casino.game;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.CasinoLuck;
import com.chigusa.jsncraft.casino.Chips;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ハイ＆ロー：めくられたカード（A〜K）より、次が「上」か「下」かを当てる。
 * 当たる確率に合わせた倍率（当たりにくいほど高い。胴元 8%）。同じ数字は引き分けで、そのまま続く。
 * 最大5連勝、または かけの10倍 に届いたら自動で受け取り。いつでも途中で受け取れる。
 */
public final class HighLow {
    public static final int[] BETS = {1, 5, 10, 50, 100, 500, 1000, 5000, 10000, 50000};
    public static final int MAX_WINS = 5, CAP = 10;
    public static final double PAYBACK = 0.92;

    static final class Game {
        int bet, card, wins;
        long pot;
        boolean playing;
    }

    private static final Map<UUID, Game> GAMES = new ConcurrentHashMap<>();

    /** いまのカードで「上」「下」を当てたときの倍率（×10 の整数） */
    public static int mult10(int card, boolean high) {
        int winCards = high ? 13 - card : card - 1;
        if (winCards <= 0) return 0;
        double pw = winCards / 12.0;
        return (int) Math.max(10, Math.floor(PAYBACK / pw * 10));
    }

    static void open(ServerPlayer p) {
        Game g = GAMES.get(p.getUUID());
        send(p, g, "");
    }

    /** d: op = "start"(bet) / "high" / "low" / "take" */
    static void act(ServerPlayer p, CompoundTag d) {
        Game g = GAMES.computeIfAbsent(p.getUUID(), u -> new Game());
        RandomSource r = p.getRandom();
        String op = d.getString("op");
        switch (op) {
            case "start" -> {
                if (g.playing) return;
                int bet = d.getInt("bet");
                boolean ok = false;
                for (int b : BETS) ok |= b == bet;
                if (!ok) return;
                if (!Chips.take(p, bet)) {
                    send(p, g, "noChips");
                    return;
                }
                g.bet = bet;
                g.pot = bet;
                g.wins = 0;
                g.card = 1 + r.nextInt(13);
                g.playing = true;
                send(p, g, "start");
            }
            case "high", "low" -> {
                if (!g.playing) return;
                boolean high = op.equals("high");
                int m = mult10(g.card, high);
                if (m == 0) return;
                int prev = g.card;
                int next = 1 + r.nextInt(13);
                // 遊び人のツキ：はずれたら、たまに引き直し
                boolean lose = high ? next < prev : next > prev;
                if (lose && r.nextDouble() < CasinoLuck.edge(p) * 0.5) next = 1 + r.nextInt(13);
                g.card = next;
                CompoundTag extra = new CompoundTag();
                extra.putInt("prev", prev);
                if (next == prev) {
                    send(p, g, "push", extra);
                } else if (high == (next > prev)) {
                    g.pot = (long) Math.floor(g.pot * m / 10.0);
                    g.wins++;
                    if (g.wins >= MAX_WINS || g.pot >= (long) g.bet * CAP) {
                        g.pot = Math.min(g.pot, (long) g.bet * CAP);
                        finish(p, g, "auto", extra);
                    } else send(p, g, "win", extra);
                } else {
                    long bet = g.bet;
                    g.playing = false;
                    g.pot = 0;
                    CasinoLuck.played(p, bet, 0);
                    CasinoLuck.refund(p, bet);
                    send(p, g, "lose", extra);
                }
            }
            case "take" -> {
                if (!g.playing || g.wins == 0) return;
                finish(p, g, "take", new CompoundTag());
            }
            default -> {}
        }
    }

    private static void finish(ServerPlayer p, Game g, String ev, CompoundTag extra) {
        g.playing = false;
        Chips.give(p, g.pot);
        CasinoLuck.played(p, g.bet, g.pot);
        extra.putLong("paid", g.pot);
        send(p, g, ev, extra);
    }

    private static void send(ServerPlayer p, Game g, String ev) {
        send(p, g, ev, new CompoundTag());
    }

    private static void send(ServerPlayer p, Game g, String ev, CompoundTag d) {
        d.putString("ev", ev);
        if (g != null) {
            d.putBoolean("playing", g.playing);
            d.putInt("card", g.card);
            d.putInt("bet", g.bet);
            d.putInt("wins", g.wins);
            d.putLong("pot", g.pot);
        }
        MiniGames.send(p, CasinoGame.HIGHLOW, d);
    }

    private HighLow() {}
}
