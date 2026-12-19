package com.chigusa.jsncraft.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/**
 * アイテムを一覧から選ぶ画面（クリエイティブの検索のように）。名前かIDで探せる。
 * 選ぶと onPick(アイテムID, 個数) を呼んで、前の画面にもどる。
 */
public class ItemPickerScreen extends Screen {
    private static final int COLS = 12, ROWS = 7, CELL = 20;
    private static List<ItemStack> all;

    private final Screen parent;
    private final BiConsumer<ResourceLocation, Integer> onPick;
    private EditBox search, count;
    private List<ItemStack> shown = new ArrayList<>();
    private int scroll;
    private int left, top;

    public ItemPickerScreen(Screen parent, BiConsumer<ResourceLocation, Integer> onPick) {
        super(Component.literal("アイテムを選ぶ"));
        this.parent = parent;
        this.onPick = onPick;
    }

    private static List<ItemStack> all() {
        if (all == null) {
            all = new ArrayList<>();
            for (Item it : BuiltInRegistries.ITEM) if (it != Items.AIR) all.add(new ItemStack(it));
        }
        return all;
    }

    @Override
    protected void init() {
        int w = COLS * CELL + 16, h = ROWS * CELL + 62;
        left = (width - w) / 2;
        top = (height - h) / 2;
        String sv = search == null ? "" : search.getValue(), cv = count == null ? "1" : count.getValue();
        search = new EditBox(font, left + 8, top + 18, w - 70, 16, Component.literal("検索"));
        search.setHint(Component.literal("§7名前かIDで探す"));
        search.setValue(sv);
        search.setResponder(s -> refilter());
        addRenderableWidget(search);
        count = new EditBox(font, left + w - 58, top + 18, 24, 16, Component.literal("個数"));
        count.setFilter(s -> s.matches("\\d{0,2}"));
        count.setValue(cv);
        addRenderableWidget(count);
        addRenderableWidget(Button.builder(Component.literal("もどる"), b -> onClose()).bounds(left + w - 64, top + h - 22, 56, 16).build());
        setInitialFocus(search);
        refilter();
    }

    private void refilter() {
        String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        shown = new ArrayList<>();
        for (ItemStack s : all()) {
            if (q.isEmpty() || s.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)
                    || BuiltInRegistries.ITEM.getKey(s.getItem()).toString().contains(q)) shown.add(s);
        }
        scroll = 0;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int w = COLS * CELL + 16, h = ROWS * CELL + 62;
        g.drawString(font, "§lアイテムを選ぶ §7（" + shown.size() + "件）", left + 8, top + 6, 0xFFFFFF);
        g.drawString(font, "§7個", left + w - 30, top + 22, 0xFFFFFF);
        int gy = top + 40;
        ItemStack hover = null;
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                int i = (scroll + r) * COLS + c;
                int x = left + 8 + c * CELL, y = gy + r * CELL;
                boolean in = mx >= x && mx < x + CELL && my >= y && my < y + CELL;
                g.fill(x, y, x + CELL - 2, y + CELL - 2, in ? 0x80FFFFFF : 0x40000000);
                if (i < shown.size()) {
                    g.renderItem(shown.get(i), x + 1, y + 1);
                    if (in) hover = shown.get(i);
                }
            }
        }
        int rows = (shown.size() + COLS - 1) / COLS;
        if (rows > ROWS) g.drawString(font, "§7ホイールで動かす（" + (scroll + 1) + "/" + (rows - ROWS + 1) + "）", left + 8, top + h - 18, 0xFFFFFF);
        if (hover != null) g.renderTooltip(font, hover, mx, my);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
        int w = COLS * CELL + 16, h = ROWS * CELL + 62;
        g.fill(left, top, left + w, top + h, 0xF0202028);
        g.renderOutline(left, top, w, h, 0xFF707080);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int gy = top + 40;
        if (mx >= left + 8 && mx < left + 8 + COLS * CELL && my >= gy && my < gy + ROWS * CELL) {
            int c = (int) (mx - left - 8) / CELL, r = (int) (my - gy) / CELL;
            int i = (scroll + r) * COLS + c;
            if (i < shown.size()) {
                int n = 1;
                try {
                    n = Math.max(1, Math.min(64, Integer.parseInt(count.getValue())));
                } catch (NumberFormatException ignored) {
                }
                onPick.accept(BuiltInRegistries.ITEM.getKey(shown.get(i).getItem()), n);
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int rows = (shown.size() + COLS - 1) / COLS;
        scroll = Math.max(0, Math.min(Math.max(0, rows - ROWS), scroll - (int) Math.signum(sy)));
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
