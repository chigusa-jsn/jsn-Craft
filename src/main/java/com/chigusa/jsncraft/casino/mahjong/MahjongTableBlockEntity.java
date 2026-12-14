package com.chigusa.jsncraft.casino.mahjong;

import com.chigusa.jsncraft.casino.CasinoLuck;
import com.chigusa.jsncraft.casino.Chips;
import com.chigusa.jsncraft.casino.ModCasino;
import com.chigusa.jsncraft.casino.mahjong.MjRules.Meld;
import com.chigusa.jsncraft.casino.mahjong.MjRules.Win;
import com.chigusa.jsncraft.casino.table.CardTable;
import com.chigusa.jsncraft.casino.table.TableBank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 簡易麻雀（東風戦）の卓。4人（足りない分はCPU）。ポン・チー・カンあり、25000点持ち。
 * 始めるときに人だけ参加費を払い、終わったら順位で配る（1位 160%・2位 120%・3位 80%・4位 40%）。
 * 卓の勝負は保存しない：とちゅうで卓がなくなったら、参加費をお返しする。
 */
public class MahjongTableBlockEntity extends BlockEntity implements CardTable {
    public static final int SEATS = 4, START = 25000, TURN_TICKS = 400, CALL_TICKS = 160, HAND_END_TICKS = 220, GAME_END_TICKS = 400, MAX_HANDS = 16;
    public static final int[] FEES = {100, 500, 1000};
    public static final int[] RANK_PCT = {160, 120, 80, 40};
    public static final int WAITING = 0, PLAYING = 1, HAND_END = 2, GAME_END = 3;
    public static final int DISCARD = 0, CALLS = 1;
    public static final int RON = 1, PON = 2, KAN = 4, CHI = 8;

    public static final class Seat {
        UUID player;   // null なら CPU
        String name;
        int points;
        final int[] hand = new int[34];
        int drawn = -1;
        final List<Meld> melds = new ArrayList<>();
        final List<int[]> river = new ArrayList<>();   // {牌, 1=リーチ宣言牌 2=鳴かれた}
        boolean riichi, ippatsu, passFuriten, riichiFuriten, rinshan;
        int options, response = -1, chiChoice = -1;
        List<Integer> chiStarts = new ArrayList<>();
        long paid;   // はらった参加費
        int cpuWait;

        boolean cpu() {
            return player == null;
        }

        int tiles() {
            int n = 0;
            for (int v : hand) n += v;
            return n;
        }
    }

    final Seat[] seats = new Seat[SEATS];
    int phase = WAITING, sub = DISCARD, turn, timer, kyoku, honba, sticks, dealer, startDealer, hands, fee = FEES[0], cpuCount;
    final int[] wall = new int[136];
    int wallPos, kans, lastDiscard = -1, lastFrom = -1;
    CompoundTag result;
    final List<String> log = new ArrayList<>();

    public MahjongTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModCasino.MAHJONG_BE.get(), pos, state);
    }

    // ================= 小さな道具 =================
    int seatOf(UUID u) {
        for (int i = 0; i < SEATS; i++) if (seats[i] != null && u.equals(seats[i].player)) return i;
        return -1;
    }

    void say(String s) {
        log.add(s);
        while (log.size() > 8) log.remove(0);
    }

    int humans() {
        int n = 0;
        for (Seat s : seats) if (s != null && !s.cpu()) n++;
        return n;
    }

    int liveLeft() {
        return 122 - kans - wallPos;
    }

    int seatWind(int i) {
        return MjRules.EAST + (i - dealer + 4) % 4;
    }

    int[] doraKinds() {
        int[] d = new int[kans + 1];
        for (int i = 0; i <= kans; i++) d[i] = doraOf(wall[126 + i]);
        return d;
    }

    static int doraOf(int ind) {
        if (ind < 27) return ind % 9 == 8 ? ind - 8 : ind + 1;
        if (ind <= 30) return ind == 30 ? 27 : ind + 1;
        return ind == 33 ? 31 : ind + 1;
    }

    boolean closed(Seat s) {
        for (Meld m : s.melds) if (m.open()) return false;
        return true;
    }

    boolean furiten(Seat s, List<Integer> waits) {
        if (s.passFuriten || s.riichiFuriten) return true;
        for (int[] r : s.river) if (waits.contains(r[0])) return true;
        return false;
    }

    // ================= 操作 =================
    @Override
    public void act(ServerPlayer p, CompoundTag d) {
        String op = d.getString("op");
        int me = seatOf(p.getUUID());
        switch (op) {
            case "sit" -> sit(p);
            case "stand" -> {
                if (me >= 0) leave(me, "席を立った");
            }
            case "start" -> {
                if (me >= 0 && (phase == WAITING || phase == GAME_END)) start(d.getInt("fee"));
            }
            case "discard" -> {
                if (me == turn && phase == PLAYING && sub == DISCARD) discard(me, d.getInt("tile"), d.getBoolean("riichi"));
            }
            case "tsumo" -> {
                if (me == turn && phase == PLAYING && sub == DISCARD) tsumo(me);
            }
            case "kan" -> {
                if (me == turn && phase == PLAYING && sub == DISCARD) selfKan(me, d.getInt("tile"));
            }
            case "ron", "pon", "minkan", "chi", "pass" -> {
                if (me >= 0 && phase == PLAYING && sub == CALLS) respond(me, op, d.getInt("start"));
            }
            default -> {}
        }
        setChanged();
    }

    void sit(ServerPlayer p) {
        if (seatOf(p.getUUID()) >= 0) return;
        if (phase == PLAYING || phase == HAND_END) {
            // 勝負中は CPU の席と交代できる
            for (int i = 0; i < SEATS; i++) if (seats[i] != null && seats[i].cpu()) {
                p.displayClientMessage(Component.literal("勝負のとちゅうなので、次の勝負から座れるよ"), true);
                return;
            }
            return;
        }
        for (int i = 0; i < SEATS; i++) if (seats[i] == null || seats[i].cpu()) {
            Seat s = new Seat();
            s.player = p.getUUID();
            s.name = p.getName().getString();
            s.points = START;
            seats[i] = s;
            say(s.name + " が座った");
            return;
        }
    }

    void leave(int i, String why) {
        Seat s = seats[i];
        if (s == null || s.cpu()) return;
        if (phase == PLAYING || phase == HAND_END) {
            // とちゅうで立ったら、CPU が代わりに打つ（参加費はもどらない）
            say(s.name + " が" + why + "（CPU が代わりに打つ）");
            s.player = null;
            s.name = s.name + "(CPU)";
            if (humans() == 0) abort();
            return;
        }
        say(s.name + " が" + why);
        seats[i] = null;
    }

    void start(int f) {
        boolean ok = false;
        for (int v : FEES) ok |= v == f;
        if (!ok || !(level instanceof ServerLevel sl)) return;
        // 人の参加費を集める（足りない人がいたら始めない）
        List<ServerPlayer> ps = new ArrayList<>();
        for (Seat s : seats) if (s != null && !s.cpu()) {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(s.player);
            if (p == null || Chips.count(p) < f) {
                say((p == null ? s.name : p.getName().getString()) + " のチップが足りない（参加費 " + f + "枚）");
                return;
            }
            ps.add(p);
        }
        if (ps.isEmpty()) return;
        for (ServerPlayer p : ps) Chips.take(p, f);
        fee = f;
        for (int i = 0; i < SEATS; i++) {
            if (seats[i] == null || seats[i].cpu()) {
                Seat s = new Seat();
                s.name = "CPU" + (++cpuCount);
                seats[i] = s;
            }
            seats[i].points = START;
            seats[i].paid = seats[i].cpu() ? 0 : f;
        }
        RandomSource r = sl.getRandom();
        startDealer = r.nextInt(SEATS);
        dealer = startDealer;
        kyoku = 0;
        honba = 0;
        sticks = 0;
        hands = 0;
        say("── 東風戦 開始（参加費 " + f + "枚）──");
        startHand(r);
    }

    // ================= 1局 =================
    void startHand(RandomSource r) {
        phase = PLAYING;
        hands++;
        for (int i = 0; i < 136; i++) wall[i] = i / 4;
        for (int i = 135; i > 0; i--) {
            int j = r.nextInt(i + 1), t = wall[i];
            wall[i] = wall[j];
            wall[j] = t;
        }
        wallPos = 0;
        kans = 0;
        lastDiscard = -1;
        lastFrom = -1;
        result = null;
        for (Seat s : seats) {
            java.util.Arrays.fill(s.hand, 0);
            s.melds.clear();
            s.river.clear();
            s.drawn = -1;
            s.riichi = s.ippatsu = s.passFuriten = s.riichiFuriten = s.rinshan = false;
            s.options = 0;
            s.response = -1;
        }
        for (int k = 0; k < 13; k++) for (int i = 0; i < SEATS; i++) seats[(dealer + i) % SEATS].hand[wall[wallPos++]]++;
        say("東" + (kyoku + 1) + "局" + (honba > 0 ? " " + honba + "本場" : "") + "（親：" + seats[dealer].name + "）");
        turn = dealer;
        draw(turn, false);
    }

    void draw(int i, boolean rinshan) {
        Seat s = seats[i];
        int k;
        if (rinshan) {
            k = wall[122 + kans - 1];
        } else {
            if (liveLeft() <= 0) {
                exhaustive();
                return;
            }
            k = wall[wallPos++];
        }
        s.hand[k]++;
        s.drawn = k;
        s.rinshan = rinshan;
        turn = i;
        sub = DISCARD;
        timer = TURN_TICKS;
        s.cpuWait = 12 + (int) (Math.random() * 10);
    }

    /** ツモでアガれるか（役があるか） */
    Win tsumoWin(int i) {
        Seat s = seats[i];
        if (s.drawn < 0 || !MjRules.agari(s.hand, s.melds.size())) return null;
        Win w = MjRules.evaluate(new MjRules.Ctx(s.hand.clone(), s.melds, s.drawn, true, s.riichi, seatWind(i), MjRules.EAST, doraKinds(),
                liveLeft() == 0 && !s.rinshan, s.rinshan, s.ippatsu));
        return w != null && w.hasYaku() ? w : null;
    }

    /** リーチできる捨て牌 */
    List<Integer> riichiDiscards(int i) {
        Seat s = seats[i];
        List<Integer> out = new ArrayList<>();
        if (s.riichi || !closed(s) || s.points < 1000 || liveLeft() < 4) return out;
        for (int k = 0; k < 34; k++) {
            if (s.hand[k] == 0) continue;
            s.hand[k]--;
            if (MjRules.shanten(s.hand, s.melds.size()) == 0) out.add(k);
            s.hand[k]++;
        }
        return out;
    }

    /** 自分の番にできるカン（暗カン・加カン） */
    List<Integer> kanOptions(int i) {
        Seat s = seats[i];
        List<Integer> out = new ArrayList<>();
        if (kans >= 4 || liveLeft() <= 0 || s.riichi) return out;
        for (int k = 0; k < 34; k++) if (s.hand[k] == 4) out.add(k);
        for (Meld m : s.melds) if (m.type() == 1 && s.hand[m.kind()] >= 1) out.add(m.kind());
        return out;
    }

    void discard(int i, int k, boolean declare) {
        Seat s = seats[i];
        if (k < 0 || k >= 34 || s.hand[k] == 0) return;
        if (s.riichi && k != s.drawn) return;   // リーチ中はツモ切りだけ
        if (declare && !riichiDiscards(i).contains(k)) declare = false;
        s.hand[k]--;
        if (s.riichi) s.ippatsu = false;
        if (declare) {
            s.riichi = true;
            s.ippatsu = true;
            s.points -= 1000;
            sticks++;
            say(s.name + " がリーチ！");
        }
        s.river.add(new int[]{k, declare ? 1 : 0});
        s.drawn = -1;
        s.rinshan = false;
        if (!s.riichi) s.passFuriten = false;
        lastDiscard = k;
        lastFrom = i;
        // ほかの人ができること
        boolean any = false;
        boolean last = liveLeft() <= 0;
        for (int o = 0; o < SEATS; o++) {
            Seat t = seats[o];
            t.options = 0;
            t.response = -1;
            t.chiChoice = -1;
            t.chiStarts = new ArrayList<>();
            if (o == i) continue;
            List<Integer> w = MjRules.waits(t.hand, t.melds.size());
            if (w.contains(k) && !furiten(t, w)) {
                t.hand[k]++;
                Win win = MjRules.evaluate(new MjRules.Ctx(t.hand.clone(), t.melds, k, false, t.riichi, seatWind(o), MjRules.EAST, doraKinds(),
                        last, false, t.ippatsu));
                t.hand[k]--;
                if (win != null && win.hasYaku()) t.options |= RON;
                else if (w.contains(k)) t.passFuriten = true;   // 役なしで見のがし
            }
            if (!last && !t.riichi) {
                if (t.hand[k] >= 2) t.options |= PON;
                if (t.hand[k] >= 3 && kans < 4) t.options |= KAN;
                if (o == (i + 1) % SEATS && k < 27) {
                    for (int st = k - 2; st <= k; st++) {
                        if (st < 0 || st / 9 != k / 9 || (st + 2) / 9 != k / 9) continue;
                        boolean ok = true;
                        for (int q = st; q < st + 3; q++) if (q != k && t.hand[q] == 0) ok = false;
                        if (ok) t.chiStarts.add(st);
                    }
                    if (!t.chiStarts.isEmpty()) t.options |= CHI;
                }
            }
            if (t.options != 0) {
                any = true;
                if (t.cpu()) cpuRespond(o);
            } else t.response = 0;
        }
        if (any) {
            sub = CALLS;
            timer = CALL_TICKS;
            resolveIfReady();
        } else nextDraw();
    }

    void nextDraw() {
        draw((lastFrom + 1) % SEATS, false);
    }

    void respond(int o, String op, int start) {
        Seat t = seats[o];
        if (t.response >= 0 || t.options == 0) return;
        switch (op) {
            case "ron" -> t.response = (t.options & RON) != 0 ? RON : -1;
            case "pon" -> t.response = (t.options & PON) != 0 ? PON : -1;
            case "minkan" -> t.response = (t.options & KAN) != 0 ? KAN : -1;
            case "chi" -> {
                if ((t.options & CHI) != 0 && t.chiStarts.contains(start)) {
                    t.response = CHI;
                    t.chiChoice = start;
                }
            }
            default -> t.response = 0;
        }
        resolveIfReady();
    }

    void resolveIfReady() {
        if (sub != CALLS) return;
        // ロンが出たら、待たずに決めてよい（頭ハネ：捨てた人の次から順に）
        for (int k = 1; k < SEATS; k++) {
            int o = (lastFrom + k) % SEATS;
            Seat t = seats[o];
            if (t.response == RON) {
                // それより前の人の返事がまだなら待つ
                boolean earlierPending = false;
                for (int q = 1; q < k; q++) {
                    Seat e = seats[(lastFrom + q) % SEATS];
                    if ((e.options & RON) != 0 && e.response < 0) earlierPending = true;
                }
                if (!earlierPending) {
                    ron(o);
                    return;
                }
            }
        }
        for (Seat t : seats) if (t.response < 0) return;
        resolve();
    }

    void resolve() {
        // 返事のない人は見送り
        for (Seat t : seats) if (t.response < 0) t.response = 0;
        for (int k = 1; k < SEATS; k++) {
            int o = (lastFrom + k) % SEATS;
            if (seats[o].response == RON) {
                ron(o);
                return;
            }
        }
        // ロンを見送った人はフリテン
        for (Seat t : seats) if ((t.options & RON) != 0) {
            if (t.riichi) t.riichiFuriten = true;
            else t.passFuriten = true;
        }
        for (int k = 1; k < SEATS; k++) {
            int o = (lastFrom + k) % SEATS;
            Seat t = seats[o];
            if (t.response == PON || t.response == KAN) {
                call(o, t.response == PON ? 1 : 2, lastDiscard);
                return;
            }
        }
        int nx = (lastFrom + 1) % SEATS;
        if (seats[nx].response == CHI) {
            call(nx, 0, seats[nx].chiChoice);
            return;
        }
        for (Seat t : seats) t.options = 0;
        nextDraw();
    }

    /** ポン(1)・明カン(2)・チー(0) */
    void call(int o, int type, int kind) {
        Seat t = seats[o];
        Seat from = seats[lastFrom];
        if (!from.river.isEmpty()) from.river.get(from.river.size() - 1)[1] |= 2;
        int k = lastDiscard;
        if (type == 0) {
            for (int q = kind; q < kind + 3; q++) if (q != k) t.hand[q]--;
        } else t.hand[k] -= type == 1 ? 2 : 3;
        t.melds.add(new Meld(type, kind, lastFrom));
        for (Seat s : seats) {
            s.ippatsu = false;
            s.options = 0;
        }
        say(t.name + "：" + (type == 0 ? "チー" : type == 1 ? "ポン" : "カン"));
        turn = o;
        if (type == 2) {
            kans++;
            draw(o, true);
        } else {
            t.drawn = -1;
            sub = DISCARD;
            timer = TURN_TICKS;
            t.cpuWait = 14;
        }
    }

    void selfKan(int i, int k) {
        Seat s = seats[i];
        if (!kanOptions(i).contains(k)) return;
        if (s.hand[k] == 4) {
            s.hand[k] = 0;
            s.melds.add(new Meld(3, k, i));
        } else {
            for (int m = 0; m < s.melds.size(); m++) {
                Meld md = s.melds.get(m);
                if (md.type() == 1 && md.kind() == k) {
                    s.melds.set(m, new Meld(4, k, md.from()));
                    s.hand[k]--;
                    break;
                }
            }
        }
        for (Seat t : seats) t.ippatsu = false;
        say(s.name + "：カン");
        kans++;
        draw(i, true);
    }

    // ================= アガリと流局 =================
    void tsumo(int i) {
        Win w = tsumoWin(i);
        if (w == null) return;
        Seat s = seats[i];
        int[] delta = new int[SEATS];
        boolean oya = i == dealer;
        for (int o = 0; o < SEATS; o++) {
            if (o == i) continue;
            int pay = MjRules.up100(w.basic * (oya || o == dealer ? 2 : 1)) + 100 * honba;
            delta[o] -= pay;
            delta[i] += pay;
        }
        delta[i] += sticks * 1000;
        sticks = 0;
        finishWin(i, -1, w, delta);
    }

    void ron(int o) {
        Seat t = seats[o];
        int k = lastDiscard;
        t.hand[k]++;
        Win w = MjRules.evaluate(new MjRules.Ctx(t.hand.clone(), t.melds, k, false, t.riichi, seatWind(o), MjRules.EAST, doraKinds(),
                liveLeft() <= 0, false, t.ippatsu));
        if (w == null || !w.hasYaku()) {
            t.hand[k]--;
            t.response = 0;
            resolve();
            return;
        }
        int[] delta = new int[SEATS];
        int pay = MjRules.up100(w.basic * (o == dealer ? 6 : 4)) + 300 * honba;
        delta[lastFrom] -= pay;
        delta[o] += pay + sticks * 1000;
        sticks = 0;
        Seat from = seats[lastFrom];
        if (!from.river.isEmpty()) from.river.get(from.river.size() - 1)[1] |= 2;
        finishWin(o, lastFrom, w, delta);
    }

    void finishWin(int winner, int from, Win w, int[] delta) {
        for (int i = 0; i < SEATS; i++) seats[i].points += delta[i];
        Seat s = seats[winner];
        result = new CompoundTag();
        result.putString("type", from < 0 ? "tsumo" : "ron");
        result.putInt("winner", winner);
        result.putInt("from", from);
        ListTag yl = new ListTag();
        for (String y : w.yaku) yl.add(StringTag.valueOf(y));
        result.put("yaku", yl);
        result.putString("label", w.label());
        result.putIntArray("delta", delta);
        result.putIntArray("hand", sorted(s.hand));
        result.putInt("win", from < 0 ? s.drawn : lastDiscard);
        say(s.name + " の" + (from < 0 ? "ツモ" : "ロン") + "！ " + w.label() + " " + (delta[winner]) + "点");
        endHand(winner == dealer, true);
    }

    void exhaustive() {
        int[] delta = new int[SEATS];
        boolean[] tenpai = new boolean[SEATS];
        int n = 0;
        for (int i = 0; i < SEATS; i++) {
            Seat s = seats[i];
            tenpai[i] = MjRules.shanten(s.hand, s.melds.size()) == 0;
            if (tenpai[i]) n++;
        }
        if (n > 0 && n < 4) for (int i = 0; i < SEATS; i++) delta[i] = tenpai[i] ? 3000 / n : -3000 / (4 - n);
        for (int i = 0; i < SEATS; i++) seats[i].points += delta[i];
        result = new CompoundTag();
        result.putString("type", "draw");
        result.putIntArray("delta", delta);
        int[] tp = new int[SEATS];
        for (int i = 0; i < SEATS; i++) tp[i] = tenpai[i] ? 1 : 0;
        result.putIntArray("tenpai", tp);
        say("流局（テンパイ " + n + "人）");
        endHand(tenpai[dealer], false);
    }

    /** 局のおわり：親のアガリ・親テンパイの流局は連荘（本場+1）。子のアガリは親が回って本場0。親ノーテンの流局は親が回って本場+1 */
    void endHand(boolean renchan, boolean win) {
        phase = HAND_END;
        timer = HAND_END_TICKS;
        turn = -1;
        if (win) {
            if (renchan) honba++;
            else honba = 0;
        } else honba++;
        if (!renchan) {
            kyoku++;
            dealer = (dealer + 1) % SEATS;
        }
    }

    void nextHandOrEnd(RandomSource r) {
        boolean bust = false;
        for (Seat s : seats) if (s.points < 0) bust = true;
        if (kyoku >= 4 || bust || hands >= MAX_HANDS) gameEnd();
        else startHand(r);
    }

    void gameEnd() {
        phase = GAME_END;
        timer = GAME_END_TICKS;
        turn = -1;
        Integer[] order = {0, 1, 2, 3};
        java.util.Arrays.sort(order, (a, b) -> seats[b].points != seats[a].points ? Integer.compare(seats[b].points, seats[a].points)
                : Integer.compare((a - startDealer + 4) % 4, (b - startDealer + 4) % 4));
        seats[order[0]].points += sticks * 1000;
        sticks = 0;
        CompoundTag fin = new CompoundTag();
        int[] rank = new int[SEATS], chips = new int[SEATS];
        for (int r = 0; r < SEATS; r++) rank[order[r]] = r;
        say("── 終局 ──");
        if (level instanceof ServerLevel sl) for (int i = 0; i < SEATS; i++) {
            Seat s = seats[i];
            if (s.cpu() && s.player == null && s.paid == 0) continue;
            int pay = (int) (s.paid * RANK_PCT[rank[i]] / 100);
            chips[i] = pay;
            if (s.player != null) {
                TableBank.refund(sl.getServer(), s.player, pay, "麻雀 " + (rank[i] + 1) + "位");
                ServerPlayer p = sl.getServer().getPlayerList().getPlayer(s.player);
                if (p != null) CasinoLuck.played(p, s.paid, pay);
            }
            s.paid = 0;
        }
        for (int i = 0; i < SEATS; i++) say((rank[i] + 1) + "位 " + seats[i].name + " " + seats[i].points + "点");
        fin.putIntArray("rank", rank);
        fin.putIntArray("chips", chips);
        result = fin;
        result.putString("type", "end");
    }

    /** 人がいなくなった・卓がなくなった：参加費をお返しして終わる */
    void abort() {
        if (level instanceof ServerLevel sl) for (Seat s : seats) if (s != null && s.paid > 0 && s.player != null)
            TableBank.refund(sl.getServer(), s.player, s.paid, "麻雀が中止");
        for (Seat s : seats) if (s != null) s.paid = 0;
        for (int i = 0; i < SEATS; i++) if (seats[i] != null && seats[i].cpu()) seats[i] = null;
        phase = WAITING;
        turn = -1;
        result = null;
        say("麻雀は中止になった");
    }

    static int[] sorted(int[] c) {
        int n = 0;
        for (int v : c) n += v;
        int[] out = new int[n];
        int p = 0;
        for (int k = 0; k < 34; k++) for (int q = 0; q < c[k]; q++) out[p++] = k;
        return out;
    }

    // ================= CPU =================
    void cpuRespond(int o) {
        Seat t = seats[o];
        if ((t.options & RON) != 0) {
            t.response = RON;
            return;
        }
        int k = lastDiscard;
        if ((t.options & PON) != 0) {
            boolean yakuhai = k >= MjRules.HAKU || k == MjRules.EAST || k == seatWind(o);
            int before = MjRules.shanten(t.hand, t.melds.size());
            t.hand[k] -= 2;
            int after = MjRules.shanten(t.hand, t.melds.size() + 1);
            t.hand[k] += 2;
            if (yakuhai && after <= before) {
                t.response = PON;
                return;
            }
        }
        t.response = 0;
    }

    void cpuTurn(int i, RandomSource r) {
        Seat s = seats[i];
        if (tsumoWin(i) != null) {
            tsumo(i);
            return;
        }
        if (s.riichi) {
            discard(i, s.drawn, false);
            return;
        }
        for (int k : kanOptions(i)) if (k >= 27) {
            selfKan(i, k);
            return;
        }
        // 危ないとき（だれかがリーチ、自分はまだ遠い）は安全そうな牌
        boolean danger = false;
        Seat threat = null;
        for (Seat o : seats) if (o != s && o.riichi) {
            danger = true;
            threat = o;
        }
        int sh = MjRules.shanten(s.hand, s.melds.size());
        if (danger && sh >= 2) {
            int best = -1, bestScore = -1;
            for (int k = 0; k < 34; k++) {
                if (s.hand[k] == 0) continue;
                int score = 0;
                for (int[] rv : threat.river) if (rv[0] == k) score = 100;
                if (score == 0 && k >= 27) score = 50 + countVisible(k) * 10;
                if (score == 0 && MjRules.terminal(k)) score = 20;
                if (score > bestScore) {
                    bestScore = score;
                    best = k;
                }
            }
            discard(i, best, false);
            return;
        }
        // シャンテン数がいちばん進む牌を切る（同じなら、受け入れが広いほう、字牌・端から）
        int bestK = -1, bestSh = 99, bestUke = -1;
        for (int k = 0; k < 34; k++) {
            if (s.hand[k] == 0) continue;
            s.hand[k]--;
            int v = MjRules.shanten(s.hand, s.melds.size());
            int uke = -1;
            if (v <= bestSh) {
                uke = 0;
                for (int q = 0; q < 34; q++) {
                    if (s.hand[q] >= 4) continue;
                    s.hand[q]++;
                    if (MjRules.shanten(s.hand, s.melds.size()) < v) uke += 4 - s.hand[q] + 1 - countVisible(q);
                    s.hand[q]--;
                }
                uke = uke * 4 + (k >= 27 ? 3 : MjRules.terminal(k) ? 2 : 0);
            }
            s.hand[k]++;
            if (v < bestSh || v == bestSh && uke > bestUke) {
                bestSh = v;
                bestUke = uke;
                bestK = k;
            }
        }
        boolean declare = bestSh == 0 && riichiDiscards(i).contains(bestK);
        discard(i, bestK, declare);
    }

    int countVisible(int k) {
        int n = 0;
        for (Seat s : seats) {
            for (int[] r : s.river) if (r[0] == k) n++;
            for (Meld m : s.melds) for (int t : m.tiles()) if (t == k) n++;
        }
        return n;
    }

    // ================= 毎ティック =================
    public static void serverTick(Level level, BlockPos pos, BlockState state, MahjongTableBlockEntity be) {
        be.tick((ServerLevel) level);
    }

    void tick(ServerLevel sl) {
        RandomSource r = sl.getRandom();
        if (sl.getGameTime() % 20 == 0) for (int i = 0; i < SEATS; i++) {
            Seat s = seats[i];
            if (s == null || s.cpu()) continue;
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(s.player);
            if (p == null || p.level() != sl || p.blockPosition().distSqr(worldPosition) > 16 * 16) leave(i, "席をはなれた");
        }
        if (timer > 0) timer--;
        switch (phase) {
            case PLAYING -> {
                if (sub == DISCARD) {
                    Seat s = seats[turn];
                    if (s.cpu()) {
                        if (--s.cpuWait <= 0) cpuTurn(turn, r);
                    } else if (s.riichi && s.drawn >= 0 && tsumoWin(turn) == null && timer < TURN_TICKS - 20) {
                        discard(turn, s.drawn, false);   // リーチ中は自動でツモ切り
                    } else if (timer == 0) {
                        if (tsumoWin(turn) != null) tsumo(turn);
                        else discard(turn, s.drawn >= 0 ? s.drawn : lastTile(s), false);
                    }
                } else if (timer == 0) resolve();
            }
            case HAND_END -> {
                if (timer == 0) nextHandOrEnd(r);
            }
            case GAME_END -> {
                if (timer == 0) {
                    phase = WAITING;
                    result = null;
                    for (int i = 0; i < SEATS; i++) if (seats[i] != null && seats[i].cpu()) seats[i] = null;
                }
            }
            default -> {}
        }
    }

    static int lastTile(Seat s) {
        for (int k = 33; k >= 0; k--) if (s.hand[k] > 0) return k;
        return 0;
    }

    // ================= 画面に送る様子 =================
    @Override
    public CompoundTag view(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        int me = seatOf(p.getUUID());
        t.putInt("phase", phase);
        t.putInt("sub", sub);
        t.putInt("turn", turn);
        t.putInt("me", me);
        t.putInt("timer", timer);
        t.putInt("kyoku", kyoku);
        t.putInt("honba", honba);
        t.putInt("sticks", sticks);
        t.putInt("dealer", dealer);
        t.putInt("fee", fee);
        t.putInt("left", Math.max(0, liveLeft()));
        int[] ind = new int[kans + 1];
        for (int i = 0; i <= kans; i++) ind[i] = wall[126 + i];
        if (phase != WAITING) t.putIntArray("dora", ind);
        t.putInt("lastDiscard", lastDiscard);
        t.putInt("lastFrom", lastFrom);
        ListTag ls = new ListTag();
        for (int i = 0; i < SEATS; i++) {
            Seat s = seats[i];
            CompoundTag c = new CompoundTag();
            if (s != null) {
                c.putString("name", s.name);
                c.putBoolean("cpu", s.cpu());
                c.putInt("points", s.points);
                c.putBoolean("riichi", s.riichi);
                c.putInt("wind", seatWind(i));
                c.putInt("count", s.tiles());
                int[] rv = new int[s.river.size()], rf = new int[s.river.size()];
                for (int q = 0; q < rv.length; q++) {
                    rv[q] = s.river.get(q)[0];
                    rf[q] = s.river.get(q)[1];
                }
                c.putIntArray("river", rv);
                c.putIntArray("rflags", rf);
                int[] md = new int[s.melds.size() * 2];
                for (int q = 0; q < s.melds.size(); q++) {
                    md[q * 2] = s.melds.get(q).type();
                    md[q * 2 + 1] = s.melds.get(q).kind();
                }
                c.putIntArray("melds", md);
                boolean show = i == me || phase == HAND_END && result != null && (result.getInt("winner") == i && !result.getString("type").equals("draw")
                        || result.getString("type").equals("draw") && result.getIntArray("tenpai").length == 4 && result.getIntArray("tenpai")[i] == 1);
                if (show && phase != WAITING) {
                    int[] h = s.hand.clone();
                    if (s.drawn >= 0 && i == me) h[s.drawn]--;
                    c.putIntArray("hand", sorted(h));
                    c.putInt("drawn", i == me ? s.drawn : -1);
                }
            }
            ls.add(c);
        }
        t.put("seats", ls);
        // 自分にできること
        if (me >= 0 && phase == PLAYING) {
            Seat s = seats[me];
            if (sub == DISCARD && turn == me) {
                t.putBoolean("canTsumo", tsumoWin(me) != null);
                t.putIntArray("riichiTiles", riichiDiscards(me).stream().mapToInt(Integer::intValue).toArray());
                t.putIntArray("kanTiles", kanOptions(me).stream().mapToInt(Integer::intValue).toArray());
                t.putBoolean("locked", s.riichi);
            }
            if (sub == CALLS && s.options != 0 && s.response < 0) {
                t.putInt("options", s.options);
                t.putIntArray("chiStarts", s.chiStarts.stream().mapToInt(Integer::intValue).toArray());
            }
        }
        if (result != null) t.put("result", result.copy());
        ListTag lg = new ListTag();
        for (String s : log) lg.add(StringTag.valueOf(s));
        t.put("log", lg);
        return t;
    }

    // ================= なくなるとき =================
    @Override
    public void setRemoved() {
        if (phase != WAITING) abort();
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        if (phase != WAITING) abort();
        super.onChunkUnloaded();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
    }
}
