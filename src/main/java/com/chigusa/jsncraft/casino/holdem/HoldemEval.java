package com.chigusa.jsncraft.casino.holdem;

import net.minecraft.util.RandomSource;

/**
 * ポーカーの役の強さ。カードは 0〜51（数字 = c / 4 + 2 で 2〜14(A)、マーク = c % 4）。
 * 強さは「役 << 20 | キッカー」の整数（大きいほど強い）。
 */
public final class HoldemEval {
    public static final String[] NAMES = {"ハイカード", "ワンペア", "ツーペア", "スリーカード", "ストレート", "フラッシュ", "フルハウス", "フォーカード", "ストレートフラッシュ"};

    public static int rank(int c) {
        return c / 4 + 2;
    }

    public static int suit(int c) {
        return c % 4;
    }

    /** 5まいの強さ */
    static int eval5(int a, int b, int c, int d, int e) {
        int[] r = {rank(a), rank(b), rank(c), rank(d), rank(e)};
        boolean flush = suit(a) == suit(b) && suit(b) == suit(c) && suit(c) == suit(d) && suit(d) == suit(e);
        int[] cnt = new int[15];
        for (int x : r) cnt[x]++;
        // 枚数の多い順、同じなら数字の大きい順
        int[] order = new int[5];
        int n = 0;
        for (int k = 4; k >= 1; k--) for (int v = 14; v >= 2; v--) if (cnt[v] == k) order[n++] = v;
        int distinct = n;
        int straightHigh = 0;
        if (distinct == 5) {
            if (order[0] - order[4] == 4) straightHigh = order[0];
            else if (order[0] == 14 && order[1] == 5) straightHigh = 5;   // A-2-3-4-5
        }
        int cat;
        if (straightHigh > 0 && flush) cat = 8;
        else if (cnt[order[0]] == 4) cat = 7;
        else if (cnt[order[0]] == 3 && cnt[order[1]] == 2) cat = 6;
        else if (flush) cat = 5;
        else if (straightHigh > 0) cat = 4;
        else if (cnt[order[0]] == 3) cat = 3;
        else if (cnt[order[0]] == 2 && cnt[order[1]] == 2) cat = 2;
        else if (cnt[order[0]] == 2) cat = 1;
        else cat = 0;
        int k = 0;
        if (cat == 8 || cat == 4) k = straightHigh << 16;
        else for (int i = 0; i < distinct; i++) k |= order[i] << (16 - i * 4);
        return cat << 20 | k;
    }

    /** 5〜7まいから、いちばん強い5まいの強さ */
    public static int best(int[] cards, int n) {
        int best = -1;
        for (int i = 0; i < n; i++)
            for (int j = i + 1; j < n; j++)
                for (int k = j + 1; k < n; k++)
                    for (int l = k + 1; l < n; l++)
                        for (int m = l + 1; m < n; m++)
                            best = Math.max(best, eval5(cards[i], cards[j], cards[k], cards[l], cards[m]));
        return best;
    }

    public static String name(int score) {
        int cat = score >> 20;
        if (cat == 8 && ((score >> 16) & 15) == 14) return "ロイヤルストレートフラッシュ";
        return NAMES[Math.max(0, Math.min(8, cat))];
    }

    /**
     * 勝てそうな割合（CPU用）：相手 opp 人のでたらめな手と、残りの場札をくり返し配ってみる。
     */
    public static double equity(int[] hole, int[] board, int boardN, int opp, int iters, RandomSource r) {
        if (opp <= 0) return 1;
        boolean[] used = new boolean[52];
        used[hole[0]] = used[hole[1]] = true;
        for (int i = 0; i < boardN; i++) used[board[i]] = true;
        int[] rest = new int[52];
        int rn = 0;
        for (int c = 0; c < 52; c++) if (!used[c]) rest[rn++] = c;
        double score = 0;
        int[] mine = new int[7], theirs = new int[7], b = new int[5];
        for (int it = 0; it < iters; it++) {
            // 必要な枚数だけまぜる
            int need = (5 - boardN) + opp * 2;
            for (int i = 0; i < need; i++) {
                int j = i + r.nextInt(rn - i);
                int t = rest[i];
                rest[i] = rest[j];
                rest[j] = t;
            }
            int p = 0;
            for (int i = 0; i < boardN; i++) b[i] = board[i];
            for (int i = boardN; i < 5; i++) b[i] = rest[p++];
            mine[0] = hole[0];
            mine[1] = hole[1];
            System.arraycopy(b, 0, mine, 2, 5);
            int my = best(mine, 7);
            boolean win = true;
            int ties = 0;
            for (int o = 0; o < opp && win; o++) {
                theirs[0] = rest[p++];
                theirs[1] = rest[p++];
                System.arraycopy(b, 0, theirs, 2, 5);
                int s = best(theirs, 7);
                if (s > my) win = false;
                else if (s == my) ties++;
            }
            if (win) score += 1.0 / (1 + ties);
        }
        return score / iters;
    }

    private HoldemEval() {}
}
