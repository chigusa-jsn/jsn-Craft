package com.chigusa.jsncraft.client.casino;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * カジノ・博徒の技の「そろった！」演出：画面の上を飛ぶコイン・紙吹雪・星と、大きな文字の看板、まわりを走るランプ。
 * 座標は画面（GUI）の座標。tick() を 1 ティックに 1 回、render() を毎フレーム呼ぶ。
 */
public final class CasinoFx {
    private static final int COIN = 0, CONFETTI = 1, STAR = 2;
    private static final int[] CONFETTI_COLORS = {0xFFFF4060, 0xFFFFD040, 0xFF40E0FF, 0xFF60FF80, 0xFFFF80FF, 0xFFFFFFFF};

    private static final class Part {
        int kind, color, life, max;
        float x, y, vx, vy, px, py, spin;
    }

    private final List<Part> parts = new ArrayList<>();
    private final RandomSource r = RandomSource.create();

    private String banner = "";
    private int bannerAge = -1, bannerLen;
    private boolean bannerRainbow;
    private int flash;

    // ---------------- 出す ----------------

    /** コインが噴き出す（上に跳ねて落ちる） */
    public void coins(float x, float y, int n) {
        for (int i = 0; i < Math.min(n, 120); i++) {
            Part p = add(COIN, 0xFFFFD040, 30 + r.nextInt(25), x + r.nextFloat() * 10 - 5, y);
            p.vx = (r.nextFloat() - 0.5F) * 5;
            p.vy = -3 - r.nextFloat() * 5;
            p.spin = r.nextFloat() * 6;
        }
    }

    /** 紙吹雪（上からひらひら） */
    public void confetti(float x0, float x1, float y, int n) {
        for (int i = 0; i < Math.min(n, 160); i++) {
            Part p = add(CONFETTI, CONFETTI_COLORS[r.nextInt(CONFETTI_COLORS.length)], 50 + r.nextInt(40),
                    x0 + r.nextFloat() * (x1 - x0), y - r.nextFloat() * 30);
            p.vx = (r.nextFloat() - 0.5F) * 1.5F;
            p.vy = 0.5F + r.nextFloat() * 1.5F;
            p.spin = r.nextFloat() * 6;
        }
    }

    /** きらきら（その場で光って消える） */
    public void stars(float x, float y, float spread, int n, int color) {
        for (int i = 0; i < Math.min(n, 60); i++) {
            Part p = add(STAR, color, 10 + r.nextInt(14), x + (r.nextFloat() - 0.5F) * spread * 2, y + (r.nextFloat() - 0.5F) * spread);
            p.vx = (r.nextFloat() - 0.5F) * 0.6F;
            p.vy = -0.3F - r.nextFloat() * 0.5F;
        }
    }

    /** 大きな文字の看板（ポンと出て、ゆれて、消える） */
    public void banner(String text, int ticks, boolean rainbow) {
        banner = text;
        bannerAge = 0;
        bannerLen = ticks;
        bannerRainbow = rainbow;
    }

    /** 画面がピカッと光る */
    public void flash(int ticks) {
        flash = Math.max(flash, ticks);
    }

    public boolean busy() {
        return !parts.isEmpty() || bannerAge >= 0;
    }

    private Part add(int kind, int color, int life, float x, float y) {
        Part p = new Part();
        p.kind = kind;
        p.color = color;
        p.life = p.max = life;
        p.x = p.px = x;
        p.y = p.py = y;
        parts.add(p);
        return p;
    }

    // ---------------- 動かす ----------------

    public void tick() {
        for (int i = parts.size() - 1; i >= 0; i--) {
            Part p = parts.get(i);
            p.px = p.x;
            p.py = p.y;
            p.x += p.vx;
            p.y += p.vy;
            p.spin += 0.35F;
            switch (p.kind) {
                case COIN -> { p.vy += 0.4F; p.vx *= 0.98F; }
                case CONFETTI -> { p.vx += Mth.sin(p.spin) * 0.08F; p.vy = Math.min(p.vy + 0.02F, 1.6F); }
                default -> { p.vx *= 0.9F; p.vy *= 0.9F; }
            }
            if (--p.life <= 0) parts.remove(i);
        }
        if (bannerAge >= 0 && ++bannerAge > bannerLen) bannerAge = -1;
        if (flash > 0) flash--;
    }

    // ---------------- 描く ----------------

    /** 粒と看板とフラッシュ。ボタンや絵より手前に描く */
    public void render(GuiGraphics g, Font font, int cx, int cy, float pt, int fx0, int fy0, int fx1, int fy1) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 450);
        if (flash > 0) {
            int a = Math.min(0x90, flash * 12);
            g.fill(fx0, fy0, fx1, fy1, (a << 24) | 0xFFFFE0);
        }
        for (Part p : parts) {
            float x = Mth.lerp(pt, p.px, p.x), y = Mth.lerp(pt, p.py, p.y);
            int ix = Math.round(x), iy = Math.round(y);
            float fade = Math.min(1, p.life / 8F);
            switch (p.kind) {
                case COIN -> {
                    // くるくる回る金貨（幅が変わる）
                    int w = Math.max(1, Math.round(Math.abs(Mth.cos(p.spin)) * 3));
                    g.fill(ix - w, iy - 3, ix + w, iy + 3, alpha(0xFF8A6A10, fade));
                    g.fill(ix - w + (w > 1 ? 1 : 0), iy - 2, ix + w - (w > 1 ? 1 : 0), iy + 2, alpha(0xFFFFD040, fade));
                    if (w > 1) g.fill(ix - w + 1, iy - 2, ix - w + 2, iy, alpha(0xFFFFFFC0, fade));
                }
                case CONFETTI -> {
                    int w = Math.max(1, Math.round(Math.abs(Mth.sin(p.spin)) * 3));
                    g.fill(ix, iy, ix + w, iy + 2, alpha(p.color, fade));
                }
                default -> {
                    int c = alpha(p.color, fade);
                    g.fill(ix - 1, iy, ix + 2, iy + 1, c);
                    g.fill(ix, iy - 1, ix + 1, iy + 2, c);
                }
            }
        }
        if (bannerAge >= 0 && !banner.isEmpty()) drawBanner(g, font, cx, cy, pt);
        g.pose().popPose();
    }

    private void drawBanner(GuiGraphics g, Font font, int cx, int cy, float pt) {
        float t = bannerAge + pt;
        // ポンと大きくなって、少し戻る
        float s = t < 5 ? Mth.lerp(t / 5F, 0.3F, 1.25F) : t < 9 ? Mth.lerp((t - 5) / 4F, 1.25F, 1F) : 1F + Mth.sin(t * 0.3F) * 0.04F;
        float out = bannerLen - t;
        if (out < 6) s *= Math.max(0.05F, out / 6F);
        int w = font.width(stripCodes(banner));
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(2.2F * s, 2.2F * s, 1);
        g.fill(-w / 2 - 6, -6, w / 2 + 6, 13, 0xB0000000);
        g.fill(-w / 2 - 6, -6, w / 2 + 6, -5, 0xFFFFD040);
        g.fill(-w / 2 - 6, 12, w / 2 + 6, 13, 0xFFFFD040);
        if (bannerRainbow) {
            String plain = stripCodes(banner);
            int x = -w / 2;
            for (int i = 0; i < plain.length(); i++) {
                String ch = String.valueOf(plain.charAt(i));
                int col = rainbow((int) (i * 40 + t * 18));
                g.drawString(font, ch, x, 0, col, true);
                x += font.width(ch);
            }
        } else {
            g.drawString(font, banner, -font.width(banner) / 2, 0, 0xFFFFFF, true);
        }
        g.pose().popPose();
    }

    // ---------------- 道具 ----------------

    /** 枠のまわりを走るランプ */
    public static void chase(GuiGraphics g, int x, int y, int w, int h, int ticks, int on, int off, int step) {
        int n = 0;
        for (int i = x; i < x + w; i += step) lamp(g, i, y - 3, ticks, n++, on, off);
        for (int j = y; j < y + h; j += step) lamp(g, x + w, j, ticks, n++, on, off);
        for (int i = x + w; i > x; i -= step) lamp(g, i, y + h, ticks, n++, on, off);
        for (int j = y + h; j > y; j -= step) lamp(g, x - 3, j, ticks, n++, on, off);
    }

    private static void lamp(GuiGraphics g, int x, int y, int ticks, int n, int on, int off) {
        boolean lit = (n + ticks / 2) % 3 == 0;
        g.fill(x, y, x + 3, y + 3, lit ? on : off);
    }

    public static int rainbow(int deg) {
        float h = (Math.floorMod(deg, 360)) / 360F;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(h, 0.75F, 1F) & 0xFFFFFF;
    }

    private static int alpha(int argb, float f) {
        int a = Math.round(((argb >>> 24) & 0xFF) * Mth.clamp(f, 0, 1));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    static String stripCodes(String s) {
        return s.replaceAll("§.", "");
    }
}
