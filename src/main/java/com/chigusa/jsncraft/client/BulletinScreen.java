package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.bulletin.Bulletin;
import com.chigusa.jsncraft.bulletin.BulletinMenu;
import com.chigusa.jsncraft.bulletin.BulletinPayloads;
import com.chigusa.jsncraft.bulletin.BulletinPayloads.View;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** 掲示板の画面：依頼一覧／依頼を出す／受け取り */
public class BulletinScreen extends AbstractContainerScreen<BulletinMenu> {
    private static BulletinPayloads.State state;
    private static String toast = "";
    private static boolean toastError;
    private static int toastTicks;

    private int tab;          // 0=一覧 1=出す 2=受け取り
    private long selected = -1;
    private int listScroll;
    // 依頼を出す
    private ItemStack wanted = ItemStack.EMPTY;
    private int count = 1, days = 3;
    private long chips;
    private EditBox note;
    // ほしい物をさがす（持っていない物も選べる）
    private boolean picking;
    private EditBox search;
    private List<ItemStack> found = new ArrayList<>();
    private String lastQuery = null;
    private int pickScroll;
    private static List<ItemStack> allItems;
    private static final int PK_X = 8, PK_Y = 40, PK_COLS = 13, PK_ROWS = 5, PK_CELL = 18;

    private final List<Button> listBtns = new ArrayList<>(), postBtns = new ArrayList<>(), pickBtns = new ArrayList<>();
    private Button deliverBtn, cancelBtn, pickTab;

    private static final int LIST_X = 6, LIST_Y = 22, LIST_W = 120, LIST_H = 120, ROW = 22, DX = 132;
    private static final int GHOST_X = 16, GHOST_Y = 32;

    public BulletinScreen(BulletinMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 256;
        imageHeight = 238;
        inventoryLabelY = 10000;
        titleLabelY = 10000;
    }

    public static void receive(BulletinPayloads.State s) {
        state = s;
        if (!s.msg().isEmpty()) {
            toast = s.msg();
            toastError = s.error();
            toastTicks = 80;
        }
        if (Minecraft.getInstance().screen instanceof BulletinScreen b) b.afterState();
    }

    private void afterState() {
        if (state == null) return;
        if (state.views().stream().noneMatch(v -> v.id() == selected)) selected = state.views().isEmpty() ? -1 : state.views().get(0).id();
        if (!state.msg().isEmpty() && !state.error() && tab == 1) {
            // 貼れたら入力をもどす
            wanted = ItemStack.EMPTY;
            count = 1;
            chips = 0;
            if (note != null) note.setValue("");
            setTab(0);
        }
    }

    @Override
    protected void init() {
        super.init();
        listBtns.clear();
        postBtns.clear();
        pickBtns.clear();
        int x = leftPos, y = topPos;
        addRenderableWidget(Button.builder(Component.literal("依頼一覧"), b -> setTab(0)).bounds(x + 6, y + 4, 70, 14).build());
        addRenderableWidget(Button.builder(Component.literal("依頼を出す"), b -> setTab(1)).bounds(x + 80, y + 4, 70, 14).build());
        pickTab = addRenderableWidget(Button.builder(Component.literal("受け取り"), b -> setTab(2)).bounds(x + 154, y + 4, 96, 14).build());
        // 一覧
        deliverBtn = add(listBtns, Button.builder(Component.literal("§l納品する"), b -> act(BulletinPayloads.DELIVER)).bounds(x + DX, y + 129, 58, 16).build());
        cancelBtn = add(listBtns, Button.builder(Component.literal("取り下げ"), b -> act(BulletinPayloads.CANCEL)).bounds(x + DX + 60, y + 129, 58, 16).build());
        // 出す：個数
        int[] cs = {-64, -8, -1, 1, 8, 64};
        for (int i = 0; i < cs.length; i++) {
            int d = cs[i];
            add(postBtns, Button.builder(Component.literal((d > 0 ? "+" : "") + d), b -> count = Math.max(1, Math.min(Bulletin.MAX_COUNT, count + d)))
                    .bounds(x + 74 + i * 29, y + 53, 27, 14).build());
        }
        // 期限
        for (int i = 0; i < Bulletin.DAYS.length; i++) {
            int dd = Bulletin.DAYS[i];
            add(postBtns, Button.builder(Component.literal(dd + "日"), b -> days = dd).bounds(x + 136 + i * 38, y + 82, 36, 16).build());
        }
        // チップ
        long[] ch = {-1000, -100, -10, 10, 100, 1000};
        for (int i = 0; i < ch.length; i++) {
            long d = ch[i];
            add(postBtns, Button.builder(Component.literal((d > 0 ? "+" : "") + d), b -> chips = Math.max(0, chips + d))
                    .bounds(x + 74 + i * 29, y + 104, 27, 14).build());
        }
        note = new EditBox(font, x + 16, y + 124, 150, 14, Component.literal("ひとこと"));
        note.setMaxLength(40);
        note.setHint(Component.literal("§8ひとこと（なくてもOK）"));
        addRenderableWidget(note);
        add(postBtns, Button.builder(Component.literal("§l貼り出す"), b -> post()).bounds(x + 172, y + 122, 78, 18).build());
        add(postBtns, Button.builder(Component.literal("🔍 さがす"), b -> openPicker()).bounds(x + 196, y + 33, 54, 14).build());
        search = new EditBox(font, x + PK_X + 4, y + 24, 170, 13, Component.literal("さがす"));
        search.setMaxLength(32);
        search.setHint(Component.literal("§8名前で絞りこむ（例：ダイヤ）"));
        search.visible = false;
        addRenderableWidget(search);
        // 受け取り
        add(pickBtns, Button.builder(Component.literal("§l全部受け取る"), b -> act(BulletinPayloads.COLLECT)).bounds(x + 80, y + 122, 96, 18).build());
        setTab(tab);
    }

    private Button add(List<Button> list, Button b) {
        list.add(b);
        return addRenderableWidget(b);
    }

    private void openPicker() {
        picking = true;
        pickScroll = 0;
        lastQuery = null;
        search.setValue("");
        refreshPicker();
        for (Button b : postBtns) b.visible = false;
        note.visible = false;
        search.visible = true;
        setFocused(search);
        search.setFocused(true);
    }

    private void closePicker() {
        picking = false;
        search.visible = false;
        search.setFocused(false);
        setTab(tab);
    }

    private static List<ItemStack> allItems() {
        if (allItems == null) {
            allItems = new ArrayList<>();
            for (net.minecraft.world.item.Item it : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
                if (it == net.minecraft.world.item.Items.AIR) continue;
                allItems.add(new ItemStack(it));
            }
        }
        return allItems;
    }

    private void refreshPicker() {
        String q = search.getValue().trim().toLowerCase(java.util.Locale.ROOT);
        if (q.equals(lastQuery)) return;
        lastQuery = q;
        pickScroll = 0;
        found = new ArrayList<>();
        for (ItemStack st : allItems()) {
            if (q.isEmpty() || st.getHoverName().getString().toLowerCase(java.util.Locale.ROOT).contains(q)
                    || net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()).toString().contains(q)) found.add(st);
        }
    }

    private void renderPicker(GuiGraphics g, int x, int y, int mx, int my) {
        refreshPicker();
        g.pose().pushPose();
        g.pose().translate(0, 0, 100);
        g.fill(x + PK_X - 2, y + 20, x + imageWidth - PK_X + 2, y + 148, 0xF0F4ECD8);
        g.fill(x + PK_X - 2, y + 20, x + imageWidth - PK_X + 2, y + 21, 0xFF8A6A3A);
        g.drawString(font, "§8" + found.size() + "件 ・ クリックで決定 ・ 右クリック/Escでもどる", x + PK_X + 2, y + 140, 0xFFFFFF, false);
        ItemStack hover = ItemStack.EMPTY;
        int start = pickScroll * PK_COLS;
        for (int i = 0; i < PK_COLS * PK_ROWS && start + i < found.size(); i++) {
            int ix = x + PK_X + 4 + (i % PK_COLS) * PK_CELL, iy = y + PK_Y + (i / PK_COLS) * PK_CELL;
            slotBox(g, ix - 1, iy - 1);
            ItemStack st = found.get(start + i);
            g.renderItem(st, ix, iy);
            if (mx >= ix && mx < ix + 16 && my >= iy && my < iy + 16) {
                hover = st;
                g.fill(ix, iy, ix + 16, iy + 16, 0x60FFFFFF);
            }
        }
        if (found.isEmpty()) g.drawCenteredString(font, "§8見つからないよ", x + imageWidth / 2, y + 80, 0xFFFFFF);
        int rows = (found.size() + PK_COLS - 1) / PK_COLS;
        if (rows > PK_ROWS) {
            int bx = x + imageWidth - PK_X - 4, top = y + PK_Y, h = PK_ROWS * PK_CELL;
            g.fill(bx, top, bx + 3, top + h, 0x40000000);
            int th = Math.max(8, h * PK_ROWS / rows), ty = top + (h - th) * pickScroll / Math.max(1, rows - PK_ROWS);
            g.fill(bx, ty, bx + 3, ty + th, 0xFF8A6A3A);
        }
        g.pose().popPose();
        if (!hover.isEmpty()) g.renderTooltip(font, hover, mx, my);
    }

    private boolean clickPicker(double mx, double my, int button) {
        int x = leftPos, y = topPos;
        if (button == 1) {
            closePicker();
            return true;
        }
        int start = pickScroll * PK_COLS;
        for (int i = 0; i < PK_COLS * PK_ROWS && start + i < found.size(); i++) {
            int ix = x + PK_X + 4 + (i % PK_COLS) * PK_CELL, iy = y + PK_Y + (i / PK_COLS) * PK_CELL;
            if (mx >= ix && mx < ix + 16 && my >= iy && my < iy + 16) {
                wanted = found.get(start + i).copyWithCount(1);
                closePicker();
                return true;
            }
        }
        // 検索の欄は通す
        if (search.isMouseOver(mx, my)) return search.mouseClicked(mx, my, button);
        return true;   // 下の画面はさわらない
    }

    private void setTab(int t) {
        tab = t;
        if (picking && t != 1) {
            picking = false;
            if (search != null) {
                search.visible = false;
                search.setFocused(false);
            }
        }
        menu.postTab = t == 1;
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, t == 1 ? 1 : 0);
        for (Button b : listBtns) b.visible = t == 0;
        for (Button b : postBtns) b.visible = t == 1 && !picking;
        for (Button b : pickBtns) b.visible = t == 2;
        if (note != null) {
            note.visible = t == 1 && !picking;
            if (t != 1) note.setFocused(false);
        }
    }

    private View sel() {
        if (state == null) return null;
        for (View v : state.views()) if (v.id() == selected) return v;
        return null;
    }

    private void act(int action) {
        View v = sel();
        PacketDistributor.sendToServer(BulletinPayloads.Action.simple(action, v == null ? -1 : v.id()));
    }

    private void post() {
        PacketDistributor.sendToServer(new BulletinPayloads.Action(BulletinPayloads.POST, 0, wanted, count, chips, days, note == null ? "" : note.getValue()));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (toastTicks > 0) toastTicks--;
        View v = sel();
        deliverBtn.active = v != null && !v.mine() && have(v) >= v.count();
        cancelBtn.visible = tab == 0 && v != null && (v.mine() || (minecraft.player != null && minecraft.player.hasPermissions(2)));
        deliverBtn.visible = tab == 0 && v != null && !v.mine();
        int n = state == null ? 0 : state.pickupItems().size() + (state.pickupChips() > 0 ? 1 : 0);
        pickTab.setMessage(Component.literal(n > 0 ? "受け取り §e(" + n + ")" : "受け取り"));
        for (Button b : pickBtns) b.active = n > 0;
    }

    private int have(View v) {
        if (minecraft.player == null) return 0;
        int n = 0;
        for (ItemStack s : minecraft.player.getInventory().items) if (Bulletin.matches(v.wanted(), s)) n += s.getCount();
        return n;
    }

    private static String remain(long ms) {
        long m = ms / 60000, h = m / 60, d = h / 24;
        if (d > 0) return "あと " + d + "日" + (h % 24) + "時間";
        if (h > 0) return "あと " + h + "時間" + (m % 60) + "分";
        return "あと " + Math.max(1, m) + "分";
    }

    // ---------------- 描く ----------------
    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x - 2, y - 2, x + imageWidth + 2, y + imageHeight + 2, 0xFF2A1A0A);
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF6A4A2A);       // 木の枠
        g.fill(x + 3, y + 20, x + imageWidth - 3, y + 148, 0xFFC09060);  // コルク
        for (int i = 0; i < 40; i++) {                                    // コルクのつぶつぶ
            int px = x + 6 + (i * 53) % (imageWidth - 12), py = y + 24 + (i * 37) % 120;
            g.fill(px, py, px + 1, py + 1, 0xFFA87848);
        }
        g.fill(x + 3, y + 150, x + imageWidth - 3, y + imageHeight - 3, 0xFF4A3420);
        // 持ち物のマス
        for (int r = 0; r < 4; r++) for (int c = 0; c < 9; c++) {
            int sx = x + BulletinMenu.INV_X + c * 18 - 1, sy = y + BulletinMenu.INV_Y + (r == 3 ? 58 : r * 18) - 1;
            slotBox(g, sx, sy);
        }
        if (tab == 1) for (int i = 0; i < BulletinMenu.REWARD_SLOTS; i++) slotBox(g, x + BulletinMenu.REWARD_X + i * 18 - 1, y + BulletinMenu.REWARD_Y - 1);
        if (tab == 0 && sel() != null) paper(g, x + DX - 2, y + 24, x + imageWidth - 6, y + 146, false);   // 依頼の詳細の紙（ボタンより奥に）
    }

    private static void slotBox(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, 0xFF373737);
        g.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }

    /** 紙（依頼の札） */
    private static void paper(GuiGraphics g, int x0, int y0, int x1, int y1, boolean sel) {
        g.fill(x0 + 1, y0 + 1, x1 + 1, y1 + 1, 0x40000000);
        g.fill(x0, y0, x1, y1, sel ? 0xFFFFF4C0 : 0xFFF4ECD8);
        g.fill((x0 + x1) / 2 - 1, y0 - 1, (x0 + x1) / 2 + 2, y0 + 2, 0xFFD03030);   // ピン
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = leftPos, y = topPos;
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        switch (tab) {
            case 0 -> renderList(g, x, y, mx, my);
            case 1 -> {
                renderPost(g, x, y, mx, my);
                if (picking) renderPicker(g, x, y, mx, my);
            }
            default -> renderPick(g, x, y, mx, my);
        }
        if (toastTicks > 0 && !toast.isEmpty()) {
            int w = font.width(toast) + 10;
            int tx = x + imageWidth / 2 - w / 2;
            g.fill(tx, y + 141, tx + w, y + 153, toastError ? 0xE0602020 : 0xE0206030);
            g.drawCenteredString(font, toast, x + imageWidth / 2, y + 143, 0xFFFFFF);
        }
        g.pose().popPose();
        renderTooltip(g, mx, my);
    }

    private void renderList(GuiGraphics g, int x, int y, int mx, int my) {
        if (state == null) {
            g.drawCenteredString(font, "よみこみ中…", x + imageWidth / 2, y + 70, 0xFFFFFF);
            return;
        }
        List<View> vs = state.views();
        if (vs.isEmpty()) {
            g.drawCenteredString(font, "§8まだ依頼は貼られていないよ", x + 66, y + 60, 0xFFFFFF);
            g.drawCenteredString(font, "§8「依頼を出す」から貼れるよ", x + 66, y + 72, 0xFFFFFF);
        }
        g.enableScissor(x + LIST_X, y + LIST_Y, x + LIST_X + LIST_W, y + LIST_Y + LIST_H);
        ItemStack hoverStack = ItemStack.EMPTY;
        for (int i = 0; i < vs.size(); i++) {
            View v = vs.get(i);
            int ry = y + LIST_Y + 2 + i * ROW - listScroll;
            if (ry + ROW < y + LIST_Y || ry > y + LIST_Y + LIST_H) continue;
            paper(g, x + LIST_X + 2, ry, x + LIST_X + LIST_W - 2, ry + ROW - 3, v.id() == selected);
            g.renderItem(v.wanted(), x + LIST_X + 4, ry + 1);
            g.drawString(font, "§0×" + v.count() + (v.mine() ? " §9(自分)" : ""), x + LIST_X + 22, ry + 2, 0xFFFFFF, false);
            String sub = (v.chips() > 0 ? "§6" + v.chips() + "枚 " : "") + "§8" + v.poster();
            g.drawString(font, font.plainSubstrByWidth(sub, LIST_W - 26), x + LIST_X + 22, ry + 11, 0xFFFFFF, false);
            if (mx >= x + LIST_X + 4 && mx < x + LIST_X + 20 && my >= ry + 1 && my < ry + 17) hoverStack = v.wanted();
        }
        g.disableScissor();
        View v = sel();
        if (v != null) {
            int dy = y + 28;
            g.renderItem(v.wanted(), x + DX + 2, dy);
            g.drawString(font, "§0§l" + font.plainSubstrByWidth(v.wanted().getHoverName().getString(), 90), x + DX + 22, dy, 0xFFFFFF, false);
            int h = have(v);
            g.drawString(font, "§0×" + v.count() + "  " + (h >= v.count() ? "§2" : "§c") + "手持ち " + h, x + DX + 22, dy + 9, 0xFFFFFF, false);
            if (mx >= x + DX + 2 && mx < x + DX + 18 && my >= dy && my < dy + 16) hoverStack = v.wanted();
            dy += 22;
            g.drawString(font, "§8依頼主 §0" + font.plainSubstrByWidth(v.poster(), 80), x + DX + 2, dy, 0xFFFFFF, false);
            g.drawString(font, "§8" + remain(v.remainMs()), x + DX + 2, dy + 10, 0xFFFFFF, false);
            dy += 22;
            if (!v.note().isEmpty()) {
                var lines = font.split(Component.literal("「" + v.note() + "」"), imageWidth - DX - 12);
                for (int i = 0; i < Math.min(2, lines.size()); i++) {
                    g.drawString(font, lines.get(i), x + DX + 2, dy, 0xFF404040, false);
                    dy += 9;
                }
            }
            dy = y + 92;
            g.drawString(font, "§4§l報酬" + (v.chips() > 0 ? " §6チップ " + String.format("%,d", v.chips()) + "枚" : ""), x + DX + 2, dy, 0xFFFFFF, false);
            dy += 10;
            for (int i = 0; i < v.rewards().size(); i++) {
                int ix = x + DX + 2 + (i % 6) * 18, iy = dy + (i / 6) * 18;
                g.renderItem(v.rewards().get(i), ix, iy);
                g.renderItemDecorations(font, v.rewards().get(i), ix, iy);
                if (mx >= ix && mx < ix + 16 && my >= iy && my < iy + 16) hoverStack = v.rewards().get(i);
            }
            if (v.mine()) g.drawString(font, "§9自分の依頼（ほかの人が納品します）", x + DX + 2, y + 119, 0xFFFFFF, false);
            else if (have(v) < v.count()) g.drawString(font, "§c品物を" + v.count() + "個そろえると押せるよ", x + DX + 2, y + 119, 0xFFFFFF, false);
        }
        if (!hoverStack.isEmpty()) g.renderTooltip(font, hoverStack, mx, my);
    }

    private void renderPost(GuiGraphics g, int x, int y, int mx, int my) {
        if (picking) return;
        g.drawString(font, "§0ほしい物 §8（持って枠をクリック、または「さがす」）", x + 16, y + 22, 0xFFFFFF, false);
        slotBox(g, x + GHOST_X - 1, y + GHOST_Y - 1);
        if (!wanted.isEmpty()) {
            g.renderItem(wanted, x + GHOST_X, y + GHOST_Y);
            g.drawString(font, "§0§l" + font.plainSubstrByWidth(wanted.getHoverName().getString(), 190), x + 40, y + 37, 0xFFFFFF, false);
        } else g.drawString(font, "§8まだ決めていないよ", x + 40, y + 37, 0xFFFFFF, false);
        g.drawString(font, "§0個数 §l" + count, x + 16, y + 57, 0xFFFFFF, false);
        g.drawString(font, "§0報酬（アイテム）", x + 16, y + 72, 0xFFFFFF, false);
        g.drawString(font, "§0期限", x + 136, y + 72, 0xFFFFFF, false);
        for (int i = 0; i < Bulletin.DAYS.length; i++) {
            if (Bulletin.DAYS[i] == days) g.fill(x + 136 + i * 38, y + 98, x + 172 + i * 38, y + 100, 0xFFD03030);
        }
        long mine = state == null ? 0 : state.myChips();
        g.drawString(font, "§0チップ §6§l" + String.format("%,d", chips), x + 16, y + 108, 0xFFFFFF, false);
        String m = "§8所持チップ " + String.format("%,d", mine);
        g.drawString(font, m, x + imageWidth - 8 - font.width(m), y + 22, 0xFFFFFF, false);
        if (state != null) {
            String c = "§8依頼 " + state.myCount() + "/" + state.maxPer();
            g.drawString(font, c, x + imageWidth - 8 - font.width(c), y + 40, 0xFFFFFF, false);
        }
        if (!wanted.isEmpty() && mx >= x + GHOST_X && mx < x + GHOST_X + 16 && my >= y + GHOST_Y && my < y + GHOST_Y + 16)
            g.renderTooltip(font, wanted, mx, my);
    }

    private void renderPick(GuiGraphics g, int x, int y, int mx, int my) {
        g.drawString(font, "§0受け取り待ち §8（届いた品物・期限切れで戻った報酬）", x + 16, y + 24, 0xFFFFFF, false);
        if (state == null || (state.pickupItems().isEmpty() && state.pickupChips() <= 0)) {
            g.drawCenteredString(font, "§8受け取る物はないよ", x + imageWidth / 2, y + 70, 0xFFFFFF);
            return;
        }
        ItemStack hover = ItemStack.EMPTY;
        List<ItemStack> items = state.pickupItems();
        for (int i = 0; i < Math.min(items.size(), 36); i++) {
            int ix = x + 16 + (i % 12) * 19, iy = y + 38 + (i / 12) * 19;
            slotBox(g, ix - 1, iy - 1);
            g.renderItem(items.get(i), ix, iy);
            g.renderItemDecorations(font, items.get(i), ix, iy);
            if (mx >= ix && mx < ix + 16 && my >= iy && my < iy + 16) hover = items.get(i);
        }
        if (items.size() > 36) g.drawString(font, "§8ほか " + (items.size() - 36) + " 個", x + 16, y + 98, 0xFFFFFF, false);
        if (state.pickupChips() > 0) g.drawString(font, "§6チップ " + String.format("%,d", state.pickupChips()) + " 枚", x + 16, y + 108, 0xFFFFFF, false);
        if (!hover.isEmpty()) g.renderTooltip(font, hover, mx, my);
    }

    // ---------------- 操作 ----------------
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = leftPos, y = topPos;
        if (tab == 1 && picking && my < y + 150) return clickPicker(mx, my, button);
        if (tab == 0 && state != null && mx >= x + LIST_X && mx < x + LIST_X + LIST_W && my >= y + LIST_Y && my < y + LIST_Y + LIST_H) {
            int i = (int) ((my - (y + LIST_Y + 2) + listScroll) / ROW);
            if (i >= 0 && i < state.views().size()) {
                selected = state.views().get(i).id();
                return true;
            }
        }
        if (tab == 1 && mx >= x + GHOST_X - 1 && mx < x + GHOST_X + 17 && my >= y + GHOST_Y - 1 && my < y + GHOST_Y + 17) {
            ItemStack carried = menu.getCarried();
            if (button == 1) wanted = ItemStack.EMPTY;
            else if (!carried.isEmpty()) wanted = carried.copyWithCount(1);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (tab == 1 && picking) {
            int rows = (found.size() + PK_COLS - 1) / PK_COLS;
            pickScroll = (int) Math.max(0, Math.min(Math.max(0, rows - PK_ROWS), pickScroll - sy));
            return true;
        }
        if (tab == 0 && state != null) {
            int max = Math.max(0, state.views().size() * ROW + 4 - LIST_H);
            listScroll = (int) Math.max(0, Math.min(max, listScroll - sy * ROW));
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (picking) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                closePicker();
                return true;
            }
            if (search.isFocused()) {
                search.keyPressed(key, scan, mods);
                return true;
            }
        }
        if (note != null && note.isFocused() && key != GLFW.GLFW_KEY_ESCAPE) {
            note.keyPressed(key, scan, mods);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent
        public static void onScreens(RegisterMenuScreensEvent event) {
            event.register(Bulletin.MENU.get(), BulletinScreen::new);
        }
    }
}
