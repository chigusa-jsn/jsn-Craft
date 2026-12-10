package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.affix.Affixes;
import com.chigusa.jsncraft.affix.WorkshopPayloads;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** 工房の親方の画面。「装備」（左の一覧から選んで 鑑定・振り直し・格上げ・かけら）と「作る」の2つのタブ */
public class WorkshopScreen extends Screen {
    private static final int W = 410, H = 220;
    /** 左の装備一覧：5列×7行、右の詳細はそのぶん右へずらす */
    private static final int COLS = 5, ROWS = 7, CELL = 18, DX = 110;
    private int listScroll;
    private static JsonObject state = new JsonObject();
    private int tab;
    private int left, top;
    private int scroll;
    private boolean confirmShard;
    private final List<Button> dyn = new ArrayList<>();

    public WorkshopScreen() {
        super(Component.literal("工房の親方"));
    }

    public static void receive(String json, boolean open) {
        try {
            state = JsonParser.parseString(json).getAsJsonObject();
        } catch (Exception e) {
            state = new JsonObject();
        }
        Minecraft mc = Minecraft.getInstance();
        if (open && !(mc.screen instanceof WorkshopScreen)) mc.setScreen(new WorkshopScreen());
        else if (mc.screen instanceof WorkshopScreen s) s.rebuild();
    }

    private static void act(int action, int arg, String item) {
        PacketDistributor.sendToServer(new WorkshopPayloads.Action(action, arg, item == null ? "" : item));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        rebuild();
    }

    private void rebuild() {
        clearWidgets();
        dyn.clear();
        addRenderableWidget(Button.builder(Component.literal("装備"), b -> {
            tab = 0;
            rebuild();
        }).bounds(left + 6, top + 20, 100, 16).build()).active = tab != 0;
        addRenderableWidget(Button.builder(Component.literal("作る"), b -> {
            tab = 1;
            scroll = 0;
            rebuild();
        }).bounds(left + 110, top + 20, 60, 16).build()).active = tab != 1;
        if (tab == 0) buildHeld();
        else buildCraft();
    }

    private void buildHeld() {
        JsonObject h = state.has("held") ? state.getAsJsonObject("held") : null;
        if (h == null) return;
        int y = top + 150;
        int bx = left + DX;
        boolean unid = h.get("unidentified").getAsBoolean();
        boolean rolled = h.get("rolled").getAsBoolean();
        if (unid || !rolled) {
            if (unid) {
                addRenderableWidget(Button.builder(Component.literal("鑑定する（" + com.chigusa.jsncraft.casino.Money.text(h.get("appraise").getAsInt()) + "）"), b -> act(0, 0, null))
                        .bounds(bx, y, 140, 18).build());
            }
        } else {
            int up = h.get("upgrade").getAsInt();
            Button ub = addRenderableWidget(Button.builder(Component.literal(up < 0 ? "格上げ（最高）" : "格上げ（かけら" + up + "）"), b -> act(3, 0, null))
                    .bounds(bx, y, 140, 18).build());
            ub.active = up >= 0;
            JsonArray a = h.getAsJsonArray("affixes");
            for (int i = 0; i < a.size(); i++) {
                int idx = i;
                addRenderableWidget(Button.builder(Component.literal("振り直し"), b -> act(2, idx, null))
                        .bounds(left + W - 66, top + 76 + i * 12, 56, 11).build());
            }
        }
        if (h.get("shardYield").getAsInt() > 0) addRenderableWidget(Button.builder(Component.literal(confirmShard ? "§c本当にかけらにする？" : "かけらにする（" + h.get("shardYield").getAsInt() + "個）"), b -> {
            if (!confirmShard) {
                confirmShard = true;
                rebuild();
                return;
            }
            confirmShard = false;
            act(1, 0, null);
        }).bounds(bx + 146, y, 140, 18).build());
    }

    private void buildCraft() {
        JsonArray c = state.has("craft") ? state.getAsJsonArray("craft") : new JsonArray();
        int rows = 7;
        for (int i = 0; i < rows && i + scroll < c.size(); i++) {
            JsonObject o = c.get(i + scroll).getAsJsonObject();
            String item = o.get("item").getAsString();
            Button b = addRenderableWidget(Button.builder(Component.literal("作る"), x -> act(4, 0, item))
                    .bounds(left + W - 50, top + 44 + i * 22, 40, 18).build());
            b.active = o.get("ok").getAsBoolean();
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (tab == 0) {
            int rows = (items().size() + COLS - 1) / COLS;
            listScroll = Math.max(0, Math.min(Math.max(0, rows - ROWS), listScroll - (int) Math.signum(sy)));
            return true;
        }
        if (tab == 1) {
            int max = Math.max(0, (state.has("craft") ? state.getAsJsonArray("craft").size() : 0) - 7);
            scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(sy)));
            rebuild();
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    private static JsonArray items() {
        return state.has("items") ? state.getAsJsonArray("items") : new JsonArray();
    }

    /** 一覧のマスの位置（見えていないなら -1） */
    private int cellAt(double mx, double my) {
        int gx = left + 8, gy = top + 42;
        if (mx < gx || my < gy || mx >= gx + COLS * CELL || my >= gy + ROWS * CELL) return -1;
        int i = ((int) (my - gy) / CELL + listScroll) * COLS + (int) (mx - gx) / CELL;
        return i < items().size() ? i : -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (tab == 0) {
            int i = cellAt(mx, my);
            if (i >= 0) {
                confirmShard = false;
                act(5, items().get(i).getAsJsonObject().get("slot").getAsInt(), null);
                Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void renderList(GuiGraphics g, int mx, int my) {
        JsonArray a = items();
        int gx = left + 8, gy = top + 42;
        int sel = state.has("slot") ? state.get("slot").getAsInt() : -1;
        g.fill(gx - 1, gy - 1, gx + COLS * CELL + 1, gy + ROWS * CELL + 1, 0xFF3A2C1C);
        var inv = Minecraft.getInstance().player.getInventory();
        ItemStack hover = ItemStack.EMPTY;
        for (int r = 0; r < ROWS; r++)
            for (int c = 0; c < COLS; c++) {
                int i = (r + listScroll) * COLS + c;
                int x = gx + c * CELL, y = gy + r * CELL;
                g.fill(x, y, x + CELL - 1, y + CELL - 1, 0xFF1A130C);
                if (i >= a.size()) continue;
                JsonObject e = a.get(i).getAsJsonObject();
                int slot = e.get("slot").getAsInt();
                int rr = e.get("r").getAsInt();
                // 枠の色：レア度（未鑑定は紫）
                int col = rr == -2 ? 0xFF8844CC : rr < 0 ? 0xFF555555 : switch (rr) {
                    case 1 -> 0xFF55FF55; case 2 -> 0xFF55FFFF; case 3 -> 0xFFFF55FF; case 4 -> 0xFFFFAA00; default -> 0xFFAAAAAA; };
                if (slot == sel) g.fill(x - 1, y - 1, x + CELL, y + CELL, 0xFFFFE08A);
                g.fill(x, y + CELL - 3, x + CELL - 1, y + CELL - 1, col);
                ItemStack st = slot < inv.getContainerSize() ? inv.getItem(slot) : ItemStack.EMPTY;
                g.renderItem(st, x + 1, y + 1);
                g.renderItemDecorations(font, st, x + 1, y + 1);
                if (slot >= 36) g.drawString(font, "§e装", x + 1, y + 1, 0xFFFFFF, false);   // 着ている・左手
                if (mx >= x && mx < x + CELL && my >= y && my < y + CELL) hover = st;
            }
        int rows = (a.size() + COLS - 1) / COLS;
        if (a.isEmpty()) g.drawString(font, "§8装備なし", gx + 4, gy + 4, 0xFFFFFF, false);
        else if (rows > ROWS) g.drawString(font, "§8ホイール " + (listScroll + 1) + "/" + (rows - ROWS + 1), gx, gy + ROWS * CELL + 3, 0xFFFFFF, false);
        if (!hover.isEmpty()) g.renderTooltip(font, hover, mx, my);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawString(font, "§l工房の親方", left + 8, top + 6, 0xFFE8C88A, false);
        String foot = "装備のかけら §f" + num("shards") + "§7 個　天井 §f" + num("pity") + "/" + num("pityMax") + "§7　お金 §f" + com.chigusa.jsncraft.casino.Money.text(state.has("money") ? state.get("money").getAsLong() : 0);
        g.drawString(font, "§7" + foot, left + 8, top + H - 14, 0xFFFFFF, false);
        if (state.has("msg")) g.drawString(font, state.get("msg").getAsString(), left + 8, top + H - 28, 0xFFFFFF, false);
        if (tab == 0) {
            renderHeld(g);
            renderList(g, mx, my);
        } else renderCraft(g, mx, my);
    }

    private void renderHeld(GuiGraphics g) {
        JsonObject h = state.has("held") ? state.getAsJsonObject("held") : null;
        int x0 = left + DX;
        g.drawString(font, "§8段階を上げる「進化」は鍛冶台でできるよ", x0, top + 172, 0xFFFFFF, false);
        if (h == null) {
            g.drawString(font, "§7左の一覧から装備を選んでね。", x0, top + 48, 0xFFFFFF, false);
            g.drawString(font, "§7未鑑定の装備は鑑定、鑑定ずみは振り直し・格上げ。", x0, top + 62, 0xFFFFFF, false);
            g.drawString(font, "§7いらない装備は「かけら」にして、", x0, top + 76, 0xFFFFFF, false);
            g.drawString(font, "§7振り直しと格上げに使おう。", x0, top + 88, 0xFFFFFF, false);
            return;
        }
        int slot = state.has("slot") ? state.get("slot").getAsInt() : -1;
        var inv = Minecraft.getInstance().player.getInventory();
        ItemStack s = slot >= 0 && slot < inv.getContainerSize() ? inv.getItem(slot) : ItemStack.EMPTY;
        g.renderItem(s, x0, top + 44);
        g.drawString(font, s.getHoverName(), x0 + 20, top + 44, 0xFFFFFF, false);
        g.drawString(font, "§7段階 " + h.get("tier").getAsInt() + (slot >= 36 ? "　§e（身につけている）" : ""), x0 + 20, top + 54, 0xFFFFFF, false);
        if (h.get("unidentified").getAsBoolean()) {
            g.drawString(font, "§5◆ 未鑑定 ─ 中身も能力も：？？？", x0, top + 76, 0xFFFFFF, false);
            if (h.has("place")) g.drawString(font, "§7" + h.get("place").getAsString(), x0, top + 90, 0xFFFFFF, false);
            return;
        }
        if (!h.get("rolled").getAsBoolean()) {
            g.drawString(font, "§7（ランダム能力がない装備。かけらにはできる）", x0, top + 76, 0xFFFFFF, false);
            return;
        }
        int r = h.get("rarity").getAsInt();
        g.drawString(font, Component.literal("◆ ").append(Affixes.rarityName(Math.max(0, r))), x0, top + 64, 0xFFFFFF, false);
        JsonArray a = h.getAsJsonArray("affixes");
        for (int i = 0; i < a.size(); i++) {
            JsonObject x = a.get(i).getAsJsonObject();
            g.drawString(font, (x.get("legend").getAsBoolean() ? "§6" : "§9") + font.plainSubstrByWidth(x.get("text").getAsString(), W - DX - 76), x0 + 6, top + 78 + i * 12, 0xFFFFFF, false);
        }
        g.drawString(font, "§8振り直し：かけら8個（同じレア度で1つ引き直す）", x0, top + 138, 0xFFFFFF, false);
    }

    private void renderCraft(GuiGraphics g, int mx, int my) {
        JsonArray c = state.has("craft") ? state.getAsJsonArray("craft") : new JsonArray();
        g.drawString(font, "§7段階1の職業装備を作る（素材はふつうの2倍・レア度と能力つき）", left + 8, top + 38 - 2, 0xFFFFFF, false);
        for (int i = 0; i < 7 && i + scroll < c.size(); i++) {
            JsonObject o = c.get(i + scroll).getAsJsonObject();
            int y = top + 46 + i * 22;
            ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(o.get("item").getAsString())));
            g.renderItem(s, left + 8, y);
            g.drawString(font, s.getHoverName().getString() + " §8(" + o.get("style").getAsString() + ")", left + 28, y, 0xFFFFFF, false);
            String cost = costText(o);
            g.drawString(font, (o.get("ok").getAsBoolean() ? "§a" : "§c") + font.plainSubstrByWidth(cost, W - 90), left + 28, y + 10, 0xFFFFFF, false);
        }
        if (c.size() > 7) g.drawString(font, "§8ホイールでスクロール（" + (scroll + 1) + "〜" + Math.min(c.size(), scroll + 7) + " / " + c.size() + "）", left + 8, top + H - 40, 0xFFFFFF, false);
    }

    /** 素材の名前は自分のゲームの言語で出す */
    private static String costText(JsonObject o) {
        StringBuilder sb = new StringBuilder();
        if (o.has("need")) for (JsonElement el : o.getAsJsonArray("need")) {
            JsonObject x = el.getAsJsonObject();
            ResourceLocation id = ResourceLocation.tryParse(x.get("item").getAsString());
            String name = id == null ? "?" : new ItemStack(BuiltInRegistries.ITEM.get(id)).getHoverName().getString();
            sb.append(sb.length() > 0 ? "、" : "").append(name).append("×").append(x.get("n").getAsInt());
        }
        if (o.has("chips")) sb.append(sb.length() > 0 ? "、" : "").append(com.chigusa.jsncraft.casino.Money.text(o.get("chips").getAsInt()));
        else if (o.has("cost")) return o.get("cost").getAsString();
        return sb.toString();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);   // ぼかしは重いので暗くするだけ
        g.fill(left, top, left + W, top + H, 0xF0201810);
        g.fill(left, top, left + W, top + 1, 0xFFB08850);
        g.fill(left, top + H - 1, left + W, top + H, 0xFFB08850);
        g.fill(left, top, left + 1, top + H, 0xFFB08850);
        g.fill(left + W - 1, top, left + W, top + H, 0xFFB08850);
    }

    private static String num(String k) {
        JsonElement e = state.get(k);
        return e == null ? "0" : e.getAsString();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
