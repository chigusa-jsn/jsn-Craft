package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoGame;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/** ヨーヨー釣り：釣り針をゴムの輪（小さな白い輪）に合わせて押し、押したまま引き上げる。こよりは水にぬれると弱る。 */
public class YoyoScreen extends FestivalScreen {
    static final class Yoyo {
        double x, y, phase, loopA;
        int color;
        double weight;
        boolean got;
    }

    private static final int[] COLS = {0xFFE04040, 0xFF4070E0, 0xFFF0D040, 0xFF40C060};
    private final List<Yoyo> yoyos = new ArrayList<>();
    private Yoyo hooked;
    private double paper = 100, lift;
    private int count, brokeAt = -1;
    private double mxx, myy;

    public YoyoScreen(BlockPos pos) {
        super("ヨーヨー釣り", pos, CasinoGame.YOYO);
    }

    private int px0() { return left + 20; }
    private int py0() { return top + 40; }
    private static final int PW = 240, PH = 130;

    @Override
    protected void begin(long seed) {
        yoyos.clear();
        paper = 100;
        count = 0;
        brokeAt = -1;
        hooked = null;
        for (int i = 0; i < 9; i++) {
            Yoyo y = new Yoyo();
            y.x = 20 + (i % 3) * 80 + rand.nextDouble() * 30;
            y.y = 22 + (i / 3) * 40 + rand.nextDouble() * 12;
            y.phase = rand.nextDouble() * 6;
            y.loopA = rand.nextDouble() * Math.PI * 2;
            y.color = rand.nextInt(4);
            y.weight = 0.7 + rand.nextDouble() * 0.7;
            yoyos.add(y);
        }
    }

    @Override
    protected String howTo() {
        return brokeAt >= 0 ? "§cこよりが切れた！" : "§f白い輪に針を合わせて押し、そのまま引き上げる　§7こより " + (int) paper + "%";
    }

    private double[] loop(Yoyo y) {
        double bob = Math.sin((ticks + y.phase * 20) * 0.08) * 2;
        return new double[]{px0() + y.x + Math.cos(y.loopA) * 11, py0() + y.y + bob + Math.sin(y.loopA) * 6};
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (state == PLAY && brokeAt < 0 && mx >= px0() && mx < px0() + PW && my >= py0() && my < py0() + PH) {
            for (Yoyo y : yoyos) {
                if (y.got) continue;
                double[] l = loop(y);
                if (Math.hypot(mx - l[0], my - l[1]) < 4.5) {
                    hooked = y;
                    lift = 0;
                    CasinoUi.sound(SoundEvents.TRIPWIRE_ATTACH, 1.6F);
                    return true;
                }
            }
            paper -= 9;   // 水に入れただけ：こよりがぬれる
            CasinoUi.sound(SoundEvents.FISHING_BOBBER_SPLASH, 1.8F);
            if (paper <= 0) breakPaper();
            return true;
        }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int b) {
        if (hooked != null) {
            if (lift >= 1) {
                hooked.got = true;
                count++;
                CasinoUi.sound(SoundEvents.ITEM_PICKUP, 1.2F);
            } else CasinoUi.sound(SoundEvents.FISHING_BOBBER_SPLASH, 1.2F);
            hooked = null;
            return true;
        }
        return super.mouseReleased(mx, my, b);
    }

    @Override
    public void mouseMoved(double mx, double my) {
        mxx = mx;
        myy = my;
    }

    private void breakPaper() {
        brokeAt = ticks;
        hooked = null;
        CasinoUi.sound(SoundEvents.WOOL_BREAK, 1.5F);
    }

    @Override
    public void tick() {
        super.tick();
        if (state != PLAY) return;
        if (hooked != null && brokeAt < 0) {
            lift = Math.min(1, lift + 0.05);
            paper -= 2.2 * hooked.weight;
            if (paper <= 0) breakPaper();
        }
        if (brokeAt < 0 && ticks - playAt > 60 * 20) breakPaper();
        if (brokeAt >= 0 && ticks - brokeAt == 30) {
            CompoundTag d = new CompoundTag();
            d.putInt("count", count);
            finish(d);
        }
    }

    @Override
    protected void drawGame(GuiGraphics g, int mx, int my, float pt) {
        g.fill(px0() - 4, py0() - 4, px0() + PW + 4, py0() + PH + 4, 0xFF2A5A9A);
        g.fill(px0(), py0(), px0() + PW, py0() + PH, 0xFF3A88D0);
        for (int i = 0; i < 6; i++) g.fill(px0() + 10 + i * 40, py0() + 20 + (ticks / 3 + i * 7) % 90, px0() + 30 + i * 40, py0() + 21 + (ticks / 3 + i * 7) % 90, 0x50FFFFFF);
        for (Yoyo y : yoyos) {
            if (y.got) continue;
            double bob = Math.sin((ticks + y.phase * 20) * 0.08) * 2;
            double x = px0() + y.x, yy = py0() + y.y + bob - (y == hooked ? lift * 20 : 0);
            circle(g, x, yy, 10, 0xFF202020);
            circle(g, x, yy, 9, COLS[y.color]);
            line(g, x - 7, yy - 3, x + 7, yy + 3, 1.5, 0xA0FFFFFF);
            double[] l = loop(y);
            if (y == hooked) l[1] -= lift * 20;
            line(g, x, yy, l[0], l[1], 1, 0xFFF0F0F0);
            circle(g, l[0], l[1], 2.5, 0xFFFFFFFF);
            circle(g, l[0], l[1], 1.2, COLS[y.color]);
        }
        // 右：取れた数とこより
        int bx = left + w - 62;
        g.drawCenteredString(font, "§f釣れた " + count + "個", bx, top + 50, 0xFFFFFF);
        for (int i = 0; i < count; i++) circle(g, bx - 20 + (i % 4) * 13, top + 70 + (i / 4) * 13, 5, COLS[i % 4]);
        if (state == PLAY) {
            g.drawCenteredString(font, "§7のこり " + Math.max(0, 60 - (ticks - playAt) / 20) + "秒", bx, top + 110, 0xFFFFFF);
            g.fill(bx - 24, top + 124, bx + 24, top + 128, 0xFF303030);
            g.fill(bx - 24, top + 124, (int) (bx - 24 + 48 * Math.max(0, paper) / 100), top + 128, paper > 40 ? 0xFF60D060 : 0xFFE06040);
            if (brokeAt < 0) {
                double hx = hooked != null ? loop(hooked)[0] : mxx, hy = hooked != null ? loop(hooked)[1] - lift * 20 : myy;
                line(g, hx, top + 22, hx, hy, 1, 0xFFF0E0C0);
                line(g, hx, hy, hx + 3, hy + 4, 1.5, 0xFFC0C0C0);
            }
        }
    }
}
