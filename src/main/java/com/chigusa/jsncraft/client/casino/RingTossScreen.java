package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoGame;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/**
 * 輪投げ：1回目のクリックで左右のねらい、2回目のクリックで力を決めて投げる。輪は3つ。
 * 手前の棒は入りやすく、おくの棒は入りにくいけど景品が2つ。
 */
public class RingTossScreen extends FestivalScreen {
    private static final int AIM = 0, POWER = 1, FLY = 2;
    private int phase, phaseAt, ringsLeft = 3, doneAt = -1;
    private double aim, power;
    private final List<double[]> landed = new ArrayList<>();   // x, y, 入った棒（-1 ははずれ）
    private final List<Integer> rings = new ArrayList<>(), errs = new ArrayList<>();
    private double speedA, speedP;

    public RingTossScreen(BlockPos pos) {
        super("輪投げ", pos, CasinoGame.RINGTOSS);
    }

    /** 棒の位置：{x, y, 入るはんい} 0=手前 1=まんなか 2=おく */
    private double[] peg(int i) {
        int cx = left + w / 2;
        return switch (i) {
            case 0 -> new double[]{cx - 60, top + 150, 13};
            case 1 -> new double[]{cx + 50, top + 110, 10};
            default -> new double[]{cx - 5, top + 70, 7};
        };
    }

    @Override
    protected void begin(long seed) {
        phase = AIM;
        phaseAt = ticks;
        ringsLeft = 3;
        doneAt = -1;
        landed.clear();
        rings.clear();
        errs.clear();
        speedA = 0.07 + rand.nextDouble() * 0.03;
        speedP = 0.08 + rand.nextDouble() * 0.03;
    }

    @Override
    protected String howTo() {
        return phase == AIM ? "§fクリックで左右のねらいを決める　§7輪 のこり " + ringsLeft
                : phase == POWER ? "§fクリックで力を決めて投げる" : "§7…";
    }

    private double aimNow(float pt) {
        return Math.sin((ticks - phaseAt + pt) * speedA);
    }

    private double powerNow(float pt) {
        return (1 - Math.cos((ticks - phaseAt + pt) * speedP)) / 2;
    }

    private double[] target() {
        int cx = left + w / 2;
        return new double[]{cx + aim * 110, top + 180 - power * 125};
    }

    @Override
    public boolean mouseClicked(double mx, double my, int b) {
        if (state == PLAY && doneAt < 0 && my < top + h - 50) {
            if (phase == AIM) {
                aim = aimNow(0);
                phase = POWER;
                phaseAt = ticks;
                CasinoUi.sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.4F);
            } else if (phase == POWER) {
                power = powerNow(0);
                phase = FLY;
                phaseAt = ticks;
                CasinoUi.sound(SoundEvents.ARROW_SHOOT, 1.6F);
            }
            return true;
        }
        return super.mouseClicked(mx, my, b);
    }

    @Override
    public void tick() {
        super.tick();
        if (state != PLAY) return;
        if (phase == FLY && ticks - phaseAt == 20) {
            double[] t = target();
            int best = -1;
            double bestErr = 2;
            for (int i = 0; i < 3; i++) {
                double[] p = peg(i);
                double d = Math.hypot(t[0] - p[0], (t[1] - p[1]) * 1.6) / p[2];
                if (d < 1 && d < bestErr) {
                    bestErr = d;
                    best = i;
                }
            }
            rings.add(best);
            errs.add((int) Math.round(Math.min(1, bestErr) * 100));
            landed.add(new double[]{t[0], t[1], best});
            CasinoUi.sound(best >= 0 ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.WOOD_FALL, best >= 0 ? 1.6F : 1.0F);
            ringsLeft--;
            if (ringsLeft == 0) doneAt = ticks;
            else {
                phase = AIM;
                phaseAt = ticks;
            }
        }
        if (doneAt >= 0 && ticks - doneAt == 20) {
            CompoundTag d = new CompoundTag();
            d.putIntArray("rings", rings.stream().mapToInt(Integer::intValue).toArray());
            d.putIntArray("err", errs.stream().mapToInt(Integer::intValue).toArray());
            finish(d);
        }
    }

    private void ring(GuiGraphics g, double x, double y, double s, int col) {
        GoldfishScreen.ellipse(g, x, y, 9 * s, 4 * s, col);
        GoldfishScreen.ellipse(g, x, y, 6 * s, 2.2 * s, 0xFF3A6A2A);
    }

    @Override
    protected void drawGame(GuiGraphics g, int mx, int my, float pt) {
        int x0 = left + 20, y0 = top + 24;
        // ござ（奥ほどせまい）
        polygon(g, new double[]{left + 100, left + w - 100, left + w - 20, left + 20}, new double[]{y0 + 20, y0 + 20, y0 + 166, y0 + 166}, 0xFF4A7A3A);
        for (int i = 0; i < 6; i++) {
            double y = y0 + 20 + i * 146 / 6.0;
            g.fill(x0, (int) y, x0 + 300, (int) y + 1, 0x30000000);
        }
        for (int i = 2; i >= 0; i--) {
            double[] p = peg(i);
            double s = 0.6 + (p[1] - top) / 200;
            g.fill((int) (p[0] - 2 * s), (int) (p[1] - 26 * s), (int) (p[0] + 2 * s), (int) p[1], 0xFFC08040);
            GoldfishScreen.ellipse(g, p[0], p[1], p[2] * 1.2, p[2] * 0.45, 0x40FFFFFF);
            g.drawCenteredString(font, i == 2 ? "§e景品×2" : "§f景品", (int) p[0], (int) (p[1] - 26 * s - 10), 0xFFFFFF);
        }
        for (double[] l : landed) {
            double s = 0.6 + (l[1] - top) / 200;
            ring(g, l[0], l[2] >= 0 ? peg((int) l[2])[1] - 6 : l[1], s, l[2] >= 0 ? 0xFFF0C030 : 0xFFB0B0B0);
        }
        if (state == PLAY && doneAt < 0) {
            int cx = left + w / 2;
            double a = phase == AIM ? aimNow(pt) : aim;
            // ねらい
            g.fill((int) (cx + a * 110) - 1, top + 186, (int) (cx + a * 110) + 1, top + 194, 0xFFFF4040);
            g.fill(cx - 112, top + 194, cx + 112, top + 196, 0xFFFFFFFF);
            if (phase == POWER) {
                double pw = powerNow(pt);
                g.fill(left + w - 30, top + 50, left + w - 22, top + 170, 0xFF303030);
                g.fill(left + w - 30, (int) (top + 170 - pw * 120), left + w - 22, top + 170, pw > 0.66 ? 0xFFE04040 : pw > 0.33 ? 0xFFF0C030 : 0xFF60D060);
            }
            if (phase == FLY) {
                double f = Math.min(1, (ticks - phaseAt + pt) / 20.0);
                double[] t = target();
                double x = cx + (t[0] - cx) * f, y = top + 196 + (t[1] - top - 196) * f - Math.sin(f * Math.PI) * 50;
                ring(g, x, y, 0.6 + (y - top) / 200, 0xFFF0C030);
            }
            for (int i = 0; i < ringsLeft; i++) ring(g, left + 40 + i * 22, top + 190, 0.8, 0xFFF0C030);
        }
    }
}
