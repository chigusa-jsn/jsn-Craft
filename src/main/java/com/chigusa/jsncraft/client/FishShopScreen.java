package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.fishing.FishShop;
import com.chigusa.jsncraft.fishing.FishShopMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** 魚屋の画面 */
public class FishShopScreen extends AbstractContainerScreen<FishShopMenu> {
    public FishShopScreen(FishShopMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 184;
        inventoryLabelY = 91;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("売る"), b -> {
            if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
        }).bounds(leftPos + 128, topPos + 4, 40, 18).build());
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF1E2A34);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFF5A7A8C);
        g.fill(x + 4, y + 26, x + imageWidth - 4, y + 86, 0xFF2E4A5A);
        for (Slot s : menu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, s.index < 27 ? 0xFF3E6A7E : 0xFF3A3A42);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF8B8B8B);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 8, 5, 0xFFF0F0E0, false);
        g.drawString(font, "合計：" + com.chigusa.jsncraft.casino.Money.text((long) menu.total()), 8, 16, 0xFFFFE080, false);
        ResourceLocation today = FishShop.todaysFish();
        if (today != null) g.drawString(font, "§b今日の目玉：", 56, 5, 0xFFFFFFFF, false);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0xFF2A2A2A, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        ResourceLocation today = FishShop.todaysFish();
        if (today != null) {
            ItemStack st = new ItemStack(BuiltInRegistries.ITEM.get(today));
            int ix = leftPos + 56 + font.width("今日の目玉：") + 1, iy = topPos + 1;
            g.renderItem(st, ix, iy);
            if (mx >= ix && mx < ix + 16 && my >= iy && my < iy + 16)
                g.renderTooltip(font, Component.literal("今日の目玉：").append(st.getHoverName()).append("（2倍で売れる）"), mx, my);
        }
        renderTooltip(g, mx, my);
    }
}
