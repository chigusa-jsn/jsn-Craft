package com.chigusa.jsncraft.casino.game;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.CasinoLuck;
import com.chigusa.jsncraft.casino.Chips;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 福引き（ガラポン）：1回まわすと玉が1つ出る。玉の色で当たりが決まる。
 *  金 0.5% ×50 ／ 赤 2% ×10 ／ 青 6% ×3 ／ 緑 15% ×1.5 ／ 白（参加賞）76.5% ×0.1 … 還元率 約93%
 */
public final class Lottery {
    public static final int[] PRICES = {10, 100, 1000};
    public static final String[] BALL_NAMES = {"白", "緑", "青", "赤", "金"};
    public static final String[] PRIZE_NAMES = {"参加賞", "4等", "3等", "2等", "特等"};
    /** 1000回あたりの数 */
    public static final int[] WEIGHT = {765, 150, 60, 20, 5};
    /** 倍率×10 */
    public static final int[] MULT10 = {1, 15, 30, 100, 500};
    private static final Map<UUID, Long> NEXT = new ConcurrentHashMap<>();

    static int draw(RandomSource r) {
        int x = r.nextInt(1000);
        for (int i = 0; i < WEIGHT.length; i++) {
            if (x < WEIGHT[i]) return i;
            x -= WEIGHT[i];
        }
        return 0;
    }

    /** d: price（1回の値段）, count（1 か 10） */
    static void act(ServerPlayer p, BlockPos pos, CompoundTag d) {
        int price = d.getInt("price"), count = d.getInt("count");
        boolean ok = false;
        for (int v : PRICES) ok |= v == price;
        if (!ok || (count != 1 && count != 10)) return;
        long now = p.level().getGameTime();
        if (NEXT.getOrDefault(p.getUUID(), 0L) > now) return;
        CompoundTag out = new CompoundTag();
        long cost = (long) price * count;
        if (!Chips.take(p, cost)) {
            out.putBoolean("noChips", true);
            MiniGames.send(p, CasinoGame.LOTTERY, out);
            return;
        }
        NEXT.put(p.getUUID(), now + (count == 1 ? 30 : 50));
        RandomSource r = p.getRandom();
        int[] balls = new int[count];
        long won = 0;
        int best = 0;
        for (int i = 0; i < count; i++) {
            int b = draw(r);
            // 遊び人のツキ：参加賞なら、たまにもう一回
            if (b == 0 && r.nextDouble() < CasinoLuck.edge(p)) b = draw(r);
            balls[i] = b;
            best = Math.max(best, b);
            won += (long) Math.floor(price * MULT10[b] / 10.0);
        }
        if (won > 0) Chips.give(p, won);
        CasinoLuck.played(p, cost, won);
        if (best == 4) p.server.getPlayerList().broadcastSystemMessage(Component.literal(
                "§6§l🎊 " + p.getName().getString() + " が福引きで金の玉！ 特等 チップ " + (price * MULT10[4] / 10) + " 枚！"), false);
        out.putIntArray("balls", balls);
        out.putLong("won", won);
        out.putInt("price", price);
        MiniGames.send(p, CasinoGame.LOTTERY, out);
    }

    private Lottery() {}
}
