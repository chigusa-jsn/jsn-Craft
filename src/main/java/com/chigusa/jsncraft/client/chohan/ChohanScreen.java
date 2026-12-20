package com.chigusa.jsncraft.client.chohan;

import com.chigusa.jsncraft.chohan.ChohanPayloads;
import com.chigusa.jsncraft.chohan.ChohanTableBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.network.PacketDistributor;

/** 丁半博打：まん中に盆茣蓙と壺、左に丁方・右に半方、下でかける */
public class ChohanScreen extends Screen {
    private static final int W = 340, H = 240;
    private static final int[] BETS = {10, 50, 100, 500, 1000, 5000, 10000, 50000};
    private static int betIdx = 2;
    private final BlockPos pos;
    private ChohanPayloads.State st;
    private long receivedAt;
    private int left, top, ticks, lastPhase = -1;
    private final RandomSource rnd = RandomSource.create();
    private String buttonsKey = "";
    private static long closedAt;

    public ChohanScreen(BlockPos pos) {
        super(Component.literal("丁半博打"));
        this.pos = pos;
    }

    public static void onState(ChohanPayloads.State s) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof ChohanScreen c && c.pos.equals(s.pos())) c.update(s);
        else if (mc.screen == null && System.currentTimeMillis() - closedAt > 1500) {
            ChohanScreen c = new ChohanScreen(s.pos());
            mc.setScreen(c);
            c.update(s);
        }
    }

    private void update(ChohanPayloads.State s) {
        if (lastPhase != -1 && s.phase() != lastPhase) {
            if (s.phase() == ChohanTableBlockEntity.SHAKE)
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BAMBOO_WOOD_HIT, 0.8F, 0.8F));
            if (s.phase() == ChohanTableBlockEntity.RESULT)
                Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BONE_BLOCK_HIT, 1.4F, 0.8F));
        }
        lastPhase = s.phase();
        st = s;
        receivedAt = System.currentTimeMillis();
        rebuild();
    }

    private void act(int a, int v) {
        PacketDistributor.sendToServer(new ChohanPayloads.Act(pos, a, v));
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        buttonsKey = "";
        rebuild();
    }

    private boolean open() {
        return st != null && (st.phase() == ChohanTableBlockEntity.IDLE || st.phase() == ChohanTableBlockEntity.BETTING);
    }

    private void rebuild() {
        if (st == null || width == 0) return;
        int mySide = st.mine() >= 0 ? st.sides().get(st.mine()) : -1;
        String key = open() + "|" + mySide + "|" + betIdx;
        if (key.equals(buttonsKey)) return;
        buttonsKey = key;
        clearWidgets();
        int y = top + H - 28, x = left + 10;
        if (open()) {
            betIdx = Math.floorMod(betIdx, BETS.length);
            int amount = BETS[betIdx];
            addRenderableWidget(Button.builder(Component.literal("◀"), b -> { betIdx--; buttonsKey = ""; rebuild(); }).bounds(x, y, 20, 20).build());
            addRenderableWidget(Button.builder(Component.literal("§e" + amount + "枚"), b -> { betIdx++; buttonsKey = ""; rebuild(); }).bounds(x + 22, y, 66, 20).build());
            addRenderableWidget(Button.builder(Component.literal("▶"), b -> { betIdx++; buttonsKey = ""; rebuild(); }).bounds(x + 90, y, 20, 20).build());
            Button cho = addRenderableWidget(Button.builder(Component.literal("§c§l丁にかける"), b -> act(1, amount)).bounds(x + 116, y, 70, 20).build());
            Button han = addRenderableWidget(Button.builder(Component.literal("§9§l半にかける"), b -> act(2, amount)).bounds(x + 190, y, 70, 20).build());
            cho.active = mySide != 1;
            han.active = mySide != 0;
            if (mySide >= 0 && st.phase() == ChohanTableBlockEntity.BETTING)
                addRenderableWidget(Button.builder(Component.literal("やめる"), b -> act(3, 0)).bounds(x + 264, y, 56, 20).build());
        }
    }

    @Override
    public void tick() {
        ticks++;
        if (ticks % 5 == 0) act(0, 0);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        g.fill(left, top, left + W, top + H, 0xF0201410);
        g.renderOutline(left, top, W, H, 0xFFC09040);
        g.drawString(font, "§6§l⚂ 丁半博打", left + 10, top + 8, 0xFFFFFF);
        if (st == null) return;
        String chips = "チップ：" + st.chips() + "枚";
        g.drawString(font, "§7" + chips, left + W - 10 - font.width(chips), top + 8, 0xFFFFFF);
        int tl = Math.max(0, st.timer() - (int) ((System.currentTimeMillis() - receivedAt) / 50));
        String ph = switch (st.phase()) {
            case ChohanTableBlockEntity.BETTING -> "§e張った張った！ §7あと " + (tl / 20 + 1) + "秒";
            case ChohanTableBlockEntity.SHAKE -> "§6「入ります！」 §7― 勝負";
            case ChohanTableBlockEntity.RESULT -> "§a精算";
            default -> "§7誰かがかけると始まる（丁＝偶数・半＝奇数）";
        };
        g.drawString(font, ph, left + 10, top + 20, 0xFFFFFF);

        // 盆茣蓙（白い布）と壺
        int bx = left + 110, by = top + 34, bw = 120, bh = 100;
        g.fill(bx - 2, by - 2, bx + bw + 2, by + bh + 2, 0xFF3A2414);
        g.fill(bx, by, bx + bw, by + bh, 0xFFF2EEE4);
        for (int k = 8; k < bh; k += 12) g.fill(bx + 2, by + k, bx + bw - 2, by + k + 1, 0xFFE4DED0);
        int cx = bx + bw / 2, cy = by + bh / 2;
        boolean shaking = st.phase() == ChohanTableBlockEntity.SHAKE;
        boolean showDice = st.phase() == ChohanTableBlockEntity.RESULT && st.d1() > 0;
        if (showDice) {
            die(g, cx - 28, cy - 6, st.d1());
            die(g, cx + 4, cy - 6, st.d2());
            int sum = st.d1() + st.d2();
            boolean cho = sum % 2 == 0;
            g.drawCenteredString(font, (cho ? "§c§l丁" : "§9§l半") + " §0" + st.d1() + "・" + st.d2(), cx, by + bh - 16, 0xFFFFFF);
            // 壺はわきにどける
            tsubo(g, bx + bw - 24, by + 6, 0, 0);
        } else {
            int ox = shaking ? rnd.nextInt(7) - 3 : 0, oy = shaking ? rnd.nextInt(5) - 2 : 0;
            tsubo(g, cx - 18 + ox, cy - 22 + oy, 0, 0);
        }

        // 丁方（左）と半方（右）
        side(g, left + 10, top + 34, 94, 0, "§c§l丁方", 0xFF4A1818);
        side(g, left + W - 104, top + 34, 94, 1, "§9§l半方", 0xFF182048);

        // これまでの出目（新しい順）
        int hy = top + 142;
        g.drawString(font, "§7これまで", left + 10, hy, 0xFFFFFF);
        int hx = left + 58;
        for (int i = 0; i < st.history().size() && i < 16; i++) {
            int sum = st.history().get(i);
            boolean cho = sum % 2 == 0;
            g.fill(hx, hy - 2, hx + 15, hy + 10, cho ? 0xFF8A2020 : 0xFF203A8A);
            g.drawCenteredString(font, cho ? "丁" : "半", hx + 8, hy, 0xFFFFFF);
            hx += 17;
        }
        int cho = 0, han = 0;
        for (int s : st.history()) { if (s % 2 == 0) cho++; else han++; }
        if (!st.history().isEmpty()) g.drawString(font, "§8丁" + cho + "・半" + han, left + 10, hy + 14, 0xFFFFFF);

        // 自分
        if (st.mine() >= 0) {
            int i = st.mine();
            String m = "あなた：" + (st.sides().get(i) == 0 ? "§c丁" : "§9半") + " §e" + st.amounts().get(i) + "枚";
            long net = st.nets().get(i);
            if (st.phase() == ChohanTableBlockEntity.RESULT) m += net > 0 ? "  §a§l当たり！ +" + net : "  §c外れ " + net;
            g.drawString(font, m, left + 10, top + H - 46, 0xFFFFFF);
        }
        g.drawString(font, "§8当たると2倍（勝った分から寺銭" + ChohanTableBlockEntity.FEE + "%）・1回 " + ChohanTableBlockEntity.MAX_BET + " 枚まで",
                left + 10, top + 170, 0xFFFFFF);
    }

    private void side(GuiGraphics g, int x, int y, int w, int side, String title, int bg) {
        g.fill(x, y, x + w, y + 100, bg);
        long total = 0;
        int n = 0;
        for (int i = 0; i < st.names().size(); i++) if (st.sides().get(i) == side) { total += st.amounts().get(i); n++; }
        g.drawString(font, title + " §7" + n + "人", x + 4, y + 4, 0xFFFFFF);
        g.drawString(font, "§e" + total + "枚", x + 4, y + 14, 0xFFFFFF);
        int yy = y + 28;
        for (int i = 0; i < st.names().size() && yy < y + 96; i++) {
            if (st.sides().get(i) != side) continue;
            String nm = font.plainSubstrByWidth(st.names().get(i), w - 40);
            boolean me = i == st.mine();
            g.drawString(font, (me ? "§e" : "§f") + nm, x + 4, yy, 0xFFFFFF);
            long v = st.phase() == ChohanTableBlockEntity.RESULT ? st.nets().get(i) : st.amounts().get(i);
            String t = st.phase() == ChohanTableBlockEntity.RESULT ? (v > 0 ? "§a+" + v : "§c" + v) : "§7" + v;
            g.drawString(font, t, x + w - 4 - font.width(t), yy, 0xFFFFFF);
            yy += 10;
        }
    }

    /** 壺（黒い漆に金の帯） */
    private void tsubo(GuiGraphics g, int x, int y, int u, int v) {
        g.fill(x + 4, y, x + 32, y + 4, 0xFF2A1A12);
        g.fill(x + 1, y + 4, x + 35, y + 30, 0xFF3A2418);
        g.fill(x + 3, y + 6, x + 6, y + 26, 0xFF5A3A28);
        g.fill(x + 1, y + 14, x + 35, y + 17, 0xFFC8A040);
        g.fill(x, y + 30, x + 36, y + 33, 0xFF1A100A);
    }

    private void die(GuiGraphics g, int x, int y, int v) {
        g.fill(x - 1, y - 1, x + 25, y + 25, 0xFF1A1A1A);
        g.fill(x, y, x + 24, y + 24, 0xFFF8F4EA);
        int col = v == 1 ? 0xFFD01818 : 0xFF1A1A1A;
        int s = v == 1 ? 6 : 4;
        int[][] p = switch (v) {
            case 1 -> new int[][]{{12, 12}};
            case 2 -> new int[][]{{6, 6}, {18, 18}};
            case 3 -> new int[][]{{6, 6}, {12, 12}, {18, 18}};
            case 4 -> new int[][]{{6, 6}, {18, 6}, {6, 18}, {18, 18}};
            case 5 -> new int[][]{{6, 6}, {18, 6}, {12, 12}, {6, 18}, {18, 18}};
            default -> new int[][]{{6, 5}, {18, 5}, {6, 12}, {18, 12}, {6, 19}, {18, 19}};
        };
        for (int[] q : p) g.fill(x + q[0] - s / 2, y + q[1] - s / 2, x + q[0] + (s + 1) / 2, y + q[1] + (s + 1) / 2, col);
    }

    @Override
    public void removed() {
        closedAt = System.currentTimeMillis();
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
