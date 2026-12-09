package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.airship.Airship;
import com.chigusa.jsncraft.airship.AirshipMenu;
import com.chigusa.jsncraft.airship.VehicleAttachment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;

/** 飛空艇・潜水艦の画面：上に燃料と「仕舞う」、アタッチメントと自動操縦、真ん中に荷物、下に持ち物。 */
public class AirshipScreen extends AbstractContainerScreen<AirshipMenu> {
    private Button packBtn, prevBtn, goBtn, nextBtn;

    public AirshipScreen(AirshipMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = AirshipMenu.CARGO_Y + menu.rows() * 18 + 14 + 76 + 6;
        inventoryLabelY = AirshipMenu.CARGO_Y + menu.rows() * 18 + 3;
    }

    @Nullable
    private Airship ship() {
        return minecraft != null && minecraft.level != null && minecraft.level.getEntity(menu.entityId()) instanceof Airship a ? a : null;
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void init() {
        super.init();
        String what = menu.submarine() ? "潜水艦" : "飛空艇";
        packBtn = addRenderableWidget(Button.builder(Component.literal("仕舞う"), b -> press(0))
                .tooltip(Tooltip.create(Component.literal(what + "をアイテムに戻す（荷物・燃料・色・アタッチメントはそのまま）")))
                .bounds(leftPos + 118, topPos + 19, 50, 18).build());
        int ay = topPos + AirshipMenu.ATT_Y - 1;
        prevBtn = addRenderableWidget(Button.builder(Component.literal("◀"), b -> press(1)).bounds(leftPos + 66, ay, 14, 18).build());
        goBtn = addRenderableWidget(Button.builder(Component.literal("出発"), b -> press(3))
                .tooltip(Tooltip.create(Component.literal("選んだワープ地点まで自動で飛ぶ（操縦すると一時的に手動になる）"))).bounds(leftPos + 82, ay, 70, 18).build());
        nextBtn = addRenderableWidget(Button.builder(Component.literal("▶"), b -> press(2)).bounds(leftPos + 154, ay, 14, 18).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        packBtn.active = menu.owner();
        Airship a = ship();
        boolean auto = a != null && !menu.submarine() && a.has(VehicleAttachment.AUTOPILOT);
        prevBtn.visible = goBtn.visible = nextBtn.visible = auto;
        if (auto) goBtn.setMessage(Component.literal(a.autoOn() ? "止める" : "出発"));
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        boolean sub = menu.submarine();
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF1E1E22);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, sub ? 0xFF5E7A86 : 0xFF8A7A62);
        g.fill(x + 4, y + 4, x + imageWidth - 4, y + 72, sub ? 0xFF2F4A58 : 0xFF5A4A36);
        int attEnd = 1 + menu.tier();
        for (Slot s : menu.slots) {
            int c = s.index == 0 ? 0xFFC07020 : s.index < attEnd ? 0xFF9060C0 : s.index < attEnd + menu.rows() * 9 ? (sub ? 0xFF3E5A68 : 0xFF6A5A40) : 0xFF3A3A42;
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, c);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF8B8B8B);
        }
        // 燃料のゲージ
        int gx = x + 30, gy = y + 24, gw = 82;
        g.fill(gx - 1, gy - 1, gx + gw + 1, gy + 9, 0xFF000000);
        g.fill(gx, gy, gx + gw, gy + 8, 0xFF2A2A2E);
        int fill = (int) Math.round(gw * Math.min(1.0, menu.fuelSeconds() / (double) menu.maxFuelSeconds()));
        if (fill > 0) g.fill(gx, gy, gx + fill, gy + 8, 0xFFE8A040);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 8, 4, 0xFFF0E0C0, false);
        int sec = menu.fuelSeconds(), max = menu.maxFuelSeconds();
        String s = sec > 0 ? String.format("燃料 %d:%02d / %d分", sec / 60, sec % 60, max / 60) : "§c燃料なし";
        g.drawString(font, s, 30, 14, 0xFFFFFFFF, false);
        g.drawString(font, "アタッチメント", 8, AirshipMenu.ATT_Y - 10, 0xFFE0D0FF, false);
        Airship a = ship();
        if (a != null && !menu.submarine() && a.has(VehicleAttachment.AUTOPILOT)) {
            String name = a.autoName().isEmpty() ? "（ワープ地点なし）" : a.autoName();
            g.drawString(font, "§b🧭 " + font.plainSubstrByWidth(name, 84), 66, AirshipMenu.ATT_Y - 10, 0xFFFFFFFF, false);
        }
        g.drawString(font, "荷物", 8, AirshipMenu.CARGO_Y - 10, 0xFFE8E0D0, false);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0xFF2A2A2A, false);
        if (!menu.owner()) g.drawString(font, "§7持ち主だけ仕舞える", 92, 6, 0xFFFFFF, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
        if (mx >= leftPos + 8 && mx < leftPos + 24 && my >= topPos + 20 && my < topPos + 36 && menu.slots.get(0).getItem().isEmpty())
            g.renderTooltip(font, Component.literal("燃料（石炭・木炭・ブレイズロッドなど）"), mx, my);
        for (int i = 1; i <= menu.tier(); i++) {
            Slot sl = menu.slots.get(i);
            if (!sl.hasItem() && mx >= leftPos + sl.x && mx < leftPos + sl.x + 16 && my >= topPos + sl.y && my < topPos + sl.y + 16)
                g.renderTooltip(font, Component.literal("アタッチメント（同じ種類は1つまで）"), mx, my);
        }
    }
}
