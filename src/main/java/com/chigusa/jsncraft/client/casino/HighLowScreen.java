package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.game.HighLow;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/** ハイ＆ロー：次のカードが上か下か */
public class HighLowScreen extends MiniGameScreen {
    private int betIndex = 2, flipAt = -100, prev = 0, card = 0, wins, bet, suit, prevSuit;
    private long pot;
    private boolean playing, waiting;
    private String message = "§7かけを選んで「スタート」";
    private Button betButton, startButton, highButton, lowButton, takeButton;

    public HighLowScreen(BlockPos pos) {
        super("ハイ＆ロー", pos, CasinoGame.HIGHLOW, 300, 214);
    }

    @Override
    protected void init() {
        super.init();
        int y = top + h - 26;
        betButton = addRenderableWidget(Button.builder(betLabel(), b -> {
            betIndex = (betIndex + 1) % HighLow.BETS.length;
            b.setMessage(betLabel());
        }).bounds(left + 12, y, 70, 18).build());
        startButton = addRenderableWidget(Button.builder(Component.literal("§lスタート"), b -> start()).bounds(left + 86, y, 60, 18).build());
        takeButton = addRenderableWidget(Button.builder(Component.literal("§l受け取る"), b -> send("take")).bounds(left + 150, y, 138, 18).build());
        highButton = addRenderableWidget(Button.builder(Component.literal("▲ ハイ"), b -> send("high")).bounds(left + 200, top + 64, 88, 22).build());
        lowButton = addRenderableWidget(Button.builder(Component.literal("▼ ロー"), b -> send("low")).bounds(left + 200, top + 92, 88, 22).build());
    }

    private Component betLabel() {
        return Component.literal("かけ：§e" + HighLow.BETS[betIndex]);
    }

    private void start() {
        if (playing || waiting) return;
        if (CasinoClient.chips < HighLow.BETS[betIndex]) {
            message = "§cチップが足りないよ";
            return;
        }
        CompoundTag d = new CompoundTag();
        d.putString("op", "start");
        d.putInt("bet", HighLow.BETS[betIndex]);
        act(d);
        waiting = true;
    }

    private void send(String op) {
        if (!playing || waiting || animating()) return;
        act(op);
        waiting = true;
    }

    private boolean animating() {
        return ticks - flipAt < 10;
    }

    @Override
    protected void onData(CompoundTag d) {
        waiting = false;
        String ev = d.getString("ev");
        if (ev.equals("noChips")) {
            message = "§cチップが足りないよ";
            return;
        }
        if (!d.contains("card")) return;
        boolean newCard = !ev.isEmpty() && !ev.equals("take");
        if (newCard) {
            prev = d.contains("prev") ? d.getInt("prev") : 0;
            prevSuit = suit;
            suit = (int) (Math.random() * 4);
            flipAt = ticks;
            CasinoUi.sound(SoundEvents.BOOK_PAGE_TURN, 1.2F);
        }
        card = d.getInt("card");
        playing = d.getBoolean("playing");
        wins = d.getInt("wins");
        bet = d.getInt("bet");
        pot = d.getLong("pot");
        message = switch (ev) {
            case "start" -> "§f上か下か、どっち？";
            case "win" -> "§a§l当たり！ §f続ける？ それとも受け取る？";
            case "push" -> "§e同じ数字… 引き分け。もう一回！";
            case "lose" -> "§cはずれ… §7-" + bet + "枚";
            case "take" -> "§a受け取った！ §e+" + d.getLong("paid") + "枚";
            case "auto" -> "§6§l" + wins + "連勝！ §e+" + d.getLong("paid") + "枚 §7（上限で自動受け取り）";
            default -> playing ? "§f上か下か、どっち？" : message;
        };
        if (ev.equals("win")) CasinoUi.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.0F + wins * 0.1F);
        if (ev.equals("lose")) CasinoUi.sound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7F);
        if (ev.equals("auto") || ev.equals("take")) CasinoUi.sound(SoundEvents.PLAYER_LEVELUP, 1.2F);
    }

    private static String mult(int m10) {
        return m10 % 10 == 0 ? String.valueOf(m10 / 10) : m10 / 10 + "." + m10 % 10;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
        CasinoUi.panel(g, left, top, w, h);
        g.drawCenteredString(font, "§6§l▲ ハイ＆ロー ▼", left + w / 2, top + 10, 0xFFFFFF);
        g.drawCenteredString(font, "§7当たりにくいほど高い倍率・最大" + HighLow.MAX_WINS + "連勝 or かけの" + HighLow.CAP + "倍まで", left + w / 2, top + 22, 0xFFFFFF);
        // 前のカード
        if (prev > 0) {
            g.drawString(font, "§7前", left + 22, top + 44, 0xFFFFFF);
            card(g, left + 16, top + 56, 34, 50, prev, prevSuit, false);
        }
        // いまのカード（めくる）
        int cx = left + 76, cy = top + 40, cw = 64, ch = 90;
        float f = Math.min(1, (ticks - flipAt + pt) / 10F);
        if (card == 0) card(g, cx, cy, cw, ch, 1, 0, true);
        else if (f < 0.5F) {
            int ww = (int) (cw * (1 - f * 2));
            card(g, cx + (cw - ww) / 2, cy, Math.max(1, ww), ch, card, suit, true);
        } else {
            int ww = (int) (cw * (f * 2 - 1));
            card(g, cx + (cw - ww) / 2, cy, Math.max(1, ww), ch, card, suit, ww < 20);
        }
        // 倍率
        if (playing && card > 0) {
            int hi = HighLow.mult10(card, true), lo = HighLow.mult10(card, false);
            highButton.setMessage(Component.literal(hi == 0 ? "§8▲ ハイ（なし）" : "▲ ハイ §e×" + mult(hi)));
            lowButton.setMessage(Component.literal(lo == 0 ? "§8▼ ロー（なし）" : "▼ ロー §e×" + mult(lo)));
            highButton.active = hi > 0 && !waiting && !animating();
            lowButton.active = lo > 0 && !waiting && !animating();
        } else {
            highButton.setMessage(Component.literal("§8▲ ハイ"));
            lowButton.setMessage(Component.literal("§8▼ ロー"));
            highButton.active = false;
            lowButton.active = false;
        }
        // 連勝と賞金
        int sx = left + 156, sy = top + 140;
        g.drawString(font, "§f連勝", sx - 4, sy - 16, 0xFFFFFF);
        for (int i = 0; i < HighLow.MAX_WINS; i++) {
            int x = sx + 26 + i * 14;
            g.fill(x, sy - 17, x + 10, sy - 7, 0xFF202020);
            g.fill(x + 1, sy - 16, x + 9, sy - 8, i < wins ? 0xFFF0C030 : 0xFF3A3A3A);
        }
        g.drawString(font, "§fいまの賞金：§e§l" + CasinoUi.fmt(pot) + "枚", sx - 4, sy, 0xFFFFFF);
        g.drawString(font, "チップ：§e" + CasinoUi.fmt(CasinoClient.chips), left + 12, top + h - 52, 0xFFFFFF);
        g.drawString(font, message, left + 12, top + h - 40, 0xFFFFFF);
        startButton.active = !playing && !waiting;
        betButton.active = !playing && !waiting;
        takeButton.active = playing && wins > 0 && !waiting && !animating();
        takeButton.setMessage(Component.literal(playing && wins > 0 ? "§l受け取る §e" + pot + "枚" : "§8受け取る"));
        super.render(g, mx, my, pt);
    }
}
