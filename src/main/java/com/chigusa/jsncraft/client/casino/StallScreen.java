package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.stall.StallBlockEntity;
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

/** 露店：お客さんは商品をえらんで買う。店主は商品を並べて、売上を受け取り、看板を作る。 */
public class StallScreen extends MiniGameScreen {
    private static final int CW = 38, CH = 46, COLS = 9;
    private CompoundTag st;
    private int selected = -1;
    private String key = "";
    private EditBox priceBox, bundleBox, rentBox, daysBox;
    private final java.util.List<ItemStack> items = new java.util.ArrayList<>();

    public StallScreen(BlockPos pos) {
        super("露店", pos, CasinoGame.STALL, 362, 262);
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
        if (!d.contains("products")) return;
        st = d;
        items.clear();
        var reg = Minecraft.getInstance().level.registryAccess();
        for (Tag t : d.getList("products", Tag.TAG_COMPOUND)) items.add(ItemStack.parseOptional(reg, ((CompoundTag) t).getCompound("item")));
        if (selected >= items.size()) selected = -1;
        rebuild();
    }

    private CompoundTag product(int i) {
        return st.getList("products", Tag.TAG_COMPOUND).getCompound(i);
    }

    private void send(String op, int i) {
        CompoundTag d = new CompoundTag();
        d.putString("op", op);
        d.putInt("i", i);
        if (priceBox != null) d.putInt("price", yenToChips(priceBox));
        if (bundleBox != null) d.putInt("bundle", num(bundleBox, 1));
        if (rentBox != null) d.putInt("rent", num(rentBox, 0));
        if (daysBox != null) d.putInt("days", num(daysBox, 30));
        act(d);
    }

    /** 値段の欄は円で打つ。中ではチップ（10円＝1枚）で数えるので、10円未満は切り上げ */
    private static int yenToChips(EditBox b) {
        long yen = num(b, 10);
        return (int) Math.max(1, Math.min(Integer.MAX_VALUE, (yen + 9) / 10));
    }

    private static int num(EditBox b, int def) {
        try {
            return b.getValue().isEmpty() ? def : Integer.parseInt(b.getValue());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private EditBox box(int x, int y, int w, String value, int digits) {
        EditBox b = new EditBox(font, x, y, w, 16, Component.empty());
        b.setFilter(s -> s.matches("\\d{0," + digits + "}"));
        b.setValue(value);
        addRenderableWidget(b);
        return b;
    }

    private void rebuild() {
        if (st == null || width == 0) return;
        boolean rented = st.getBoolean("rented"), owner = st.getBoolean("owner"), op = st.getBoolean("op");
        String k = rented + "|" + owner + "|" + op + "|" + (selected >= 0);
        if (k.equals(key)) return;
        key = k;
        String pv = priceBox == null ? "" : priceBox.getValue(), bv = bundleBox == null ? "1" : bundleBox.getValue();
        clearWidgets();
        priceBox = bundleBox = rentBox = daysBox = null;
        int y1 = top + h - 46, y2 = top + h - 24, x = left + 10;
        if (!rented) {
            addRenderableWidget(Button.builder(Component.literal("§l借りる"), b -> send("rent", 0)).bounds(left + w / 2 - 40, top + 120, 80, 20).build());
        } else if (owner) {
            priceBox = box(x + 30, y1 + 1, 56, pv, 8);
            bundleBox = box(x + 126, y1 + 1, 28, bv, 2);
            addRenderableWidget(Button.builder(Component.literal("手持ちを商品に"), b -> send("add", 0)).bounds(x + 160, y1, 86, 18).build());
            if (selected >= 0) {
                addRenderableWidget(Button.builder(Component.literal("値段を変える"), b -> send("price", selected)).bounds(x + 250, y1, 92, 18).build());
                addRenderableWidget(Button.builder(Component.literal("補充"), b -> send("refill", selected)).bounds(x, y2, 40, 18).build());
                addRenderableWidget(Button.builder(Component.literal("在庫を引き取る"), b -> send("take", selected)).bounds(x + 42, y2, 80, 18).build());
                addRenderableWidget(Button.builder(Component.literal("§c商品をおろす"), b -> {
                    send("remove", selected);
                    selected = -1;
                }).bounds(x + 124, y2, 74, 18).build());
            }
            addRenderableWidget(Button.builder(Component.literal("§a売上を受け取る"), b -> send("collect", 0)).bounds(x + 200, y2, 82, 18).build());
            addRenderableWidget(Button.builder(Component.literal("§e看板を作る"), b -> minecraft.setScreen(new StallSignScreen(this, st)))
                    .bounds(left + w - 84, top + 6, 76, 16).build());
            addRenderableWidget(Button.builder(Component.literal("§8解約"), b -> send("cancel", 0)).bounds(x + 284, y2, 58, 18).build());
        } else {
            if (selected >= 0) addRenderableWidget(Button.builder(Component.literal("§l買う"), b -> {
                send("buy", selected);
                CasinoUi.sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.2F);
            }).bounds(left + w - 90, y2, 80, 18).build());
        }
        if (op && (!rented || !owner)) {
            int oy = rented ? top + 6 : top + 160;
            int ox = rented ? left + w - 230 : left + 70;
            rentBox = box(ox + 30, oy, 50, String.valueOf(st.getInt("rent")), 7);
            daysBox = box(ox + 110, oy, 28, String.valueOf(st.getInt("days")), 3);
            addRenderableWidget(Button.builder(Component.literal("保存"), b -> send("config", 0)).bounds(ox + 142, oy - 1, 36, 18).build());
            if (rented) addRenderableWidget(Button.builder(Component.literal("§c終了"), b -> send("evict", 0)).bounds(ox + 180, oy - 1, 36, 18).build());
        }
    }

    private void sendRaw(CompoundTag d) {
        act(d);
    }

    void saveSign(CompoundTag d) {
        d.putString("op", "sign");
        sendRaw(d);
    }

    private static String shortPrice(String t) {
        return t.replace("コイン", "").replace("枚", "");
    }

    private int cellAt(double mx, double my) {
        int gx = left + 10, gy = top + 40;
        if (mx < gx || my < gy || st == null) return -1;
        int c = (int) ((mx - gx) / CW), r = (int) ((my - gy) / CH);
        if (c >= COLS || r >= 2) return -1;
        int i = r * COLS + c;
        return i < items.size() ? i : -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = cellAt(mx, my);
        if (i >= 0) {
            selected = i;
            if (priceBox != null) priceBox.setValue(String.valueOf(10L * product(i).getInt("price")));
            rebuild();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
        CasinoUi.panel(g, left, top, w, h);
        if (st == null) {
            g.drawCenteredString(font, "§7読みこみ中…", left + w / 2, top + h / 2, 0xFFFFFF);
            super.render(g, mx, my, pt);
            return;
        }
        boolean rented = st.getBoolean("rented"), owner = st.getBoolean("owner");
        if (!rented) {
            g.drawCenteredString(font, "§6§l🏮 空き屋台", left + w / 2, top + 30, 0xFFFFFF);
            g.drawCenteredString(font, "§f家賃：§e" + st.getString("rentText") + " §f／ " + st.getInt("days") + "日間", left + w / 2, top + 60, 0xFFFFFF);
            g.drawCenteredString(font, "§7商品は " + st.getInt("cap") + " 種類まで並べられます。露店は1人1つまで。", left + w / 2, top + 78, 0xFFFFFF);
            g.drawCenteredString(font, "§7期限が来たら、残った商品と売上は持ち主にもどります。", left + w / 2, top + 92, 0xFFFFFF);
            if (st.getBoolean("op")) {
                g.drawString(font, "§7管理者：家賃", left + 30, top + 164, 0xFFFFFF);
                g.drawString(font, "§7日数", left + 154, top + 164, 0xFFFFFF);
            }
            super.render(g, mx, my, pt);
            return;
        }
        String name = st.getString("l1").isEmpty() ? st.getString("ownerName") + "の店" : st.getString("l1");
        g.drawString(font, "§6§l🏮 " + name, left + 10, top + 10, 0xFFFFFF);
        long days = st.getLong("left") / StallBlockEntity.DAY_MS, hours = st.getLong("left") / 3_600_000 % 24;
        String left2 = st.getLong("left") < 0 ? "管理者の店（期限なし）" : "のこり " + days + "日" + hours + "時間";
        g.drawString(font, "§7店主：" + st.getString("ownerName") + "　" + left2, left + 10, top + 24, 0xFFFFFF);
        int cap = st.getInt("cap"), hover = cellAt(mx, my);
        for (int i = 0; i < cap; i++) {
            int x = left + 10 + (i % COLS) * CW, y = top + 40 + (i / COLS) * CH;
            boolean has = i < items.size();
            g.fill(x + 1, y + 1, x + CW - 1, y + CH - 1, 0xFF3A2410);
            g.fill(x + 2, y + 2, x + CW - 2, y + CH - 2, i == selected ? 0xFF6A5A20 : i == hover ? 0xFF2A4A3A : 0xFF0A2A1A);
            if (!has) continue;
            CompoundTag p = product(i);
            ItemStack s = items.get(i);
            int stock = p.getInt("stock"), per = Math.max(1, s.getCount());
            g.renderItem(s, x + CW / 2 - 8, y + 4);
            g.renderItemDecorations(font, s, x + CW / 2 - 8, y + 4);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            String ps = "§e" + shortPrice(p.getString("priceText"));
            float sc = Math.min(1F, (CW - 4F) / Math.max(1, font.width(ps)));
            g.pose().pushPose();
            g.pose().translate(x + CW / 2F, y + 23, 0);
            g.pose().scale(sc, sc, 1);
            g.drawCenteredString(font, ps, 0, 0, 0xFFFFFF);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(x + CW / 2F, y + 34, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.drawCenteredString(font, stock < per ? "§c売り切れ" : "§7のこり" + stock / per, 0, 0, 0xFFFFFF);
            g.pose().popPose();
            if (stock < per) g.fill(x + 2, y + 2, x + CW - 2, y + CH - 2, 0x90000000);
            g.pose().popPose();
        }
        // 下の情報
        int iy = top + 40 + 2 * CH + 6;
        if (selected >= 0 && selected < items.size()) {
            CompoundTag p = product(selected);
            ItemStack s = items.get(selected);
            g.drawString(font, "§f" + s.getHoverName().getString() + " ×" + s.getCount() + "　§e" + p.getString("priceText"), left + 10, iy, 0xFFFFFF);
        } else g.drawString(font, owner ? "§7商品にしたいアイテムを手に持って「手持ちを商品に」" : "§7商品をえらんでね", left + 10, iy, 0xFFFFFF);
        if (owner) {
            g.drawString(font, "§a売上：" + st.getString("earningsText"), left + 10, iy + 12, 0xFFFFFF);
            g.drawString(font, "§7値段(円)", left + 12, top + h - 41, 0xFFFFFF);
            g.drawString(font, "§71回の数", left + 100, top + h - 41, 0xFFFFFF);
            g.drawString(font, "§8（値段は10円単位）", left + 120, iy + 12, 0xFFFFFF);
        } else if (st.getBoolean("op")) g.drawString(font, "§7家賃", left + w - 230, top + 10, 0xFFFFFF);
        super.render(g, mx, my, pt);
        if (hover >= 0) g.renderTooltip(font, items.get(hover), mx, my);
        if (st.getBoolean("op") && rented && !owner) g.drawString(font, "§7日", left + w - 126, top + 10, 0xFFFFFF);
    }
}
