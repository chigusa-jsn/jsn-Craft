package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoGame;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/** 射的：ねらいはゆらゆら動く。コルクは3発。景品の上のほうに当てるほど倒れやすい。 */
public class ShootingScreen extends FestivalScreen {
    private static final int[] BOX = {0xFFE04060, 0xFF4070E0, 0xFF40B060, 0xFFF0B030, 0xFFA050D0, 0xFF40C0C0};
    private final List<Integer> hits = new ArrayList<>();
    private final List<double[]> marks = new ArrayList<>();
    private int shots, doneAt = -1, flashAt = -100, flashTarget = -1;
    private double freqX, freqY, ampX, ampY;
    private double mxx, myy;

    public ShootingScreen(BlockPos pos) {
        super("射的", pos, CasinoGame.SHOOTING);
    }

    @Override
    protected void begin(long seed) {
        hits.clear();
        marks.clear();
        shots = 0;
        doneAt = -1;
        freqX = 0.09 + rand.nextDouble() * 0.05;
        freqY = 0.13 + rand.nextDouble() * 0.05;
        ampX = 6 + rand.nextDouble() * 4;
        ampY = 5 + rand.nextDouble() * 3;
    }

    @Override
    protected String howTo() {
        return "§fクリックでうつ（ねらいはゆれる）　§7コルク のこり " + (3 - shots) + "発";
    }

    private int[] target(int i) {
        int row = i / 3, col = i % 3;
        int x = left + 50 + col * 80, y = top + 40 + row * 70;
        int w = 34, h = 30 + (i * 7) % 12;
        return new int[]{x, y + (42 - h), w, h};
    }

    private double aimX(float pt) {
        return mxx + Math.sin((ticks + pt) * freqX) * ampX;
    }

    private double aimY(float pt) {
        return myy + Math.cos((ticks + pt) * freqY) * ampY;
    }

    @Override
    public void mouseMoved(double mx, double my) {
        mxx = mx;
        myy = my;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (state == PLAY && shots < 3 && my < top + h - 50) {
            mxx = mx;
            myy = my;
            double ax = aimX(0), ay = aimY(0);
            shots++;
            CasinoUi.sound(SoundEvents.CHICKEN_EGG, 1.8F);
            marks.add(new double[]{ax, ay});
            for (int i = 0; i < 6; i++) {
                int[] t = target(i);
                if (ax >= t[0] && ax < t[0] + t[2] && ay >= t[1] && ay < t[1] + t[3]) {
                    double off = (ay - t[1]) / t[3] * 0.7 + Math.abs(ax - (t[0] + t[2] / 2.0)) / (t[2] / 2.0) * 0.3;
                    hits.add((int) Math.round(off * 100));
                    flashAt = ticks;
                    flashTarget = i;
                    CasinoUi.sound(SoundEvents.WOOD_HIT, 1.5F);
                    break;
                }
            }
            if (shots == 3) doneAt = ticks;
            return true;
        }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public void tick() {
        super.tick();
        if (state == PLAY && doneAt >= 0 && ticks - doneAt == 20) {
            CompoundTag d = new CompoundTag();
            d.putIntArray("hits", hits.stream().mapToInt(Integer::intValue).toArray());
            finish(d);
        }
    }

    @Override
    protected void drawGame(GuiGraphics g, int mx, int my, float pt) {
        int x0 = left + 20, y0 = top + 24;
        g.fill(x0, y0, x0 + 300, y0 + 160, 0xFF5A1A1A);
        for (int x = x0; x < x0 + 300; x += 20) g.fill(x, y0, x + 10, y0 + 160, 0xFF6A2020);
        for (int row = 0; row < 2; row++) {
            int sy = top + 82 + row * 70;
            g.fill(x0 + 10, sy, x0 + 290, sy + 6, 0xFF8A5A30);
            g.fill(x0 + 10, sy + 6, x0 + 290, sy + 8, 0xFF5A3A1A);
        }
        for (int i = 0; i < 6; i++) {
            int[] t = target(i);
            int dx = flashTarget == i && ticks - flashAt < 6 ? (ticks % 2 == 0 ? 1 : -1) : 0;
            g.fill(t[0] + dx, t[1], t[0] + t[2] + dx, t[1] + t[3], BOX[i]);
            g.fill(t[0] + t[2] / 2 - 2 + dx, t[1], t[0] + t[2] / 2 + 2 + dx, t[1] + t[3], 0xFFF8F0C0);
            g.fill(t[0] + dx, t[1] + t[3] / 2 - 2, t[0] + t[2] + dx, t[1] + t[3] / 2 + 2, 0xFFF8F0C0);
            g.fill(t[0] + 2 + dx, t[1] + 2, t[0] + 6 + dx, t[1] + 4, 0x80FFFFFF);
        }
        for (double[] m : marks) circle(g, m[0], m[1], 2, 0xFFF0E0A0);
        // コルク銃のねらい
        if (state == PLAY && shots < 3) {
            double ax = aimX(pt), ay = aimY(pt);
            g.fill((int) ax - 8, (int) ay, (int) ax - 3, (int) ay + 1, 0xFFFFFFFF);
            g.fill((int) ax + 3, (int) ay, (int) ax + 8, (int) ay + 1, 0xFFFFFFFF);
            g.fill((int) ax, (int) ay - 8, (int) ax + 1, (int) ay - 3, 0xFFFFFFFF);
            g.fill((int) ax, (int) ay + 3, (int) ax + 1, (int) ay + 8, 0xFFFFFFFF);
            g.fill((int) ax, (int) ay, (int) ax + 1, (int) ay + 1, 0xFFFF4040);
        }
        for (int i = 0; i < 3; i++) circle(g, left + w - 30 + 0 * i, top + 40 + i * 14, 4, i < 3 - shots ? 0xFFD8B070 : 0xFF404040);
    }
}
