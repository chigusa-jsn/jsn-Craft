package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.mahjong.MahjongTableBlockEntity;
import com.chigusa.jsncraft.casino.mahjong.MjRules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * 麻雀卓：自分はいつも下。手牌をクリックで捨てる。
 * 雀魂のように、まん中の箱のまわりに4人の河（6枚ずつ）を、それぞれの人の向きで並べる。
 * 名前は、スキンの顔の下に。
 */
public class MahjongScreen extends MiniGameScreen {
    private static final int TW = 18, TH = 25, SW = 11, SH = 15;
    private CompoundTag st;
    private int feeIndex = 0, lastTurn = -2, hover = -1;
    private boolean riichiMode;
    private String key = "";

    public MahjongScreen(BlockPos pos) {
        super("麻雀", pos, CasinoGame.MAHJONG, 420, 272);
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
        int turn = d.getInt("turn"), me = d.getInt("me");
        if (turn != lastTurn && turn == me && me >= 0 && d.getInt("sub") == MahjongTableBlockEntity.DISCARD)
            CasinoUi.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.5F);
        if (d.contains("options") && (st == null || !st.contains("options"))) CasinoUi.sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.2F);
        if (turn != lastTurn) riichiMode = false;
        lastTurn = turn;
        st = d;
        rebuild();
    }

    private CompoundTag seat(int i) {
        ListTag l = st.getList("seats", Tag.TAG_COMPOUND);
        return i >= 0 && i < l.size() ? l.getCompound(i) : new CompoundTag();
    }

    private boolean myDiscardTurn() {
        return st != null && st.getInt("me") >= 0 && st.getInt("phase") == MahjongTableBlockEntity.PLAYING
                && st.getInt("sub") == MahjongTableBlockEntity.DISCARD && st.getInt("turn") == st.getInt("me");
    }

    private void op(String op, int v) {
        CompoundTag d = new CompoundTag();
        d.putString("op", op);
        d.putInt("tile", v);
        d.putInt("start", v);
        act(d);
    }

    private void rebuild() {
        if (st == null || width == 0) return;
        int me = st.getInt("me"), phase = st.getInt("phase");
        boolean turn = myDiscardTurn();
        String k = me + "|" + phase + "|" + turn + "|" + st.getBoolean("canTsumo") + "|" + st.getIntArray("riichiTiles").length + "|"
                + java.util.Arrays.toString(st.getIntArray("kanTiles")) + "|" + st.getInt("options") + "|" + riichiMode;
        if (k.equals(key)) return;
        key = k;
        clearWidgets();
        int y = top + h - 24, x = left + 10;
        if (phase == MahjongTableBlockEntity.WAITING || phase == MahjongTableBlockEntity.GAME_END) {
            if (me < 0) {
                addRenderableWidget(Button.builder(Component.literal("§l座る"), b -> act("sit")).bounds(x, y, 60, 18).build());
            } else {
                addRenderableWidget(Button.builder(Component.literal("立つ"), b -> act("stand")).bounds(x, y, 44, 18).build());
                addRenderableWidget(Button.builder(feeLabel(), b -> {
                    feeIndex = (feeIndex + 1) % MahjongTableBlockEntity.FEES.length;
                    b.setMessage(feeLabel());
                }).bounds(x + 48, y, 100, 18).build());
                addRenderableWidget(Button.builder(Component.literal("§l開始！"), b -> {
                    CompoundTag d = new CompoundTag();
                    d.putString("op", "start");
                    d.putInt("fee", MahjongTableBlockEntity.FEES[feeIndex]);
                    act(d);
                }).bounds(x + 152, y, 60, 18).build());
            }
            return;
        }
        if (me < 0) return;
        if (turn) {
            int bx = left + w - 10;
            if (st.getBoolean("canTsumo")) {
                bx -= 64;
                addRenderableWidget(Button.builder(Component.literal("§6§lツモ！"), b -> op("tsumo", 0)).bounds(bx, y, 60, 18).build());
            }
            if (st.getIntArray("riichiTiles").length > 0) {
                bx -= 64;
                addRenderableWidget(Button.builder(Component.literal(riichiMode ? "§cやめる" : "§e§lリーチ"), b -> {
                    riichiMode = !riichiMode;
                    key = "";
                    rebuild();
                }).bounds(bx, y, 60, 18).build());
            }
            for (int kk : st.getIntArray("kanTiles")) {
                bx -= 74;
                addRenderableWidget(Button.builder(Component.literal("カン " + MjRules.name(kk)), b -> op("kan", kk)).bounds(bx, y, 70, 18).build());
            }
        }
        int o = st.getInt("options");
        if (o != 0) {
            int bx = left + w - 10;
            bx -= 54;
            addRenderableWidget(Button.builder(Component.literal("パス"), b -> op("pass", 0)).bounds(bx, y, 50, 18).build());
            for (int s : st.getIntArray("chiStarts")) {
                bx -= 84;
                addRenderableWidget(Button.builder(Component.literal("チー " + MjRules.name(s) + "〜"), b -> op("chi", s)).bounds(bx, y, 80, 18).build());
            }
            if ((o & MahjongTableBlockEntity.KAN) != 0) {
                bx -= 54;
                addRenderableWidget(Button.builder(Component.literal("§bカン"), b -> op("minkan", 0)).bounds(bx, y, 50, 18).build());
            }
            if ((o & MahjongTableBlockEntity.PON) != 0) {
                bx -= 54;
                addRenderableWidget(Button.builder(Component.literal("§aポン"), b -> op("pon", 0)).bounds(bx, y, 50, 18).build());
            }
            if ((o & MahjongTableBlockEntity.RON) != 0) {
                bx -= 64;
                addRenderableWidget(Button.builder(Component.literal("§c§lロン！"), b -> op("ron", 0)).bounds(bx, y, 60, 18).build());
            }
        }
    }

    private Component feeLabel() {
        return Component.literal("参加費 §e" + MahjongTableBlockEntity.FEES[feeIndex] + "枚");
    }

    // ---------------- 牌を描く ----------------
    private void tile(GuiGraphics g, int x, int y, int w, int h, int k, int tint) {
        g.fill(x, y, x + w, y + h, 0xFF2A2A2A);
        g.fill(x, y, x + w - 1, y + h - 1, tint != 0 ? tint : 0xFFF6F0E0);
        if (k < 0) {
            g.fill(x, y, x + w - 1, y + h - 1, 0xFFD8902A);
            g.fill(x + 1, y + 1, x + w - 2, y + h - 2, 0xFFE8A83A);
            return;
        }
        float sc = w >= 16 ? 1F : 0.62F;
        String top, bot = "";
        int col;
        if (k >= 27) {
            top = MjRules.HONOR[k - 27];
            col = k == MjRules.HATSU ? 0xFF1A8A2A : k == MjRules.CHUN ? 0xFFC81818 : k == MjRules.HAKU ? 0xFF5A7AC0 : 0xFF202020;
            if (k == MjRules.HAKU) {
                int m = Math.max(2, w / 5);
                g.fill(x + m, y + m, x + w - 1 - m, y + h - 1 - m, 0xFF5A7AC0);
                g.fill(x + m + 1, y + m + 1, x + w - 2 - m, y + h - 2 - m, 0xFFF6F0E0);
                return;
            }
        } else {
            top = String.valueOf(k % 9 + 1);
            bot = new String[]{"萬", "筒", "索"}[k / 9];
            col = k < 9 ? 0xFFC81818 : k < 18 ? 0xFF2050B0 : 0xFF1A8A2A;
        }
        g.pose().pushPose();
        g.pose().translate(x + (w - 1) / 2F, y + (bot.isEmpty() ? (h - 1) / 2F - 4 * sc : 1.5F * sc + (h >= 20 ? 1 : 0)), 0);
        g.pose().scale(sc, sc, 1);
        g.drawString(font, top, -font.width(top) / 2, 0, k < 27 && k < 9 ? 0xFF101010 : col, false);
        if (!bot.isEmpty()) g.drawString(font, bot, -font.width(bot) / 2, h >= 20 ? 11 : 10, col, false);
        g.pose().popPose();
    }

    /** 自分の手牌の位置（i 番目、drawn は少しあける） */
    private int handX(int i, int n, boolean hasDrawn) {
        int total = n * TW + (hasDrawn ? TW + 6 : 0);
        return left + (w - total) / 2 + i * TW + (hasDrawn && i == n ? 6 : 0);
    }

    private int handY() {
        return top + h - 58;
    }

    /** 自分の手牌のどれを指しているか（n なら ツモった牌） */
    private int tileAt(double mx, double my) {
        if (st == null) return -1;
        CompoundTag s = seat(st.getInt("me"));
        int[] hand = s.getIntArray("hand");
        boolean hasDrawn = s.getInt("drawn") >= 0 && s.contains("drawn");
        int n = hand.length;
        for (int i = 0; i < n + (hasDrawn ? 1 : 0); i++) {
            int x = handX(i, n, hasDrawn), y = handY();
            if (mx >= x && mx < x + TW - 1 && my >= y - 4 && my < y + TH) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (myDiscardTurn()) {
            int i = tileAt(mx, my);
            if (i >= 0) {
                CompoundTag s = seat(st.getInt("me"));
                int[] hand = s.getIntArray("hand");
                int k = i < hand.length ? hand[i] : s.getInt("drawn");
                if (st.getBoolean("locked") && i < hand.length) return true;   // リーチ中はツモ切りだけ
                boolean rii = riichiMode;
                if (rii) {
                    boolean ok = false;
                    for (int t : st.getIntArray("riichiTiles")) ok |= t == k;
                    if (!ok) return true;
                }
                CompoundTag d = new CompoundTag();
                d.putString("op", "discard");
                d.putInt("tile", k);
                d.putBoolean("riichi", rii);
                act(d);
                riichiMode = false;
                CasinoUi.sound(SoundEvents.BAMBOO_WOOD_HIT, 1.4F);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    // ---------------- 本体 ----------------
    /** まん中の箱の半分の大きさ */
    private static final int BOX = 38;

    /** 牌を、まん中を軸に回して描く（rot：0=そのまま 1=右の人 2=向かいの人 3=左の人）。x, y は回したあとの左上 */
    private void tileRot(GuiGraphics g, int x, int y, int k, int tint, int rot) {
        boolean side = rot % 2 == 1;
        int fw = side ? SH : SW, fh = side ? SW : SH;
        g.pose().pushPose();
        g.pose().translate(x + fw / 2F, y + fh / 2F, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-90 * rot));
        g.pose().translate(-SW / 2F, -SH / 2F, 0);
        tile(g, 0, 0, SW, SH, k, tint);
        g.pose().popPose();
    }

    /** 河（捨て牌）を描く。dir：0=下（自分） 1=右 2=上 3=左。6枚ずつ、その人から見て左から右へ、手前から奥へ */
    private void river(GuiGraphics g, CompoundTag s, int dir, int cx, int cy, boolean lastIsHot) {
        int[] rv = s.getIntArray("river"), rf = s.getIntArray("rflags");
        int half = 3 * SW;
        for (int q = 0; q < rv.length; q++) {
            int c = q % 6, row = q / 6;
            int x, y;
            switch (dir) {
                case 0 -> { x = cx - half + c * SW; y = cy + BOX + 2 + row * SH; }
                case 1 -> { x = cx + BOX + 2 + row * SH; y = cy + half - (c + 1) * SW; }
                case 2 -> { x = cx + half - (c + 1) * SW; y = cy - BOX - 2 - (row + 1) * SH; }
                default -> { x = cx - BOX - 2 - (row + 1) * SH; y = cy - half + c * SW; }
            }
            int tint = (rf[q] & 2) != 0 ? 0xFFC8C0B0 : (rf[q] & 1) != 0 ? 0xFFF0D890 : 0;
            if (lastIsHot && q == rv.length - 1) tint = 0xFFFFE070;
            tileRot(g, x, y, rv[q], tint, dir);
        }
    }

    /** その人の顔（スキン）。CPU はかんたんな顔 */
    private void face(GuiGraphics g, CompoundTag s, int x, int y, int size) {
        g.fill(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF101010);
        var conn = net.minecraft.client.Minecraft.getInstance().getConnection();
        var info = s.getBoolean("cpu") || conn == null ? null : conn.getPlayerInfo(s.getString("name"));
        if (info != null) {
            net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, info.getSkin(), x, y, size);
            return;
        }
        g.fill(x, y, x + size, y + size, s.getBoolean("cpu") ? 0xFF5A6A80 : 0xFF6A5A4A);
        int e = size / 4;
        g.fill(x + e, y + e + 1, x + e * 2 - 1, y + e * 2, 0xFFE0F0FF);
        g.fill(x + e * 2 + 1, y + e + 1, x + e * 3, y + e * 2, 0xFFE0F0FF);
        g.fill(x + e, y + e * 3 - 1, x + e * 3, y + e * 3, 0xFF202020);
    }

    /** 1人ぶんの札：顔、その下に名前と点数 */
    private void plate(GuiGraphics g, CompoundTag s, int i, int x, int y, boolean me, int turn, int dealer, int phase) {
        int fw = 64;
        boolean playing = phase != MahjongTableBlockEntity.WAITING;
        if (i == turn && playing) g.fill(x - 2, y - 2, x + fw + 2, y + 52, ticks / 6 % 2 == 0 ? 0x80F0D040 : 0x40F0D040);
        face(g, s, x + (fw - 24) / 2, y, 24);
        if (i == dealer && playing) {
            g.fill(x + fw - 14, y, x + fw, y + 11, 0xFFC03030);
            g.drawString(font, "親", x + fw - 13, y + 2, 0xFFFFFF, false);
        }
        if (playing) {
            g.fill(x, y, x + 12, y + 11, 0xFF203020);
            g.drawString(font, MjRules.HONOR[s.getInt("wind") - 27], x + 2, y + 2, 0xFFFFFF, false);
        }
        String name = font.plainSubstrByWidth(s.getString("name"), fw + 20);
        g.drawCenteredString(font, (me ? "§b" : "§f") + name, x + fw / 2, y + 27, 0xFFFFFF);
        g.drawCenteredString(font, "§e" + s.getInt("points"), x + fw / 2, y + 37, 0xFFFFFF);
        if (s.getBoolean("riichi")) {
            g.fill(x + fw / 2 - 16, y + 48, x + fw / 2 + 16, y + 51, 0xFFF0F0F0);
            g.fill(x + fw / 2 - 1, y + 48, x + fw / 2 + 1, y + 51, 0xFFC02020);
        }
    }

    private void melds(GuiGraphics g, int[] md, int x, int y) {
        int px = x;
        for (int q = 0; q + 1 < md.length; q += 2) {
            int type = md[q], kind = md[q + 1];
            int[] tiles = type == 0 ? new int[]{kind, kind + 1, kind + 2} : type >= 2 ? new int[]{kind, kind, kind, kind} : new int[]{kind, kind, kind};
            for (int k = 0; k < tiles.length; k++) {
                boolean back = type == 3 && (k == 0 || k == 3);
                tile(g, px, y, SW, SH, back ? -1 : tiles[k], 0);
                px += SW;
            }
            px += 3;
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
        CasinoUi.panel(g, left, top, w, h);
        if (st == null) {
            g.drawCenteredString(font, "§7読みこみ中…", left + w / 2, top + h / 2, 0xFFFFFF);
            super.render(g, mx, my, pt);
            return;
        }
        int me = st.getInt("me"), phase = st.getInt("phase"), turn = st.getInt("turn"), dealer = st.getInt("dealer");
        int cx = left + w / 2, cy = top + 110;
        // まんなかの箱
        g.fill(cx - BOX, cy - BOX, cx + BOX, cy + BOX, 0xFF0A3622);
        g.renderOutline(cx - BOX, cy - BOX, BOX * 2, BOX * 2, 0xFFE6B836);
        if (phase != MahjongTableBlockEntity.WAITING) {
            g.drawCenteredString(font, "§f東" + (Math.min(3, st.getInt("kyoku")) + 1) + "局", cx, cy - 32, 0xFFFFFF);
            g.drawCenteredString(font, "§7" + st.getInt("honba") + "本場 のこり§f" + st.getInt("left"), cx, cy - 21, 0xFFFFFF);
            int[] dora = st.getIntArray("dora");
            g.drawCenteredString(font, "§7ドラ", cx, cy - 8, 0xFFFFFF);
            int dx = cx - dora.length * SW / 2;
            for (int q = 0; q < dora.length; q++) tile(g, dx + q * SW, cy + 3, SW, SH, dora[q], 0);
            if (st.getInt("sticks") > 0) g.drawCenteredString(font, "§fリーチ棒×" + st.getInt("sticks"), cx, cy + 22, 0xFFFFFF);
        } else g.drawCenteredString(font, "§7座って「開始！」", cx, cy - 4, 0xFFFFFF);
        // 4人
        for (int i = 0; i < MahjongTableBlockEntity.SEATS; i++) {
            int dir = me >= 0 ? (i - me + 4) % 4 : i;
            CompoundTag s = seat(i);
            int[] pp = platePos(dir, cx, cy);
            if (!s.contains("name")) {
                g.drawCenteredString(font, "§8空き席", pp[0] + 32, pp[1] + 20, 0xFFFFFF);
                continue;
            }
            boolean hot = st.getInt("sub") == MahjongTableBlockEntity.CALLS && st.getInt("lastFrom") == i;
            river(g, s, dir, cx, cy, hot);
            plate(g, s, i, pp[0], pp[1], i == me, turn, dealer, phase);
            int[] md = s.getIntArray("melds");
            if (md.length > 0 && dir != 0) {
                int mw = meldWidth(md);
                switch (dir) {
                    case 1 -> melds(g, md, left + w - 8 - mw, pp[1] - 20);
                    case 2 -> melds(g, md, cx - 44 - mw, top + 10);
                    default -> melds(g, md, left + 8, pp[1] - 20);
                }
            }
        }
        String chips = "チップ：§e" + CasinoUi.fmt(CasinoClient.chips);
        g.drawString(font, chips, left + w - 8 - font.width(chips), top + 6, 0xFFFFFF);
        // 自分の手牌
        if (me >= 0 && phase != MahjongTableBlockEntity.WAITING) {
            CompoundTag s = seat(me);
            int[] hand = s.getIntArray("hand");
            int drawn = s.contains("drawn") ? s.getInt("drawn") : -1;
            boolean hasDrawn = drawn >= 0;
            int hv = myDiscardTurn() ? tileAt(mx, my) : -1;
            int[] riichiTiles = st.getIntArray("riichiTiles");
            for (int i = 0; i < hand.length + (hasDrawn ? 1 : 0); i++) {
                int k = i < hand.length ? hand[i] : drawn;
                int x = handX(i, hand.length, hasDrawn), y = handY() - (i == hv ? 4 : 0);
                int tint = 0;
                if (riichiMode) {
                    boolean ok = false;
                    for (int t : riichiTiles) ok |= t == k;
                    tint = ok ? 0xFFFFF0A0 : 0xFFB0A890;
                }
                if (st.getBoolean("locked") && i < hand.length) tint = 0xFFC8C0B0;
                tile(g, x, y, TW, TH, k, tint);
            }
            int[] md = s.getIntArray("melds");
            if (md.length > 0) melds(g, md, handX(hand.length, hand.length, hasDrawn) + (hasDrawn ? TW + 8 : 6), handY() + TH - SH);
            if (myDiscardTurn()) {
                int t = st.getInt("timer");
                String hint = riichiMode ? "§eリーチする牌をえらんでね" : "§f捨てる牌をクリック §7(" + (t / 20) + "秒)";
                g.drawString(font, hint, left + w - 8 - font.width(hint), handY() - 13, 0xFFFFFF);
            } else if (st.contains("options")) {
                String hint = "§e" + MjRules.name(st.getInt("lastDiscard")) + " が出た！ §7(" + st.getInt("timer") / 20 + "秒)";
                g.drawString(font, hint, left + w - 8 - font.width(hint), handY() - 13, 0xFFFFFF);
            }
        }
        // 結果
        if (st.contains("result") && (phase == MahjongTableBlockEntity.HAND_END || phase == MahjongTableBlockEntity.GAME_END)) result(g, st.getCompound("result"), me);
        super.render(g, mx, my, pt);
    }

    /** 札（顔と名前）の左上。自分は左下、ほかの人はそれぞれの河の外がわ */
    private int[] platePos(int dir, int cx, int cy) {
        return switch (dir) {
            case 0 -> new int[]{left + 8, top + h - 112};
            case 1 -> new int[]{left + w - 76, cy - 30};
            case 2 -> new int[]{cx + 44, top + 8};
            default -> new int[]{left + 12, cy - 30};
        };
    }

    private static int meldWidth(int[] md) {
        int wsum = 0;
        for (int q = 0; q + 1 < md.length; q += 2) wsum += (md[q] >= 2 ? 4 : 3) * SW + 3;
        return wsum;
    }

    private void result(GuiGraphics g, CompoundTag r, int me) {
        int x = left + 30, y = top + 30, ww = 300, hh = 160;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.fill(x - 1, y - 1, x + ww + 1, y + hh + 1, 0xFFE6B836);
        g.fill(x, y, x + ww, y + hh, 0xF0101010);
        String type = r.getString("type");
        if (type.equals("end")) {
            g.drawCenteredString(font, "§6§l終局", x + ww / 2, y + 8, 0xFFFFFF);
            int[] rank = r.getIntArray("rank"), chips = r.getIntArray("chips");
            for (int place = 0; place < 4; place++)
                for (int i = 0; i < 4; i++) if (rank.length == 4 && rank[i] == place) {
                    CompoundTag s = seat(i);
                    int yy = y + 30 + place * 20;
                    g.drawString(font, (place == 0 ? "§e§l" : "§f") + (place + 1) + "位", x + 20, yy, 0xFFFFFF);
                    g.drawString(font, (i == me ? "§b" : "§f") + s.getString("name"), x + 56, yy, 0xFFFFFF);
                    g.drawString(font, "§f" + s.getInt("points") + "点", x + 170, yy, 0xFFFFFF);
                    if (chips[i] > 0) g.drawString(font, "§aチップ " + chips[i], x + 222, yy, 0xFFFFFF);
                }
            g.pose().popPose();
            return;
        }
        int[] delta = r.getIntArray("delta");
        if (type.equals("draw")) {
            g.drawCenteredString(font, "§b§l流局", x + ww / 2, y + 8, 0xFFFFFF);
            int[] tp = r.getIntArray("tenpai");
            for (int i = 0; i < 4 && tp.length == 4; i++) {
                int yy = y + 30 + i * 14;
                g.drawString(font, "§f" + seat(i).getString("name") + "  " + (tp[i] == 1 ? "§aテンパイ" : "§7ノーテン"), x + 20, yy, 0xFFFFFF);
                g.drawString(font, (delta[i] > 0 ? "§a+" : delta[i] < 0 ? "§c" : "§7±") + delta[i], x + 220, yy, 0xFFFFFF);
            }
        } else {
            int win = r.getInt("winner"), from = r.getInt("from");
            g.drawCenteredString(font, (type.equals("tsumo") ? "§6§lツモ！ " : "§c§lロン！ ") + "§f" + seat(win).getString("name")
                    + (from >= 0 ? " §7← " + seat(from).getString("name") : ""), x + ww / 2, y + 6, 0xFFFFFF);
            int[] hand = r.getIntArray("hand");
            int hx = x + (ww - hand.length * 14) / 2;
            for (int q = 0; q < hand.length; q++) tile(g, hx + q * 14, y + 20, 14, 19, hand[q], hand[q] == r.getInt("win") ? 0xFFFFF0A0 : 0);
            ListTag yl = r.getList("yaku", Tag.TAG_STRING);
            for (int q = 0; q < yl.size(); q++) g.drawString(font, "§f" + yl.getString(q), x + 16 + (q / 6) * 120, y + 46 + (q % 6) * 11, 0xFFFFFF);
            g.drawString(font, "§e§l" + r.getString("label"), x + 200, y + 50, 0xFFFFFF);
            for (int i = 0; i < 4; i++) {
                if (delta.length < 4 || delta[i] == 0) continue;
                g.drawString(font, seat(i).getString("name") + " " + (delta[i] > 0 ? "§a+" : "§c") + delta[i], x + 200, y + 66 + i * 11, 0xFFFFFF);
            }
        }
        g.pose().popPose();
    }
}
