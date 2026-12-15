package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.stall.StallBlockEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/** 露店の看板を作る：32×16 のドット絵と、文字2行。背景と文字の色をえらべる。 */
public class StallSignScreen extends Screen {
    private static final int W = StallBlockEntity.PIX_W, H = StallBlockEntity.PIX_H, CELL = 8;
    private final StallScreen parent;
    private final byte[] px;
    private int bg, fg, color = 16, left, top;
    private EditBox l1, l2;
    private final String init1, init2;

    StallSignScreen(StallScreen parent, CompoundTag st) {
        super(Component.literal("看板を作る"));
        this.parent = parent;
        byte[] src = st.getByteArray("px");
        px = src.length == W * H ? src.clone() : new byte[W * H];
        bg = st.getInt("bg");
        fg = st.getInt("fg");
        init1 = st.getString("l1");
        init2 = st.getString("l2");
    }

    @Override
    protected void init() {
        left = (width - 360) / 2;
        top = (height - 250) / 2;
        l1 = new EditBox(font, left + 60, top + 170, 160, 16, Component.literal("店の名前"));
        l1.setMaxLength(24);
        l1.setValue(l1 == null ? "" : init1);
        addRenderableWidget(l1);
        l2 = new EditBox(font, left + 60, top + 190, 160, 16, Component.literal("ひとこと"));
        l2.setMaxLength(32);
        l2.setValue(init2);
        addRenderableWidget(l2);
        addRenderableWidget(Button.builder(Component.literal("背景の色"), b -> bg = (bg + 1) % 16).bounds(left + 230, top + 170, 60, 16).build());
        addRenderableWidget(Button.builder(Component.literal("文字の色"), b -> fg = (fg + 1) % 16).bounds(left + 230, top + 190, 60, 16).build());
        addRenderableWidget(Button.builder(Component.literal("§c絵を消す"), b -> java.util.Arrays.fill(px, (byte) 0)).bounds(left + 294, top + 170, 56, 16).build());
        addRenderableWidget(Button.builder(Component.literal("§a§l保存"), b -> {
            CompoundTag d = new CompoundTag();
            d.putString("l1", l1.getValue());
            d.putString("l2", l2.getValue());
            d.putInt("bg", bg);
            d.putInt("fg", fg);
            d.putByteArray("px", px.clone());
            parent.saveSign(d);
            minecraft.setScreen(parent);
        }).bounds(left + 230, top + 222, 60, 18).build());
        addRenderableWidget(Button.builder(Component.literal("もどる"), b -> minecraft.setScreen(parent)).bounds(left + 294, top + 222, 56, 18).build());
    }

    private int gx() {
        return left + 8;
    }

    private int gy() {
        return top + 22;
    }

    private boolean paint(double mx, double my) {
        int cx = (int) Math.floor((mx - gx()) / CELL), cy = (int) Math.floor((my - gy()) / CELL);
        if (cx < 0 || cy < 0 || cx >= W || cy >= H) return false;
        px[cy * W + cx] = (byte) color;
        return true;
    }

    private int paletteAt(double mx, double my) {
        int x0 = left + 276, y0 = top + 22;
        for (int i = 0; i <= 16; i++) {
            int x = x0 + (i % 3) * 24, y = y0 + (i / 3) * 22;
            if (mx >= x && mx < x + 20 && my >= y && my < y + 18) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int p = paletteAt(mx, my);
        if (p >= 0) {
            color = p;
            return true;
        }
        if (button == 1) {
            // 右クリック：その色をひろう
            int cx = (int) Math.floor((mx - gx()) / CELL), cy = (int) Math.floor((my - gy()) / CELL);
            if (cx >= 0 && cy >= 0 && cx < W && cy < H) {
                color = px[cy * W + cx];
                return true;
            }
        }
        if (paint(mx, my)) return true;
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button == 0 && paint(mx, my)) return true;
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
        CasinoUi.panel(g, left, top, 360, 250);
        g.drawString(font, "§6§l🏮 看板を作る §7（左クリックでぬる・右クリックで色をひろう）", left + 8, top + 8, 0xFFFFFF);
        int bgc = StallBlockEntity.PALETTE[bg];
        g.fill(gx() - 1, gy() - 1, gx() + W * CELL + 1, gy() + H * CELL + 1, 0xFF000000);
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++) {
                int v = px[y * W + x];
                g.fill(gx() + x * CELL, gy() + y * CELL, gx() + x * CELL + CELL, gy() + y * CELL + CELL, v == 0 ? bgc : StallBlockEntity.PALETTE[v - 1]);
            }
        for (int x = 0; x <= W; x += 8) g.fill(gx() + x * CELL, gy(), gx() + x * CELL + 1, gy() + H * CELL, 0x30000000);
        for (int y = 0; y <= H; y += 8) g.fill(gx(), gy() + y * CELL, gx() + W * CELL, gy() + y * CELL + 1, 0x30000000);
        // 色えらび（0 = 消しゴム）
        for (int i = 0; i <= 16; i++) {
            int x = left + 276 + (i % 3) * 24, y = top + 22 + (i / 3) * 22;
            g.fill(x - 1, y - 1, x + 21, y + 19, i == color ? 0xFFFFFF00 : 0xFF202020);
            if (i == 0) {
                g.fill(x, y, x + 20, y + 18, 0xFF606060);
                g.drawCenteredString(font, "消", x + 10, y + 5, 0xFFFFFF);
            } else g.fill(x, y, x + 20, y + 18, StallBlockEntity.PALETTE[i - 1]);
        }
        g.drawString(font, "§7店の名前", left + 8, top + 174, 0xFFFFFF);
        g.drawString(font, "§7ひとこと", left + 8, top + 194, 0xFFFFFF);
        // 文字を重ねて見せる（看板と同じ並び：1行目は上、2行目は下）
        int tc = StallBlockEntity.PALETTE[fg];
        text(g, l1.getValue(), StallBlockEntity.LINE1_Y, StallBlockEntity.LINE1_SCALE, tc);
        text(g, l2.getValue(), StallBlockEntity.LINE2_Y, StallBlockEntity.LINE2_SCALE, tc);
        super.render(g, mx, my, pt);
    }

    private void text(GuiGraphics g, String t, float y, float scale, int color) {
        if (t.isEmpty()) return;
        float sc = scale * CELL;
        float maxW = W * 0.94F / scale;   // はみ出すなら縮める
        if (font.width(t) > maxW) sc *= maxW / font.width(t);
        g.pose().pushPose();
        g.pose().translate(gx() + W * CELL / 2F, gy() + y * CELL, 0);
        g.pose().scale(sc, sc, 1);
        g.drawString(font, t, -font.width(t) / 2, 0, color, true);
        g.pose().popPose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {}

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
