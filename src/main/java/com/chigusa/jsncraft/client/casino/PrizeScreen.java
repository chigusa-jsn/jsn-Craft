package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoGame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

/** 景品交換所：景品をクリックでチップと交換。管理者は「編集」で景品を並べる。 */
public class PrizeScreen extends MiniGameScreen {
    private static final int CW = 38, CH = 40, COLS = 9;
    private final ItemStack[] items = new ItemStack[27];
    private final int[] price = new int[27], stock = new int[27];
    private boolean isOp, editing;
    private int selected = -1, lastBuy = -100;
    private EditBox priceBox, stockBox;
    private String key = "";

    public PrizeScreen(BlockPos pos) {
        super("景品交換所", pos, CasinoGame.PRIZE, 362, 232);
        java.util.Arrays.fill(items, ItemStack.EMPTY);
    }

    @Override
    protected void init() {
        super.init();
        key = "";
        rebuild();
    }

    @Override
    public void tick() {
        super.tick();
        if (ticks % 20 == 0) act("poll");
    }

    @Override
    protected void onData(CompoundTag d) {
        if (!d.contains("entries")) return;
        isOp = d.getBoolean("op");
        ListTag l = d.getList("entries", Tag.TAG_COMPOUND);
        var reg = Minecraft.getInstance().level.registryAccess();
        for (int i = 0; i < 27; i++) {
            CompoundTag c = i < l.size() ? l.getCompound(i) : new CompoundTag();
            items[i] = c.contains("item") ? ItemStack.parseOptional(reg, c.getCompound("item")) : ItemStack.EMPTY;
            price[i] = c.getInt("price");
            stock[i] = c.contains("stock") ? c.getInt("stock") : -1;
        }
        rebuild();
    }

    private void rebuild() {
        if (width == 0) return;
        String k = isOp + "|" + editing;
        if (k.equals(key)) return;
        key = k;
        String pv = priceBox == null ? "" : priceBox.getValue(), sv = stockBox == null ? "" : stockBox.getValue();
        clearWidgets();
        int y = top + h - 26, x = left + 10;
        if (isOp) addRenderableWidget(Button.builder(Component.literal(editing ? "§e編集をおわる" : "§7編集"), b -> {
            editing = !editing;
            selected = -1;
            rebuild();
        }).bounds(left + w - 84, top + 6, 76, 16).build());
        if (!editing) return;
        priceBox = new EditBox(font, x + 30, y + 1, 56, 16, Component.literal("値段"));
        priceBox.setFilter(s -> s.matches("\\d{0,7}"));
        priceBox.setValue(pv);
        addRenderableWidget(priceBox);
        stockBox = new EditBox(font, x + 124, y + 1, 40, 16, Component.literal("在庫"));
        stockBox.setFilter(s -> s.matches("\\d{0,4}"));
        stockBox.setValue(sv);
        addRenderableWidget(stockBox);
        addRenderableWidget(Button.builder(Component.literal("手持ちを置く"), b -> send("set")).bounds(x + 170, y, 70, 18).build());
        addRenderableWidget(Button.builder(Component.literal("更新"), b -> send("edit")).bounds(x + 242, y, 40, 18).build());
        addRenderableWidget(Button.builder(Component.literal("§c消す"), b -> send("clear")).bounds(x + 284, y, 40, 18).build());
    }

    private void send(String op) {
        if (selected < 0) return;
        CompoundTag d = new CompoundTag();
        d.putString("op", op);
        d.putInt("slot", selected);
        int p = priceBox.getValue().isEmpty() ? 1 : Integer.parseInt(priceBox.getValue());
        d.putInt("price", p);
        d.putInt("stock", stockBox.getValue().isEmpty() ? -1 : Integer.parseInt(stockBox.getValue()));
        act(d);
    }

    private int cellAt(double mx, double my) {
        int gx = left + 10, gy = top + 26;
        if (mx < gx || my < gy) return -1;
        int c = (int) ((mx - gx) / CW), r = (int) ((my - gy) / CH);
        if (c >= COLS || r >= 3) return -1;
        return r * COLS + c;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = cellAt(mx, my);
        if (i >= 0) {
            if (editing) {
                selected = i;
                if (!items[i].isEmpty()) {
                    priceBox.setValue(String.valueOf(price[i]));
                    stockBox.setValue(stock[i] < 0 ? "" : String.valueOf(stock[i]));
                }
                return true;
            }
            if (!items[i].isEmpty() && stock[i] != 0 && ticks - lastBuy > 4) {
                lastBuy = ticks;
                CompoundTag d = new CompoundTag();
                d.putString("op", "buy");
                d.putInt("slot", i);
                act(d);
                CasinoUi.sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.2F);
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
        CasinoUi.panel(g, left, top, w, h);
        g.drawString(font, "§6§l🎁 景品交換所", left + 10, top + 10, 0xFFFFFF);
        int hover = cellAt(mx, my);
        for (int i = 0; i < 27; i++) {
            int x = left + 10 + (i % COLS) * CW, y = top + 26 + (i / COLS) * CH;
            boolean empty = items[i].isEmpty(), out = !empty && stock[i] == 0;
            int bg = i == selected && editing ? 0xFF6A5A20 : i == hover && !empty ? 0xFF2A4A3A : 0xFF0A2A1A;
            g.fill(x + 1, y + 1, x + CW - 1, y + CH - 1, 0xFF3A2410);
            g.fill(x + 2, y + 2, x + CW - 2, y + CH - 2, bg);
            if (empty) {
                if (editing) g.drawCenteredString(font, "§8空き", x + CW / 2, y + 16, 0xFFFFFF);
                continue;
            }
            g.renderItem(items[i], x + CW / 2 - 8, y + 4);
            g.renderItemDecorations(font, items[i], x + CW / 2 - 8, y + 4);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            String ps = "§e" + price[i] + "枚";
            float sc = font.width(ps) > CW - 4 ? (CW - 4F) / font.width(ps) : 1F;
            g.pose().pushPose();
            g.pose().translate(x + CW / 2F, y + 22, 0);
            g.pose().scale(sc, sc, 1);
            g.drawCenteredString(font, ps, 0, 0, 0xFFFFFF);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(x + CW / 2F, y + 31, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.drawCenteredString(font, out ? "§c品切れ" : stock[i] < 0 ? "§7∞" : "§7のこり" + stock[i], 0, 0, 0xFFFFFF);
            g.pose().popPose();
            if (out) g.fill(x + 2, y + 2, x + CW - 2, y + CH - 2, 0x90000000);
            g.pose().popPose();
        }
        g.drawString(font, "チップ：§e" + CasinoUi.fmt(CasinoClient.chips), left + 10, top + h - 44, 0xFFFFFF);
        if (editing) {
            g.drawString(font, "§7値段", left + 12, top + h - 21, 0xFFFFFF);
            g.drawString(font, "§7在庫", left + 106, top + h - 21, 0xFFFFFF);
            g.drawString(font, "§8" + (selected < 0 ? "マスをえらんでね（在庫が空欄なら無限）" : (selected + 1) + "番のマス（在庫が空欄なら無限）"), left + 120, top + h - 44, 0xFFFFFF);
        } else g.drawString(font, "§7景品をクリックで交換", left + 120, top + h - 44, 0xFFFFFF);
        super.render(g, mx, my, pt);
        if (hover >= 0 && !items[hover].isEmpty()) g.renderTooltip(font, items[hover], mx, my);
    }
}
