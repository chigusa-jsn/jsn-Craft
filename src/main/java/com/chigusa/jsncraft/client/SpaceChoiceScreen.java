package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.airship.SpacePayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** 大気圏を抜けたとき：どの月へ行くか選ぶ */
public class SpaceChoiceScreen extends Screen {
    private final SpacePayloads.Choose data;

    private SpaceChoiceScreen(SpacePayloads.Choose data) {
        super(Component.literal("行き先"));
        this.data = data;
    }

    public static void open(SpacePayloads.Choose p) {
        Minecraft.getInstance().setScreen(new SpaceChoiceScreen(p));
    }

    @Override
    protected void init() {
        int n = data.dims().size();
        int y = height / 2 - n * 12;
        for (int i = 0; i < n; i++) {
            String dim = data.dims().get(i);
            addRenderableWidget(Button.builder(Component.literal(data.names().get(i)), b -> {
                PacketDistributor.sendToServer(new SpacePayloads.Go(data.entityId(), dim));
                onClose();
            }).bounds(width / 2 - 100, y + i * 24, 200, 20).build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.drawCenteredString(font, "§b大気圏を抜けた！ どこへ向かう？", width / 2, height / 2 - data.dims().size() * 12 - 24, 0xFFFFFF);
        g.drawCenteredString(font, "§7（閉じると、そのまま地上の空に戻る）", width / 2, height / 2 + data.dims().size() * 12 + 8, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
