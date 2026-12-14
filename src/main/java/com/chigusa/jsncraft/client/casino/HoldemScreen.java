package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.holdem.HoldemTableBlockEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** テキサスホールデムの卓：まんなかに場札、まわりに6つの席。自分はいつも下。 */
public class HoldemScreen extends MiniGameScreen {
    private CompoundTag st;
    private int buyinIndex = 2, lastTurn = -2, lastBoard = 0, lastHand = -1;
    private long raiseTo;
    private String key = "";

    public HoldemScreen(BlockPos pos) {
        super("テキサスホールデム", pos, CasinoGame.HOLDEM, 384, 252);
    }

    @Override
    protected void init() {
        super.init();
        key = "";
        rebuild();
    }

    @Override
    public void tick() {
        super.tick();
        if (ticks % 5 == 0) act("poll");
    }

    @Override
    protected void onData(CompoundTag d) {
        if (!d.contains("seats")) return;
        int turn = d.getInt("turn"), me = d.getInt("me"), boardN = d.getIntArray("board").length, hand = d.getInt("hand");
        if (turn != lastTurn && turn == me && me >= 0) CasinoUi.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.4F);
        if (boardN > lastBoard || hand != lastHand) CasinoUi.sound(SoundEvents.BOOK_PAGE_TURN, 1.3F);
        if (turn != lastTurn && turn == me) {
            long cur = d.getLong("cur"), minR = d.getLong("minRaise");
            raiseTo = Math.max(cur + minR, minR);
        }
        lastTurn = turn;
        lastBoard = boardN;
        lastHand = hand;
        st = d;
        rebuild();
    }

    private CompoundTag seat(int i) {
        ListTag l = st.getList("seats", Tag.TAG_COMPOUND);
        return i >= 0 && i < l.size() ? l.getCompound(i) : new CompoundTag();
    }

    private boolean myTurn() {
        return st != null && st.getInt("me") >= 0 && st.getInt("turn") == st.getInt("me") && st.getInt("phase") == HoldemTableBlockEntity.PLAYING;
    }

    private void send(String op, long to) {
        CompoundTag d = new CompoundTag();
        d.putString("op", op);
        d.putLong("to", to);
        act(d);
    }

    private long maxTo() {
        CompoundTag s = seat(st.getInt("me"));
        return s.getLong("bet") + s.getLong("stack");
    }

    private long minTo() {
        return Math.min(maxTo(), st.getLong("cur") + Math.max(HoldemTableBlockEntity.BB, st.getLong("minRaise")));
    }

    /** 状態に合わせてボタンを並べなおす */
    private void rebuild() {
        if (st == null || width == 0) return;
        int me = st.getInt("me");
        boolean turn = myTurn();
        String k = me + "|" + turn + "|" + st.getInt("phase") + "|" + (turn ? st.getLong("cur") + ":" + seat(me).getLong("bet") : "");
        if (k.equals(key)) return;
        key = k;
        clearWidgets();
        int y = top + h - 24, x = left + 10;
        if (me < 0) {
            addRenderableWidget(Button.builder(buyinLabel(), b -> {
                buyinIndex = (buyinIndex + 1) % HoldemTableBlockEntity.BUYINS.length;
                b.setMessage(buyinLabel());
            }).bounds(x, y, 100, 18).build());
            addRenderableWidget(Button.builder(Component.literal("§l座る"), b -> {
                CompoundTag d = new CompoundTag();
                d.putString("op", "sit");
                d.putInt("buyin", HoldemTableBlockEntity.BUYINS[buyinIndex]);
                act(d);
            }).bounds(x + 104, y, 60, 18).build());
            return;
        }
        if (turn) {
            long toCall = st.getLong("cur") - seat(me).getLong("bet");
            addRenderableWidget(Button.builder(Component.literal("§cフォールド"), b -> send("fold", 0)).bounds(x, y, 62, 18).build());
            addRenderableWidget(Button.builder(Component.literal(toCall <= 0 ? "チェック" : "コール §e" + Math.min(toCall, seat(me).getLong("stack"))),
                    b -> send(toCall <= 0 ? "check" : "call", 0)).bounds(x + 66, y, 78, 18).build());
            if (maxTo() > st.getLong("cur")) {
                addRenderableWidget(Button.builder(Component.literal("−"), b -> step(-1)).bounds(x + 152, y, 16, 18).build());
                addRenderableWidget(Button.builder(Component.literal("レイズ"), b -> send("raise", clampRaise())).bounds(x + 170, y, 86, 18).build());
                addRenderableWidget(Button.builder(Component.literal("+"), b -> step(1)).bounds(x + 258, y, 16, 18).build());
                addRenderableWidget(Button.builder(Component.literal("§6オールイン"), b -> send("allin", 0)).bounds(x + 280, y, 84, 18).build());
            }
            return;
        }
        addRenderableWidget(Button.builder(Component.literal("立つ"), b -> act("stand")).bounds(x, y, 50, 18).build());
        if (st.getInt("phase") != HoldemTableBlockEntity.PLAYING) {
            addRenderableWidget(Button.builder(Component.literal("CPUを入れる"), b -> act("cpu_add")).bounds(x + 54, y, 78, 18).build());
            addRenderableWidget(Button.builder(Component.literal("CPUを外す"), b -> act("cpu_remove")).bounds(x + 136, y, 72, 18).build());
        }
    }

    private Component buyinLabel() {
        return Component.literal("持ちこみ §e" + HoldemTableBlockEntity.BUYINS[buyinIndex] + "枚");
    }

    private long clampRaise() {
        return Math.max(minTo(), Math.min(maxTo(), raiseTo));
    }

    private void step(int dir) {
        long pot = st.getLong("pot");
        long unit = Math.max(HoldemTableBlockEntity.BB, (pot / 4) / 5 * 5);
        raiseTo = clampRaise() + dir * unit;
        raiseTo = clampRaise();
    }

    // ---------------- 描く ----------------
    private static final double[] ANG = {90, 145, 215, 270, 325, 35};

    private void ellipse(GuiGraphics g, double cx, double cy, double rx, double ry, int color) {
        int n = 40;
        double[] xs = new double[n], ys = new double[n];
        for (int i = 0; i < n; i++) {
            double a = i * 2 * Math.PI / n;
            xs[i] = cx + Math.cos(a) * rx;
            ys[i] = cy + Math.sin(a) * ry;
        }
        polygon(g, xs, ys, color);
    }

    /** 小さなカード（c = 0〜51、-1 は裏） */
    private void small(GuiGraphics g, int x, int y, int c, int cw, int ch) {
        g.fill(x - 1, y - 1, x + cw + 1, y + ch + 1, 0xFF202020);
        if (c < 0) {
            g.fill(x, y, x + cw, y + ch, 0xFF8A1A1A);
            g.fill(x + 2, y + 2, x + cw - 2, y + ch - 2, 0xFFA02828);
            return;
        }
        g.fill(x, y, x + cw, y + ch, 0xFFF8F4EA);
        int r = c / 4 + 2, s = c % 4;
        String rs = r == 14 ? "A" : r == 13 ? "K" : r == 12 ? "Q" : r == 11 ? "J" : String.valueOf(r);
        int col = s == 1 || s == 2 ? 0xFFC01818 : 0xFF101010;
        String sym = new String[]{"♠", "♥", "♦", "♣"}[s];
        if (ch >= 30) {
            g.pose().pushPose();
            g.pose().translate(x + cw / 2F, y + 4, 0);
            g.pose().scale(1.6F, 1.6F, 1);
            g.drawString(font, rs, -font.width(rs) / 2, 0, col, false);
            g.pose().popPose();
            g.drawString(font, sym, x + cw / 2 - font.width(sym) / 2, y + ch - 12, col, false);
        } else {
            g.drawString(font, rs, x + cw / 2 - font.width(rs) / 2, y + 2, col, false);
            g.drawString(font, sym, x + cw / 2 - font.width(sym) / 2, y + ch - 9, col, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
        CasinoUi.panel(g, left, top, w, h);
        g.drawCenteredString(font, "§6§l♠ テキサスホールデム ♥ §7ブラインド " + HoldemTableBlockEntity.SB + "/" + HoldemTableBlockEntity.BB, left + w / 2, top + 8, 0xFFFFFF);
        int cx = left + w / 2, cy = top + 104;
        ellipse(g, cx, cy, 168, 72, 0xFF3A1A0A);
        ellipse(g, cx, cy, 162, 67, 0xFF5A2A10);
        ellipse(g, cx, cy, 154, 61, 0xFF0F6A40);
        if (st == null) {
            g.drawCenteredString(font, "§7読みこみ中…", cx, cy, 0xFFFFFF);
            super.render(g, mx, my, pt);
            return;
        }
        int me = st.getInt("me"), turn = st.getInt("turn"), phase = st.getInt("phase"), dealer = st.getInt("dealer");
        // 場札とポット
        int[] board = st.getIntArray("board");
        for (int i = 0; i < 5; i++) {
            int x = cx - 62 + i * 25;
            if (i < board.length) small(g, x, cy - 18, board[i], 22, 32);
            else g.fill(x, cy - 18, x + 22, cy + 14, 0x30000000);
        }
        long pot = st.getLong("pot");
        if (pot > 0) g.drawCenteredString(font, "§eポット " + CasinoUi.fmt(pot), cx, cy - 32, 0xFFFFFF);
        if (phase == HoldemTableBlockEntity.PLAYING && st.getInt("street") >= 0)
            g.drawCenteredString(font, "§7" + HoldemTableBlockEntity.STREETS[Math.min(3, st.getInt("street"))], cx, cy + 20, 0xFFFFFF);
        if (phase == HoldemTableBlockEntity.WAITING)
            g.drawCenteredString(font, "§7" + (st.getInt("timer") > 0 && st.getInt("timer") < 60 ? "まもなく配ります…" : "2人以上そろうと始まります"), cx, cy + 20, 0xFFFFFF);
        // 席
        for (int i = 0; i < HoldemTableBlockEntity.SEATS; i++) {
            int d = me >= 0 ? (i - me + 6) % 6 : i;
            double a = Math.toRadians(ANG[d]);
            int sx = (int) (cx + Math.cos(a) * 150), sy = (int) (cy + Math.sin(a) * 74);
            CompoundTag s = seat(i);
            boolean empty = !s.contains("name");
            int bw = 76, bh = 26, bx = sx - bw / 2, by = sy - bh / 2;
            if (empty) {
                g.fill(bx, by, bx + bw, by + bh, 0x60000000);
                g.drawCenteredString(font, "§8空き席", sx, sy - 4, 0xFFFFFF);
                continue;
            }
            boolean folded = s.getBoolean("folded"), isTurn = i == turn;
            g.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, isTurn ? 0xFFF0C030 : i == me ? 0xFF60A0F0 : 0xFF202020);
            g.fill(bx, by, bx + bw, by + bh, folded ? 0xE0303030 : 0xE0101010);
            String name = s.getString("name");
            if (font.width(name) > bw - 6) name = font.plainSubstrByWidth(name, bw - 10) + "…";
            g.drawString(font, (folded ? "§8" : i == me ? "§b" : "§f") + name, bx + 3, by + 3, 0xFFFFFF);
            g.drawString(font, "§e" + CasinoUi.fmt(s.getLong("stack")), bx + 3, by + 14, 0xFFFFFF);
            if (isTurn && phase == HoldemTableBlockEntity.PLAYING) {
                int t = st.getInt("timer");
                g.fill(bx, by + bh - 2, bx + (int) (bw * Math.min(1, t / (double) HoldemTableBlockEntity.ACT_TICKS)), by + bh, 0xFFF0C030);
            }
            if (i == dealer && phase != HoldemTableBlockEntity.WAITING) {
                circle(g, bx + bw - 7, by + 7, 5, 0xFFF8F8F8);
                g.drawCenteredString(font, "§0D", bx + bw - 7, by + 3, 0xFFFFFF);
            }
            // 手札
            int[] hole = s.getIntArray("hole");
            if (hole.length == 2 && !folded) {
                boolean big = i == me;
                int cw = big ? 20 : 13, ch = big ? 28 : 18;
                int hx = d == 0 ? bx + bw + 4 : (d <= 2 ? bx + bw + 3 : bx - 2 * cw - 6), hy = d == 0 ? by - 2 : by + 4;
                small(g, hx, hy, hole[0], cw, ch);
                small(g, hx + cw + 2, hy, hole[1], cw, ch);
            }
            // 動きとかけ
            String last = s.getString("last");
            long bet = s.getLong("bet");
            int tx = (int) (sx + (cx - sx) * 0.38), ty = (int) (sy + (cy - sy) * 0.42);
            if (phase == HoldemTableBlockEntity.SETTLE && s.getLong("won") > 0) {
                g.drawCenteredString(font, "§a§l+" + CasinoUi.fmt(s.getLong("won")), tx, ty - 4, 0xFFFFFF);
                if (s.contains("handName")) g.drawCenteredString(font, "§f" + s.getString("handName"), tx, ty + 6, 0xFFFFFF);
            } else {
                if (bet > 0) {
                    circle(g, tx - font.width(String.valueOf(bet)) / 2.0 - 6, ty, 4, 0xFFD83030);
                    g.drawCenteredString(font, "§f" + bet, tx + 2, ty - 4, 0xFFFFFF);
                }
                if (!last.isEmpty()) g.drawCenteredString(font, "§7" + last, sx, by - 10 + (d == 0 ? 0 : d == 3 ? bh + 12 : 0), 0xFFFFFF);
                if (phase == HoldemTableBlockEntity.SETTLE && s.contains("handName") && s.getIntArray("hole").length == 2 && !folded)
                    g.drawCenteredString(font, "§7" + s.getString("handName"), tx, ty + 6, 0xFFFFFF);
            }
        }
        // 自分の役と、流れ（最新の2行）
        java.util.List<String> lines = new java.util.ArrayList<>();
        if (me >= 0 && seat(me).contains("handName") && phase == HoldemTableBlockEntity.PLAYING) lines.add("§bあなたの役：§f" + seat(me).getString("handName"));
        ListTag log = st.getList("log", Tag.TAG_STRING);
        for (int k = Math.max(0, log.size() - (2 - lines.size())); k < log.size(); k++) lines.add("§7" + log.getString(k));
        for (int k = 0; k < lines.size(); k++) g.drawString(font, lines.get(k), left + 10, top + 198 + k * 11, 0xFFFFFF);
        g.drawString(font, "チップ：§e" + CasinoUi.fmt(CasinoClient.chips), left + w - 100, top + 198, 0xFFFFFF);
        super.render(g, mx, my, pt);
        if (myTurn() && maxTo() > st.getLong("cur")) {
            // レイズの額はボタンの上に
            for (var c : children()) if (c instanceof Button b && b.getMessage().getString().startsWith("レイズ"))
                b.setMessage(Component.literal("レイズ §e" + clampRaise()));
        }
    }
}
