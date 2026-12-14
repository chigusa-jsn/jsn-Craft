package com.chigusa.jsncraft.casino.mahjong;

import java.util.ArrayList;
import java.util.List;

/**
 * 麻雀のルール（アガリ・シャンテン・待ち・役・点数）。牌は種類の番号 0〜33 で表す：
 * 0〜8 萬子、9〜17 筒子、18〜26 索子、27〜30 東南西北、31〜33 白發中。
 * 手牌は「種類ごとの枚数」の配列 int[34]。
 */
public final class MjRules {
    public static final int EAST = 27, HAKU = 31, HATSU = 32, CHUN = 33;
    public static final String[] HONOR = {"東", "南", "西", "北", "白", "發", "中"};

    public static boolean honor(int k) {
        return k >= 27;
    }

    public static boolean terminal(int k) {
        return k < 27 && (k % 9 == 0 || k % 9 == 8);
    }

    public static boolean yaochu(int k) {
        return honor(k) || terminal(k);
    }

    public static String name(int k) {
        if (k >= 27) return HONOR[k - 27];
        return (k % 9 + 1) + new String[]{"萬", "筒", "索"}[k / 9];
    }

    // ================= 鳴いた面子 =================
    /** type: 0=チー 1=ポン 2=明カン 3=暗カン 4=加カン。kind はチーなら一番小さい牌 */
    public record Meld(int type, int kind, int from) {
        public boolean kan() {
            return type >= 2;
        }

        public boolean open() {
            return type != 3;
        }

        public int[] tiles() {
            if (type == 0) return new int[]{kind, kind + 1, kind + 2};
            return kan() ? new int[]{kind, kind, kind, kind} : new int[]{kind, kind, kind};
        }
    }

    // ================= アガリの形 =================
    /** 手の中の面子：seq=true なら順子 */
    public record Set(boolean seq, int kind) {}

    public record Decomp(int pair, List<Set> sets) {}

    /** 普通の形（面子 n 組 + 雀頭）への分け方をすべて */
    public static List<Decomp> decompose(int[] c, int n) {
        List<Decomp> out = new ArrayList<>();
        for (int p = 0; p < 34; p++) {
            if (c[p] < 2) continue;
            c[p] -= 2;
            List<Set> cur = new ArrayList<>();
            sets(c, 0, n, cur, p, out);
            c[p] += 2;
        }
        return out;
    }

    private static void sets(int[] c, int from, int n, List<Set> cur, int pair, List<Decomp> out) {
        int i = from;
        while (i < 34 && c[i] == 0) i++;
        if (i == 34) {
            if (cur.size() == n) out.add(new Decomp(pair, new ArrayList<>(cur)));
            return;
        }
        if (cur.size() >= n) return;
        if (c[i] >= 3) {
            c[i] -= 3;
            cur.add(new Set(false, i));
            sets(c, i, n, cur, pair, out);
            cur.remove(cur.size() - 1);
            c[i] += 3;
        }
        if (i < 27 && i % 9 <= 6 && c[i + 1] > 0 && c[i + 2] > 0) {
            c[i]--;
            c[i + 1]--;
            c[i + 2]--;
            cur.add(new Set(true, i));
            sets(c, i, n, cur, pair, out);
            cur.remove(cur.size() - 1);
            c[i]++;
            c[i + 1]++;
            c[i + 2]++;
        }
    }

    public static boolean chiitoi(int[] c) {
        int pairs = 0;
        for (int v : c) {
            if (v == 2) pairs++;
            else if (v != 0) return false;
        }
        return pairs == 7;
    }

    public static boolean kokushi(int[] c) {
        boolean pair = false;
        for (int k = 0; k < 34; k++) {
            if (yaochu(k)) {
                if (c[k] == 0) return false;
                if (c[k] == 2) pair = true;
                if (c[k] > 2) return false;
            } else if (c[k] > 0) return false;
        }
        return pair;
    }

    /** 手の中（鳴き n 組）がアガリの形か */
    public static boolean agari(int[] c, int melds) {
        if (melds == 0 && (chiitoi(c) || kokushi(c))) return true;
        return !decompose(c, 4 - melds).isEmpty();
    }

    /** 13まい（鳴き分は除く）で待っている牌 */
    public static List<Integer> waits(int[] c, int melds) {
        List<Integer> w = new ArrayList<>();
        for (int k = 0; k < 34; k++) {
            if (c[k] >= 4) continue;
            c[k]++;
            if (agari(c, melds)) w.add(k);
            c[k]--;
        }
        return w;
    }

    // ================= シャンテン数 =================
    public static int shanten(int[] c, int melds) {
        int s = normalShanten(c, melds);
        if (melds == 0) {
            s = Math.min(s, chiitoiShanten(c));
            s = Math.min(s, kokushiShanten(c));
        }
        return s;
    }

    static int chiitoiShanten(int[] c) {
        int pairs = 0, kinds = 0;
        for (int v : c) {
            if (v >= 2) pairs++;
            if (v >= 1) kinds++;
        }
        return 6 - pairs + Math.max(0, 7 - kinds);
    }

    static int kokushiShanten(int[] c) {
        int kinds = 0;
        boolean pair = false;
        for (int k = 0; k < 34; k++)
            if (yaochu(k) && c[k] > 0) {
                kinds++;
                if (c[k] >= 2) pair = true;
            }
        return 13 - kinds - (pair ? 1 : 0);
    }

    static int normalShanten(int[] c, int melds) {
        int[] best = {8};
        int[] w = c.clone();
        // 雀頭なし
        search(w, 0, melds, 0, false, best);
        for (int p = 0; p < 34; p++)
            if (w[p] >= 2) {
                w[p] -= 2;
                search(w, 0, melds, 0, true, best);
                w[p] += 2;
            }
        return best[0];
    }

    private static void search(int[] c, int i, int sets, int partial, boolean pair, int[] best) {
        while (i < 34 && c[i] == 0) i++;
        if (i == 34) {
            int p = Math.min(partial, 4 - sets);
            int s = 8 - sets * 2 - p - (pair ? 1 : 0);
            if (s < best[0]) best[0] = s;
            return;
        }
        // 面子
        if (c[i] >= 3) {
            c[i] -= 3;
            search(c, i, sets + 1, partial, pair, best);
            c[i] += 3;
        }
        if (i < 27 && i % 9 <= 6 && c[i + 1] > 0 && c[i + 2] > 0) {
            c[i]--;
            c[i + 1]--;
            c[i + 2]--;
            search(c, i, sets + 1, partial, pair, best);
            c[i]++;
            c[i + 1]++;
            c[i + 2]++;
        }
        // 塔子
        if (sets + partial < 4) {
            if (c[i] >= 2) {
                c[i] -= 2;
                search(c, i, sets, partial + 1, pair, best);
                c[i] += 2;
            }
            if (i < 27 && i % 9 <= 7 && c[i + 1] > 0) {
                c[i]--;
                c[i + 1]--;
                search(c, i, sets, partial + 1, pair, best);
                c[i]++;
                c[i + 1]++;
            }
            if (i < 27 && i % 9 <= 6 && c[i + 2] > 0) {
                c[i]--;
                c[i + 2]--;
                search(c, i, sets, partial + 1, pair, best);
                c[i]++;
                c[i + 2]++;
            }
        }
        // 浮き牌として捨てる
        c[i]--;
        search(c, i, sets, partial, pair, best);
        c[i]++;
    }

    // ================= 役と点数 =================
    public static final class Win {
        public final List<String> yaku = new ArrayList<>();
        public int han, fu = 30, yakuman, dora;
        public int basic;   // 基本点

        public boolean hasYaku() {
            return yakuman > 0 || !yaku.isEmpty() && han - dora > 0;
        }

        public String label() {
            if (yakuman > 0) return yakuman >= 2 ? yakuman + "倍役満" : "役満";
            if (han >= 13) return "数え役満";
            if (han >= 11) return "三倍満";
            if (han >= 8) return "倍満";
            if (han >= 6) return "跳満";
            if (basic >= 2000) return "満貫";
            return fu + "符" + han + "翻";
        }
    }

    /** アガリの状況 */
    public record Ctx(int[] hand, List<Meld> melds, int winTile, boolean tsumo, boolean riichi, int seatWind, int roundWind,
                      int[] doraKinds, boolean haitei, boolean rinshan, boolean ippatsu) {}

    /** 役を数える。アガリの形でなければ null */
    public static Win evaluate(Ctx x) {
        int[] c = x.hand();   // 手の中（アガリ牌をふくむ）
        int m = x.melds().size();
        boolean closed = true;
        for (Meld md : x.melds()) if (md.open()) closed = false;
        Win best = null;
        // 役満：国士
        if (m == 0 && kokushi(c)) {
            Win w = new Win();
            w.yakuman = 1;
            w.yaku.add("国士無双");
            return finish(w);
        }
        for (Decomp d : decompose(c, 4 - m)) {
            Win w = evalDecomp(x, d, closed);
            if (best == null || better(w, best)) best = w;
        }
        if (m == 0 && chiitoi(c)) {
            Win w = new Win();
            w.fu = 25;
            common(x, w, closed, true);
            add(w, "七対子", 2);
            finish(w);
            if (best == null || better(w, best)) best = w;
        }
        return best;
    }

    private static boolean better(Win a, Win b) {
        boolean ay = a.hasYaku(), by = b.hasYaku();
        if (ay != by) return ay;
        return a.basic > b.basic || a.basic == b.basic && a.han > b.han;
    }

    private static int[] all(Ctx x) {
        int[] t = x.hand().clone();
        for (Meld md : x.melds()) for (int k : md.tiles()) t[k]++;
        return t;
    }

    /** 七対子とも共通の役（リーチ・ツモ・タンヤオ・混一色・清一色・ドラ など） */
    private static void common(Ctx x, Win w, boolean closed, boolean chiitoi) {
        int[] t = all(x);
        if (x.riichi()) add(w, "立直", 1);
        if (x.ippatsu()) add(w, "一発", 1);
        if (closed && x.tsumo()) add(w, "門前清自摸和", 1);
        if (x.haitei()) add(w, x.tsumo() ? "海底摸月" : "河底撈魚", 1);
        if (x.rinshan()) add(w, "嶺上開花", 1);
        boolean tanyao = true;
        for (int k = 0; k < 34; k++) if (t[k] > 0 && yaochu(k)) tanyao = false;
        if (tanyao) add(w, "断幺九", 1);
        int suit = -1;
        boolean honors = false, mixed = false;
        for (int k = 0; k < 34; k++) {
            if (t[k] == 0) continue;
            if (honor(k)) honors = true;
            else if (suit < 0) suit = k / 9;
            else if (suit != k / 9) mixed = true;
        }
        if (!mixed && suit >= 0) {
            if (honors) add(w, "混一色", closed ? 3 : 2);
            else add(w, "清一色", closed ? 6 : 5);
        }
        int dora = 0;
        for (int k : x.doraKinds()) dora += t[k];
        w.dora = dora;
    }

    private static void add(Win w, String name, int han) {
        w.yaku.add(name + (han > 1 ? "（" + han + "翻）" : ""));
        w.han += han;
    }

    private static Win evalDecomp(Ctx x, Decomp d, boolean closed) {
        Win w = new Win();
        // 面子をまとめる：手の中の面子 + 鳴いた面子
        List<int[]> seqs = new ArrayList<>(), trips = new ArrayList<>();   // trips: {kind, 暗刻なら1}
        boolean winUsedOpen = false;
        // ロンで刻子を完成させたら、その刻子は明刻
        int ronTrip = -1;
        if (!x.tsumo()) {
            // 順子でも使えるなら順子として扱う（暗刻を多くとる）
            boolean inSeq = false;
            for (Set s : d.sets()) if (s.seq() && x.winTile() >= s.kind() && x.winTile() <= s.kind() + 2) inSeq = true;
            if (!inSeq && d.pair() != x.winTile()) ronTrip = x.winTile();
        }
        for (Set s : d.sets()) {
            if (s.seq()) seqs.add(new int[]{s.kind()});
            else trips.add(new int[]{s.kind(), s.kind() == ronTrip ? 0 : 1});
        }
        for (Meld md : x.melds()) {
            if (md.type() == 0) seqs.add(new int[]{md.kind()});
            else trips.add(new int[]{md.kind(), md.type() == 3 ? 1 : 0});
        }
        // ---- 役満 ----
        int dragons = 0, concealed = 0;
        for (int[] t : trips) {
            if (t[0] >= HAKU) dragons++;
            if (t[1] == 1) concealed++;
        }
        if (dragons == 3) {
            w.yakuman++;
            w.yaku.add("大三元");
        }
        if (concealed == 4) {
            w.yakuman++;
            w.yaku.add("四暗刻");
        }
        if (w.yakuman > 0) return finish(w);
        // ---- 普通の役 ----
        common(x, w, closed, false);
        // 平和
        boolean pinfu = closed && trips.isEmpty() && !yakuhaiPair(d.pair(), x);
        if (pinfu) {
            boolean ryanmen = false;
            for (Set s : d.sets())
                if (s.seq()) {
                    if (x.winTile() == s.kind() && s.kind() % 9 != 6) ryanmen = true;
                    if (x.winTile() == s.kind() + 2 && s.kind() % 9 != 0) ryanmen = true;
                }
            pinfu = ryanmen;
        }
        if (pinfu) {
            add(w, "平和", 1);
            if (x.tsumo()) w.fu = 20;
        }
        // 一盃口
        if (closed) {
            int same = 0;
            for (int i = 0; i < seqs.size(); i++)
                for (int j = i + 1; j < seqs.size(); j++) if (seqs.get(i)[0] == seqs.get(j)[0]) same++;
            if (same >= 1) add(w, "一盃口", 1);
        }
        // 役牌
        for (int[] t : trips) {
            int k = t[0];
            if (k >= HAKU) add(w, "役牌 " + HONOR[k - 27], 1);
            if (k == x.roundWind()) add(w, "場風 " + HONOR[k - 27], 1);
            if (k == x.seatWind()) add(w, "自風 " + HONOR[k - 27], 1);
        }
        // 一気通貫
        for (int s = 0; s < 27; s += 9) {
            boolean a = false, b = false, cc = false;
            for (int[] q : seqs) {
                a |= q[0] == s;
                b |= q[0] == s + 3;
                cc |= q[0] == s + 6;
            }
            if (a && b && cc) add(w, "一気通貫", closed ? 2 : 1);
        }
        // 三色同順
        for (int n = 0; n < 7; n++) {
            boolean a = false, b = false, cc = false;
            for (int[] q : seqs) {
                a |= q[0] == n;
                b |= q[0] == n + 9;
                cc |= q[0] == n + 18;
            }
            if (a && b && cc) add(w, "三色同順", closed ? 2 : 1);
        }
        if (trips.size() == 4) add(w, "対々和", 2);
        if (concealed == 3) add(w, "三暗刻", 2);
        // 小三元
        if (dragons == 2 && d.pair() >= HAKU) add(w, "小三元", 2);
        return finish(w);
    }

    private static boolean yakuhaiPair(int p, Ctx x) {
        return p >= HAKU || p == x.roundWind() || p == x.seatWind();
    }

    private static Win finish(Win w) {
        if (w.yakuman > 0) {
            w.basic = 8000 * w.yakuman;
            return w;
        }
        int han = w.han + w.dora;
        if (w.dora > 0 && !w.yaku.isEmpty()) w.yaku.add("ドラ" + w.dora);
        w.han = han;
        if (han >= 13) w.basic = 8000;
        else if (han >= 11) w.basic = 6000;
        else if (han >= 8) w.basic = 4000;
        else if (han >= 6) w.basic = 3000;
        else if (han >= 5) w.basic = 2000;
        else w.basic = Math.min(2000, w.fu * (1 << (2 + han)));
        return w;
    }

    public static int up100(double v) {
        return (int) (Math.ceil(v / 100.0) * 100);
    }

    private MjRules() {}
}
