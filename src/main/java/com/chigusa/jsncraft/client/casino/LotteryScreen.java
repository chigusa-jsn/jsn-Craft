package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.game.Lottery;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** 福引き（ガラポン）：ハンドルを回すと、八角形の箱から玉がころん */
public class LotteryScreen extends MiniGameScreen {
    static final int[] BALL = {0xFFF4F4F4, 0xFF40B050, 0xFF3A70E0, 0xFFD83030, 0xFFF0C030};
    private static final int SPIN = 34, GAP = 5;
    private int priceIndex = 1, spinStart = -1000;
    private int[] balls = new int[0];
    private long won;
    private int price;
    private String message = "§7値段を選んで、ハンドルを回そう！";
    private Button priceButton, oneButton, tenButton;
    private boolean waiting;

    public LotteryScreen(BlockPos pos) {
        super("福引き", pos, CasinoGame.LOTTERY, 300, 214);
    }

    @Override
    protected void init() {
        super.init();
        int y = top + h - 26;
        priceButton = addRenderableWidget(Button.builder(priceLabel(), b -> {
            priceIndex = (priceIndex + 1) % Lottery.PRICES.length;
            b.setMessage(priceLabel());
        }).bounds(left + 12, y, 84, 18).build());
        oneButton = addRenderableWidget(Button.builder(Component.literal("§l1回まわす"), b -> spin(1)).bounds(left + 102, y, 88, 18).build());
        tenButton = addRenderableWidget(Button.builder(Component.literal("§l10連"), b -> spin(10)).bounds(left + 196, y, 92, 18).build());
    }

    private Component priceLabel() {
        return Component.literal("1回 §e" + Lottery.PRICES[priceIndex] + "§r枚");
    }

    private boolean busy() {
        return waiting || ticks - spinStart < SPIN + balls.length * GAP + 6;
    }

    private void spin(int count) {
        if (busy()) return;
        long cost = (long) Lottery.PRICES[priceIndex] * count;
        if (CasinoClient.chips < cost) {
            message = "§cチップが足りないよ（" + cost + "枚）";
            return;
        }
        CompoundTag d = new CompoundTag();
        d.putInt("price", Lottery.PRICES[priceIndex]);
        d.putInt("count", count);
        act(d);
        waiting = true;
        message = "§fガラガラガラ…";
    }

    @Override
    protected void onData(CompoundTag d) {
        waiting = false;
        if (d.getBoolean("noChips")) {
            message = "§cチップが足りないよ";
            return;
        }
        balls = d.getIntArray("balls");
        won = d.getLong("won");
        price = d.getInt("price");
        spinStart = ticks;
        CasinoUi.sound(SoundEvents.WOODEN_BUTTON_CLICK_ON, 0.7F);
    }

    private int shownBalls() {
        int t = ticks - spinStart - SPIN;
        return t < 0 ? 0 : Math.min(balls.length, t / GAP + 1);
    }

    private int lastShown;

    @Override
    public void tick() {
        super.tick();
        int t = ticks - spinStart;
        if (t > 0 && t < SPIN && t % 6 == 0) CasinoUi.sound(SoundEvents.BAMBOO_WOOD_HIT, 0.7F + (t % 12) / 30F);
        int s = shownBalls();
        if (s > lastShown) {
            int b = balls[s - 1];
            CasinoUi.sound(b >= 3 ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.NOTE_BLOCK_HAT.value(), 1.0F + b * 0.15F);
            lastShown = s;
            if (s == balls.length) {
                int best = 0;
                for (int v : balls) best = Math.max(best, v);
                if (best == 4) CasinoUi.sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F);
                else if (best == 3) CasinoUi.sound(SoundEvents.PLAYER_LEVELUP, 1.2F);
                long cost = (long) price * balls.length;
                message = balls.length == 1
                        ? (best == 0 ? "§7白玉… 参加賞 §e+" + won + "枚" : "§a§l" + Lottery.PRIZE_NAMES[best] + "！ §e+" + won + "枚")
                        : (won >= cost ? "§a§l10連の結果 §e+" + won + "枚 §7（" + cost + "枚つかった）" : "§f10連の結果 §e+" + won + "枚 §7（" + cost + "枚つかった）");
            }
        }
        if (s == 0) lastShown = 0;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
        CasinoUi.panel(g, left, top, w, h);
        g.drawCenteredString(font, "§6§l🎊 福引き（ガラポン） 🎊", left + w / 2, top + 10, 0xFFFFFF);
        // ---- ガラポン本体 ----
        double t = ticks - spinStart + pt;
        double rot = t < SPIN ? (1 - Math.pow(1 - t / SPIN, 2)) * Math.PI * 4 : Math.PI * 4;
        int cx = left + 80, cy = top + 82;
        // 台
        g.fill(cx - 44, cy + 36, cx + 44, cy + 44, 0xFF5A2A10);
        g.fill(cx - 40, cy + 44, cx - 34, cy + 62, 0xFF4A2008);
        g.fill(cx + 34, cy + 44, cx + 40, cy + 62, 0xFF4A2008);
        g.fill(cx - 4, cy, cx + 4, cy + 36, 0xFF3A1A08);
        // 箱（八角形）
        regular(g, cx, cy, 38, 8, rot + Math.PI / 8, 0xFFE6B836);
        regular(g, cx, cy, 34, 8, rot + Math.PI / 8, 0xFFB01C1C);
        for (int k = 0; k < 8; k++) {
            double a = rot + k * Math.PI / 4;
            line(g, cx, cy, cx + Math.cos(a) * 33, cy + Math.sin(a) * 33, 1.2, 0xFF7A1010);
        }
        circle(g, cx, cy, 6, 0xFFE6B836);
        // ハンドル
        double ha = rot * 1.0 - Math.PI / 2;
        double hx = cx + Math.cos(ha) * 24, hy = cy + Math.sin(ha) * 24;
        line(g, cx, cy, hx, hy, 3, 0xFF3A1A08);
        circle(g, hx, hy, 4, 0xFF202020);
        // 受け皿
        int tx = left + 130, ty = top + 120;
        g.fill(tx - 4, ty + 10, tx + 150, ty + 16, 0xFF6A3A18);
        g.fill(tx - 4, ty - 6, tx, ty + 16, 0xFF6A3A18);
        // 玉
        int shown = shownBalls();
        for (int i = 0; i < shown; i++) {
            int b = balls[i];
            double since = ticks - spinStart - SPIN - i * GAP + pt;
            double bx, by;
            int col = i % 10;
            double fx = tx + 8 + col * 14, fy = ty + 4;
            if (since < 6) {
                double f = since / 6;
                bx = cx + 38 + (fx - cx - 38) * f;
                by = cy + 10 + (fy - cy - 10) * f - Math.sin(f * Math.PI) * 18;
            } else {
                bx = fx;
                by = fy;
            }
            circle(g, bx, by, 6, 0xFF202020);
            circle(g, bx, by, 5, BALL[b]);
            g.fill((int) bx - 2, (int) by - 3, (int) bx, (int) by - 1, 0x90FFFFFF);
        }
        // ---- 景品の表 ----
        int px = left + 158, py = top + 28;
        g.fill(px - 4, py - 4, px + 134, py + 76, 0xFF0A3622);
        g.drawString(font, "§6景品（1回の値段の…）", px, py, 0xFFFFFF);
        for (int i = 4; i >= 0; i--) {
            int yy = py + 12 + (4 - i) * 12;
            circle(g, px + 5, yy + 3.5, 4, BALL[i]);
            g.drawString(font, (i == 4 ? "§e§l" : "§f") + Lottery.PRIZE_NAMES[i], px + 14, yy, 0xFFFFFF);
            int m = Lottery.MULT10[i];
            g.drawString(font, "§e×" + (m % 10 == 0 ? String.valueOf(m / 10) : m / 10 + "." + m % 10), px + 70, yy, 0xFFFFFF);
            g.drawString(font, "§7" + Lottery.WEIGHT[i] / 10.0 + "%", px + 100, yy, 0xFFFFFF);
        }
        g.drawString(font, "チップ：§e" + CasinoUi.fmt(CasinoClient.chips), left + 12, top + h - 52, 0xFFFFFF);
        g.drawString(font, message, left + 12, top + h - 40, 0xFFFFFF);
        boolean b = !busy();
        priceButton.active = b;
        oneButton.active = b;
        tenButton.active = b;
        super.render(g, mx, my, pt);
    }
}
