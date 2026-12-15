package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoGame;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.Random;

/** 縁日の遊び屋台の画面の土台：お金を払って始める → 遊ぶ → 結果を送る */
public abstract class FestivalScreen extends MiniGameScreen {
    protected static final int IDLE = 0, WAIT = 1, PLAY = 2, SENT = 3;
    protected int state = IDLE, playAt;
    protected Random rand = new Random();
    protected CompoundTag info = new CompoundTag();
    protected String result = "";
    private Button startButton;
    private EditBox priceBox;
    private boolean built;

    protected FestivalScreen(String title, BlockPos pos, CasinoGame game) {
        super(title, pos, game, 340, 240);
    }

    /** 遊びを始める（seed は全員ちがう） */
    protected abstract void begin(long seed);

    protected abstract void drawGame(GuiGraphics g, int mx, int my, float pt);

    protected abstract String howTo();

    @Override
    protected void init() {
        super.init();
        built = false;
        build();
    }

    private void build() {
        clearWidgets();
        startButton = addRenderableWidget(Button.builder(Component.literal("§l遊ぶ"), b -> start()).bounds(left + w - 110, top + h - 26, 100, 18).build());
        priceBox = null;
        if (info.getBoolean("op")) {
            priceBox = new EditBox(font, left + 60, top + h - 25, 60, 16, Component.empty());
            priceBox.setFilter(s -> s.matches("\\d{0,7}"));
            priceBox.setValue(String.valueOf(info.getInt("price")));
            addRenderableWidget(priceBox);
            addRenderableWidget(Button.builder(Component.literal("値段を保存"), b -> {
                CompoundTag d = new CompoundTag();
                d.putString("op", "price");
                d.putInt("price", priceBox.getValue().isEmpty() ? 10 : Integer.parseInt(priceBox.getValue()));
                act(d);
            }).bounds(left + 124, top + h - 26, 64, 18).build());
        }
        built = true;
    }

    private void start() {
        if (state != IDLE && state != SENT) return;
        state = WAIT;
        result = "";
        act("start");
    }

    protected void finish(CompoundTag d) {
        if (state != PLAY) return;
        state = SENT;
        d.putString("op", "finish");
        act(d);
    }

    @Override
    protected void onData(CompoundTag d) {
        boolean opChanged = d.getBoolean("op") != info.getBoolean("op");
        info = d;
        if (opChanged || !built) build();
        if (state == WAIT && d.contains("seed")) {
            state = PLAY;
            playAt = ticks;
            rand = new Random(d.getLong("seed"));
            begin(d.getLong("seed"));
            CasinoUi.sound(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.5F);
        }
        if (d.contains("result")) result = d.getString("result");
    }

    @Override
    public void tick() {
        super.tick();
        if (state == SENT && ticks % 10 == 0 && result.isEmpty()) act("poll");
        if (state == WAIT && ticks % 10 == 0) act("poll");
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
        CasinoUi.panel(g, left, top, w, h);
        g.drawCenteredString(font, "§6§l🏮 " + title.getString() + " 🏮", left + w / 2, top + 8, 0xFFFFFF);
        drawGame(g, mx, my, pt);
        String line = state == PLAY ? howTo() : !result.isEmpty() ? result : state == SENT ? "§7…" : "§71回 §e" + info.getString("priceText") + "§7　所持金 §f" + info.getString("wallet");
        g.drawString(font, line, left + 10, top + h - 40, 0xFFFFFF);
        if (info.getBoolean("op")) g.drawString(font, "§7値段", left + 32, top + h - 21, 0xFFFFFF);
        startButton.active = state == IDLE || state == SENT && !result.isEmpty();
        startButton.setMessage(Component.literal(state == SENT && !result.isEmpty() ? "§lもう1回" : "§l遊ぶ"));
        super.render(g, mx, my, pt);
    }
}
