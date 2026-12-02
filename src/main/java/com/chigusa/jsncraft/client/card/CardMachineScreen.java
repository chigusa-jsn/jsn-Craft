package com.chigusa.jsncraft.client.card;

import com.chigusa.jsncraft.card.CardPayloads;
import com.chigusa.jsncraft.card.CardService;
import com.chigusa.jsncraft.card.CardList;
import com.chigusa.jsncraft.card.Cards;
import com.chigusa.jsncraft.card.CardStats;
import com.chigusa.jsncraft.client.casino.CasinoClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/** カードマシン：パックを買って、1枚ずつめくる */
public class CardMachineScreen extends Screen {
    private static final int W = 330, H = 232, CW = 48, CH = 66;
    private final BlockPos pos;
    private int left, top, ticks;
    private Button[] buy = new Button[2];
    private List<String> cards = List.of();
    private int flipStart = -1;
    private boolean waiting;
    /** 0=パック 1=交換 2=一覧 */
    private int tab;
    private final Button[] tabs = new Button[3];
    private Button tradeBtn, clearBtn;
    /** 交換に使うカード（ID → 枚数） */
    private final java.util.Map<String, Integer> pick = new java.util.LinkedHashMap<>();
    private int tradeScroll, listScroll;
    private static final int MW = 30, MH = 41, MCOLS = 9;

    public CardMachineScreen(BlockPos pos) {
        super(Component.literal("カードマシン"));
        this.pos = pos;
    }

    public static void onPack(CardPayloads.Pack p) {
        CasinoClient.wallet = p.wallet();
        if (Minecraft.getInstance().screen instanceof CardMachineScreen s) s.pack(p);
    }

    private void pack(CardPayloads.Pack p) {
        waiting = false;
        if (!p.cards().isEmpty()) {
            cards = p.cards();
            flipStart = ticks + 10;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F, 1.0F));
        }
        update();
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        String[] tn = {"パック", "交換", "一覧"};
        for (int i = 0; i < 3; i++) {
            int k = i;
            tabs[i] = addRenderableWidget(Button.builder(Component.literal(tn[i]), b -> setTab(k)).bounds(left + W - 10 - (3 - i) * 46, top + 4, 44, 14).build());
        }
        tradeBtn = addRenderableWidget(Button.builder(Component.literal("パックと交換"), b -> trade()).bounds(left + W - 110, top + H - 28, 100, 20).build());
        clearBtn = addRenderableWidget(Button.builder(Component.literal("選びなおす"), b -> pick.clear()).bounds(left + W - 180, top + H - 28, 66, 20).build());
        for (int i = 0; i < 2; i++) {
            int k = i;
            buy[i] = addRenderableWidget(Button.builder(Component.literal((i == 1 ? "§e" : "") + CardService.PACK[i] + "（" + com.chigusa.jsncraft.client.gacha.GachaScreen.moneyText(CardService.PRICE[i]) + "）"),
                    b -> buy(k)).bounds(left + 10 + i * 142, top + H - 28, 138, 20).build());
        }
        update();
    }

    private void update() {
        for (int i = 0; i < 2; i++) if (buy[i] != null) {
            buy[i].visible = tab == 0;
            buy[i].active = !waiting && CasinoClient.wallet >= CardService.PRICE[i] && !flipping();
        }
        for (int i = 0; i < 3; i++) if (tabs[i] != null) tabs[i].active = tab != i;
        if (tradeBtn != null) {
            tradeBtn.visible = clearBtn.visible = tab == 1;
            int packs = Math.min(CardService.TRADE_MAX_PACKS, points() / CardService.TRADE_PACK);
            tradeBtn.active = packs > 0 && !waiting;
            tradeBtn.setMessage(Component.literal(packs > 1 ? "パック" + packs + "つと交換" : "パックと交換"));
        }
    }

    private void setTab(int t) {
        tab = t;
        if (t != 0) cards = List.of();
        update();
    }

    private int points() {
        int n = 0;
        for (var e : pick.entrySet()) {
            CardList.Card c = Cards.get(e.getKey());
            if (c != null) n += CardService.TRADE_POINT[c.rarity()] * e.getValue();
        }
        return n;
    }

    /** 交換に出せるカード（ダブっている分）。レア度の低い順 */
    private List<java.util.Map.Entry<String, Integer>> spares() {
        var own = CardService.owned(Minecraft.getInstance().player);
        List<java.util.Map.Entry<String, Integer>> out = new java.util.ArrayList<>();
        for (CardList.Card c : CardList.COLLECT) {
            int n = own.getOrDefault(c.id(), 0) - 1;
            if (n > 0) out.add(java.util.Map.entry(c.id(), n));
        }
        return out;
    }

    private void trade() {
        List<String> ids = new java.util.ArrayList<>();
        pick.forEach((k, v) -> {
            for (int i = 0; i < v; i++) ids.add(k);
        });
        if (ids.isEmpty()) return;
        waiting = true;
        pick.clear();
        setTab(0);
        waiting = true;
        update();
        PacketDistributor.sendToServer(new CardPayloads.Trade(pos, ids));
    }

    private boolean flipping() {
        return flipStart >= 0 && ticks < flipStart + cards.size() * step() + 6;
    }

    /** 1枚めくる間隔（たくさんあるときは速く） */
    private int step() {
        return cards.size() > 5 ? 5 : 12;
    }

    private void buy(int k) {
        waiting = true;
        cards = List.of();
        update();
        PacketDistributor.sendToServer(new CardPayloads.Buy(pos, k));
    }

    @Override
    public void tick() {
        ticks++;
        if (flipStart >= 0) {
            int t = ticks - flipStart;
            if (t >= 0 && t % step() == step() / 2 && t / step() < cards.size()) {
                CardList.Card c = Cards.get(cards.get(t / step()));
                if (c != null) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                        c.rarity() >= 3 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : c.rarity() >= 2 ? SoundEvents.PLAYER_LEVELUP : SoundEvents.ITEM_PICKUP,
                        c.rarity() >= 3 ? 1.2F : 1.0F + c.rarity() * 0.2F, 0.6F));
            }
        }
        update();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (tab == 1) {
            int rows = (spares().size() + MCOLS - 1) / MCOLS;
            tradeScroll = (int) Math.max(0, Math.min(Math.max(0, rows * (MH + 4) - 128), tradeScroll - sy * 20));
        } else if (tab == 2) {
            listScroll = (int) Math.max(0, Math.min(Math.max(0, CardList.ALL.size() * 10 - 150), listScroll - sy * 20));
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (tab == 1 && my >= top + 44 && my < top + 44 + 128) {
            var sp = spares();
            for (int i = 0; i < sp.size(); i++) {
                int x = left + 10 + (i % MCOLS) * (MW + 4), y = top + 44 + (i / MCOLS) * (MH + 4) - tradeScroll;
                if (mx >= x && mx < x + MW && my >= y && my < y + MH) {
                    String id = sp.get(i).getKey();
                    int cur = pick.getOrDefault(id, 0);
                    int step = net.minecraft.client.gui.screens.Screen.hasShiftDown() ? 10 : 1;
                    if (button == 1) cur = Math.max(0, cur - step);
                    else cur = Math.min(sp.get(i).getValue(), cur + step);
                    if (cur == 0) pick.remove(id);
                    else pick.put(id, cur);
                    update();
                    return true;
                }
            }
        }
        if (flipping()) {
            flipStart = ticks - cards.size() * step() - 6;   // クリックで全部めくる
            update();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.fill(left, top, left + W, top + H, 0xF0141A30);
        g.renderOutline(left, top, W, H, 0xFF5A7AF0);
        g.drawString(font, "§lカードマシン", left + 10, top + 8, 0xFFA0B8FF);
        if (tab == 1) {
            renderTrade(g, mx, my);
            return;
        }
        if (tab == 2) {
            renderList(g, mx, my);
            return;
        }
        String w = "お金：" + com.chigusa.jsncraft.client.gacha.GachaScreen.moneyText(CasinoClient.wallet);
        g.drawString(font, "§7" + w, left + 10, top + H - 42, 0xFFFFFF);
        int cx0 = left + (W - (CW * 5 + 6 * 4)) / 2, cy = top + 30;
        if (cards.isEmpty()) {
            g.drawCenteredString(font, waiting ? "§7…" : "§7パックを買うと、5枚のカードが出てくるよ", left + W / 2, top + 60, 0xFFFFFF);
            g.drawCenteredString(font, "§8ノーマル：最後の1枚はレア以上", left + W / 2, top + 84, 0xFFFFFF);
            g.drawCenteredString(font, "§8プレミアム：レア以上だけ・最後の1枚はスーパーレア以上", left + W / 2, top + 96, 0xFFFFFF);
            g.drawCenteredString(font, "§8カードはアルバムで集めて、バインダーに入れると強くなる", left + W / 2, top + 118, 0xFFFFFF);
        }
        List<net.minecraft.network.chat.Component> tip = null;
        boolean many = cards.size() > 5;   // 交換で何パックも開けたときは、小さく何段かに並べる
        int cw = many ? 30 : CW, chh = many ? 41 : CH, gap = many ? 8 : 6;
        for (int i = 0; i < cards.size(); i++) {
            CardList.Card c = Cards.get(cards.get(i));
            if (c == null) continue;
            int x = left + (W - (cw * 5 + gap * 4)) / 2 + (i % 5) * (cw + gap);
            int cyy = many ? top + 24 + (i / 5) * (chh + 14) : cy;
            float t = flipStart < 0 ? 99 : (ticks + pt - flipStart - i * step()) / 6F;   // 0〜1 でめくる
            float sx;
            boolean face = t >= 0.5F;
            sx = t <= 0 ? 1 : t >= 1 ? 1 : Math.abs(Mth.cos(t * Mth.PI));
            g.pose().pushPose();
            g.pose().translate(x + cw / 2F, cyy + chh / 2F, 0);
            g.pose().scale(Math.max(0.02F, sx), 1, 1);
            g.pose().translate(-cw / 2F, -chh / 2F, 0);
            if (face) CardArt.draw(g, c, 0, 0, cw, chh, true, ticks);
            else {
                g.pose().scale(cw / (float) CW, chh / (float) CH, 1);
                back(g, 0, 0);
            }
            g.pose().popPose();
            if (face && t >= 1 && c.rarity() >= 2) {
                int col = CardStats.COLOR[c.rarity()];
                int a = (int) (60 + 50 * Mth.sin((ticks + pt) * 0.25F));
                g.renderOutline(x - 2, cyy - 2, cw + 4, chh + 4, a << 24 | (col & 0xFFFFFF));
            }
            if (face && t >= 1) {
                if (!many) g.drawCenteredString(font, CardStats.FMT[c.rarity()] + CardStats.RARITY[c.rarity()], x + cw / 2, cyy + chh + 4, 0xFFFFFF);
                if (mx >= x && mx < x + cw && my >= cyy && my < cyy + chh) tip = CardArt.tooltip(c, 0, true);
            }
        }
        if (!cards.isEmpty() && !flipping()) g.drawString(font, "§8カードは持ち物に入ったよ", left + W - 10 - font.width("カードは持ち物に入ったよ"), top + H - 42, 0xFFFFFF);
        if (tip != null) g.renderComponentTooltip(font, tip, mx, my);
    }

    // ---------------- 交換 ----------------
    private void renderTrade(GuiGraphics g, int mx, int my) {
        g.drawString(font, "§7ダブったカードをえらんで、ノーマルパックと交換（各カード1枚は残る）", left + 10, top + 22, 0xFFFFFF);
        String rule = "§81パック：ノーマル50・レア25・スーパーレア10・ウルトラレア4・レジェンド1枚";
        g.drawString(font, rule, left + 10, top + 32, 0xFFFFFF);
        var sp = spares();
        List<net.minecraft.network.chat.Component> tip = null;
        g.enableScissor(left + 6, top + 44, left + W - 6, top + 44 + 128);
        for (int i = 0; i < sp.size(); i++) {
            int x = left + 10 + (i % MCOLS) * (MW + 4), y = top + 44 + (i / MCOLS) * (MH + 4) - tradeScroll;
            if (y + MH < top + 44 || y > top + 44 + 128) continue;
            CardList.Card c = Cards.get(sp.get(i).getKey());
            CardArt.draw(g, c, x, y, MW, MH, true, ticks);
            int sel = pick.getOrDefault(c.id(), 0);
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            String n = "×" + sp.get(i).getValue();
            g.fill(x + MW - font.width(n) - 2, y + 1, x + MW - 1, y + 10, 0xC0000000);
            g.drawString(font, n, x + MW - font.width(n) - 1, y + 2, 0xFFFFFF);
            if (sel > 0) {
                g.renderOutline(x - 1, y - 1, MW + 2, MH + 2, 0xFFFFD040);
                String sl = "§e" + sel;
                g.fill(x + 1, y + MH - 12, x + 3 + font.width(sl), y + MH - 3, 0xE0000000);
                g.drawString(font, sl, x + 2, y + MH - 11, 0xFFFFFF);
            }
            g.pose().popPose();
            if (mx >= x && mx < x + MW && my >= y && my < y + MH && my >= top + 44 && my < top + 172) {
                tip = CardArt.tooltip(c, 0, true);
                tip.add(net.minecraft.network.chat.Component.literal("§7交換に出せる：" + sp.get(i).getValue() + "枚（1枚" + CardService.TRADE_POINT[c.rarity()] + "点）"));
                tip.add(net.minecraft.network.chat.Component.literal("§8左クリックで1枚えらぶ・右クリックで戻す（Shiftで10枚ずつ）"));
            }
        }
        g.disableScissor();
        if (sp.isEmpty()) g.drawCenteredString(font, "§8ダブっているカードがないよ（持ち物とアルバムの中を見ているよ）", left + W / 2, top + 100, 0xFFFFFF);
        int pts = points();
        int packs = Math.min(CardService.TRADE_MAX_PACKS, pts / CardService.TRADE_PACK);
        int barX = left + 10, barY = top + H - 44, barW = W - 20;
        g.fill(barX, barY, barX + barW, barY + 6, 0xFF1A1A2A);
        int fill = (int) (barW * Math.min(1.0, (pts % CardService.TRADE_PACK) / (double) CardService.TRADE_PACK));
        if (pts >= CardService.TRADE_PACK * CardService.TRADE_MAX_PACKS) fill = barW;
        g.fill(barX, barY, barX + fill, barY + 6, 0xFFFFD040);
        String ps = "§fポイント §e" + pts + " §7（100でパック1つ・1回に" + CardService.TRADE_MAX_PACKS + "つまで）" + (packs > 0 ? " §a→ パック" + packs + "つ" : "");
        g.drawString(font, ps, left + 10, top + H - 25, 0xFFFFFF);
        int rest = pts - packs * CardService.TRADE_PACK;
        if (packs > 0 && rest > 0) g.drawString(font, "§cあまり" + rest + "点は戻らないよ", left + 10, top + H - 14, 0xFFFFFF);
        if (tip != null) g.renderComponentTooltip(font, tip, mx, my);
    }

    // ---------------- 一覧 ----------------
    private void renderList(GuiGraphics g, int mx, int my) {
        g.drawString(font, "§7パックの確率", left + 10, top + 22, 0xFFFFFF);
        for (int k = 0; k < 2; k++) {
            StringBuilder sb = new StringBuilder("§f" + CardService.PACK[k] + "：");
            double[] r = CardService.rates(k);
            for (int i = 0; i < 5; i++) if (r[i] > 0) sb.append(CardStats.FMT[i]).append("★").append(i + 1).append(" ").append(fmt(r[i])).append("% ");
            g.drawString(font, sb.toString(), left + 10, top + 32 + k * 10, 0xFFFFFF);
        }
        var own = CardService.owned(Minecraft.getInstance().player);
        int y0 = top + 56, h = 150;
        g.fill(left + 8, y0 - 2, left + W - 8, y0 + h + 2, 0x60000000);
        g.enableScissor(left + 8, y0, left + W - 8, y0 + h);
        for (int i = 0; i < CardList.ALL.size(); i++) {
            CardList.Card c = CardList.ALL.get(i);
            int y = y0 + i * 10 - listScroll;
            if (y + 10 < y0 || y > y0 + h) continue;
            boolean has = own.getOrDefault(c.id(), 0) > 0;
            String stars = c.special() ? "✦" : "★".repeat(c.rarity() + 1);
            g.drawString(font, CardStats.FMT[c.rarity()] + stars, left + 12, y, 0xFFFFFF);
            g.drawString(font, (has ? "§f" : "§8") + com.chigusa.jsncraft.card.CardItem.name(c).getString(), left + 50, y, 0xFFFFFF);
            g.drawString(font, "§a" + CardStats.describe(c.stat(), CardStats.amount(c)), left + 170, y, 0xFFFFFF);
            if (has) g.drawString(font, "§2✔", left + W - 20, y, 0xFFFFFF);
        }
        g.disableScissor();
        g.drawString(font, "§8ホイールでスクロール・✔ は持っているカード", left + 10, top + H - 14, 0xFFFFFF);
    }

    private static String fmt(double v) {
        return v == Math.floor(v) ? String.valueOf((int) v) : String.valueOf(v);
    }

    private void back(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + CW, y + CH, 0xFF5A7AF0);
        g.fill(x + 2, y + 2, x + CW - 2, y + CH - 2, 0xFF2A3A8A);
        for (int i = 0; i < 6; i++) g.fill(x + 6 + i * 6, y + 8, x + 8 + i * 6, y + CH - 8, 0x30FFFFFF);
        g.drawCenteredString(font, "§l?", x + CW / 2, y + CH / 2 - 4, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
