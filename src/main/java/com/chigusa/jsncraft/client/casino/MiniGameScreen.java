package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.game.GamePayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** 新しいカジノのゲーム画面の土台：サーバーへの操作の送信と、届いた様子の受け取り */
public abstract class MiniGameScreen extends Screen {
    protected final BlockPos pos;
    protected final CasinoGame game;
    protected int left, top, ticks;
    protected final int w, h;

    protected MiniGameScreen(String title, BlockPos pos, CasinoGame game, int w, int h) {
        super(Component.literal(title));
        this.pos = pos;
        this.game = game;
        this.w = w;
        this.h = h;
    }

    public static void onState(GamePayloads.State s) {
        if (s.data().contains("chips")) CasinoClient.chips = s.data().getLong("chips");
        if (s.game() == CasinoGame.NPC_SHOP.ordinal() && s.data().getBoolean("open") && !(Minecraft.getInstance().screen instanceof ShopNpcScreen))
            Minecraft.getInstance().setScreen(new ShopNpcScreen(s.data().getInt("eid")));
        if (Minecraft.getInstance().screen instanceof MiniGameScreen m && m.game.ordinal() == s.game()) m.onData(s.data());
    }

    protected abstract void onData(CompoundTag d);

    protected void act(CompoundTag d) {
        PacketDistributor.sendToServer(new GamePayloads.Act(pos, game.ordinal(), d));
    }

    protected void act(String op) {
        CompoundTag d = new CompoundTag();
        d.putString("op", op);
        act(d);
    }

    @Override
    protected void init() {
        left = (width - w) / 2;
        top = (height - h) / 2;
    }

    @Override
    public void tick() {
        ticks++;
    }

    // ---------------- 描く道具 ----------------
    /** 凸多角形をぬる（xs, ys は時計回りでも反時計回りでもよい） */
    protected static void polygon(GuiGraphics g, double[] xs, double[] ys, int color) {
        double minY = 1e9, maxY = -1e9;
        for (double y : ys) {
            minY = Math.min(minY, y);
            maxY = Math.max(maxY, y);
        }
        int n = xs.length;
        for (int y = (int) Math.floor(minY); y <= (int) Math.ceil(maxY); y++) {
            double cy = y + 0.5, lo = 1e9, hi = -1e9;
            for (int i = 0; i < n; i++) {
                double x0 = xs[i], y0 = ys[i], x1 = xs[(i + 1) % n], y1 = ys[(i + 1) % n];
                if ((cy < y0) == (cy < y1)) continue;
                double x = x0 + (cy - y0) / (y1 - y0) * (x1 - x0);
                lo = Math.min(lo, x);
                hi = Math.max(hi, x);
            }
            if (hi > lo) g.fill((int) Math.round(lo), y, (int) Math.round(hi), y + 1, color);
        }
    }

    protected static void regular(GuiGraphics g, double cx, double cy, double r, int sides, double rot, int color) {
        double[] xs = new double[sides], ys = new double[sides];
        for (int i = 0; i < sides; i++) {
            double a = rot + i * 2 * Math.PI / sides;
            xs[i] = cx + Math.cos(a) * r;
            ys[i] = cy + Math.sin(a) * r;
        }
        polygon(g, xs, ys, color);
    }

    protected static void circle(GuiGraphics g, double cx, double cy, double r, int color) {
        regular(g, cx, cy, r, 16, 0, color);
    }

    /** 太い線 */
    protected static void line(GuiGraphics g, double x0, double y0, double x1, double y1, double t, int color) {
        double dx = x1 - x0, dy = y1 - y0, len = Math.max(1e-6, Math.sqrt(dx * dx + dy * dy));
        double nx = -dy / len * t / 2, ny = dx / len * t / 2;
        polygon(g, new double[]{x0 + nx, x1 + nx, x1 - nx, x0 - nx}, new double[]{y0 + ny, y1 + ny, y1 - ny, y0 - ny}, color);
    }

    /** トランプ1まい（rank 1〜13） */
    protected void card(GuiGraphics g, int x, int y, int cw, int ch, int rank, int suit, boolean back) {
        g.fill(x - 1, y - 1, x + cw + 1, y + ch + 1, 0xFF202020);
        if (back) {
            g.fill(x, y, x + cw, y + ch, 0xFF8A1A1A);
            for (int yy = y + 3; yy < y + ch - 3; yy += 4)
                for (int xx = x + 3 + (yy / 4 % 2) * 2; xx < x + cw - 3; xx += 4) g.fill(xx, yy, xx + 2, yy + 2, 0xFFB03030);
            return;
        }
        g.fill(x, y, x + cw, y + ch, 0xFFF8F4EA);
        String r = rank == 1 ? "A" : rank == 11 ? "J" : rank == 12 ? "Q" : rank == 13 ? "K" : String.valueOf(rank);
        String s = new String[]{"♠", "♥", "♦", "♣"}[suit & 3];
        int col = (suit & 3) == 1 || (suit & 3) == 2 ? 0xFFC01818 : 0xFF101010;
        g.drawString(font, r, x + 3, y + 3, col, false);
        g.drawString(font, s, x + 3, y + 12, col, false);
        float sc = ch >= 60 ? 3F : 2F;
        g.pose().pushPose();
        g.pose().translate(x + cw / 2F, y + ch / 2F - 4 * sc + 2, 0);
        g.pose().scale(sc, sc, 1);
        g.drawString(font, r, -font.width(r) / 2, 0, col, false);
        g.pose().popPose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
