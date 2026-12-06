package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.saisen.Saisen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** お賽銭の額を選ぶ小さな画面 */
public class SaisenScreen extends Screen {
    private final BlockPos pos;
    private static final int W = 200, H = 150;

    public static void open(BlockPos pos) {
        Minecraft.getInstance().setScreen(new SaisenScreen(pos));
    }

    private SaisenScreen(BlockPos pos) {
        super(Component.literal("お賽銭"));
        this.pos = pos;
    }

    @Override
    protected void init() {
        int x = (width - W) / 2, y = (height - H) / 2;
        for (int i = 0; i < Saisen.AMOUNT.length; i++) {
            int t = i;
            addRenderableWidget(Button.builder(Component.literal(Saisen.AMOUNT_NAME[i]), b -> {
                PacketDistributor.sendToServer(new Saisen.OfferPayload(pos, t));
                onClose();
            }).bounds(x + 20, y + 40 + i * 22, W - 40, 18).build());
        }
        addRenderableWidget(Button.builder(Component.literal("やめる"), b -> onClose()).bounds(x + W / 2 - 30, y + H - 20, 60, 14).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        int x = (width - W) / 2, y = (height - H) / 2;
        g.fill(x, y, x + W, y + H, 0xF0281410);
        g.fill(x, y, x + W, y + 2, 0xFFC02020);
        g.fill(x, y + H - 2, x + W, y + H, 0xFFC02020);
        g.drawCenteredString(font, "§l⛩ お賽銭", x + W / 2, y + 8, 0xFFE8C060);
        g.drawCenteredString(font, "§7その日の最初のお賽銭で、おみくじが引ける", x + W / 2, y + 20, 0xFFFFFF);
        g.drawCenteredString(font, "§7多いほど大吉が出やすい", x + W / 2, y + 29, 0xFFFFFF);
        super.render(g, mx, my, pt);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
