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

/** 工房の親方の画面。「手に持った装備」（鑑定・振り直し・格上げ・かけら）と「作る」の2つのタブ */
public class WorkshopScreen extends Screen {
    private static final int W = 320, H = 220;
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
        addRenderableWidget(Button.builder(Component.literal("手に持った装備"), b -> {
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
        boolean unid = h.get("unidentified").getAsBoolean();
        boolean rolled = h.get("rolled").getAsBoolean();
        if (unid || !rolled) {
            if (unid) {
                addRenderableWidget(Button.builder(Component.literal("鑑定する（チップ" + h.get("appraise").getAsInt() + "枚分）"), b -> act(0, 0, null))
                        .bounds(left + 10, y, 150, 18).build());
            }
        } else {
            int up = h.get("upgrade").getAsInt();
            Button ub = addRenderableWidget(Button.builder(Component.literal(up < 0 ? "格上げ（最高）" : "格上げ（かけら" + up + "）"), b -> act(3, 0, null))
                    .bounds(left + 10, y, 150, 18).build());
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
        }).bounds(left + 166, y, 144, 18).build());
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
        if (tab == 1) {
            int max = Math.max(0, (state.has("craft") ? state.getAsJsonArray("craft").size() : 0) - 7);
            scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(sy)));
            rebuild();
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawString(font, "§l工房の親方", left + 8, top + 6, 0xFFE8C88A, false);
        String foot = "装備のかけら §f" + num("shards") + "§7 個　天井 §f" + num("pity") + "/" + num("pityMax") + "§7　お金 §fチップ" + num("money") + "枚分";
        g.drawString(font, "§7" + foot, left + 8, top + H - 14, 0xFFFFFF, false);
        if (state.has("msg")) g.drawString(font, state.get("msg").getAsString(), left + 8, top + H - 28, 0xFFFFFF, false);
        if (tab == 0) renderHeld(g);
        else renderCraft(g, mx, my);
    }

    private void renderHeld(GuiGraphics g) {
        JsonObject h = state.has("held") ? state.getAsJsonObject("held") : null;
        if (h == null) {
            g.drawString(font, "§7職業防具・職業武器を手に持って話しかけてね。", left + 10, top + 48, 0xFFFFFF, false);
            g.drawString(font, "§7未鑑定の装備は鑑定、鑑定ずみは振り直し・格上げができるよ。", left + 10, top + 62, 0xFFFFFF, false);
            g.drawString(font, "§7いらない装備は「かけら」にして、振り直しと格上げに使おう。", left + 10, top + 76, 0xFFFFFF, false);
            return;
        }
        ItemStack s = Minecraft.getInstance().player.getMainHandItem();
        g.renderItem(s, left + 10, top + 44);
        g.drawString(font, s.getHoverName(), left + 30, top + 44, 0xFFFFFF, false);
        g.drawString(font, "§7段階 " + h.get("tier").getAsInt(), left + 30, top + 54, 0xFFFFFF, false);
        if (h.get("unidentified").getAsBoolean()) {
            g.drawString(font, "§5◆ 未鑑定 ─ 中身も能力も：？？？", left + 10, top + 76, 0xFFFFFF, false);
            if (h.has("place")) g.drawString(font, "§7" + h.get("place").getAsString(), left + 10, top + 90, 0xFFFFFF, false);
            return;
        }
        if (!h.get("rolled").getAsBoolean()) {
            g.drawString(font, "§7（この装備にはランダム能力がない。かけらにはできる）", left + 10, top + 76, 0xFFFFFF, false);
            return;
        }
        int r = h.get("rarity").getAsInt();
        g.drawString(font, Component.literal("◆ ").append(Affixes.rarityName(Math.max(0, r))), left + 10, top + 64, 0xFFFFFF, false);
        JsonArray a = h.getAsJsonArray("affixes");
        for (int i = 0; i < a.size(); i++) {
            JsonObject x = a.get(i).getAsJsonObject();
            g.drawString(font, (x.get("legend").getAsBoolean() ? "§6" : "§9") + x.get("text").getAsString(), left + 16, top + 78 + i * 12, 0xFFFFFF, false);
        }
        g.drawString(font, "§8振り直し：かけら8個（同じレア度で1つ引き直す）", left + 10, top + 138, 0xFFFFFF, false);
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
            String cost = o.get("cost").getAsString();
            g.drawString(font, (o.get("ok").getAsBoolean() ? "§a" : "§c") + font.plainSubstrByWidth(cost, W - 90), left + 28, y + 10, 0xFFFFFF, false);
        }
        if (c.size() > 7) g.drawString(font, "§8ホイールでスクロール（" + (scroll + 1) + "〜" + Math.min(c.size(), scroll + 7) + " / " + c.size() + "）", left + 8, top + H - 40, 0xFFFFFF, false);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        super.renderBackground(g, mx, my, pt);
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
