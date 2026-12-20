package com.chigusa.jsncraft.casino.holdem;

import com.chigusa.jsncraft.casino.CasinoLuck;
import com.chigusa.jsncraft.casino.Chips;
import com.chigusa.jsncraft.casino.ModCasino;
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
 * テキサスホールデム（ノーリミット）の卓。最大6人。ブラインド 5/10、座るときにチップを持ちこむ（バイイン）。
 * 卓の勝負は保存しない：サーバーを止める・卓がなくなるときは、持ちこんだチップをお返しする。
 */
public class HoldemTableBlockEntity extends BlockEntity implements CardTable {
    public static final int SEATS = 6, SB = 5, BB = 10, ACT_TICKS = 600, SETTLE_TICKS = 140, START_DELAY = 60, CPU_STACK = 1000;
    public static final int[] BUYINS = {200, 500, 1000, 2000, 5000, 10000, 50000};
    public static final int WAITING = 0, PLAYING = 1, SETTLE = 2;
    public static final String[] STREETS = {"プリフロップ", "フロップ", "ターン", "リバー"};

    public static final class Seat {
        UUID player;          // null なら CPU
        String name;
        long stack, bet, contrib, won;
        int[] hole = {-1, -1};
        boolean inHand, folded, allIn, acted, leaving, show;
        String last = "";
        int score = -1;

        boolean cpu() {
            return player == null;
        }

        boolean active() {
            return inHand && !folded && !allIn;
        }

        boolean live() {
            return inHand && !folded;
        }
    }

    final Seat[] seats = new Seat[SEATS];
    int phase = WAITING, street, dealer = -1, turn = -1, timer, boardN, deckPos, runout, cpuCount, handNo;
    long currentBet, minRaise;
    final int[] board = new int[5], deck = new int[52];
    final List<String> log = new ArrayList<>();

    public HoldemTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModCasino.HOLDEM_BE.get(), pos, state);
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

    int next(int from, java.util.function.Predicate<Seat> ok) {
        for (int k = 1; k <= SEATS; k++) {
            int i = ((from + k) % SEATS + SEATS) % SEATS;
            if (seats[i] != null && ok.test(seats[i])) return i;
        }
        return -1;
    }

    long pot() {
        long p = 0;
        for (Seat s : seats) if (s != null) p += s.contrib;
        return p;
    }

    int count(java.util.function.Predicate<Seat> ok) {
        int n = 0;
        for (Seat s : seats) if (s != null && ok.test(s)) n++;
        return n;
    }

    /** 席をはなれる人のチップを返して、席を空ける */
    private void release(int i, String why) {
        Seat s = seats[i];
        if (s == null) return;
        if (!s.cpu() && s.stack > 0 && level instanceof ServerLevel sl) TableBank.refund(sl.getServer(), s.player, s.stack, why);
        s.stack = 0;
        seats[i] = null;
    }

    // ================= 操作 =================
    @Override
    public void act(ServerPlayer p, CompoundTag d) {
        String op = d.getString("op");
        int me = seatOf(p.getUUID());
        switch (op) {
            case "sit" -> sit(p, d.getInt("buyin"));
            case "stand" -> stand(p);
            case "cpu_add" -> {
                if (me >= 0) addCpu();
            }
            case "cpu_remove" -> {
                if (me >= 0) removeCpu();
            }
            case "fold", "check", "call", "raise", "allin" -> {
                if (me >= 0 && me == turn && phase == PLAYING && runout == 0) action(me, op, d.getLong("to"));
            }
            default -> {}
        }
        setChanged();
    }

    void sit(ServerPlayer p, int buyin) {
        if (seatOf(p.getUUID()) >= 0) return;
        boolean ok = false;
        for (int b : BUYINS) ok |= b == buyin;
        if (!ok) return;
        for (int i = 0; i < SEATS; i++) if (seats[i] == null) {
            if (!Chips.take(p, buyin)) {
                p.displayClientMessage(Component.literal("チップが足りないよ"), true);
                return;
            }
            Seat s = new Seat();
            s.player = p.getUUID();
            s.name = p.getName().getString();
            s.stack = buyin;
            seats[i] = s;
            say(s.name + " が座った（" + buyin + "枚）");
            if (phase == WAITING) timer = START_DELAY;
            return;
        }
    }

    void stand(ServerPlayer p) {
        int i = seatOf(p.getUUID());
        if (i < 0) return;
        leave(i, "席を立った");
    }

    /** 席を立つ：勝負の途中なら降りて、勝負が終わってから */
    void leave(int i, String why) {
        Seat s = seats[i];
        if (phase == PLAYING && s.inHand) {
            if (!s.folded) {
                if (turn == i) {
                    action(i, "fold", 0);
                } else {
                    s.folded = true;
                    s.last = "フォールド";
                    if (count(Seat::live) <= 1) endHand();
                }
            }
            s.leaving = true;
            say(s.name + " は勝負のあとで立つ");
            return;
        }
        say(s.name + " が" + why);
        release(i, why);
    }

    void addCpu() {
        if (phase == PLAYING) return;
        for (int i = 0; i < SEATS; i++) if (seats[i] == null) {
            Seat s = new Seat();
            s.name = "CPU" + (++cpuCount);
            s.stack = CPU_STACK;
            seats[i] = s;
            say(s.name + " が座った");
            if (phase == WAITING) timer = START_DELAY;
            return;
        }
    }

    void removeCpu() {
        if (phase == PLAYING) return;
        for (int i = SEATS - 1; i >= 0; i--) if (seats[i] != null && seats[i].cpu()) {
            say(seats[i].name + " が立った");
            seats[i] = null;
            return;
        }
    }

    // ================= 勝負の進行 =================
    private void startHand(RandomSource r) {
        // チップがなくなった人は立つ
        for (int i = 0; i < SEATS; i++) {
            Seat s = seats[i];
            if (s == null) continue;
            if (s.leaving) {
                say(s.name + " が席を立った");
                release(i, "席を立った");
            } else if (s.stack < BB) {
                say(s.name + (s.cpu() ? " は チップがなくなった" : " は チップがなくなって立った"));
                release(i, "チップ切れ");
            }
        }
        if (count(s -> true) < 2) {
            phase = WAITING;
            return;
        }
        handNo++;
        for (Seat s : seats) if (s != null) {
            s.inHand = true;
            s.folded = s.allIn = s.acted = s.show = false;
            s.bet = s.contrib = s.won = 0;
            s.hole[0] = s.hole[1] = -1;
            s.last = "";
            s.score = -1;
        }
        for (int i = 0; i < 52; i++) deck[i] = i;
        for (int i = 51; i > 0; i--) {
            int j = r.nextInt(i + 1), t = deck[i];
            deck[i] = deck[j];
            deck[j] = t;
        }
        deckPos = 0;
        boardN = 0;
        street = 0;
        dealer = next(dealer, s -> s.inHand);
        int players = count(s -> s.inHand);
        int sb = players == 2 ? dealer : next(dealer, s -> s.inHand);
        int bb = next(sb, s -> s.inHand);
        post(sb, SB, "SB");
        post(bb, BB, "BB");
        for (int k = 0; k < 2; k++) for (Seat s : seats) if (s != null && s.inHand) s.hole[k] = deck[deckPos++];
        currentBet = BB;
        minRaise = BB;
        phase = PLAYING;
        say("── 第" + handNo + "ゲーム ──");
        turn = -1;
        nextTurn(bb);
    }

    private void post(int i, long amount, String label) {
        Seat s = seats[i];
        long a = Math.min(amount, s.stack);
        s.stack -= a;
        s.bet += a;
        s.contrib += a;
        s.last = label + " " + a;
        if (s.stack == 0) s.allIn = true;
    }

    /** 次に動く人を決める。いなければ、その回はおしまい */
    private void nextTurn(int from) {
        int n = next(from, s -> s.active() && (!s.acted || s.bet < currentBet));
        if (n < 0) {
            endStreet();
            return;
        }
        turn = n;
        timer = ACT_TICKS;
    }

    void action(int i, String op, long to) {
        Seat s = seats[i];
        long toCall = currentBet - s.bet;
        switch (op) {
            case "fold" -> {
                s.folded = true;
                s.last = "フォールド";
            }
            case "check" -> {
                if (toCall > 0) return;
                s.last = "チェック";
            }
            case "call" -> {
                if (toCall <= 0) return;
                long a = Math.min(toCall, s.stack);
                pay(s, a);
                s.last = s.allIn ? "オールイン " + s.bet : "コール " + s.bet;
            }
            case "raise", "allin" -> {
                long max = s.bet + s.stack;
                if (op.equals("allin")) to = max;
                to = Math.min(to, max);
                if (to <= currentBet) return;
                long raise = to - currentBet;
                if (raise < minRaise && to < max) return;   // 小さすぎるレイズ（オールインはOK）
                pay(s, to - s.bet);
                if (raise >= minRaise) {
                    minRaise = raise;
                    for (Seat o : seats) if (o != null && o != s) o.acted = false;
                }
                long before = currentBet;
                currentBet = to;
                s.last = (s.allIn ? "オールイン " : before == 0 ? "ベット " : "レイズ ") + to;
            }
            default -> {
                return;
            }
        }
        s.acted = true;
        if (count(Seat::live) <= 1) {
            endHand();
            return;
        }
        nextTurn(i);
    }

    private void pay(Seat s, long a) {
        s.stack -= a;
        s.bet += a;
        s.contrib += a;
        if (s.stack == 0) s.allIn = true;
    }

    private void endStreet() {
        for (Seat s : seats) if (s != null) {
            s.bet = 0;
            s.acted = false;
        }
        currentBet = 0;
        minRaise = BB;
        turn = -1;
        if (street == 3) {
            showdown();
            return;
        }
        dealStreet();
        // 動ける人が1人以下なら、残りは自動で開いていく
        if (count(Seat::active) <= 1) {
            runout = 30;
            return;
        }
        nextTurn(dealer);
    }

    private void dealStreet() {
        street++;
        int n = street == 1 ? 3 : 1;
        deckPos++;   // 1まい捨てる
        for (int k = 0; k < n; k++) board[boardN++] = deck[deckPos++];
        for (Seat s : seats) if (s != null && s.inHand && !s.folded) s.last = s.allIn ? "オールイン" : "";
    }

    /** 降りずに残った人が1人：その人が全部もらう */
    private void endHand() {
        turn = -1;
        int w = next(-1, Seat::live);
        long pot = pot();
        if (w >= 0) {
            seats[w].stack += pot;
            seats[w].won = pot;
            say(seats[w].name + " が " + pot + "枚を獲得");
        }
        settle();
    }

    private void showdown() {
        turn = -1;
        int[] seven = new int[7];
        for (Seat s : seats) if (s != null && s.live()) {
            seven[0] = s.hole[0];
            seven[1] = s.hole[1];
            System.arraycopy(board, 0, seven, 2, 5);
            s.score = HoldemEval.best(seven, 7);
            s.show = true;
        }
        long[] rest = new long[SEATS];
        for (int i = 0; i < SEATS; i++) rest[i] = seats[i] == null ? 0 : seats[i].contrib;
        // サイドポット：残っている人の出した額の小さい順に、段ごとに分ける
        while (true) {
            long lvl = Long.MAX_VALUE;
            for (int i = 0; i < SEATS; i++) if (seats[i] != null && seats[i].live() && rest[i] > 0) lvl = Math.min(lvl, rest[i]);
            if (lvl == Long.MAX_VALUE) break;
            boolean[] elig = new boolean[SEATS];
            for (int i = 0; i < SEATS; i++) elig[i] = seats[i] != null && seats[i].live() && rest[i] > 0;
            long pot = 0;
            for (int i = 0; i < SEATS; i++) {
                long a = Math.min(rest[i], lvl);
                pot += a;
                rest[i] -= a;
            }
            int best = -1;
            List<Integer> winners = new ArrayList<>();
            for (int k = 1; k <= SEATS; k++) {
                int i = (dealer + k) % SEATS;   // 余りはディーラーの左から
                if (!elig[i]) continue;
                if (seats[i].score > best) {
                    best = seats[i].score;
                    winners.clear();
                }
                if (seats[i].score == best) winners.add(i);
            }
            long share = pot / winners.size(), extra = pot % winners.size();
            for (int k = 0; k < winners.size(); k++) {
                Seat w = seats[winners.get(k)];
                long a = share + (k == 0 ? extra : 0);
                w.stack += a;
                w.won += a;
            }
        }
        // 降りた人の分だけ残った余りは、いちばん強い人へ
        long left = 0;
        for (long v : rest) left += v;
        if (left > 0) {
            int bi = -1;
            for (int i = 0; i < SEATS; i++) if (seats[i] != null && seats[i].live() && (bi < 0 || seats[i].score > seats[bi].score)) bi = i;
            if (bi >= 0) {
                seats[bi].stack += left;
                seats[bi].won += left;
            }
        }
        for (Seat s : seats) if (s != null && s.won > 0) say(s.name + " が " + HoldemEval.name(s.score) + " で " + s.won + "枚");
        settle();
    }

    private void settle() {
        phase = SETTLE;
        timer = SETTLE_TICKS;
        turn = -1;
        // 遊び人の経験値など
        if (level instanceof ServerLevel sl) for (Seat s : seats) if (s != null && !s.cpu() && s.contrib > 0) {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(s.player);
            if (p != null) CasinoLuck.played(p, s.contrib, s.won);
        }
    }

    // ================= 毎ティック =================
    public static void serverTick(Level level, BlockPos pos, BlockState state, HoldemTableBlockEntity be) {
        be.tick((ServerLevel) level);
    }

    private void tick(ServerLevel sl) {
        RandomSource r = sl.getRandom();
        // いなくなった人・遠くへ行った人は立つ
        if (sl.getGameTime() % 20 == 0) for (int i = 0; i < SEATS; i++) {
            Seat s = seats[i];
            if (s == null || s.cpu() || s.leaving) continue;
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(s.player);
            if (p == null || p.level() != sl || p.blockPosition().distSqr(worldPosition) > 16 * 16) leave(i, "席をはなれた");
        }
        if (timer > 0) timer--;
        switch (phase) {
            case WAITING -> {
                if (count(s -> s.stack >= BB && !s.leaving) >= 2 && count(s -> !s.cpu()) >= 1) {
                    if (timer == 0) startHand(r);
                } else timer = START_DELAY;
            }
            case PLAYING -> {
                if (runout > 0) {
                    if (--runout == 0) {
                        if (street == 3) showdown();
                        else {
                            dealStreet();
                            runout = street == 3 ? 40 : 30;
                        }
                    }
                    return;
                }
                if (turn < 0 || seats[turn] == null) return;
                Seat s = seats[turn];
                if (s.cpu()) {
                    if (timer < ACT_TICKS - 25 - (handNo + turn) % 20) cpuAct(turn, r);
                } else if (timer == 0) {
                    action(turn, currentBet - s.bet > 0 ? "fold" : "check", 0);
                }
            }
            case SETTLE -> {
                if (timer == 0) {
                    for (Seat s : seats) if (s != null) {
                        s.inHand = false;
                        s.show = false;
                    }
                    boardN = 0;
                    phase = WAITING;
                    timer = 20;
                    if (count(s -> !s.cpu()) == 0) for (int i = 0; i < SEATS; i++) seats[i] = null;
                    for (int i = 0; i < SEATS; i++) if (seats[i] != null && seats[i].leaving) release(i, "席を立った");
                }
            }
            default -> {}
        }
    }

    /** CPU：勝てそうな割合と、コールに必要な割合をくらべて決める */
    private void cpuAct(int i, RandomSource r) {
        Seat s = seats[i];
        int opp = count(Seat::live) - 1;
        double eq = HoldemEval.equity(s.hole, board, boardN, opp, 180, r);
        long toCall = currentBet - s.bet, pot = pot();
        double need = toCall <= 0 ? 0 : (double) toCall / (pot + toCall);
        double strong = 1.0 / (opp + 1) + 0.22;   // 人数のわりに強い
        double bluff = r.nextDouble();
        if (eq > strong && r.nextDouble() < 0.75 || bluff < 0.04 && toCall == 0) {
            long size = Math.max(minRaise, (long) (pot * (0.5 + r.nextDouble() * 0.5)));
            long to = currentBet + size;
            if (eq > strong + 0.25 && r.nextDouble() < 0.25) to = s.bet + s.stack;
            if (to >= s.bet + s.stack) action(i, "allin", 0);
            else action(i, "raise", to);
            if (seats[i] != null && seats[i].acted) return;
        }
        if (toCall <= 0) action(i, "check", 0);
        else if (eq >= need + 0.03 || toCall <= BB && eq > need * 0.7) action(i, "call", 0);
        else action(i, "fold", 0);
    }

    // ================= 画面に送る様子 =================
    @Override
    public CompoundTag view(ServerPlayer p) {
        CompoundTag t = new CompoundTag();
        int me = seatOf(p.getUUID());
        t.putInt("phase", phase);
        t.putInt("street", street);
        t.putInt("dealer", dealer);
        t.putInt("turn", runout > 0 ? -1 : turn);
        t.putInt("timer", timer);
        t.putInt("me", me);
        t.putLong("pot", pot());
        t.putLong("cur", currentBet);
        t.putLong("minRaise", minRaise);
        t.putIntArray("board", java.util.Arrays.copyOf(board, boardN));
        t.putInt("hand", handNo);
        ListTag ls = new ListTag();
        for (int i = 0; i < SEATS; i++) {
            Seat s = seats[i];
            CompoundTag c = new CompoundTag();
            if (s != null) {
                c.putString("name", s.name);
                c.putBoolean("cpu", s.cpu());
                c.putLong("stack", s.stack);
                c.putLong("bet", s.bet);
                c.putLong("contrib", s.contrib);
                c.putLong("won", s.won);
                c.putBoolean("in", s.inHand);
                c.putBoolean("folded", s.folded);
                c.putBoolean("allin", s.allIn);
                c.putString("last", s.last);
                boolean see = i == me || (s.show && s.live());
                c.putIntArray("hole", s.inHand ? (see ? s.hole.clone() : new int[]{-1, -1}) : new int[0]);
                if (s.show && s.live() && s.score >= 0) c.putString("handName", HoldemEval.name(s.score));
                else if (i == me && s.inHand && boardN >= 3) {
                    int[] seven = new int[2 + boardN];
                    seven[0] = s.hole[0];
                    seven[1] = s.hole[1];
                    System.arraycopy(board, 0, seven, 2, boardN);
                    c.putString("handName", HoldemEval.name(HoldemEval.best(seven, seven.length)));
                }
            }
            ls.add(c);
        }
        t.put("seats", ls);
        ListTag lg = new ListTag();
        for (String s : log) lg.add(StringTag.valueOf(s));
        t.put("log", lg);
        return t;
    }

    // ================= なくなるとき =================
    private void refundAll() {
        if (!(level instanceof ServerLevel sl)) return;
        for (int i = 0; i < SEATS; i++) {
            Seat s = seats[i];
            if (s == null || s.cpu()) continue;
            // 勝負の途中なら、この勝負で出した分も返す
            long back = s.stack + (phase == PLAYING ? s.contrib : 0);
            if (back > 0) TableBank.refund(sl.getServer(), s.player, back, "卓がとじた");
            seats[i] = null;
        }
        for (int i = 0; i < SEATS; i++) seats[i] = null;
        phase = WAITING;
    }

    @Override
    public void setRemoved() {
        refundAll();
        super.setRemoved();
    }

    @Override
    public void onChunkUnloaded() {
        refundAll();
        super.onChunkUnloaded();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
    }
}
