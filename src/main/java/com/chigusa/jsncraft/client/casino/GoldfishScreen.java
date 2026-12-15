package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoGame;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/** 金魚すくい：マウスを押している間ポイが水に入る。金魚の上で離すとすくえる。水に入れるほど・動かすほど破れやすい。 */
public class GoldfishScreen extends FestivalScreen {
    static final class Fish {
        double x, y, vx, vy, px, py;
        int kind;   // 0 赤 1 黒 2 金
        boolean caught;
    }

    private final List<Fish> fish = new ArrayList<>();
    private final List<Integer> caught = new ArrayList<>();
    private double poi = 100;
    private boolean down, torn;
    private double lmx, lmy;
    private int tornAt;

    public GoldfishScreen(BlockPos pos) {
        super("金魚すくい", pos, CasinoGame.GOLDFISH);
    }

    private int cx() { return left + w / 2 - 30; }
    private int cy() { return top + 104; }
    private static final int RX = 130, RY = 74;

    @Override
    protected void begin(long seed) {
        fish.clear();
        caught.clear();
        poi = 100;
        torn = false;
        for (int i = 0; i < 12; i++) {
            Fish f = new Fish();
            double a = rand.nextDouble() * Math.PI * 2, r = rand.nextDouble() * 0.8;
            f.x = f.px = Math.cos(a) * RX * r;
            f.y = f.py = Math.sin(a) * RY * r;
            double roll = rand.nextDouble();
            f.kind = roll < 0.06 ? 2 : roll < 0.3 ? 1 : 0;
            fish.add(f);
        }
    }

    @Override
    protected String howTo() {
        return torn ? "§cポイが破れた！" : "§fおして水に入れ、金魚の上で離す　§7ポイ " + (int) poi + "%　すくった " + caught.size() + "匹";
    }

    @Override
    public void tick() {
        super.tick();
        if (state != PLAY) return;
        for (Fish f : fish) {
            f.px = f.x;
            f.py = f.y;
            if (f.caught) continue;
            double sp = f.kind == 2 ? 1.4 : 0.8;
            f.vx += (rand.nextDouble() - 0.5) * 0.5;
            f.vy += (rand.nextDouble() - 0.5) * 0.5;
            // ポイから逃げる
            double dx = f.x - (lmx - cx()), dy = f.y - (lmy - cy());
            double d = Math.hypot(dx, dy);
            if (down && d < 30) {
                f.vx += dx / Math.max(1, d) * 0.6;
                f.vy += dy / Math.max(1, d) * 0.6;
            }
            double v = Math.hypot(f.vx, f.vy);
            if (v > sp) {
                f.vx *= sp / v;
                f.vy *= sp / v;
            }
            f.x += f.vx;
            f.y += f.vy;
            if ((f.x * f.x) / (RX * RX * 0.8) + (f.y * f.y) / (RY * RY * 0.8) > 1) {
                f.vx -= f.x * 0.02;
                f.vy -= f.y * 0.02;
            }
        }
        if (down && !torn) {
            poi -= 0.35;
            if (poi <= 0) tear();
        }
        int left = 60 * 20 - (ticks - playAt);
        if (!torn && left <= 0) tear();
        if (torn && ticks - tornAt == 30) {
            CompoundTag d = new CompoundTag();
            d.putIntArray("fish", caught.stream().mapToInt(Integer::intValue).toArray());
            finish(d);
        }
    }

    private void tear() {
        torn = true;
        tornAt = ticks;
        down = false;
        CasinoUi.sound(SoundEvents.WOOL_BREAK, 1.4F);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (state == PLAY && !torn && inside(mx, my)) {
            down = true;
            lmx = mx;
            lmy = my;
            CasinoUi.sound(SoundEvents.FISHING_BOBBER_SPLASH, 1.6F);
            return true;
        }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int b, double dx, double dy) {
        if (down) {
            poi -= Math.hypot(dx, dy) * 0.25;   // 水の中で動かすと破れやすい
            lmx = mx;
            lmy = my;
            if (poi <= 0) tear();
            return true;
        }
        return super.mouseDragged(mx, my, b, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int b) {
        if (down) {
            down = false;
            Fish best = null;
            double bd = 11;
            for (Fish f : fish) {
                if (f.caught) continue;
                double d = Math.hypot(f.x - (mx - cx()), f.y - (my - cy()));
                if (d < bd) {
                    bd = d;
                    best = f;
                }
            }
            if (best != null) {
                poi -= best.kind == 2 ? 30 : 20;
                if (poi > 0) {
                    best.caught = true;
                    caught.add(best.kind);
                    CasinoUi.sound(SoundEvents.FISH_SWIM, 1.4F);
                    if (best.kind == 2) CasinoUi.sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.6F);
                } else tear();
            }
            return true;
        }
        return super.mouseReleased(mx, my, b);
    }

    private boolean inside(double mx, double my) {
        double x = mx - cx(), y = my - cy();
        return x * x / (RX * RX) + y * y / (RY * RY) < 1;
    }

    @Override
    public void mouseMoved(double mx, double my) {
        lmx = mx;
        lmy = my;
    }

    @Override
    protected void drawGame(GuiGraphics g, int mx, int my, float pt) {
        int cx = cx(), cy = cy();
        // たらい
        ellipse(g, cx, cy, RX + 8, RY + 8, 0xFF2A5A9A);
        ellipse(g, cx, cy, RX, RY, 0xFF3A88D0);
        ellipse(g, cx, cy - 4, RX - 8, RY - 10, 0xFF4A98E0);
        for (Fish f : fish) {
            if (f.caught) continue;
            double x = cx + f.px + (f.x - f.px) * pt, y = cy + f.py + (f.y - f.py) * pt;
            double a = Math.atan2(f.vy, f.vx);
            int col = f.kind == 2 ? 0xFFF0C030 : f.kind == 1 ? 0xFF202020 : 0xFFE84020;
            // からだ・しっぽ
            regular(g, x, y, 5, 10, a, col);
            double tx = x - Math.cos(a) * 7, ty = y - Math.sin(a) * 7;
            polygon(g, new double[]{tx + Math.cos(a) * 2, tx - Math.cos(a + 0.6) * 5, tx - Math.cos(a - 0.6) * 5},
                    new double[]{ty + Math.sin(a) * 2, ty - Math.sin(a + 0.6) * 5, ty - Math.sin(a - 0.6) * 5}, col);
        }
        // 右：おわん
        int bx = left + w - 62, by = top + 70;
        ellipse(g, bx, by, 26, 14, 0xFFF0F0F0);
        ellipse(g, bx, by - 2, 22, 10, 0xFF4A98E0);
        for (int i = 0; i < caught.size(); i++) {
            int k = caught.get(i);
            regular(g, bx - 14 + (i % 5) * 7, by - 4 + (i / 5) * 5, 2.5, 8, 0, k == 2 ? 0xFFF0C030 : k == 1 ? 0xFF202020 : 0xFFE84020);
        }
        g.drawCenteredString(font, "§f" + caught.size() + "匹", bx, by + 18, 0xFFFFFF);
        if (state == PLAY) {
            int t = Math.max(0, 60 - (ticks - playAt) / 20);
            g.drawCenteredString(font, "§7のこり " + t + "秒", bx, by + 34, 0xFFFFFF);
            // ポイ
            if (!torn) {
                double px = lmx, py = lmy;
                line(g, px, py, px + 16, py + 22, 3, 0xFFD02020);
                ellipse(g, px, py, 12, 12, 0xFFD02020);
                ellipse(g, px, py, 10, 10, down ? 0x90E0F0FF : 0xC0FFFFFF);
                g.fill((int) bx - 24, by + 46, (int) bx + 24, by + 50, 0xFF303030);
                g.fill((int) bx - 24, by + 46, (int) (bx - 24 + 48 * poi / 100), by + 50, poi > 40 ? 0xFF60D060 : 0xFFE06040);
            }
        }
    }

    static void ellipse(GuiGraphics g, double cx, double cy, double rx, double ry, int color) {
        int n = 36;
        double[] xs = new double[n], ys = new double[n];
        for (int i = 0; i < n; i++) {
            double a = i * 2 * Math.PI / n;
            xs[i] = cx + Math.cos(a) * rx;
            ys[i] = cy + Math.sin(a) * ry;
        }
        polygon(g, xs, ys, color);
    }
}
