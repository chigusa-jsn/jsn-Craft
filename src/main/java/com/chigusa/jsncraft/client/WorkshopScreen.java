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
    private static final int W = 410, H = 250;
    /** 左の装備一覧：5列×7行、右の詳細はそのぶん右へずらす */
    private static final int COLS = 5, ROWS = 7, CELL = 18, DX = 110;
    private int listScroll;
    /** 作るタブの職業ボタン（ArmorStyle の id と短い名前） */
    private static final String[][] JOBS = {{"mage", "魔導士"}, {"warrior", "剣士"}, {"axeman", "斧使い"}, {"archer", "射手"}, {"lancer", "槍兵"}, {"shield_knight", "盾騎士"},
            {"beast", "獣使い"}, {"brawler", "拳闘士"}, {"elementalist", "術師"}, {"healer", "癒し手"}, {"assassin", "暗殺者"}, {"gambler", "博徒"}};
    private static final String[] TIER_NAME = {"段階1", "段階2", "段階3", "ネザライト"};
    /** 作るタブ：一度に見える行の数（多いときはホイールでスクロール） */
    private static final int CRAFT_Y = 92, CRAFT_ROW = 24, CRAFT_ROWS = 5;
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
        if (tab == 0) {
            int bn = state.has("bulkN") ? state.get("bulkN").getAsInt() : 0;
            if (bn > 0) {   // 持ち物の未鑑定をまとめて鑑定
                Button bb = addRenderableWidget(Button.builder(Component.literal("まとめて鑑定 " + bn + "個"), b -> act(7, 0, null))
                        .bounds(left + 6, top + 176, 100, 16).build());
                bb.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(
                        "持ち物の未鑑定を全部鑑定する\n合計 " + com.chigusa.jsncraft.casino.Money.text(state.get("bulkCost").getAsInt())
                                + "\n（身につけている物はそのまま。お金が足りなくなったら止まる）")));
            }
            buildHeld();
        }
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
        String cur = state.has("craftStyle") ? state.get("craftStyle").getAsString() : "";
        int tier = state.has("craftTier") ? state.get("craftTier").getAsInt() : 1;
        // ネクロマンサーを解放した人だけ「死霊使い」のボタン（7列にして2行におさめる）
        String[][] jobs = JOBS;
        if (state.has("necro") && state.get("necro").getAsBoolean()) {
            jobs = java.util.Arrays.copyOf(JOBS, JOBS.length + 1);
            jobs[JOBS.length] = new String[]{"necro", "死霊使い"};
        }
        int cols = jobs.length > 12 ? 7 : 6;
        int bw = (W - 16) / cols;
        for (int i = 0; i < jobs.length; i++) {
            String id = jobs[i][0];
            Button b = addRenderableWidget(Button.builder(Component.literal(jobs[i][1]), x -> { scroll = 0; act(6, tier, id); })
                    .bounds(left + 8 + (i % cols) * bw, top + 40 + (i / cols) * 16, bw - 2, 15).build());
            b.active = !id.equals(cur);
        }
        for (int t = 1; t <= 4; t++) {
            int tt = t;
            Button b = addRenderableWidget(Button.builder(Component.literal(TIER_NAME[t - 1]), x -> { scroll = 0; act(6, tt, cur); })
                    .bounds(left + 40 + (t - 1) * 66, top + 74, 64, 14).build());
            b.active = t != tier;
        }
        JsonArray c = state.has("craft") ? state.getAsJsonArray("craft") : new JsonArray();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, c.size() - CRAFT_ROWS)));
        for (int r = 0; r < CRAFT_ROWS && scroll + r < c.size(); r++) {
            JsonObject o = c.get(scroll + r).getAsJsonObject();
            String item = o.get("item").getAsString();
            Button b = addRenderableWidget(Button.builder(Component.literal("作る"), x -> act(4, 0, item))
                    .bounds(left + W - 48, top + CRAFT_Y + r * CRAFT_ROW + 2, 40, 18).build());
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
            int n = state.has("craft") ? state.getAsJsonArray("craft").size() : 0;
            int next = Math.max(0, Math.min(Math.max(0, n - CRAFT_ROWS), scroll - (int) Math.signum(sy)));
            if (next != scroll) {
                scroll = next;
                rebuild();
            }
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
        int tier = state.has("craftTier") ? state.get("craftTier").getAsInt() : 1;
        g.drawString(font, "§7段階", left + 10, top + 77, 0xFFFFFF, false);
        String note = tier == 1 ? "§8素材はふつうの作り方の2倍。レア度と能力つき" : "§8いきなり作るのはお高め。1段ずつ上げるなら鍛冶台で「進化」";
        if (!state.has("msg")) g.drawString(font, note, left + 8, top + CRAFT_Y + CRAFT_ROWS * CRAFT_ROW + 4, 0xFFFFFF, false);
        if (c.isEmpty()) g.drawString(font, "§7この職業・段階で作れる装備はないよ", left + 10, top + CRAFT_Y + 6, 0xFFFFFF, false);
        ItemStack hover = ItemStack.EMPTY;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, c.size() - CRAFT_ROWS)));
        if (c.size() > CRAFT_ROWS) {   // スクロールの棒（右はし）
            int h = CRAFT_ROWS * CRAFT_ROW, bar = Math.max(10, h * CRAFT_ROWS / c.size());
            int by = (h - bar) * scroll / Math.max(1, c.size() - CRAFT_ROWS);
            g.fill(left + W - 5, top + CRAFT_Y, left + W - 3, top + CRAFT_Y + h, 0xFF3A2E20);
            g.fill(left + W - 5, top + CRAFT_Y + by, left + W - 3, top + CRAFT_Y + by + bar, 0xFFE0C090);
        }
        for (int r = 0; r < CRAFT_ROWS && scroll + r < c.size(); r++) {
            JsonObject o = c.get(scroll + r).getAsJsonObject();
            int y = top + CRAFT_Y + r * CRAFT_ROW;
            ItemStack s = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(o.get("item").getAsString())));
            g.renderItem(s, left + 8, y + 3);
            if (mx >= left + 8 && mx < left + 24 && my >= y + 3 && my < y + 19) hover = s;
            g.drawString(font, s.getHoverName().getString(), left + 28, y + 1, 0xFFFFFF, false);
            // お金は名前の行の右に（素材の行が長くても見切れないように）
            if (o.has("chips")) {
                String coin = "§e" + com.chigusa.jsncraft.casino.Money.text(o.get("chips").getAsInt());
                g.drawString(font, coin, left + W - 52 - font.width(coin), y + 1, 0xFFFFFF, false);
            }
            // 素材の行：入りきらなければ少し小さくする
            String need = needText(o);
            int room = W - 84, wdt = font.width(need);
            if (wdt <= room) g.drawString(font, need, left + 28, y + 12, 0xFFFFFF, false);
            else {
                float k = Math.max(0.6F, room / (float) wdt);
                g.pose().pushPose();
                g.pose().translate(left + 28, y + 12 + (1 - k) * 4, 0);
                g.pose().scale(k, k, 1);
                g.drawString(font, k > 0.6F ? need : font.plainSubstrByWidth(need, (int) (room / k)), 0, 0, 0xFFFFFF, false);
                g.pose().popPose();
            }
        }
        if (!hover.isEmpty()) g.renderTooltip(font, hover, mx, my);
    }

    private static final java.util.Map<String, String> TAG_NAME = java.util.Map.of("#minecraft:logs", "原木", "#minecraft:wool", "羊毛", "#minecraft:planks", "板材");

    /** 「§a鉄6/6 §c骨3/8 §e金コイン8枚」（持っている数/要る数。足りないものは赤） */
    private static String needText(JsonObject o) {
        StringBuilder sb = new StringBuilder();
        if (o.has("need")) for (JsonElement el : o.getAsJsonArray("need")) {
            JsonObject x = el.getAsJsonObject();
            String key = x.get("item").getAsString();
            String name;
            if (key.startsWith("#")) name = TAG_NAME.getOrDefault(key, key.substring(key.indexOf(':') + 1));
            else {
                ResourceLocation id = ResourceLocation.tryParse(key);
                name = id == null ? "?" : new ItemStack(BuiltInRegistries.ITEM.get(id)).getHoverName().getString();
            }
            int n = x.get("n").getAsInt(), have = x.has("have") ? x.get("have").getAsInt() : n;
            sb.append(have >= n ? "§a" : "§c").append(name).append(Math.min(have, 999)).append("/").append(n).append(" ");
        }
        return sb.toString().trim();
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
