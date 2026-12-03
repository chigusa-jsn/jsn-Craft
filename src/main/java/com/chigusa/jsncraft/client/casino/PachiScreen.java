package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.pachi.Machine;
import com.chigusa.jsncraft.casino.pachi.PachiPayloads;
import com.chigusa.jsncraft.casino.pachi.Reels;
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
import org.lwjgl.glfw.GLFW;

/**
 * パチスロの画面。レバー（スペース）で回して、ストップ（Z・X・C）で左・中・右を止める。
 * 止まる位置はサーバーが決める（押した所から最大4コマすべる）。
 */
public class PachiScreen extends Screen {
    private static final int W = 300, H = 214, CW = 34, CH = 26;
    private static final float SPEED = 0.8F;   // 1ティックに流れるコマ数
    private static final ItemStack[] ICON = {ItemStack.EMPTY, ItemStack.EMPTY, new ItemStack(Items.BELL), new ItemStack(Items.CHORUS_FRUIT),
            new ItemStack(Items.SWEET_BERRIES), ItemStack.EMPTY, new ItemStack(Items.MELON_SLICE)};
    private static final int[][] LINE_COLOR = {{0xFFFF4040}, {0xFF40C0FF}, {0xFF40FF60}, {0xFFFFE040}, {0xFFFF80FF}};

    private final BlockPos pos;
    private final Machine machine;
    private int left, top, bet = 3, ticks;
    private PachiPayloads.State state;
    /** リールの位置（流れたコマ数）。中段のコマ ＝ floorMod(-floor(pos), 21) */
    private final float[] reelPos = new float[3];
    private final float[] target = {-1, -1, -1};
    private final boolean[] spinning = new boolean[3], waiting = new boolean[3];
    /** 押したときの位置（整数）と、中段にあったコマ */
    private final int[] pressBase = new int[3], pressedIndex = new int[3];
    private int lampOnTick = -1, flashTicks, winLines;
    private String message = "";
    private Button[] stopButtons = new Button[3];
    private Button leverButton, autoButton;
    /** オート：リールを自動で止める（7もそろう）。連続：レバーも自動 */
    // 台を離れたら切れる（戻ってきたときに勝手に回り続けたり、止められなくなったりしないように）
    private boolean auto = false, autoRepeat = false;
    private int autoStopAt = -1, autoLeverAt = -1;
    /** 演出：リーチ目（2つ止めて 7・BAR がライン上にそろいかけ）、そろったときのコイン・紙吹雪・看板 */
    private final CasinoFx fx = new CasinoFx();
    private int reachReel = -1, reachSym = -1, reachStart = -1;

    public PachiScreen(BlockPos pos, Machine machine) {
        super(Component.literal("パチスロ"));
        this.pos = pos;
        this.machine = machine;
        for (int i = 0; i < 3; i++) reelPos[i] = 3 + i * 5;
    }

    private boolean temple() {
        return machine == Machine.TEMPLE;
    }

    private boolean crown() {
        return machine == Machine.CROWN;
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        int rx = left + 16, by = top + 150;
        for (int i = 0; i < 3; i++) {
            int reel = i;
            stopButtons[i] = addRenderableWidget(Button.builder(Component.literal(new String[]{"Z", "X", "C"}[i]), b -> stop(reel))
                    .bounds(rx + i * (CW + 6) + 4, by, CW - 8, 16).build());
        }
        addRenderableWidget(Button.builder(Component.literal("1枚"), b -> bet = 1).bounds(left + 16, top + H - 28, 34, 16).build());
        addRenderableWidget(Button.builder(Component.literal("MAX"), b -> bet = 3).bounds(left + 54, top + H - 28, 34, 16).build());
        leverButton = addRenderableWidget(Button.builder(Component.literal("§lレバー（Space）"), b -> lever())
                .bounds(left + 92, top + H - 28, 92, 16).build());
        autoButton = addRenderableWidget(Button.builder(autoLabel(), b -> {
            // オフ → オート → オート連続 → オフ
            if (!auto) auto = true;
            else if (!autoRepeat) autoRepeat = true;
            else { auto = false; autoRepeat = false; }
            b.setMessage(autoLabel());
            if (autoRepeat && state != null && !state.inGame() && !anySpinning()) autoLeverAt = ticks + 10;
        }).bounds(left + 188, top + H - 28, 96, 16).build());
    }

    /** このゲームをオートで回したか（すべれるコマ数が変わる） */
    private boolean gameAuto;

    private int slipMax() {
        return gameAuto ? Reels.SIZE - 1 : Reels.SLIP;
    }

    private Component autoLabel() {
        return Component.literal(!auto ? "オート：§7切" : autoRepeat ? "オート：§a連続" : "オート：§e止めるだけ");
    }

    void onState(PachiPayloads.State s) {
        PachiPayloads.State old = state;
        state = s;
        switch (s.event()) {
            case 1 -> {   // レバーOK：回し始める
                for (int i = 0; i < 3; i++) {
                    spinning[i] = true;
                    waiting[i] = false;
                    target[i] = -1;
                }
                winLines = 0;
                message = "";
                CasinoUi.sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.6F);
                if (auto) autoStopAt = ticks + 14;
            }
            case 3 -> {
                message = "§cチップが足りないよ";
                autoRepeat = false;
                if (autoButton != null) autoButton.setMessage(autoLabel());
            }
            default -> {}
        }
        // 止まったリールの位置
        for (int i = 0; i < 3; i++) {
            int st = s.stop(i);
            if (st >= 0 && spinning[i] && waiting[i]) {
                // 押した位置から何コマすべったか（0〜4）
                int k = Math.min(slipMax(), Math.floorMod(pressedIndex[i] - st, Reels.SIZE));
                target[i] = pressBase[i] + k;
                if (target[i] < reelPos[i]) reelPos[i] = target[i];
            } else if (st >= 0 && !spinning[i] && s.event() == 0) {
                setCenter(i, st);
            }
        }
        if (s.event() == 0 && !s.inGame()) {
            for (int i = 0; i < 3; i++) if (s.stop(i) >= 0) setCenter(i, s.stop(i));
        }
        if (s.event() == 0 && s.inGame()) {
            // 回したまま閉じていた：止まっていないリールはまた回す
            for (int i = 0; i < 3; i++) {
                if (s.stop(i) < 0) spinning[i] = true;
                else setCenter(i, s.stop(i));
            }
        }
        boolean lampWasOff = old == null || old.lamp() == 0;
        if (temple()) {
            // 神の気配：持ち越しが始まったら一度だけ鳴らす
            if ((s.lamp() & 1) == 1 && (old == null || (old.lamp() & 1) == 0) && old != null) CasinoUi.sound(SoundEvents.BEACON_ACTIVATE, 1.4F);
        } else if (s.lamp() > 0 && lampWasOff && old != null) {
            lampOnTick = ticks;
            CasinoUi.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F);
            CasinoUi.sound(SoundEvents.NOTE_BLOCK_BELL.value(), 2.0F);
        }
        if (s.event() == 2 || s.event() == 4 || s.event() == 5 || s.event() == 6) {
            if (!s.inGame()) pendingResult = s;
        }
    }

    private PachiPayloads.State pendingResult;

    private void setCenter(int reel, int index) {
        reelPos[reel] = Math.floorMod(-index, Reels.SIZE);
        target[reel] = -1;
        spinning[reel] = false;
    }

    private int center(int reel) {
        return Math.floorMod(-Mth.floor(reelPos[reel]), Reels.SIZE);
    }

    private boolean anySpinning() {
        return spinning[0] || spinning[1] || spinning[2];
    }

    private void lever() {
        if (state == null || state.inGame() || anySpinning()) return;
        boolean free = state.replay();
        if (!free && CasinoClient.chips < (state.bonus() > 0 ? 3 : bet)) {
            message = "§cチップが足りないよ";
            return;
        }
        CasinoUi.sound(SoundEvents.LEVER_CLICK, 0.8F);
        gameAuto = auto;
        PacketDistributor.sendToServer(new PachiPayloads.Lever(pos, bet, auto));
    }

    private void stop(int reel) {
        if (!spinning[reel] || waiting[reel] || state == null || !state.inGame()) return;
        waiting[reel] = true;
        pressBase[reel] = Mth.floor(reelPos[reel]);
        pressedIndex[reel] = center(reel);
        CasinoUi.sound(SoundEvents.STONE_BUTTON_CLICK_ON, 1.4F);
        PacketDistributor.sendToServer(new PachiPayloads.Stop(pos, reel, pressedIndex[reel]));
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        switch (key) {
            case GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_DOWN -> { lever(); return true; }
            case GLFW.GLFW_KEY_Z -> { stop(0); return true; }
            case GLFW.GLFW_KEY_X -> { stop(1); return true; }
            case GLFW.GLFW_KEY_C -> { stop(2); return true; }
            case GLFW.GLFW_KEY_A -> { autoButton.onPress(); return true; }
            case GLFW.GLFW_KEY_1 -> { bet = 1; return true; }
            case GLFW.GLFW_KEY_2 -> { bet = 2; return true; }
            case GLFW.GLFW_KEY_3 -> { bet = 3; return true; }
            default -> { return super.keyPressed(key, scan, mods); }
        }
    }

    @Override
    public void tick() {
        ticks++;
        for (int i = 0; i < 3; i++) {
            if (!spinning[i]) continue;
            if (target[i] >= 0) {
                reelPos[i] = Math.min(target[i], reelPos[i] + SPEED);
                if (reelPos[i] >= target[i]) {
                    reelPos[i] = target[i];
                    spinning[i] = false;
                    waiting[i] = false;
                    target[i] = -1;
                    CasinoUi.sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1.0F + i * 0.1F);
                }
            } else if (waiting[i]) {
                // 返事を待つあいだは、すべれる所（4コマ）までゆっくり進む
                reelPos[i] = Math.min(pressBase[i] + slipMax(), reelPos[i] + SPEED * (gameAuto ? 1F : 0.5F));
            } else {
                reelPos[i] += SPEED;
            }
        }
        if (pendingResult != null && !anySpinning()) {
            showResult(pendingResult);
            pendingResult = null;
            // 連続：ボーナスがそろったときは少し長く待つ
            if (auto && autoRepeat) autoLeverAt = ticks + (winLines != 0 && state != null && state.bonus() > 0 && state.bonusOut() == 0 ? 60 : 16);
        }
        // オート：左・中・右の順に止める
        if (auto && autoStopAt >= 0 && ticks >= autoStopAt) {
            int next = -1;
            for (int i = 0; i < 3; i++) if (spinning[i] && !waiting[i]) { next = i; break; }
            if (next >= 0) {
                stop(next);
                autoStopAt = ticks + 7;
            } else {
                autoStopAt = -1;
            }
        }
        if (autoLeverAt >= 0 && ticks >= autoLeverAt) {
            autoLeverAt = -1;
            if (auto && autoRepeat) lever();
        }
        if (flashTicks > 0) flashTicks--;
        fx.tick();
        updateReach();
    }

    /** 2つ止まって、残り1つで 7 か BAR がそろうライン（テンパイ）があるか */
    private void updateReach() {
        int moving = -1, stoppedCount = 0;
        for (int i = 0; i < 3; i++) {
            if (spinning[i]) moving = i;
            else stoppedCount++;
        }
        int found = -1, sym = -1;
        if (state != null && state.inGame() && stoppedCount == 2 && moving >= 0) {
            int lines = Reels.lines(state.bonus() > 0 ? 3 : bet);
            for (int l = 0; l < lines && found < 0; l++) {
                int a = -1;
                boolean ok = true;
                for (int i = 0; i < 3 && ok; i++) {
                    if (i == moving) continue;
                    int v = Reels.visible(i, center(i), Reels.LINES[l][i]);
                    if (v != Reels.SEVEN && v != Reels.BAR) ok = false;
                    else if (a < 0) a = v;
                    else if (a != v) ok = false;
                }
                if (ok && a >= 0) { found = moving; sym = a; }
            }
        }
        if (found >= 0 && reachReel < 0) {
            reachStart = ticks;
            CasinoUi.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.4F);
            CasinoUi.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.9F);
        }
        reachReel = found;
        reachSym = sym;
        if (reachReel >= 0 && (ticks - reachStart) % 8 == 0) CasinoUi.sound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.6F);
    }

    private void celebrate(int coinsN, int confettiN, String text, int len, boolean rainbow, int flash) {
        int rx = left + 16, ry = top + 34;
        float cx = rx + (CW * 3 + 12) / 2F, cy = ry + CH * 1.5F;
        if (coinsN > 0) fx.coins(cx, cy, coinsN);
        if (confettiN > 0) fx.confetti(left, left + W, top, confettiN);
        if (text != null) fx.banner(text, len, rainbow);
        if (flash > 0) fx.flash(flash);
        fx.stars(cx, cy, 50, 12 + coinsN / 2, 0xFFFFF080);
    }

    private void showResult(PachiPayloads.State s) {
        winLines = s.wins();
        if (temple() && s.event() == 4) {
            message = s.bonus() == 1 ? "§6§l✦ 神揃い ✦ §e+ストック" + Machine.TEMPLE_STOCK : "§d§lGOD GAME 突入！";
            flashTicks = s.bonus() == 1 ? 120 : 60;
            if (s.bonus() == 1) celebrate(60, 150, "✦ 神揃い ✦", 110, true, 12);
            else celebrate(30, 90, "§d§lGOD GAME 突入！", 80, false, 8);
            CasinoUi.sound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.0F);
            CasinoUi.sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F);
            if (s.bonus() == 1) CasinoUi.sound(SoundEvents.END_PORTAL_SPAWN, 1.2F);
        } else if (s.event() == 6) {
            message = "§d§lGOD GAME 継続！ §f" + (s.lamp() / 1000) + "連";
            flashTicks = 40;
            celebrate(20, 60, "§d§l" + (s.lamp() / 1000) + "連！", 60, false, 4);
            CasinoUi.sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.3F);
        } else if (temple() && s.event() == 5) {
            message = "§eGOD GAME 終了";
            CasinoUi.sound(SoundEvents.PLAYER_LEVELUP, 1.0F);
        } else if (s.event() == 4) {
            message = s.bonus() == 1 ? "§6§lBIG BONUS！" : "§b§lREGULAR BONUS！";
            flashTicks = 60;
            if (s.bonus() == 1) celebrate(50, 140, "BIG BONUS!!", 100, true, 12);
            else celebrate(25, 70, "§b§lREGULAR BONUS!", 80, false, 8);
            CasinoUi.sound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.0F);
            CasinoUi.sound(SoundEvents.FIREWORK_ROCKET_TWINKLE, 1.2F);
            CasinoUi.sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F);
        } else if (s.event() == 5) {
            message = "§eボーナス終了！";
            fx.banner("§e§lおつかれさま！", 50, false);
            CasinoUi.sound(SoundEvents.PLAYER_LEVELUP, 1.0F);
        } else if (s.payout() > 0) {
            message = "§a+" + s.payout() + " 枚";
            celebrate(Math.min(40, s.payout() * 2), 0, null, 0, false, 0);
            CasinoUi.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F + Math.min(1, s.payout() / 15F));
        } else if (s.replay()) {
            message = "§bリプレイ（次は無料）";
            int rx0 = left + 16, ry0 = top + 34;
            fx.stars(rx0 + (CW * 3 + 12) / 2F, ry0 + CH * 1.5F, 50, 16, 0xFF80C0FF);
            CasinoUi.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.2F);
        } else {
            message = "";
        }
    }

    // ---------------- 描く ----------------
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
        int frame = temple() ? 0xFF1A0A2A : crown() ? 0xFF1A2A6A : 0xFF0A5A4A;
        g.fill(left - 3, top - 3, left + W + 3, top + H + 3, 0xFF0A0A10);
        g.fill(left - 2, top - 2, left + W + 2, top + H + 2, CasinoUi.GOLD);
        g.fill(left, top, left + W, top + H, frame);
        g.fill(left + 4, top + 4, left + W - 4, top + H - 4, temple() ? 0xFF2A1240 : crown() ? 0xFF22348A : 0xFF0E7A62);

        // 看板
        String title = temple() ? "§6§l✦ 黄金神殿 ✦" : crown() ? "§e§l♛ ピカッとクラウン ♛" : "§f§l☀ トロピカル・ドキドキ ☀";
        g.drawCenteredString(font, title, left + 116, top + 10, 0xFFFFFF);
        if (!crown() && !temple()) drawTropicalLamps(g, pt);

        // リール
        int rx = left + 16, ry = top + 34, rw = CW * 3 + 12, rh = CH * 3;
        g.fill(rx - 4, ry - 4, rx + rw + 4, ry + rh + 4, 0xFF101010);
        for (int i = 0; i < 3; i++) {
            int x = rx + i * (CW + 6);
            g.fill(x, ry, x + CW, ry + rh, 0xFFF8F4E8);
            g.enableScissor(x, ry, x + CW, ry + rh);
            float p = reelPos[i];
            if (spinning[i]) {
                if (target[i] >= 0) p += Math.min(SPEED * pt, Math.max(0, target[i] - reelPos[i]));
                else if (waiting[i]) p = Math.min(pressBase[i] + slipMax(), p + SPEED * (gameAuto ? 1F : 0.5F) * pt);
                else p += SPEED * pt;
            }
            int base = Mth.floor(p);
            float frac = p - base;
            int c = Math.floorMod(-base, Reels.SIZE);
            for (int k = -2; k <= 2; k++) {
                int sym = Reels.at(i, c + k);
                drawSymbol(g, sym, x, (int) (ry + CH + k * CH + frac * CH));
            }
            g.disableScissor();
            // 回っているときは少し暗くして速さを出す
            if (spinning[i]) g.fill(x, ry, x + CW, ry + rh, 0x22000000);
        }
        // ライン
        int lines = Reels.lines(state != null && state.bonus() > 0 ? 3 : bet);
        for (int l = 0; l < lines; l++) {
            boolean hit = (winLines & (1 << l)) != 0 && (ticks / 4) % 2 == 0;
            int col = LINE_COLOR[l][0];
            int ly0 = ry + CH * Reels.LINES[l][0] + CH / 2, ly2 = ry + CH * Reels.LINES[l][2] + CH / 2;
            g.fill(rx - 9, ly0 - 1, rx - 5, ly0 + 1, col);
            g.fill(rx + rw + 5, ly2 - 1, rx + rw + 9, ly2 + 1, col);
            if (hit) drawLine(g, rx, ly0, rx + rw, ly2, col);
        }

        // クラウンのランプ（リールの左下）
        if (crown()) drawCrownLamp(g, left + 16, top + 120, pt);

        // 情報
        int ix = left + 160, iy = top + 34;
        g.fill(ix - 4, iy - 4, left + W - 12, iy + 104, 0xAA000000);
        g.drawString(font, "§7チップ", ix, iy, 0xFFFFFF);
        g.drawString(font, "§e" + CasinoUi.fmt(CasinoClient.chips), ix + 50, iy, 0xFFFFFF);
        g.drawString(font, "§7かけ", ix, iy + 12, 0xFFFFFF);
        g.drawString(font, state != null && state.replay() ? "§bリプレイ" : "§f" + (state != null && state.bonus() > 0 ? 3 : bet) + "枚（" + lines + "ライン）", ix + 50, iy + 12, 0xFFFFFF);
        if (state != null) {
            g.drawString(font, "§7ゲーム数", ix, iy + 28, 0xFFFFFF);
            g.drawString(font, "§f" + state.games() + " §8/ 天井" + machine.ceiling(), ix + 50, iy + 28, 0xFFFFFF);
            g.drawString(font, temple() ? "§6神揃い §f" + state.big() + "  §dGOD §f" + state.reg() : "§6BIG §f" + state.big() + "  §bREG §f" + state.reg(), ix, iy + 40, 0xFFFFFF);
            if (temple() && (state.lamp() % 1000) / 2 > 0) g.drawString(font, "§eストック §f" + (state.lamp() % 1000) / 2, ix, iy + 50, 0xFFFFFF);
            if (temple() && state.bonus() == 0 && (state.lamp() & 1) == 1 && (ticks / 10) % 2 == 0) g.drawString(font, "§d神の気配…", ix, iy + 70, 0xFFFFFF);
            if (state.bonus() > 0) {
                boolean blink = (ticks / 6) % 2 == 0;
                g.drawString(font, (temple() ? (state.bonus() == 1 ? "§6§l神揃い" : "§d§lGOD GAME " + Math.max(1, state.lamp() / 1000) + "連") : state.bonus() == 1 ? "§6§lBIG" : "§b§lREG") + (blink ? " §e★" : ""), ix, iy + 58, 0xFFFFFF);
                g.drawString(font, "§f" + state.bonusOut() + " / " + state.bonusTarget() + " 枚", ix, iy + 70, 0xFFFFFF);
            }
        }
        g.drawString(font, message, ix, iy + 88, 0xFFFFFF);
        g.drawString(font, "§8Space：レバー  Z/X/C：ストップ  1〜3：かけ枚数  A：オート", left + 16, top + H - 44, 0xFFFFFF);

        boolean canLever = state != null && !state.inGame() && !anySpinning();
        leverButton.active = canLever;
        for (int i = 0; i < 3; i++) stopButtons[i].active = spinning[i] && !waiting[i] && state != null && state.inGame();
        if (flashTicks > 0 && (flashTicks / 3) % 2 == 0) g.fill(left, top, left + W, top + H, 0x30FFFF80);
        // ボーナス中：枠のまわりをランプが走る
        if (state != null && state.bonus() > 0)
            CasinoFx.chase(g, left - 1, top - 1, W + 1, H + 1, ticks, state.bonus() == 1 ? CasinoFx.rainbow(ticks * 20) : 0xFF80D0FF, 0xFF303040, 9);
        // リーチ目：残りのリールが光ってドキドキ
        if (reachReel >= 0) {
            int x = rx + reachReel * (CW + 6);
            int col = (ticks / 3) % 2 == 0 ? (reachSym == Reels.SEVEN ? 0xFFFF3030 : 0xFFFFFFFF) : 0xFFFFD040;
            g.fill(x - 2, ry - 2, x + CW + 2, ry, col);
            g.fill(x - 2, ry + rh, x + CW + 2, ry + rh + 2, col);
            g.fill(x - 2, ry, x, ry + rh, col);
            g.fill(x + CW, ry, x + CW + 2, ry + rh, col);
            float sc = 1.3F + Mth.sin((ticks + pt) * 0.6F) * 0.15F;
            g.pose().pushPose();
            g.pose().translate(rx + rw / 2F, ry - 10, 300);
            g.pose().scale(sc, sc, 1);
            g.drawCenteredString(font, reachSym == Reels.SEVEN ? "§c§l7 リーチ！！" : "§f§lBAR リーチ！", 0, 0, 0xFFFFFF);
            g.pose().popPose();
        }
        super.render(g, mx, my, pt);
        fx.render(g, font, left + W / 2, top + 70, pt, left, top, left + W, top + H);
    }

    private void drawLine(GuiGraphics g, int x0, int y0, int x1, int y1, int col) {
        int n = Math.max(1, Math.abs(x1 - x0));
        for (int i = 0; i <= n; i += 2) {
            int x = x0 + (x1 - x0) * i / n, y = y0 + (y1 - y0) * i / n;
            g.fill(x, y - 1, x + 2, y + 1, col);
        }
    }

    private void drawCrownLamp(GuiGraphics g, int x, int y, float pt) {
        boolean on = state != null && state.lamp() > 0;
        int w = 52, h = 22;
        g.fill(x, y, x + w, y + h, 0xFF101018);
        int body = on ? lampColor(state.lamp(), pt) : 0xFF3A3A48;
        // 王冠の形
        g.fill(x + 4, y + 10, x + w - 4, y + h - 3, body);
        for (int i = 0; i < 3; i++) {
            int cx = x + 8 + i * 18;
            g.fill(cx, y + 4, cx + 4, y + 10, body);
        }
        if (on) {
            g.drawCenteredString(font, "§l§fピカッ", x + w / 2, y + 11, 0xFFFFFF);
            if (ticks - lampOnTick < 30 && (ticks / 2) % 2 == 0) g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0x40FFFFFF);
        }
    }

    private void drawTropicalLamps(GuiGraphics g, float pt) {
        boolean on = state != null && state.lamp() > 0;
        int y = top + 22;
        for (int i = 0; i < 5; i++) {
            int x = left + 52 + i * 24;
            int col = 0xFF2A3A30;
            if (on) {
                int phase = (ticks / 3 + i) % 5;
                col = state.lamp() == 4 ? rainbow(i * 50 + ticks * 12) : phase < 3 ? lampColor(state.lamp(), pt) : 0xFF603030;
            }
            g.fill(x, y, x + 18, y + 8, 0xFF101010);
            g.fill(x + 1, y + 1, x + 17, y + 7, col);
        }
    }

    private int lampColor(int kind, float pt) {
        return switch (kind) {
            case 1 -> 0xFFFF3030;
            case 2 -> 0xFF30A0FF;
            case 3 -> 0xFF40FF60;
            default -> rainbow(ticks * 12);
        };
    }

    private static int rainbow(int deg) {
        float h = (deg % 360) / 360F;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(h, 0.8F, 1F) & 0xFFFFFF;
    }

    private void drawSymbol(GuiGraphics g, int sym, int x, int y) {
        int cx = x + CW / 2;
        switch (sym) {
            case Reels.SEVEN -> {
                g.pose().pushPose();
                g.pose().translate(cx, y + 5, 0);
                g.pose().scale(2.2F, 2.2F, 1);
                g.drawCenteredString(font, "§4§l7", 1, 1, 0xFFFFFF);
                g.drawCenteredString(font, "§c§l7", 0, 0, 0xFFFFFF);
                g.pose().popPose();
            }
            case Reels.BAR -> {
                g.fill(x + 4, y + 7, x + CW - 4, y + CH - 7, 0xFF101010);
                g.drawCenteredString(font, "§f§lBAR", cx, y + 9, 0xFFFFFF);
            }
            case Reels.REPLAY -> {
                g.fill(x + 5, y + 6, x + CW - 5, y + CH - 6, 0xFF2A6AE0);
                g.drawCenteredString(font, "§f§lRE", cx, y + 9, 0xFFFFFF);
            }
            default -> {
                g.pose().pushPose();
                g.pose().translate(cx - 11, y + 2, 0);
                g.pose().scale(1.375F, 1.375F, 1);
                g.renderItem(ICON[sym], 0, 0);
                g.pose().popPose();
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
