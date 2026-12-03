package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoPayloads;
import com.chigusa.jsncraft.casino.Slots;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/** スロットマシン：3つのリール。結果はサーバーで決まり、画面は止まる演出だけ。 */
public class SlotScreen extends Screen {
    private static final int W = 260, H = 176, CELL = 26;
    /** 回っているときに流れる絵柄の並び */
    private static final int[] STRIP = {6, 5, 3, 6, 4, 1, 6, 5, 2, 4, 6, 3, 0, 5, 6, 4, 2, 6, 3, 5, 1, 4};
    private static final ItemStack[] ICONS = {ItemStack.EMPTY, new ItemStack(Items.DIAMOND), new ItemStack(Items.EMERALD),
            new ItemStack(Items.GOLDEN_APPLE), new ItemStack(Items.MELON_SLICE), new ItemStack(Items.SWEET_BERRIES), new ItemStack(Items.BONE)};

    private final BlockPos pos;
    private int left, top, betIndex = 0;
    private Button spinButton, betButton;
    /** リールの位置（絵柄いくつ分流れたか）、止まる時刻、止まった絵柄 */
    private final float[] reel = new float[3];
    private final int[] stopAt = {-1, -1, -1};
    private final int[] result = {6, 6, 6};
    private final boolean[] stopped = {true, true, true};
    private boolean spinning;
    private int ticks, resultTick = -1;
    private long lastPayout = -1;
    private String message = "";
    /** 演出：リーチ（左と中がそろった）、当たりのあいだのランプ、チップの数え上げ */
    private final CasinoFx fx = new CasinoFx();
    private final float[] speed = {0.55F, 0.6F, 0.65F};
    private boolean reach;
    private int reachStart = -1, winTicks, winMult;
    private long shownChips = -1;

    public SlotScreen(BlockPos pos) {
        super(Component.literal("スロットマシン"));
        this.pos = pos;
        result[0] = 0; result[1] = 0; result[2] = 0;   // 最初は 7 7 7 を見せておく
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        betButton = addRenderableWidget(Button.builder(betLabel(), b -> {
            if (spinning) return;
            betIndex = (betIndex + 1) % Slots.BETS.length;
            b.setMessage(betLabel());
        }).bounds(left + 16, top + H - 30, 80, 20).build());
        spinButton = addRenderableWidget(Button.builder(Component.literal("§l回す！"), b -> spin())
                .bounds(left + 102, top + H - 30, 70, 20).build());
    }

    private Component betLabel() {
        return Component.literal("かけ：§e" + Slots.BETS[betIndex] + "枚");
    }

    private void spin() {
        if (spinning) return;
        int bet = Slots.BETS[betIndex];
        if (CasinoClient.chips < bet) {
            message = "§cチップが足りないよ（両替機でチップを買ってね）";
            return;
        }
        spinning = true;
        reach = false;
        reachStart = -1;
        winTicks = 0;
        resultTick = -1;
        lastPayout = -1;
        message = "";
        for (int i = 0; i < 3; i++) {
            stopped[i] = false;
            stopAt[i] = -1;
        }
        CasinoClient.chips -= bet;
        CasinoUi.sound(SoundEvents.LEVER_CLICK, 1.0F);
        PacketDistributor.sendToServer(new CasinoPayloads.Spin(pos, bet));
    }

    void onResult(CasinoPayloads.SpinResult p) {
        if (!p.ok()) {
            spinning = false;
            for (int i = 0; i < 3; i++) stopped[i] = true;
            CasinoClient.chips = p.chips();
            message = "§cチップが足りないよ";
            return;
        }
        result[0] = p.a(); result[1] = p.b(); result[2] = p.c();
        lastPayout = p.payout();
        CasinoClient.chips = p.chips() - p.payout();   // 当たりの分は止まってから足す
        pendingChips = p.chips();
        resultTick = ticks;
        for (int i = 0; i < 3; i++) stopAt[i] = ticks + 10 + i * 8;
        // リーチ：左と中が同じ（骨以外）なら、右はゆっくり…
        reach = result[0] == result[1] && result[0] != Slots.BONE;
        if (reach) stopAt[2] += result[0] == 0 ? 40 : 28;
    }

    private long pendingChips;

    @Override
    public void tick() {
        ticks++;
        fx.tick();
        if (winTicks > 0) winTicks--;
        // チップの数え上げ
        if (shownChips < 0) shownChips = CasinoClient.chips;
        if (shownChips != CasinoClient.chips) {
            long d = CasinoClient.chips - shownChips;
            long step = Math.max(1, Math.abs(d) / 12);
            shownChips += Math.abs(d) <= step ? d : Long.signum(d) * step;
            if (d > 0 && ticks % 2 == 0) CasinoUi.sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.8F);
        }
        boolean reachNow = reach && stopped[1] && !stopped[2];
        if (reachNow && reachStart < 0) {
            reachStart = ticks;
            CasinoUi.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.4F);
            CasinoUi.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.9F);
        }
        if (reachNow && (ticks - reachStart) % 8 == 0) CasinoUi.sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.6F);   // ドキドキ
        for (int i = 0; i < 3; i++) {
            if (stopped[i]) continue;
            float sp = 0.55F + i * 0.05F;
            // リーチの右リールは、止まる前にだんだん遅くなる
            if (i == 2 && reachNow && stopAt[2] >= 0) sp *= Mth.clamp((stopAt[2] - ticks) / 26F, 0.18F, 1F);
            speed[i] = sp;
            reel[i] += sp;
            if (stopAt[i] >= 0 && ticks >= stopAt[i]) {
                stopped[i] = true;
                CasinoUi.sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1.2F + i * 0.1F);
                if (i == 2) finish();
            }
        }
    }

    private void finish() {
        spinning = false;
        reachStart = -1;
        CasinoClient.chips = pendingChips;
        int mult = Slots.multiplier(result[0], result[1], result[2]);
        winMult = lastPayout > 0 ? mult : 0;
        if (lastPayout > 0) {
            // 当たりの演出：リールからコイン、ランプが走る。大きいほど派手に
            float cx = left + 16 + (CELL * 3 + 16) / 2F, cy = top + 26 + CELL * 1.5F;
            fx.coins(cx, cy, Math.min(100, 3 + mult * 2));
            fx.stars(cx, cy, 40, 10 + Math.min(40, mult), 0xFFFFF080);
            winTicks = mult >= 100 ? 120 : mult >= 10 ? 70 : 30;
            if (result[0] == 0 && result[1] == 0 && result[2] == 0) {
                fx.banner("7 7 7  JACKPOT!!", 100, true);
                fx.confetti(left, left + W, top, 140);
                fx.flash(10);
                CasinoUi.sound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.0F);
                CasinoUi.sound(SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.0F);
            } else if (mult >= 100) {
                fx.banner("§6§l大当たり！", 80, false);
                fx.confetti(left, left + W, top, 90);
                fx.flash(6);
                CasinoUi.sound(SoundEvents.FIREWORK_ROCKET_BLAST, 1.0F);
            } else if (mult >= 10) {
                fx.banner("§a§lあたり！", 50, false);
            }
        } else if (reach) {
            CasinoUi.sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 0.7F);   // おしい…
        }
        if (lastPayout > 0) {
            if (mult >= 100) {
                message = "§6§l大当たり！ §e+" + CasinoUi.fmt(lastPayout) + " 枚";
                CasinoUi.sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F);
            } else if (mult >= 10) {
                message = "§a§lあたり！ §e+" + CasinoUi.fmt(lastPayout) + " 枚";
                CasinoUi.sound(SoundEvents.PLAYER_LEVELUP, 1.2F);
            } else {
                message = "§a+" + CasinoUi.fmt(lastPayout) + " 枚";
                CasinoUi.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F);
            }
        } else {
            message = "§7はずれ…";
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
        CasinoUi.panel(g, left, top, W, H);
        g.drawCenteredString(font, "§6§l★ ラッキースロット ★", left + 90, top + 10, 0xFFFFFF);

        // リールの窓
        int rx = left + 16, ry = top + 26, rw = CELL * 3 + 16, rh = CELL * 3;
        g.fill(rx - 3, ry - 3, rx + rw + 3, ry + rh + 3, 0xFF2A1A0A);
        for (int i = 0; i < 3; i++) {
            int x = rx + i * (CELL + 8);
            g.fill(x, ry, x + CELL, ry + rh, 0xFFF4EEDC);
            g.enableScissor(x, ry, x + CELL, ry + rh);
            if (stopped[i]) {
                drawSymbol(g, neighbor(result[i], -1), x, ry);
                drawSymbol(g, result[i], x, ry + CELL);
                drawSymbol(g, neighbor(result[i], 1), x, ry + CELL * 2);
            } else {
                float p = reel[i] + (spinning ? pt * speed[i] : 0);
                int base = Mth.floor(p);
                float frac = p - base;
                for (int k = -1; k < 4; k++) {
                    int sym = STRIP[Math.floorMod(base - k, STRIP.length)];
                    drawSymbol(g, sym, x, (int) (ry + (k + frac - 1) * CELL + CELL));
                }
            }
            g.disableScissor();
        }
        // 当たりの線
        g.fill(rx - 6, ry + CELL + CELL / 2, rx - 1, ry + CELL + CELL / 2 + 2, 0xFFFF3030);
        g.fill(rx + rw + 1, ry + CELL + CELL / 2, rx + rw + 6, ry + CELL + CELL / 2 + 2, 0xFFFF3030);
        // リーチ：右のリールが光ってドキドキ
        if (reach && stopped[1] && !stopped[2]) {
            int x = rx + 2 * (CELL + 8);
            int col = (ticks / 3) % 2 == 0 ? 0xFFFFD040 : 0xFFFF3030;
            g.fill(x - 2, ry - 2, x + CELL + 2, ry, col);
            g.fill(x - 2, ry + rh, x + CELL + 2, ry + rh + 2, col);
            g.fill(x - 2, ry, x, ry + rh, col);
            g.fill(x + CELL, ry, x + CELL + 2, ry + rh, col);
            float s = 1.3F + Mth.sin((ticks + pt) * 0.6F) * 0.15F;
            g.pose().pushPose();
            g.pose().translate(rx + rw / 2F, ry - 14, 300);
            g.pose().scale(s, s, 1);
            g.drawCenteredString(font, result[0] == 0 ? "§c§lリーチ！！" : "§e§lリーチ！", 0, 0, 0xFFFFFF);
            g.pose().popPose();
        }
        // 当たり：真ん中の段が光る・枠のまわりのランプが走る
        if (winTicks > 0) {
            int ly = ry + CELL;
            int col = winMult >= 100 ? CasinoFx.rainbow(ticks * 15) : 0xFFFFE060;
            if ((ticks / 3) % 2 == 0) {
                g.fill(rx - 3, ly - 1, rx + rw + 3, ly + 1, col);
                g.fill(rx - 3, ly + CELL - 1, rx + rw + 3, ly + CELL + 1, col);
            }
            CasinoFx.chase(g, left - 1, top - 1, W + 1, H + 1, ticks, winMult >= 100 ? CasinoFx.rainbow(ticks * 20) : 0xFFFFF080, 0xFF6A4A10, 8);
        }

        // 持ちチップとメッセージ
        g.drawString(font, "チップ：§e" + CasinoUi.fmt(shownChips < 0 ? CasinoClient.chips : shownChips) + " 枚", left + 16, top + 112, 0xFFFFFF);
        g.drawString(font, message, left + 16, top + 126, 0xFFFFFF);

        // 配当表
        int tx = left + 184, ty = top + 24;
        g.drawString(font, "§6配当（かけ×）", tx, ty, 0xFFFFFF);
        for (int s = 0; s <= 5; s++) {
            int y = ty + 12 + s * 15;
            for (int k = 0; k < 3; k++) drawSmall(g, s, tx + k * 11, y);
            g.drawString(font, "§f" + Slots.THREE[s], tx + 36, y + 2, 0xFFFFFF);
        }
        int y = ty + 12 + 6 * 15;
        g.drawString(font, "§7宝石バラバラ §f" + Slots.MIXED_GEMS, tx, y, 0xFFFFFF);
        g.drawString(font, "§7ベリー2つ §f3", tx, y + 10, 0xFFFFFF);
        g.drawString(font, "§7ベリー1つ §f1", tx, y + 20, 0xFFFFFF);

        spinButton.active = !spinning;
        betButton.active = !spinning;
        super.render(g, mx, my, pt);
        fx.render(g, font, left + W / 2, top + H / 2 - 20, pt, left, top, left + W, top + H);
    }

    private static int neighbor(int sym, int d) {
        for (int i = 0; i < STRIP.length; i++) if (STRIP[i] == sym) return STRIP[Math.floorMod(i + d, STRIP.length)];
        return 6;
    }

    private void drawSymbol(GuiGraphics g, int sym, int x, int y) {
        if (sym == 0) {
            g.pose().pushPose();
            g.pose().translate(x + CELL / 2F, y + 4, 0);
            g.pose().scale(2.2F, 2.2F, 1);
            g.drawCenteredString(font, "§c§l7", 0, 0, 0xFFFFFF);
            g.pose().popPose();
        } else {
            g.pose().pushPose();
            g.pose().translate(x + 1, y + 1, 0);
            g.pose().scale(1.5F, 1.5F, 1);
            g.renderItem(ICONS[sym], 0, 0);
            g.pose().popPose();
        }
    }

    private void drawSmall(GuiGraphics g, int sym, int x, int y) {
        if (sym == 0) {
            g.drawString(font, "§c§l7", x + 2, y + 2, 0xFFFFFF);
        } else {
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(0.7F, 0.7F, 1);
            g.renderItem(ICONS[sym], 0, 0);
            g.pose().popPose();
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
