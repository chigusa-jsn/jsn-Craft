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

/** ショップNPC：「買う」と「売る」の2つのたな。OP は「編集」で品物・値段・名前・見た目を決める。 */
public class ShopNpcScreen extends MiniGameScreen {
    private static final int CW = 38, CH = 44, COLS = 9;
    private int eid;
    private CompoundTag st;
    private boolean sellTab, editing, slim;
    private int selected = -1;
    private String key = "";
    private EditBox priceBox, stockBox, nameBox, skinBox;
    private final java.util.List<ItemStack> sellItems = new java.util.ArrayList<>(), buyItems = new java.util.ArrayList<>();

    public ShopNpcScreen(int eid) {
        super("お店", BlockPos.ZERO, CasinoGame.NPC_SHOP, 362, 262);
        this.eid = eid;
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
        if (ticks % 20 == 0 && eid >= 0) act("poll");
    }

    @Override
    protected void act(CompoundTag d) {
        d.putInt("eid", eid);
        super.act(d);
    }

    @Override
    protected void onData(CompoundTag d) {
        if (!d.contains("sell")) return;
        boolean first = st == null;
        st = d;
        eid = d.getInt("eid");
        var reg = Minecraft.getInstance().level.registryAccess();
        read(d.getList("sell", Tag.TAG_COMPOUND), sellItems, reg);
        read(d.getList("buy", Tag.TAG_COMPOUND), buyItems, reg);
        if (first) slim = d.getBoolean("slim");
        if (selected >= list().size() && !editing) selected = -1;
        rebuild();
    }

    private static void read(ListTag l, java.util.List<ItemStack> out, net.minecraft.core.HolderLookup.Provider reg) {
        out.clear();
        for (Tag t : l) out.add(ItemStack.parseOptional(reg, ((CompoundTag) t).getCompound("item")));
    }

    private java.util.List<ItemStack> list() {
        return sellTab ? buyItems : sellItems;
    }

    private CompoundTag offer(int i) {
        return st.getList(sellTab ? "buy" : "sell", Tag.TAG_COMPOUND).getCompound(i);
    }

    /** 値段の欄は円で打つ。中ではチップ（10円＝1枚）で数えるので、10円未満は切り上げ */
    private static int yenToChips(EditBox b) {
        long yen = num(b, 10);
        return (int) Math.max(1, Math.min(Integer.MAX_VALUE, (yen + 9) / 10));
    }

    private static int num(EditBox b, int def) {
        try {
            return b == null || b.getValue().isEmpty() ? def : Integer.parseInt(b.getValue());
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private EditBox qtyBox;

    private int qty() {
        return Math.max(1, Math.min(999, num(qtyBox, 1)));
    }

    /** ＋－：シフトを押しながらだと 10 ずつ */
    private void addQty(int d) {
        if (qtyBox == null) return;
        int step = hasShiftDown() ? 10 : 1;
        qtyBox.setValue(String.valueOf(Math.max(1, Math.min(999, qty() + d * step))));
    }

    private void send(String op) {
        CompoundTag d = new CompoundTag();
        d.putString("op", op);
        d.putInt("i", selected);
        d.putInt("price", yenToChips(priceBox));
        d.putInt("stock", stockBox == null || stockBox.getValue().isEmpty() ? -1 : num(stockBox, -1));
        act(d);
    }

    private EditBox box(int x, int y, int w, String v, String filter, int max) {
        EditBox b = new EditBox(font, x, y, w, 16, Component.empty());
        b.setMaxLength(max);
        if (filter != null) b.setFilter(s -> s.matches(filter));
        b.setValue(v);
        addRenderableWidget(b);
        return b;
    }

    private void rebuild() {
        if (st == null || width == 0) return;
        boolean op = st.getBoolean("op");
        String k = op + "|" + editing + "|" + sellTab + "|" + (selected >= 0) + "|" + slim;
        if (k.equals(key)) return;
        key = k;
        String pv = priceBox == null ? "" : priceBox.getValue(), sv = stockBox == null ? "" : stockBox.getValue();
        String nv = nameBox == null ? st.getString("name") : nameBox.getValue(), kv = skinBox == null ? st.getString("skin") : skinBox.getValue();
        clearWidgets();
        priceBox = stockBox = nameBox = skinBox = null;
        qtyBox = null;
        addRenderableWidget(Button.builder(Component.literal((sellTab ? "§7" : "§e§l") + "買う"), b -> tab(false)).bounds(left + 10, top + 22, 60, 16).build());
        addRenderableWidget(Button.builder(Component.literal((sellTab ? "§e§l" : "§7") + "売る"), b -> tab(true)).bounds(left + 72, top + 22, 60, 16).build());
        if (op) addRenderableWidget(Button.builder(Component.literal(editing ? "§e編集をおわる" : "§7編集"), b -> {
            editing = !editing;
            selected = -1;
            rebuild();
        }).bounds(left + w - 84, top + 6, 76, 16).build());
        int y1 = top + h - 46, y2 = top + h - 24, x = left + 10;
        if (editing) {
            priceBox = box(x + 30, y1 + 1, 56, pv, "\\d{0,8}", 8);
            if (!sellTab) stockBox = box(x + 124, y1 + 1, 40, sv, "\\d{0,5}", 5);
            String suf = sellTab ? "Buy" : "Sell";
            addRenderableWidget(Button.builder(Component.literal("手持ち"), b -> send("set" + suf)).bounds(x + 170, y1, 36, 18).build());
            // 一覧から選ぶ（クリエイティブのように検索できる）
            addRenderableWidget(Button.builder(Component.literal("一覧"), b -> {
                int price = yenToChips(priceBox), stock = stockBox == null || stockBox.getValue().isEmpty() ? -1 : num(stockBox, -1), idx = selected;
                minecraft.setScreen(new com.chigusa.jsncraft.client.ItemPickerScreen(this, (id, n) -> {
                    CompoundTag d = new CompoundTag();
                    d.putString("op", "set" + suf);
                    d.putInt("i", idx);
                    d.putInt("price", price);
                    d.putInt("stock", stock);
                    d.putString("item", id.toString());
                    d.putInt("count", n);
                    act(d);
                }));
            }).bounds(x + 207, y1, 36, 18).build());
            addRenderableWidget(Button.builder(Component.literal("更新"), b -> send("edit" + suf)).bounds(x + 244, y1, 40, 18).build());
            addRenderableWidget(Button.builder(Component.literal("§c消す"), b -> {
                send("del" + suf);
                selected = -1;
            }).bounds(x + 286, y1, 40, 18).build());
            nameBox = box(x + 30, y2 + 1, 70, nv, null, 32);
            addRenderableWidget(Button.builder(Component.literal("◀"), b -> cycleSkin(-1)).bounds(x + 136, y2, 14, 18).build());
            skinBox = box(x + 151, y2 + 1, 66, kv, null, 48);
            addRenderableWidget(Button.builder(Component.literal("▶"), b -> cycleSkin(1)).bounds(x + 218, y2, 14, 18).build());
            addRenderableWidget(Button.builder(Component.literal(slim ? "細腕" : "太腕"), b -> {
                slim = !slim;
                rebuild();
            }).bounds(x + 234, y2, 30, 18).build());
            addRenderableWidget(Button.builder(Component.literal("見た目を保存"), b -> {
                CompoundTag d = new CompoundTag();
                d.putString("op", "look");
                d.putString("name", nameBox.getValue());
                d.putString("skin", skinBox.getValue());
                d.putBoolean("slim", slim);
                act(d);
            }).bounds(x + 266, y2, 76, 18).build());
            addRenderableWidget(Button.builder(Component.literal("§6屋台セット"), b -> act("preset")).bounds(left + w - 166, top + 6, 78, 16).build());
            return;
        }
        if (selected >= 0) {
            if (!sellTab) {
                // 買う数：－／数／＋（1〜999）
                String qv = qtyBox == null ? "1" : qtyBox.getValue();
                addRenderableWidget(Button.builder(Component.literal("－"), b -> addQty(-1)).bounds(left + w - 172, y2, 16, 18).build());
                qtyBox = box(left + w - 154, y2 + 1, 30, qv, "\\d{0,3}", 3);
                addRenderableWidget(Button.builder(Component.literal("＋"), b -> addQty(1)).bounds(left + w - 122, y2, 16, 18).build());
                addRenderableWidget(Button.builder(Component.literal("§l買う"), b -> {
                    CompoundTag d = new CompoundTag();
                    d.putString("op", "buy");
                    d.putInt("i", selected);
                    d.putInt("n", qty());
                    act(d);
                    CasinoUi.sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.2F);
                }).bounds(left + w - 90, y2, 80, 18).build());
            }
            else {
                addRenderableWidget(Button.builder(Component.literal("§l1回売る"), b -> send("sell")).bounds(left + w - 172, y2, 80, 18).build());
                addRenderableWidget(Button.builder(Component.literal("§lまとめて売る"), b -> send("sellAll")).bounds(left + w - 90, y2, 80, 18).build());
            }
        }
    }

    /** スキンの候補：プレイヤー名（空欄）→ ほかのNPCの見た目 → サーバーのスキン画像 */
    private void cycleSkin(int dir) {
        java.util.List<String> opts = new java.util.ArrayList<>();
        opts.add("");
        for (String[] p : com.chigusa.jsncraft.npc.NpcSkins.PRESETS) opts.add("preset:" + p[1]);
        for (String n : com.chigusa.jsncraft.client.NpcSkinsClient.names()) opts.add("file:" + n);
        int i = Math.max(0, opts.indexOf(skinBox.getValue()));
        skinBox.setValue(opts.get(Math.floorMod(i + dir, opts.size())));
    }

    /** スキン欄の中身を、わかりやすい名前に */
    private static String skinLabel(String v) {
        if (v.isEmpty()) return "受付嬢（はじめの見た目）";
        if (v.startsWith("preset:")) {
            for (String[] p : com.chigusa.jsncraft.npc.NpcSkins.PRESETS) if (v.equals("preset:" + p[1])) return p[0];
            return v;
        }
        if (v.startsWith("file:")) return "画像：" + v.substring(5);
        return "プレイヤー：" + v;
    }

    private void tab(boolean sell) {
        sellTab = sell;
        selected = -1;
        rebuild();
    }

    private int cellAt(double mx, double my) {
        int gx = left + 10, gy = top + 42;
        if (mx < gx || my < gy) return -1;
        int c = (int) ((mx - gx) / CW), r = (int) ((my - gy) / CH);
        if (c >= COLS || r >= 3) return -1;
        int i = r * COLS + c;
        return i < list().size() || editing && i <= list().size() ? i : -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int i = cellAt(mx, my);
        if (i >= 0) {
            selected = i;
            if (editing && priceBox != null && i < list().size()) {
                priceBox.setValue(String.valueOf(10L * offer(i).getInt("price")));
                if (stockBox != null) stockBox.setValue(offer(i).getInt("stock") < 0 ? "" : String.valueOf(offer(i).getInt("stock")));
            }
            rebuild();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    private static String shortPrice(String t) {
        return t.replace("コイン", "").replace("枚", "");
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
        CasinoUi.panel(g, left, top, w, h);
        if (st == null) {
            super.render(g, mx, my, pt);
            return;
        }
        g.drawString(font, "§6§l🛒 " + st.getString("name"), left + 10, top + 9, 0xFFFFFF);
        int hover = cellAt(mx, my);
        java.util.List<ItemStack> items = list();
        for (int i = 0; i < 27; i++) {
            int x = left + 10 + (i % COLS) * CW, y = top + 42 + (i / COLS) * CH;
            boolean has = i < items.size();
            g.fill(x + 1, y + 1, x + CW - 1, y + CH - 1, 0xFF3A2410);
            g.fill(x + 2, y + 2, x + CW - 2, y + CH - 2, i == selected ? 0xFF6A5A20 : i == hover ? 0xFF2A4A3A : 0xFF0A2A1A);
            if (!has) {
                if (editing && i == items.size()) g.drawCenteredString(font, "§8＋", x + CW / 2, y + 16, 0xFFFFFF);
                continue;
            }
            CompoundTag o = offer(i);
            ItemStack s = items.get(i);
            g.renderItem(s, x + CW / 2 - 8, y + 4);
            g.renderItemDecorations(font, s, x + CW / 2 - 8, y + 4);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            String ps = (sellTab ? "§a" : "§e") + shortPrice(o.getString("priceText"));
            float sc = Math.min(1F, (CW - 4F) / Math.max(1, font.width(ps)));
            g.pose().pushPose();
            g.pose().translate(x + CW / 2F, y + 23, 0);
            g.pose().scale(sc, sc, 1);
            g.drawCenteredString(font, ps, 0, 0, 0xFFFFFF);
            g.pose().popPose();
            String sub = sellTab ? "§7持ち" + o.getInt("have") : o.getInt("stock") < 0 ? "§7∞" : o.getInt("stock") == 0 ? "§c売り切れ" : "§7のこり" + o.getInt("stock");
            g.pose().pushPose();
            g.pose().translate(x + CW / 2F, y + 33, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.drawCenteredString(font, sub, 0, 0, 0xFFFFFF);
            g.pose().popPose();
            g.pose().popPose();
        }
        int iy = top + 42 + 3 * CH + 4;
        if (selected >= 0 && selected < items.size()) {
            CompoundTag o = offer(selected);
            ItemStack s = items.get(selected);
            g.drawString(font, "§f" + s.getHoverName().getString() + " ×" + s.getCount() + "　" + (sellTab ? "§a買い取り " : "§e") + o.getString("priceText"), left + 10, iy, 0xFFFFFF);
            if (!sellTab && !editing && qtyBox != null && qty() > 1)   // まとめて買うときの合計
                g.drawString(font, "§7" + qty() + "回ぶん（" + (s.getCount() * qty()) + "個）：§e" + com.chigusa.jsncraft.casino.Money.text((long) o.getInt("price") * qty()), left + 10, iy + 12, 0xFFFFFF);
        } else if (!editing) g.drawString(font, sellTab ? "§7売りたい品物をえらんでね" : "§7ほしい品物をえらんでね", left + 10, iy, 0xFFFFFF);
        if (editing) {
            g.drawString(font, "§7値段(円)", left + 12, top + h - 41, 0xFFFFFF);
            if (!sellTab) g.drawString(font, "§7在庫", left + 100, top + h - 41, 0xFFFFFF);
            g.drawString(font, "§7名前", left + 12, top + h - 19, 0xFFFFFF);
            g.drawString(font, "§7見た目", left + 112, top + h - 19, 0xFFFFFF);
            if (skinBox != null) g.drawString(font, "§b見た目：" + skinLabel(skinBox.getValue()) + "§8（◀▶でえらぶ／プレイヤー名も入れられる）", left + 10, iy + 12, 0xFFFFFF);
            g.drawString(font, "§8" + (sellTab ? "買い取る品物：手持ちの数が1回分" : "在庫が空欄なら無限。手持ちの数が1回分"), left + 140, iy, 0xFFFFFF);
        }
        g.drawString(font, "§7所持金：§f" + st.getString("wallet"), left + 140, top + 26, 0xFFFFFF);
        super.render(g, mx, my, pt);
        if (hover >= 0 && hover < items.size()) g.renderTooltip(font, items.get(hover), mx, my);
    }
}
