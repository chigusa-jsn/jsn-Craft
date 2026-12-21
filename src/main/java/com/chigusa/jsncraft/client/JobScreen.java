package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.fishing.FishRank;
import com.chigusa.jsncraft.network.FishDexPayload;
import com.chigusa.jsncraft.network.DishDexPayload;

import com.chigusa.jsncraft.network.BoardSnapshotPayload;
import com.chigusa.jsncraft.network.BoardSnapshotPayload.BoardView;
import com.chigusa.jsncraft.network.BoardSnapshotPayload.NodeView;
import com.chigusa.jsncraft.network.BoardSnapshotPayload.StatLine;
import com.chigusa.jsncraft.network.ClientJobCache;
import com.chigusa.jsncraft.network.JobSyncPayload;
import com.chigusa.jsncraft.network.QuestActionPayload;
import com.chigusa.jsncraft.network.QuestListPayload;
import com.chigusa.jsncraft.network.QuestListPayload.ObjectiveView;
import com.chigusa.jsncraft.network.QuestListPayload.QuestView;
import com.chigusa.jsncraft.network.UnlockNodePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 職業メニュー。タブで「ステータス」「戦闘ボード」「生活ボード」「依頼」を切り替える。
 * ボードはドラッグで動かせる（盤面型の大きなボードにも対応できるように）。
 */
public class JobScreen extends Screen {

    private static final int TAB_STATUS = 0, TAB_COMBAT = 1, TAB_LIFE = 2, TAB_QUEST = 3, TAB_SKILL = 4, TAB_DEX = 5;
    private static final int LIST_W = 120, ROW_H = 12;
    private static final int NODE = 22, GAP_X = 38, GAP_Y = 34;

    private static int lastTab = TAB_STATUS;

    public static void startOnTab(int tab) {
        if (tab >= TAB_STATUS && tab <= TAB_DEX) lastTab = tab;
    }

    private BoardSnapshotPayload data;
    private int tab = lastTab;
    private int boardIndex = 0;
    private Button prevBtn, nextBtn;
    private Button acceptBtn, turnInBtn, abandonBtn, claimBtn;
    private Button titleBtn;
    private boolean titleMenu;
    @Nullable private String selectedQuest;
    /** 選択報酬で選んだ候補の番号（どの依頼のものか picksFor で覚える） */
    private final java.util.Set<Integer> picks = new java.util.LinkedHashSet<>();
    @Nullable private String picksFor;
    private int choiceX = -1000, choiceY = -1000;
    private int questScroll;
    /** 受けられる依頼の絞り込み：0=全部 1=特別 2=職業 3=通常（開き直しても覚えておく） */
    private static int questFilter;
    private static final String CHIPS = "\u0000chips";
    private static final String[] FILTER_CAT = {"", "special", "job", "normal"};
    private static final String[] FILTER_NAME = {"全部", "特別", "職業", "通常"};
    private double panX, panY;
    /** ボードの拡大率（マウスホイールで変える） */
    private float zoom = 1.0F;

    private int left, top, panelW, panelH;

    public JobScreen(BoardSnapshotPayload data) {
        super(Component.literal("職業メニュー"));
        this.data = data;
    }

    public void update(BoardSnapshotPayload data) {
        this.data = data;
    }

    @Override
    protected void init() {
        panelW = Math.min(width - 20, 340);
        panelH = Math.min(height - 20, 230);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;

        int tabW = (panelW - 28) / 6;
        addRenderableWidget(Button.builder(Component.literal("ステータス"), b -> setTab(TAB_STATUS))
                .bounds(left + 4, top + 4, tabW, 18).build());
        addRenderableWidget(Button.builder(Component.literal("戦闘ボード").withStyle(ChatFormatting.RED), b -> setTab(TAB_COMBAT))
                .bounds(left + 8 + tabW, top + 4, tabW, 18).build());
        addRenderableWidget(Button.builder(Component.literal("生活ボード").withStyle(ChatFormatting.GREEN), b -> setTab(TAB_LIFE))
                .bounds(left + 12 + tabW * 2, top + 4, tabW, 18).build());
        addRenderableWidget(Button.builder(Component.literal("依頼").withStyle(ChatFormatting.YELLOW), b -> setTab(TAB_QUEST))
                .bounds(left + 16 + tabW * 3, top + 4, tabW, 18).build());
        addRenderableWidget(Button.builder(Component.literal("スキル").withStyle(ChatFormatting.LIGHT_PURPLE), b -> setTab(TAB_SKILL))
                .bounds(left + 20 + tabW * 4, top + 4, tabW, 18).build());
        addRenderableWidget(Button.builder(Component.literal("図鑑").withStyle(ChatFormatting.AQUA), b -> setTab(TAB_DEX))
                .bounds(left + 24 + tabW * 5, top + 4, tabW, 18).build());

        // 図鑑タブの切り替え（魚 / 料理）
        int dy = top + panelH - 16;
        fishDexBtn = addRenderableWidget(Button.builder(Component.literal("魚"), b -> { dexMode = 0; dexScroll = 0; })
                .bounds(left + 8, dy, 26, 13).build());
        dishDexBtn = addRenderableWidget(Button.builder(Component.literal("料理"), b -> { dexMode = 1; dexScroll = 0; })
                .bounds(left + 36, dy, 32, 13).build());
        monDexBtn = addRenderableWidget(Button.builder(Component.literal("モンスター"), b -> { dexMode = 2; dexScroll = 0; })
                .bounds(left + 70, dy, 56, 13).build());
        figDexBtn = addRenderableWidget(Button.builder(Component.literal("フィギュア"), b -> { dexMode = 3; dexScroll = 0; })
                .bounds(left + 128, dy, 56, 13).build());
        weaponDexBtn = addRenderableWidget(Button.builder(Component.literal("武器"), b -> { dexMode = 4; dexScroll = 0; })
                .bounds(left + 186, dy, 32, 13).build());

        // 肩書の変更（ステータスタブ）
        titleBtn = addRenderableWidget(Button.builder(Component.literal("肩書を変更"), b -> titleMenu = !titleMenu)
                .bounds(left + panelW - 80, top + 32, 70, 14).build());

        // 依頼のボタン（詳細の下）
        int qx = left + LIST_W + 14, qy = top + panelH - 22;
        acceptBtn = addRenderableWidget(Button.builder(Component.literal("受ける"), b -> questAction(QuestActionPayload.ACCEPT))
                .bounds(qx, qy, 60, 16).build());
        turnInBtn = addRenderableWidget(Button.builder(Component.literal("報告する"), b -> questAction(QuestActionPayload.TURN_IN))
                .bounds(qx, qy, 60, 16).build());
        claimBtn = addRenderableWidget(Button.builder(Component.literal("報酬を受け取る"), b -> questAction(QuestActionPayload.CLAIM))
                .bounds(qx, qy, 84, 16).build());
        abandonBtn = addRenderableWidget(Button.builder(Component.literal("あきらめる"), b -> questAction(QuestActionPayload.ABANDON))
                .bounds(left + panelW - 72, qy, 64, 16).build());

        // 引き継いだボード（基本職のボードなど）との切り替え
        int by = top + panelH - 17;
        prevBtn = addRenderableWidget(Button.builder(Component.literal("◀"), b -> boardIndex--)
                .bounds(left + panelW - 62, by, 16, 14).build());
        nextBtn = addRenderableWidget(Button.builder(Component.literal("▶"), b -> boardIndex++)
                .bounds(left + panelW - 20, by, 16, 14).build());
    }

    private List<BoardView> boards() {
        if (tab == TAB_COMBAT) return data.combat();
        if (tab == TAB_LIFE) return data.life();
        return List.of();
    }

    private boolean isBoardTab() {
        return tab == TAB_COMBAT || tab == TAB_LIFE;
    }

    private Optional<BoardView> currentBoard() {
        List<BoardView> list = boards();
        if (list.isEmpty()) return Optional.empty();
        boardIndex = Math.max(0, Math.min(boardIndex, list.size() - 1));
        return Optional.of(list.get(boardIndex));
    }

    private void setTab(int t) {
        tab = t;
        lastTab = t;
        zoom = 1.0F;
        boardIndex = 0;
        panX = 0;
        panY = 0;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- 描画 ----

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        capFps();
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        titleBtn.visible = tab == TAB_STATUS;
        Button[] dexBtns = {fishDexBtn, dishDexBtn, monDexBtn, figDexBtn, weaponDexBtn};
        for (int i = 0; i < dexBtns.length; i++) {
            dexBtns[i].visible = tab == TAB_DEX;
            dexBtns[i].active = dexMode != i;
        }
        if (tab != TAB_STATUS) titleMenu = false;
        boolean multi = isBoardTab() && boards().size() > 1;
        QuestView selected = selectedQuest();
        QuestListPayload ql = QuestListPayload.client;
        boolean questTab = tab == TAB_QUEST && selected != null;
        acceptBtn.visible = questTab && selected.isAvailable();
        acceptBtn.active = ql.atReceptionist() && ql.activeCount() < ql.maxActive();
        turnInBtn.visible = questTab && selected.isActive();
        turnInBtn.active = selected != null && selected.canTurnIn();
        abandonBtn.visible = questTab && selected.isActive();
        claimBtn.visible = questTab && selected.isReported();
        if (selected == null || !selected.id().equals(picksFor)) {
            picks.clear();
            picksFor = selected == null ? null : selected.id();
        }
        claimBtn.active = ql.atReceptionist() && selected != null && picks.size() == selected.pickCount();
        currentBoard();
        prevBtn.visible = multi;
        nextBtn.visible = multi;
        prevBtn.active = boardIndex > 0;
        nextBtn.active = boardIndex < boards().size() - 1;

        super.render(g, mouseX, mouseY, partialTick); // 背景・パネル・ボタン

        if (tab == TAB_STATUS) {
            renderStatus(g);
            if (titleMenu) renderTitleMenu(g, mouseX, mouseY);
        } else if (tab == TAB_SKILL) {
            renderSkills(g, mouseX, mouseY);
        } else if (tab == TAB_DEX) {
            renderDex(g, mouseX, mouseY);
        } else if (tab == TAB_QUEST) {
            renderQuests(g, mouseX, mouseY);
        } else {
            Optional<BoardView> board = currentBoard();
            if (board.isEmpty()) {
                g.drawCenteredString(font, (tab == TAB_COMBAT ? "戦闘" : "生活") + "ジョブに就いていません（/job change）",
                        left + panelW / 2, top + panelH / 2, 0xAAAAAA);
            } else if (board.get().nodes().isEmpty()) {
                renderBoardHeader(g, board.get());
                g.drawCenteredString(font, "この職業のスキルボードはまだありません", left + panelW / 2, top + panelH / 2, 0xAAAAAA);
            } else {
                renderBoard(g, board.get(), mouseX, mouseY);
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // 後ろの景色をぼかすと毎フレームGPUが重いので、暗くするだけにする（バニラのインベントリと同じ）
        if (minecraft != null && minecraft.level != null) renderTransparentBackground(g);
        else super.renderBackground(g, mouseX, mouseY, partialTick);
        // パネル（ボタンより先に描く）
        g.fill(left, top + 26, left + panelW, top + panelH, 0xE0101018);
        outline(g, left, top + 26, panelW, panelH - 26, 0xFF5A5A78);
    }

    private void renderStatus(GuiGraphics g) {
        trialButtons.clear();
        trialJobs.clear();
        int x = left + 12;
        int y = top + 34;
        Minecraft mc = Minecraft.getInstance();
        JobSyncPayload own = mc.player != null ? ClientJobCache.get(mc.player.getId()) : null;
        // 名前と肩書
        Component name = mc.player != null ? mc.player.getName().copy().withStyle(ChatFormatting.BOLD) : Component.empty();
        String title = own != null ? own.title() : "";
        Component titleText = title.isEmpty()
                ? Component.literal("肩書なし").withStyle(ChatFormatting.DARK_GRAY)
                : Component.literal("《" + title + "》").withStyle(ChatFormatting.GOLD);
        g.drawString(font, Component.empty().append(name).append("  ").append(titleText), x, y + 3, 0xFFFFFF);
        y += 16;
        y = jobLine(g, x, y, "[戦闘] ", ChatFormatting.RED, data.combat().stream().findFirst());
        y = jobLine(g, x, y, "[生活] ", ChatFormatting.GREEN, data.life().stream().findFirst());
        y += 4;
        g.fill(x, y, left + panelW - 12, y + 1, 0xFF5A5A78);
        y += 6;

        // 能力値は2列で並べる（左列の下まで行ったら右列へ）
        List<StatLine> stats = data.stats();
        int perColumn = (stats.size() + 1) / 2;
        int colW = (panelW - 24) / 2;
        int startY = y;
        for (int i = 0; i < stats.size(); i++) {
            StatLine s = stats.get(i);
            int col = i / perColumn;
            int cx = x + col * (colW + 4);
            int cy = startY + (i % perColumn) * 11;
            if (cy > top + panelH - 12) continue;
            int valueX = cx + colW - 44;
            g.drawString(font, s.name(), cx, cy, 0xDDDDDD);
            g.drawString(font, s.value(), valueX - font.width(s.value()), cy, 0xFFFFFF);
            if (!s.bonus().isEmpty()) {
                g.drawString(font, s.bonus(), valueX + 4, cy, 0x55FF55);
            }
        }
    }

    private int jobLine(GuiGraphics g, int x, int y, String label, ChatFormatting color, Optional<BoardView> view) {
        Component line;
        if (view.isEmpty()) {
            line = Component.literal(label).withStyle(color).append(Component.literal("なし").withStyle(ChatFormatting.GRAY));
        } else {
            BoardView v = view.get();
            line = Component.literal(label).withStyle(color).append(v.jobName().copy())
                    .append(Component.literal(" Lv." + v.level()).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal("   SP " + v.points()).withStyle(ChatFormatting.AQUA));
            // 次のレベルまでの経験値
            if (v.xpNext() > 0) line = line.copy().append(Component.literal("   次Lvまで " + Math.max(0, v.xpNext() - v.xp()) + " EXP").withStyle(ChatFormatting.GREEN));
            else line = line.copy().append(Component.literal("   MAX").withStyle(ChatFormatting.GOLD));
        }
        g.drawString(font, line, x, y, 0xFFFFFF);
        // 昇格の試練（壁にいるときだけ）
        if (view.isPresent() && !view.get().trial().isEmpty()) {
            BoardView v = view.get();
            y += 11;
            String t = font.plainSubstrByWidth(v.trial(), panelW - 30);
            g.drawString(font, t, x + 8, y, 0xFFFFFF);
        }
        return y + 12;
    }

    // 昇格の試練の「納品する」ボタン（描くたびに作り直す）
    private final java.util.List<int[]> trialButtons = new java.util.ArrayList<>();
    private final java.util.List<String> trialJobs = new java.util.ArrayList<>();
    private int lastMouseX, lastMouseY;

    private boolean trialHoverX(int bx, int bw, int y) {
        return lastMouseX >= bx && lastMouseX < bx + bw && lastMouseY >= y - 2 && lastMouseY < y + 9;
    }

    private void renderBoardHeader(GuiGraphics g, BoardView v) {
        Component head = v.jobName().copy().append(Component.literal(" Lv." + v.level()).withStyle(ChatFormatting.WHITE));
        if (v.inherited()) head = head.copy().append(Component.literal(" (引き継ぎ：技とパッシブだけ有効)").withStyle(ChatFormatting.GRAY));
        g.drawString(font, head, left + 10, top + 32, 0xFFFFFF);
        if (boards().size() > 1) {
            g.drawCenteredString(font, (boardIndex + 1) + "/" + boards().size(), left + panelW - 33, top + panelH - 14, 0xAAAAAA);
        }
        String sp = "スキルポイント " + v.points();
        g.drawString(font, sp, left + panelW - 10 - font.width(sp), top + 32, 0x55FFFF);
    }

    /** 六角形のパネル1枚の半径（ふつう／★） */
    private static final int HEX_R = 11, HEX_R_BIG = 14;
    private static final int HEX_W = 24, HEX_H = 21;

    private static boolean isHex(BoardView v) {
        return "hex".equals(v.style());
    }

    private int nodeX(BoardView v, int originX, NodeView n) {
        return originX + (int) Math.round(n.x() * (isHex(v) ? HEX_W : GAP_X));
    }

    private int nodeY(BoardView v, int originY, NodeView n) {
        return originY + (int) Math.round(n.y() * (isHex(v) ? HEX_H : GAP_Y));
    }

    private int boardOriginY(BoardView v, int areaT, int areaB) {
        return (isHex(v) ? (areaT + areaB) / 2 : areaT + 14) + (int) panY;
    }

    private static int nodeRadius(BoardView v, NodeView n) {
        if (!isHex(v)) return NODE / 2;
        return n.big() ? HEX_R_BIG : HEX_R;
    }

    /** アイコン用のアイテムは毎フレーム作らずに使い回す */
    private static final java.util.Map<ResourceLocation, ItemStack> ICON_STACKS = new java.util.HashMap<>();

    private static ItemStack iconStack(ResourceLocation id) {
        return ICON_STACKS.computeIfAbsent(id, k -> {
            Item it = BuiltInRegistries.ITEM.get(k);
            return it == Items.AIR ? ItemStack.EMPTY : new ItemStack(it);
        });
    }

    private static boolean overNode(BoardView v, NodeView n, int cx, int cy, double mx, double my) {
        int r = nodeRadius(v, n);
        if (isHex(v)) return (mx - cx) * (mx - cx) + (my - cy) * (my - cy) <= r * r;
        return mx >= cx - r && mx < cx + r && my >= cy - r && my < cy + r;
    }

    /** このパネルを今開けられるか */
    private static boolean canUnlock(BoardView v, NodeView n) {
        return !v.isUnlocked(n.id()) && v.isReachable(n) && v.points() >= n.cost() && v.level() >= n.minLevel();
    }

    // ---- 計測（スキルボードで F8）：重さの原因を調べるための表示 ----
    private static boolean diag;
    private static int[] gpuQuery;
    private static int gpuFrame;
    private static double gpuMs, cpuMs;
    private static int dLines, dNodes, dIcons, dTotal;

    private static void gpuBegin() {
        if (gpuQuery == null) gpuQuery = new int[]{org.lwjgl.opengl.GL15.glGenQueries(), org.lwjgl.opengl.GL15.glGenQueries()};
        org.lwjgl.opengl.GL15.glBeginQuery(org.lwjgl.opengl.GL33.GL_TIME_ELAPSED, gpuQuery[gpuFrame & 1]);
    }

    private static void gpuEnd() {
        org.lwjgl.opengl.GL15.glEndQuery(org.lwjgl.opengl.GL33.GL_TIME_ELAPSED);
        int prev = gpuQuery[(gpuFrame + 1) & 1];
        if (gpuFrame > 0 && org.lwjgl.opengl.GL15.glGetQueryObjecti(prev, org.lwjgl.opengl.GL15.GL_QUERY_RESULT_AVAILABLE) != 0) {
            long ns = org.lwjgl.opengl.GL33.glGetQueryObjecti64(prev, org.lwjgl.opengl.GL15.GL_QUERY_RESULT);
            gpuMs = gpuMs * 0.9 + ns / 1e6 * 0.1;
        }
        gpuFrame++;
    }

    private void renderDiag(GuiGraphics g) {
        var mc = Minecraft.getInstance();
        var w = mc.getWindow();
        int limit = mc.options.framerateLimit().get();
        String[] lines = {
                "§e[計測] F8で閉じる",
                "FPS " + mc.getFps() + "　上限 " + (limit >= 260 ? "無制限" : limit) + (mc.options.enableVsync().get() ? "（垂直同期オン）" : ""),
                "画面 " + w.getWidth() + "×" + w.getHeight() + "　GUIの大きさ " + (int) w.getGuiScale(),
                String.format("ボードを描く時間　CPU %.2fms　GPU %.2fms", cpuMs, gpuMs),
                "パネル " + dNodes + "/" + dTotal + "　線 " + dLines + "　アイコン " + dIcons + "　描き直し " + redraws + "回",
                String.format("1秒あたりのGPU時間（ボード分）≒ %.0fms", gpuMs * mc.getFps()),
                "GPU: " + com.mojang.blaze3d.platform.GlUtil.getRenderer()};
        int x = 4, y = 4, wd = 0;
        for (String l : lines) wd = Math.max(wd, font.width(l));
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(x - 2, y - 2, x + wd + 2, y + lines.length * 10, 0xC0000000);
        for (String l : lines) {
            g.drawString(font, l, x, y, 0xFFFFFF, false);
            y += 10;
        }
        g.pose().popPose();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_F8) {
            diag = !diag;
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private void renderBoard(GuiGraphics g, BoardView v, int mouseX, int mouseY) {
        renderBoardHeader(g, v);
        long cpu0 = System.nanoTime();
        if (diag) {
            g.flush();
            gpuBegin();
        }
        dLines = dNodes = dIcons = 0;
        dTotal = v.nodes().size();

        int areaL = left + 2, areaT = top + 44, areaR = left + panelW - 2, areaB = top + panelH - 20;
        int originX = (areaL + areaR) / 2 + (int) panX;
        int originY = boardOriginY(v, areaT, areaB);
        boolean hex = isHex(v);

        double mx = originX + (mouseX - originX) / zoom, my = originY + (mouseY - originY) / zoom;
        // 見えている範囲（拡大前の座標で）。外にあるものは描かない
        double visL = originX + (areaL - originX) / zoom, visR = originX + (areaR - originX) / zoom;
        double visT = originY + (areaT - originY) / zoom, visB = originY + (areaB - originY) / zoom;

        // どのパネルが見えているか・マウスが乗っているか（軽いので毎回）
        NodeView hovered = null;
        boolean inArea = mouseX >= areaL && mouseX < areaR && mouseY >= areaT && mouseY < areaB;
        List<NodeView> shown = new ArrayList<>();
        for (NodeView n : v.nodes()) {
            int cx = nodeX(v, originX, n), cy = nodeY(v, originY, n);
            int r = nodeRadius(v, n) + 2;
            if (cx + r < visL || cx - r > visR || cy + r < visT || cy - r > visB) continue;
            shown.add(n);
            if (inArea && overNode(v, n, cx, cy, mx, my)) hovered = n;
        }

        // ボードの絵は、動かした・開放したときだけ描き直して、ふだんは前の絵を貼るだけ（GPUがほぼ休める）
        var mc = Minecraft.getInstance();
        int fbW = mc.getWindow().getWidth(), fbH = mc.getWindow().getHeight();
        String key = System.identityHashCode(v) + "|" + panX + "|" + panY + "|" + zoom + "|" + areaL + "," + areaT + "," + areaR + "," + areaB + "|" + fbW + "x" + fbH + "|" + mc.getWindow().getGuiScale();
        boolean dirty = boardCache == null || boardCache.width != fbW || boardCache.height != fbH || !key.equals(boardKey);
        if (dirty) {
            g.flush();
            if (boardCache == null) boardCache = new com.mojang.blaze3d.pipeline.TextureTarget(fbW, fbH, true, Minecraft.ON_OSX);
            else if (boardCache.width != fbW || boardCache.height != fbH) boardCache.resize(fbW, fbH, Minecraft.ON_OSX);
            boardCache.setClearColor(0, 0, 0, 0);
            boardCache.clear(Minecraft.ON_OSX);
            boardCache.bindWrite(true);
            drawBoardBody(g, v, originX, originY, hex, areaL, areaT, areaR, areaB, visL, visR, visT, visB, shown);
            g.flush();
            mc.getMainRenderTarget().bindWrite(true);
            boardKey = key;
            redraws++;
        }
        blitBoard(g, areaL, areaT, areaR, areaB);
        if (diag) {
            g.flush();
            gpuEnd();
        }
        cpuMs = cpuMs * 0.9 + (System.nanoTime() - cpu0) / 1e6 * 0.1;

        g.drawString(font, "ドラッグで移動 / ホイールで拡大縮小 / クリックで解放" + (diag ? "" : "　§8F8：重さの計測"), areaL + 6, top + panelH - 14, 0x666677);
        if (diag) renderDiag(g);
        renderBoardTip(g, v, hovered, mouseX, mouseY);
    }

    /** ボードの絵を貼る（描き直した絵は上下が逆なので v を反対に） */
    private void blitBoard(GuiGraphics g, int l, int t, int r, int b) {
        g.flush();
        double s = Minecraft.getInstance().getWindow().getGuiScale();
        float u0 = (float) (l * s / boardCache.width), u1 = (float) (r * s / boardCache.width);
        float v0 = 1F - (float) (t * s / boardCache.height), v1 = 1F - (float) (b * s / boardCache.height);
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0, boardCache.getColorTextureId());
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        var m = g.pose().last().pose();
        var bb = com.mojang.blaze3d.vertex.Tesselator.getInstance().begin(com.mojang.blaze3d.vertex.VertexFormat.Mode.QUADS, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_TEX);
        bb.addVertex(m, l, t, 0).setUv(u0, v0);
        bb.addVertex(m, l, b, 0).setUv(u0, v1);
        bb.addVertex(m, r, b, 0).setUv(u1, v1);
        bb.addVertex(m, r, t, 0).setUv(u1, v0);
        com.mojang.blaze3d.vertex.BufferUploader.drawWithShader(bb.buildOrThrow());
    }

    @Override
    public void removed() {
        super.removed();
        if (boardCache != null) {
            boardCache.destroyBuffers();
            boardCache = null;
            boardKey = "";
        }
    }

    /** この画面を開いている間は 60fps まで（画面を見ているだけならこれで十分。GPUを休ませる） */
    private static long lastFrameNs;

    private static void capFps() {
        long frame = 1_000_000_000L / 60;
        long now = System.nanoTime();
        long wait = lastFrameNs + frame - now;
        if (wait > 0 && wait < frame) {
            try {
                Thread.sleep(wait / 1_000_000L, (int) (wait % 1_000_000L));
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            now = System.nanoTime();
        }
        lastFrameNs = now;
    }

    private com.mojang.blaze3d.pipeline.TextureTarget boardCache;
    private String boardKey = "";
    private static int redraws;

    private void drawBoardBody(GuiGraphics g, BoardView v, int originX, int originY, boolean hex, int areaL, int areaT, int areaR, int areaB,
                               double visL, double visR, double visT, double visB, List<NodeView> shown) {
        g.enableScissor(areaL, areaT, areaR, areaB);
        // 背景（不透明）：半透明のまま貼ると、暗くする重ね塗りの色がずれるので
        g.fill(areaL, areaT, areaR, areaB, 0xFF16161E);
        // 拡大・縮小：真ん中を中心に描く大きさを変える
        g.pose().pushPose();
        g.pose().translate(originX, originY, 0);
        g.pose().scale(zoom, zoom, 1F);
        g.pose().translate(-originX, -originY, 0);

        // 線（同じ線を2回描かない・探すのは表で）
        java.util.Map<String, NodeView> byId = new java.util.HashMap<>();
        for (NodeView n : v.nodes()) byId.put(n.id(), n);
        java.util.Set<String> drawn = new java.util.HashSet<>();
        for (NodeView n : v.nodes()) {
            for (String linkId : n.links()) {
                NodeView other = byId.get(linkId);
                if (other == null) continue;
                String key = n.id().compareTo(linkId) < 0 ? n.id() + "|" + linkId : linkId + "|" + n.id();
                if (!drawn.add(key)) continue;
                int ax = nodeX(v, originX, other), ay = nodeY(v, originY, other);
                int bx = nodeX(v, originX, n), by = nodeY(v, originY, n);
                if (Math.max(ax, bx) < visL - 2 || Math.min(ax, bx) > visR + 2
                        || Math.max(ay, by) < visT - 2 || Math.min(ay, by) > visB + 2) continue;
                dLines++;
                boolean lit = v.isUnlocked(n.id()) && v.isUnlocked(other.id());
                int color = lit ? 0xFFFFC14D : 0xFF3A3A4A;
                if (hex) straight(g, ax, ay, bx, by, color);
                else connect(g, ax, ay, bx, by, color);
            }
        }

        // パネル：①枠を全部 → ②アイコンを全部 → ③暗くする・文字を全部（まとめて描いてGPUに送る回数を減らす）
        dNodes = shown.size();

        for (NodeView n : shown) {
            int cx = nodeX(v, originX, n), cy = nodeY(v, originY, n);
            int r = nodeRadius(v, n);
            boolean unlocked = v.isUnlocked(n.id());
            boolean reachable = v.isReachable(n);
            boolean levelOk = v.level() >= n.minLevel();
            boolean affordable = v.points() >= n.cost();
            int border = unlocked ? 0xFFFFC14D
                    : !levelOk && reachable ? 0xFF994444
                    : reachable && affordable ? 0xFF55DD77
                    : reachable ? 0xFF5588AA
                    : 0xFF34343E;
            int inner = unlocked ? 0xFF3A2E10 : n.masked() ? 0xFF2A1A3A : 0xFF1A1A22;
            if (hex) {
                if (n.big()) fillHex(g, cx, cy, r + 2, unlocked ? 0x80FFC14D : 0x40FFFFFF); // ★は光る縁
                fillHex(g, cx, cy, r, border);
                fillHex(g, cx, cy, r - 2, inner);
            } else {
                g.fill(cx - r - 1, cy - r - 1, cx + r + 1, cy + r + 1, border);
                g.fill(cx - r + 1, cy - r + 1, cx + r - 1, cy + r - 1, inner);
            }
        }
        g.flush();

        for (NodeView n : shown) {
            if (n.masked() || n.icon().isEmpty()) continue;
            int cx = nodeX(v, originX, n), cy = nodeY(v, originY, n);
            ResourceLocation icon = n.icon().get();
            dIcons++;
            if (SkillIcons.isCustom(icon)) SkillIcons.draw(g, icon, cx - 8, cy - 8);
            else {
                ItemStack st = iconStack(icon);
                if (!st.isEmpty()) g.renderItem(st, cx - 8, cy - 8);
            }
        }

        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        for (NodeView n : shown) {
            int cx = nodeX(v, originX, n), cy = nodeY(v, originY, n);
            int r = nodeRadius(v, n);
            boolean unlocked = v.isUnlocked(n.id());
            boolean hasIcon = !n.masked() && n.icon().isPresent()
                    && (SkillIcons.isCustom(n.icon().get()) || !iconStack(n.icon().get()).isEmpty());
            if (n.masked()) {
                g.drawCenteredString(font, "？", cx, cy - 4, 0xD0A0FF);
            } else if (hasIcon) {
                if (!unlocked) {
                    if (hex) fillHex(g, cx, cy, r - 2, 0x88000000);
                    else g.fill(cx - r + 1, cy - r + 1, cx + r - 1, cy + r - 1, 0x88000000);
                }
            } else {
                String c = n.name().getString().isEmpty() ? "?" : n.name().getString().substring(0, 1);
                g.drawCenteredString(font, c, cx, cy - 4, unlocked ? 0xFFE08A : 0x888888);
            }
        }
        g.pose().translate(0, 0, 50);
        g.pose().scale(0.5F, 0.5F, 1F);
        for (NodeView n : shown) {
            if (v.level() >= n.minLevel() || v.isUnlocked(n.id())) continue;
            int cx = nodeX(v, originX, n), cy = nodeY(v, originY, n);
            String lv = "Lv" + n.minLevel();
            g.drawString(font, lv, (cx * 2) - font.width(lv) / 2, (cy + nodeRadius(v, n) - 6) * 2, 0xFFFF7777);
        }
        g.pose().popPose();

        g.pose().popPose();
        g.disableScissor();
    }

    private void renderBoardTip(GuiGraphics g, BoardView v, NodeView hovered, int mouseX, int mouseY) {
        if (hovered != null) {
            List<Component> tip = new ArrayList<>();
            tip.add(hovered.name().copy().withStyle(ChatFormatting.BOLD));
            if (hovered.masked()) {
                tip.add(Component.literal("隣のパネルを開けると、中身がわかる").withStyle(ChatFormatting.LIGHT_PURPLE));
            } else {
                for (Component e : hovered.effects()) {
                    for (var line : font.split(e, 220)) tip.add(Component.literal(toStr(line)).withStyle(e.getStyle()));
                }
            }
            tip.add(Component.literal("コスト: " + hovered.cost() + " SP").withStyle(ChatFormatting.GRAY));
            if (v.isUnlocked(hovered.id())) {
                tip.add(Component.literal("解放済み").withStyle(ChatFormatting.GOLD));
            } else if (!v.isReachable(hovered)) {
                tip.add(Component.literal("つながったパネルを先に解放").withStyle(ChatFormatting.DARK_GRAY));
            } else if (v.level() < hovered.minLevel()) {
                tip.add(Component.literal("Lv." + hovered.minLevel() + " から開けられます（今 Lv." + v.level() + "）").withStyle(ChatFormatting.RED));
            } else if (v.points() < hovered.cost()) {
                tip.add(Component.literal("ポイントが足りません").withStyle(ChatFormatting.RED));
            } else {
                tip.add(Component.literal("クリックで解放").withStyle(ChatFormatting.GREEN));
            }
            g.renderComponentTooltip(font, tip, mouseX, mouseY);
        }
    }

    /** 先のとがった六角形（上下がとがる）を塗る */
    private static void fillHex(GuiGraphics g, int cx, int cy, int r, int color) {
        float halfW = r * 0.866F;
        // まん中の太いところは1枚の四角で、上下のとがったところだけ1行ずつ
        int band = (int) Math.floor(r / 2F - 0.5F);
        int hw = Math.round(halfW);
        g.fill(cx - hw, cy - band - 1, cx + hw, cy + band + 1, color);
        for (int dy = -r; dy < r; dy++) {
            if (dy >= -band - 1 && dy <= band) continue;
            float ady = Math.abs(dy + 0.5F);
            float w = ady <= r / 2F ? halfW : halfW * (r - ady) / (r / 2F);
            if (w <= 0) continue;
            g.fill(Math.round(cx - w), cy + dy, Math.round(cx + w), cy + dy + 1, color);
        }
    }

    /** 2点をまっすぐな線でつなぐ（六角形ボード用） */
    private static void straight(GuiGraphics g, int ax, int ay, int bx, int by, int color) {
        // 点を並べず、回した細長い四角1枚で描く（重くならないように）
        float dx = bx - ax, dy = by - ay;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.5F) return;
        g.pose().pushPose();
        g.pose().translate(ax, ay, 0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotation((float) Math.atan2(dy, dx)));
        g.fill(0, -1, Math.round(len) + 1, 1, color);
        g.pose().popPose();
    }

    // ---- 操作 ----

    // ---- 肩書の一覧（ステータスタブの「肩書を変更」） ----

    private List<String> titleOptions() {
        List<String> out = new ArrayList<>();
        out.add("");
        out.addAll(data.titles());
        return out;
    }

    private int titleMenuX() {
        return left + panelW - 172;
    }

    private int titleScroll;

    /** 一覧の高さ（画面の下にはみ出さないように。はみ出す分はスクロール） */
    private int titleMenuH() {
        int full = titleOptions().size() * 12 + 4 + (data.titles().isEmpty() ? 12 : 0);
        return Math.min(full, top + panelH - 8 - (top + 48));
    }

    private int titleMaxScroll() {
        int full = titleOptions().size() * 12 + 4 + (data.titles().isEmpty() ? 12 : 0);
        return Math.max(0, full - titleMenuH());
    }

    private void renderTitleMenu(GuiGraphics g, int mouseX, int mouseY) {
        int x = titleMenuX(), y = top + 48, w = 162;
        List<String> opts = titleOptions();
        int h = titleMenuH();
        titleScroll = Math.max(0, Math.min(titleMaxScroll(), titleScroll));
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF8888AA);
        g.fill(x, y, x + w, y + h, 0xF0181828);
        g.enableScissor(x, y, x + w, y + h);
        int ry = y + 2 - titleScroll;
        for (String t : opts) {
            boolean hover = mouseX >= x && mouseX < x + w && mouseY >= Math.max(ry, y) && mouseY < Math.min(ry + 12, y + h);
            if (hover) g.fill(x, ry, x + w, ry + 12, 0x40FFFFFF);
            Component label = t.isEmpty() ? Component.literal("（肩書をはずす）").withStyle(ChatFormatting.GRAY)
                    : Component.literal("《" + t + "》").withStyle(ChatFormatting.GOLD);
            g.drawString(font, label, x + 4, ry + 2, 0xFFFFFF);
            ry += 12;
        }
        if (data.titles().isEmpty()) {
            g.drawString(font, "依頼で肩書を手に入れよう", x + 4, ry + 2, 0x888899);
        }
        g.disableScissor();
        int max = titleMaxScroll();
        if (max > 0) {   // スクロールバー
            int full = h + max;
            int bh = Math.max(10, h * h / full);
            int by = y + (h - bh) * titleScroll / max;
            g.fill(x + w - 3, y, x + w - 1, y + h, 0x40FFFFFF);
            g.fill(x + w - 3, by, x + w - 1, by + bh, 0xFFCCCCEE);
        }
        g.pose().popPose();
    }

    /** 肩書の一覧が開いているときのクリック。一覧の外を押したら閉じる。 */
    private boolean clickTitleMenu(double mouseX, double mouseY) {
        int x = titleMenuX(), y = top + 48, w = 162, h = titleMenuH();
        int ry = y + 2 - titleScroll;
        if (mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h) {
            for (String t : titleOptions()) {
                if (mouseY >= ry && mouseY < ry + 12) {
                    PacketDistributor.sendToServer(new com.chigusa.jsncraft.network.SetTitlePayload(t));
                    titleMenu = false;
                    return true;
                }
                ry += 12;
            }
            return true;
        }
        if (titleBtn.isMouseOver(mouseX, mouseY)) return false; // ボタン自身は普通に押させる
        titleMenu = false;
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (titleMenu && clickTitleMenu(mouseX, mouseY)) return true;
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button == 0 && tab == TAB_STATUS) {
            for (int i = 0; i < trialButtons.size(); i++) {
                int[] r = trialButtons.get(i);
                if (mouseX >= r[0] && mouseX < r[0] + r[2] && mouseY >= r[1] && mouseY < r[1] + r[3]) {
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.chigusa.jsncraft.network.UnlockNodePayload(trialJobs.get(i), "__trial__"));
                    minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    return true;
                }
            }
        }
        if (button == 0 && tab == TAB_QUEST) return clickChoice(mouseX, mouseY) || clickQuestList(mouseX, mouseY);
        if (tab == TAB_SKILL) return clickSkills(mouseX, mouseY, button);
        if (button != 0 || !isBoardTab()) return false;

        Optional<BoardView> board = currentBoard();
        if (board.isEmpty()) return false;
        BoardView v = board.get();

        int areaL = left + 2, areaT = top + 44, areaR = left + panelW - 2, areaB = top + panelH - 20;
        if (mouseX < areaL || mouseX >= areaR || mouseY < areaT || mouseY >= areaB) return false;
        int originX = (areaL + areaR) / 2 + (int) panX;
        int originY = boardOriginY(v, areaT, areaB);

        double mx = originX + (mouseX - originX) / zoom, my = originY + (mouseY - originY) / zoom;
        for (NodeView n : v.nodes()) {
            int cx = nodeX(v, originX, n), cy = nodeY(v, originY, n);
            if (overNode(v, n, cx, cy, mx, my)) {
                if (canUnlock(v, n)) PacketDistributor.sendToServer(new UnlockNodePayload(v.jobId(), n.id()));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isBoardTab() && button == 0) {
            panX += dragX;
            panY += dragY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    // ---- 依頼タブ ----

    private List<QuestView> quests() {
        return QuestListPayload.client.quests();
    }

    @Nullable
    private QuestView selectedQuest() {
        List<QuestView> list = quests();
        if (list.isEmpty()) return null;
        for (QuestView q : list) if (q.id().equals(selectedQuest)) return q;
        selectedQuest = list.get(0).id(); // 見つからなければ先頭を選ぶ
        return list.get(0);
    }

    private void questAction(int action) {
        QuestView q = selectedQuest();
        if (q == null) return;
        List<Integer> chosen = action == QuestActionPayload.CLAIM ? new ArrayList<>(picks) : List.of();
        PacketDistributor.sendToServer(new QuestActionPayload(q.id(), action, chosen));
    }

    /** 選択報酬のアイコンをクリック：受付嬢のそばで、報酬待ちの依頼なら選ぶ／外す。 */
    private boolean clickChoice(double mouseX, double mouseY) {
        QuestView q = selectedQuest();
        if (q == null || q.choices().isEmpty()) return false;
        for (int i = 0; i < q.choices().size(); i++) {
            int ix = choiceX + i * 20;
            if (mouseX >= ix && mouseX < ix + 18 && mouseY >= choiceY && mouseY < choiceY + 18) {
                if (!q.isReported() || !QuestListPayload.client.atReceptionist()) return true;
                if (!picks.remove(i)) {
                    if (q.pickCount() == 1) picks.clear(); // 1つだけなら選び直し
                    if (picks.size() < q.pickCount()) picks.add(i);
                }
                return true;
            }
        }
        return false;
    }

    private static int categoryColor(String category) {
        return switch (category) {
            case "special" -> 0xFFAA00;
            case "job" -> 0x55FF55;
            default -> 0xFFFFFF;
        };
    }

    private static String categoryMark(String category) {
        return switch (category) {
            case "special" -> "[特別] ";
            case "job" -> "[職業] ";
            default -> "[通常] ";
        };
    }

    /** 一覧の行の位置（見出しの分をずらす）。-1 なら見出し。 */
    private record Row(int y, @Nullable QuestView quest, @Nullable String header) {}

    private List<Row> questRows() {
        List<Row> rows = new ArrayList<>();
        int y = top + 32 - questScroll;
        QuestListPayload d = QuestListPayload.client;
        boolean anyReported = false;
        for (QuestView q : quests()) {
            if (!q.isReported()) continue;
            if (!anyReported) { rows.add(new Row(y, null, "報酬受け取り待ち")); y += ROW_H; anyReported = true; }
            rows.add(new Row(y, q, null));
            y += ROW_H;
        }
        if (anyReported) y += 4;
        rows.add(new Row(y, null, "受注中 " + d.activeCount() + "/" + d.maxActive()));
        y += ROW_H;
        boolean any = false;
        for (QuestView q : quests()) if (q.isActive()) { rows.add(new Row(y, q, null)); y += ROW_H; any = true; }
        if (!any) { rows.add(new Row(y, null, "  なし")); y += ROW_H; }
        y += 4;
        rows.add(new Row(y, null, "受けられる依頼"));
        y += ROW_H;
        rows.add(new Row(y, null, CHIPS));
        y += ROW_H + 3;
        any = false;
        for (QuestView q : quests()) if (q.isAvailable() && filterOk(q)) { rows.add(new Row(y, q, null)); y += ROW_H; any = true; }
        if (!any) rows.add(new Row(y, null, "  なし"));
        return rows;
    }

    private static boolean filterOk(QuestView q) {
        if (questFilter == 0) return true;
        String c = FILTER_CAT[questFilter];
        return c.equals("normal") ? !q.category().equals("special") && !q.category().equals("job") : q.category().equals(c);
    }

    private int countAvailable(int f) {
        int n = 0;
        for (QuestView q : quests()) {
            if (!q.isAvailable()) continue;
            int keep = questFilter;
            questFilter = f;
            if (filterOk(q)) n++;
            questFilter = keep;
        }
        return n;
    }

    /** 絞り込みボタンの左右の位置（[x0, x1] × 4） */
    private int[] chipBounds(int listL) {
        int[] w = new int[4];
        int total = 0;
        for (int i = 0; i < 4; i++) { w[i] = font.width(chipLabel(i)) + 6; total += w[i]; }
        int gap = Math.max(1, (LIST_W - 2 - total) / 3);
        int[] out = new int[8];
        int x = listL;
        for (int i = 0; i < 4; i++) { out[i * 2] = x; out[i * 2 + 1] = x + w[i]; x += w[i] + gap; }
        return out;
    }

    private String chipLabel(int i) {
        String full = FILTER_NAME[i] + countAvailable(i);
        return font.width(FILTER_NAME[0] + "99" + FILTER_NAME[1] + "99" + FILTER_NAME[2] + "99" + FILTER_NAME[3] + "99") + 24 <= LIST_W - 2 ? full
                : (i == 0 ? "全" : FILTER_NAME[i].substring(0, 1)) + countAvailable(i);
    }

    private void renderChips(GuiGraphics g, int listL, int y, int mouseX, int mouseY) {
        int[] b = chipBounds(listL);
        for (int i = 0; i < 4; i++) {
            boolean on = questFilter == i;
            boolean hover = mouseX >= b[i * 2] && mouseX < b[i * 2 + 1] && mouseY >= y - 2 && mouseY < y + ROW_H;
            int col = i == 0 ? 0xFFFFFF : categoryColor(FILTER_CAT[i]);
            g.fill(b[i * 2], y - 2, b[i * 2 + 1], y + ROW_H, on ? 0xFF3A3A5A : hover ? 0xFF2A2A40 : 0xFF1A1A28);
            if (on) {
                g.fill(b[i * 2], y + ROW_H - 1, b[i * 2 + 1], y + ROW_H, 0xFF000000 | col);
            }
            g.drawString(font, chipLabel(i), b[i * 2] + 3, y, on ? col : 0x888899);
        }
    }

    private void renderQuests(GuiGraphics g, int mouseX, int mouseY) {
        int listL = left + 6, listT = top + 30, listR = left + 6 + LIST_W, listB = top + panelH - 4;
        g.fill(listR + 3, listT, listR + 4, listB, 0xFF5A5A78);

        // 一覧
        g.enableScissor(listL, listT, listR, listB);
        QuestView selected = selectedQuest();
        for (Row r : questRows()) {
            if (CHIPS.equals(r.header())) {
                renderChips(g, listL, r.y(), mouseX, mouseY);
                continue;
            }
            if (r.header() != null) {
                g.drawString(font, r.header(), listL, r.y(), 0x8888AA);
                continue;
            }
            QuestView q = r.quest();
            boolean sel = selected != null && q.id().equals(selected.id());
            boolean hover = mouseX >= listL && mouseX < listR && mouseY >= r.y() - 1 && mouseY < r.y() + ROW_H - 1;
            if (sel) g.fill(listL, r.y() - 2, listR, r.y() + ROW_H - 2, 0x60FFFFFF);
            else if (hover) g.fill(listL, r.y() - 2, listR, r.y() + ROW_H - 2, 0x30FFFFFF);
            String mark = q.isReported() ? "★ " : q.canTurnIn() ? "✔ " : "";
            int color = q.isReported() ? 0xFFD700 : q.canTurnIn() ? 0x55FF55 : categoryColor(q.category());
            String text = font.plainSubstrByWidth(mark + q.title().getString(), LIST_W - 6);
            g.drawString(font, text, listL + 3, r.y(), color);
        }
        g.disableScissor();

        // 詳細
        int x = listR + 10, y = top + 32, w = left + panelW - 8 - x;
        if (selected == null) {
            g.drawString(font, "今受けられる依頼はありません", x, y, 0xAAAAAA);
            return;
        }
        g.drawString(font, Component.literal(categoryMark(selected.category())).withStyle(s -> s.withColor(categoryColor(selected.category())))
                .append(selected.title().copy().withStyle(ChatFormatting.BOLD)), x, y, 0xFFFFFF);
        y += 11;
        g.drawString(font, selected.period(), x, y, 0x888899);
        y += 12;
        for (FormattedCharSequence line : font.split(selected.description(), w)) {
            g.drawString(font, line, x, y, 0xCCCCCC);
            y += 10;
        }
        y += 4;
        g.drawString(font, "目標", x, y, 0xFFFF55);
        y += 11;
        for (ObjectiveView o : selected.objectives()) {
            String count = " " + o.progress() + "/" + o.count();
            Component line = Component.literal(o.done() ? "✔ " : "・").append(o.label().copy()).append(count);
            for (FormattedCharSequence part : font.split(line, w)) {
                g.drawString(font, part, x + 2, y, o.done() ? 0x55FF55 : 0xFFFFFF);
                y += 10;
            }
        }
        y += 4;
        if (!selected.rewards().isEmpty()) {
            g.drawString(font, "報酬", x, y, 0xFFFF55);
            y += 11;
            for (Component r : selected.rewards()) {
                g.drawString(font, Component.literal("・").append(r.copy()), x + 2, y, 0xFFFFFF);
                y += 10;
            }
        }

        // 選択報酬
        choiceX = -1000;
        ItemStack hoveredChoice = null;
        if (!selected.choices().isEmpty()) {
            y += 2;
            g.drawString(font, "選択報酬（" + selected.choices().size() + "つの中から" + selected.pickCount() + "つ）", x, y, 0xFFFF55);
            y += 11;
            choiceX = x + 2;
            choiceY = y;
            boolean choosing = selected.isReported() && QuestListPayload.client.atReceptionist();
            for (int i = 0; i < selected.choices().size(); i++) {
                ItemStack c = selected.choices().get(i);
                int ix = choiceX + i * 20;
                boolean picked = picks.contains(i);
                g.fill(ix - 1, y - 1, ix + 19, y + 19, picked ? 0xFFFFC14D : choosing ? 0xFF55AA77 : 0xFF3A3A44);
                g.fill(ix, y, ix + 18, y + 18, 0xFF1A1A22);
                if (selected.hidden()) {
                    g.drawCenteredString(font, "?", ix + 9, y + 5, 0xFFD27FFF);
                    if (c.getCount() > 1) g.drawString(font, String.valueOf(c.getCount()), ix + 17 - font.width(String.valueOf(c.getCount())), y + 10, 0xFFFFFF);
                } else {
                    g.renderItem(c, ix + 1, y + 1);
                    g.renderItemDecorations(font, c, ix + 1, y + 1);
                }
                if (mouseX >= ix && mouseX < ix + 18 && mouseY >= y && mouseY < y + 18) hoveredChoice = c;
            }
            if (choosing) {
                g.drawString(font, picks.size() + "/" + selected.pickCount(), choiceX + selected.choices().size() * 20 + 4, y + 5,
                        picks.size() == selected.pickCount() ? 0x55FF55 : 0xFFFF55);
            }
            y += 22;
        }

        // 受付嬢から離れているときの案内（ボタンの横）
        boolean away = !QuestListPayload.client.atReceptionist();
        String hint = null;
        if (selected.isAvailable() && away) hint = "受付嬢から受けられます";
        else if (selected.isReported() && away) hint = "受付嬢から受け取れます";
        if (hint == null && selected.isReported() && !away && picks.size() < selected.pickCount()) {
            hint = "選択報酬を選んでね";
        }
        if (hint != null) {
            int hx = left + LIST_W + 14 + (selected.isReported() ? 88 : 64);
            g.drawString(font, hint, hx, top + panelH - 18, 0xAAAAAA);
        }
        if (hoveredChoice != null) {
            List<Component> tip = selected.hidden()
                    ? new ArrayList<>(List.of(Component.literal("？？？？？ ×" + hoveredChoice.getCount()).withStyle(ChatFormatting.LIGHT_PURPLE)))
                    : new ArrayList<>(Screen.getTooltipFromItem(minecraft, hoveredChoice));
            if (selected.isReported() && !away) tip.add(Component.literal("クリックで選ぶ").withStyle(ChatFormatting.GREEN));
            g.renderComponentTooltip(font, tip, mouseX, mouseY);
        }
    }

    private boolean clickQuestList(double mouseX, double mouseY) {
        int listL = left + 6, listT = top + 30, listR = left + 6 + LIST_W, listB = top + panelH - 4;
        if (mouseX < listL || mouseX >= listR || mouseY < listT || mouseY >= listB) return false;
        for (Row r : questRows()) {
            if (CHIPS.equals(r.header()) && mouseY >= r.y() - 2 && mouseY < r.y() + ROW_H) {
                int[] b = chipBounds(listL);
                for (int i = 0; i < 4; i++) {
                    if (mouseX >= b[i * 2] && mouseX < b[i * 2 + 1]) {
                        questFilter = i;
                        QuestView cur = selectedQuest();
                        if (cur != null && cur.isAvailable() && !filterOk(cur)) {
                            for (QuestView q : quests()) if (q.isAvailable() && filterOk(q)) { selectedQuest = q.id(); break; }
                        }
                        net.minecraft.client.Minecraft.getInstance().getSoundManager().play(
                                net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
                        return true;
                    }
                }
                return true;
            }
            if (r.quest() != null && mouseY >= r.y() - 2 && mouseY < r.y() + ROW_H - 2) {
                selectedQuest = r.quest().id();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (titleMenu) {
            titleScroll = (int) Math.max(0, Math.min(titleMaxScroll(), titleScroll - scrollY * 12));
            return true;
        }
        if (isBoardTab()) {
            float old = zoom;
            zoom = Math.max(0.4F, Math.min(1.6F, zoom + (float) Math.signum(scrollY) * 0.1F));
            // 拡大しても、見ている場所がずれないように
            panX *= zoom / old;
            panY *= zoom / old;
            return true;
        }
        if (tab == TAB_SKILL) {
            int max = Math.max(0, ClientSkills.state().skills().size() * SKILL_ROW - (panelH - 92));
            skillScroll = (int) Math.max(0, Math.min(max, skillScroll - scrollY * SKILL_ROW));
            return true;
        }
        if (tab == TAB_DEX) {
            dexScroll = Math.max(0, Math.min(dexMaxScroll(), dexScroll - (int) Math.signum(scrollY)));
            return true;
        }
        if (tab == TAB_QUEST) {
            int rows = questRows().size();
            int max = Math.max(0, rows * ROW_H + 10 - (panelH - 34));
            questScroll = (int) Math.max(0, Math.min(max, questScroll - scrollY * ROW_H));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    // ---- 魚図鑑タブ ----

    private static final int DEX_CELL = 20;
    private int dexScroll;
    /** 図鑑タブ：0 魚 / 1 料理 / 2 モンスター / 3 フィギュア / 4 武器 */
    private static int dexMode;
    private Button fishDexBtn, dishDexBtn, monDexBtn, figDexBtn, weaponDexBtn;

    private int dexCols() {
        return Math.max(1, (panelW - 20) / DEX_CELL);
    }

    private int dexVisibleRows() {
        return Math.max(1, (panelH - 64) / DEX_CELL);
    }

    private int dexMaxScroll() {
        if (dexMode == 4) return Math.max(0, DexPages.weaponRows(dexCols()) - dexVisibleRows());
        int size = switch (dexMode) {
            case 1 -> DishDexPayload.client.entries().size();
            case 2 -> com.chigusa.jsncraft.network.MonsterDexPayload.client.monsters().size();
            case 3 -> com.chigusa.jsncraft.network.MonsterDexPayload.client.figures().size();
            default -> FishDexPayload.client.entries().size();
        };
        int rows = (size + dexCols() - 1) / dexCols();
        return Math.max(0, rows - dexVisibleRows());
    }

    private void renderDex(GuiGraphics g, int mouseX, int mouseY) {
        if (dexMode == 4) {
            DexPages.renderWeapons(g, font, mouseX, mouseY, left, top, panelW, panelH, dexCols(), dexVisibleRows(),
                    dexScroll = Math.min(dexScroll, dexMaxScroll()), dexMaxScroll());
            return;
        }
        if (dexMode == 1) {
            renderDishDex(g, mouseX, mouseY);
            return;
        }
        if (dexMode == 2 || dexMode == 3) {
            DexPages.render(this, g, font, mouseX, mouseY, dexMode == 2, left, top, panelW, panelH, dexCols(), dexVisibleRows(),
                    dexScroll = Math.min(dexScroll, dexMaxScroll()), dexMaxScroll());
            return;
        }
        List<FishDexPayload.Entry> list = FishDexPayload.client.entries();
        int x0 = left + 10, y0 = top + 30;
        int caught = 0;
        int[] perRank = new int[5], perRankCaught = new int[5];
        for (FishDexPayload.Entry e : list) {
            int r = Math.min(4, e.rank());
            perRank[r]++;
            if (e.count() > 0) {
                caught++;
                perRankCaught[r]++;
            }
        }
        int pct = list.isEmpty() ? 0 : caught * 100 / list.size();
        g.drawString(font, Component.literal("魚図鑑  " + caught + " / " + list.size() + "（" + pct + "%）").withStyle(ChatFormatting.AQUA), x0, y0, 0xFFFFFF);
        int rx = x0 + 114;
        for (int r = 0; r < 5; r++) {
            FishRank rank = FishRank.byIndex(r);
            String t = perRankCaught[r] + "/" + perRank[r];
            g.drawString(font, Component.literal(t).withStyle(rank.color), rx, y0, 0xFFFFFF);
            rx += font.width(t) + 6;
        }

        int cols = dexCols();
        int gx = left + (panelW - cols * DEX_CELL) / 2, gy = top + 44;
        int visible = dexVisibleRows();
        dexScroll = Math.min(dexScroll, dexMaxScroll());
        FishDexPayload.Entry hovered = null;
        for (int i = 0; i < list.size(); i++) {
            int row = i / cols - dexScroll;
            if (row < 0 || row >= visible) continue;
            FishDexPayload.Entry e = list.get(i);
            int cx = gx + (i % cols) * DEX_CELL, cy = gy + row * DEX_CELL;
            int frame = FishRank.byIndex(e.rank()).frameColor;
            g.fill(cx, cy, cx + DEX_CELL - 2, cy + DEX_CELL - 2, frame);
            g.fill(cx + 1, cy + 1, cx + DEX_CELL - 3, cy + DEX_CELL - 3, e.count() > 0 ? 0xFF2A2A40 : 0xFF151520);
            if (e.count() > 0) {
                g.renderItem(e.icon(), cx + 1, cy + 1);
            } else {
                g.drawCenteredString(font, "?", cx + (DEX_CELL - 2) / 2, cy + 5, 0x666677);
            }
            if (mouseX >= cx && mouseX < cx + DEX_CELL - 2 && mouseY >= cy && mouseY < cy + DEX_CELL - 2) hovered = e;
        }
        if (dexMaxScroll() > 0) {
            g.drawString(font, "↕ " + (dexScroll + 1) + "/" + (dexMaxScroll() + 1), left + panelW - 40, top + panelH - 12, 0x888899);
        }
        if (hovered != null) {
            FishRank rank = FishRank.byIndex(hovered.rank());
            List<Component> lines = new ArrayList<>();
            lines.add(hovered.count() > 0 ? hovered.icon().getHoverName().copy().withStyle(rank.color, ChatFormatting.BOLD)
                    : Component.literal("？？？").withStyle(ChatFormatting.DARK_GRAY));
            String place = switch (hovered.dimension()) {
                case "the_nether" -> "ネザー";
                case "the_end" -> "エンド";
                default -> "地上";
            };
            lines.add(Component.literal("No." + hovered.no() + "  ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(rank.label).withStyle(rank.color))
                    .append(Component.literal("  " + place).withStyle(ChatFormatting.GRAY)));
            if (!hovered.hint().isEmpty()) lines.add(Component.literal("釣れる所：" + hovered.hint()).withStyle(ChatFormatting.YELLOW));
            if (hovered.count() > 0) {
                lines.add(Component.literal("釣った数 " + hovered.count() + "  最大 " + hovered.best() + "cm").withStyle(ChatFormatting.WHITE));
            } else if (rank.ordinal() >= FishRank.RARE.ordinal()) {
                lines.add(Component.literal(rank == FishRank.LEGEND ? "大海の網主にならないと釣れない"
                        : "水辺の釣り師 Lv." + (rank == FishRank.RARE ? 10 : 25) + " から釣れる").withStyle(ChatFormatting.DARK_GRAY));
            }
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    private static String ingredientName(String spec) {
        return switch (spec) {
            case "#c:foods/raw_fish" -> "魚（どれでも）";
            case "#c:foods/raw_meat" -> "生肉（どれでも）";
            case "#c:foods/cooked_meat" -> "焼いた肉（どれでも）";
            default -> {
                if (spec.startsWith("#")) yield spec;
                var id = net.minecraft.resources.ResourceLocation.tryParse(spec);
                yield id == null ? spec : net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id).getDescription().getString();
            }
        };
    }

    private void renderDishDex(GuiGraphics g, int mouseX, int mouseY) {
        List<DishDexPayload.Entry> list = DishDexPayload.client.entries();
        int x0 = left + 10, y0 = top + 30;
        int made = 0;
        int[] perRank = new int[4], perRankMade = new int[4];
        for (DishDexPayload.Entry e : list) {
            int r = Math.min(3, e.rank());
            perRank[r]++;
            if (e.count() > 0) {
                made++;
                perRankMade[r]++;
            }
        }
        int pct = list.isEmpty() ? 0 : made * 100 / list.size();
        g.drawString(font, Component.literal("料理図鑑  " + made + " / " + list.size() + "（" + pct + "%）").withStyle(ChatFormatting.GOLD), x0, y0, 0xFFFFFF);
        int rx = x0 + 120;
        for (int r = 0; r < 4; r++) {
            var rank = com.chigusa.jsncraft.cooking.DishRank.byIndex(r);
            String t = perRankMade[r] + "/" + perRank[r];
            g.drawString(font, Component.literal(t).withStyle(rank.color), rx, y0, 0xFFFFFF);
            rx += font.width(t) + 7;
        }
        int cols = dexCols();
        int gx = left + (panelW - cols * DEX_CELL) / 2, gy = top + 44;
        int visible = dexVisibleRows();
        dexScroll = Math.min(dexScroll, dexMaxScroll());
        DishDexPayload.Entry hovered = null;
        for (int i = 0; i < list.size(); i++) {
            int row = i / cols - dexScroll;
            if (row < 0 || row >= visible) continue;
            DishDexPayload.Entry e = list.get(i);
            int cx = gx + (i % cols) * DEX_CELL, cy = gy + row * DEX_CELL;
            g.fill(cx, cy, cx + DEX_CELL - 2, cy + DEX_CELL - 2, com.chigusa.jsncraft.cooking.DishRank.byIndex(e.rank()).frameColor);
            g.fill(cx + 1, cy + 1, cx + DEX_CELL - 3, cy + DEX_CELL - 3, e.count() > 0 ? 0xFF3A2E24 : 0xFF151520);
            if (e.count() > 0) g.renderItem(e.icon(), cx + 1, cy + 1);
            else g.drawCenteredString(font, "?", cx + (DEX_CELL - 2) / 2, cy + 5, 0x666677);
            if (mouseX >= cx && mouseX < cx + DEX_CELL - 2 && mouseY >= cy && mouseY < cy + DEX_CELL - 2) hovered = e;
        }
        if (dexMaxScroll() > 0) {
            g.drawString(font, "↕ " + (dexScroll + 1) + "/" + (dexMaxScroll() + 1), left + panelW - 40, top + panelH - 12, 0x888899);
        }
        if (hovered != null) {
            var rank = com.chigusa.jsncraft.cooking.DishRank.byIndex(hovered.rank());
            List<Component> lines = new ArrayList<>();
            lines.add(hovered.count() > 0 ? hovered.icon().getHoverName().copy().withStyle(rank.color, ChatFormatting.BOLD)
                    : Component.literal("？？？").withStyle(ChatFormatting.DARK_GRAY));
            lines.add(Component.literal("No." + hovered.no() + "  ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(rank.label).withStyle(rank.color))
                    .append(Component.literal("  調理師Lv." + hovered.level()).withStyle(ChatFormatting.GRAY)));
            StringBuilder sb = new StringBuilder("材料：");
            for (int i = 0; i < hovered.ingredients().size(); i++) {
                if (i > 0) sb.append("、");
                sb.append(ingredientName(hovered.ingredients().get(i)));
            }
            lines.add(Component.literal(sb.toString()).withStyle(ChatFormatting.YELLOW));
            if (hovered.count() > 0) {
                lines.add(Component.literal("作った数 " + hovered.count() + "  最高 " + com.chigusa.jsncraft.cooking.DishItem.stars(hovered.best()))
                        .withStyle(ChatFormatting.WHITE));
            }
            g.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    // ---- スキルタブ ----

    private static final int SKILL_ROW = 22;
    @Nullable private String pickedSkill;
    private int skillScroll;

    private int skillSlotX(int i) {
        return left + panelW / 2 - (ClientSkills.SLOTS * 26) / 2 + i * 26;
    }

    private void renderSkills(GuiGraphics g, int mouseX, int mouseY) {
        int slotY = top + 44;
        g.drawString(font, ClientSkills.pages() > 1 ? "スキルバー（Rでスキルモード → 1〜5で使う・Gでページ）" : "スキルバー（Rでスキルモード → 1〜5で使う）",
                left + 10, top + 32, 0xFFFF55);
        List<Component> tip = null;
        if (ClientSkills.pages() > 1) {   // ページのボタン
            for (int p = 0; p < ClientSkills.pages(); p++) {
                int bx = skillSlotX(ClientSkills.SLOTS) + 6 + p * 16, by = slotY + 5;
                boolean on = p == ClientSkills.page;
                g.fill(bx, by, bx + 14, by + 14, on ? 0xFFAA66FF : 0xFF3A3A55);
                g.drawCenteredString(font, String.valueOf(p + 1), bx + 7, by + 3, on ? 0xFFFFFFFF : 0xFFAAAACC);
            }
        }
        for (int i = 0; i < ClientSkills.SLOTS; i++) {
            int x = skillSlotX(i);
            boolean hover = mouseX >= x && mouseX < x + 24 && mouseY >= slotY && mouseY < slotY + 24;
            g.fill(x - 1, slotY - 1, x + 25, slotY + 25, pickedSkill != null && hover ? 0xFF55DD77 : 0xFF5A5A78);
            g.fill(x, slotY, x + 24, slotY + 24, 0xFF1A1A2A);
            g.drawString(font, String.valueOf(i + 1), x + 2, slotY + 1, 0xFFFF55);
            var v = ClientSkills.find(ClientSkills.slot(ClientSkills.onPage(i)));
            if (v != null) {
                SkillIcons.draw(g, v.icon(), x + 4, slotY + 5);
                if (hover) tip = List.of(v.name(), Component.literal("右クリックで外す").withStyle(ChatFormatting.GRAY));
            }
        }

        // スキル一覧
        int listT = slotY + 32, listB = top + panelH - 14;
        g.drawString(font, pickedSkill == null ? "アクティブスキルをクリック → 上の枠をクリックでセット"
                : "セットする枠をクリックしてね（もう一度スキルを押すとやめる）", left + 10, listT - 2, pickedSkill == null ? 0x888899 : 0x55FF55);
        listT += 10;
        g.enableScissor(left + 2, listT, left + panelW - 2, listB);
        int y = listT - skillScroll;
        for (var v : ClientSkills.state().skills()) {
            boolean hover = mouseX >= left + 6 && mouseX < left + panelW - 6 && mouseY >= y && mouseY < y + SKILL_ROW - 2
                    && mouseY >= listT && mouseY < listB;
            boolean picked = v.id().equals(pickedSkill);
            int bg = picked ? 0xFF3A5A3A : hover ? 0xFF2A2A40 : 0xFF181826;
            g.fill(left + 6, y, left + panelW - 6, y + SKILL_ROW - 2, bg);
            SkillIcons.draw(g, v.icon(), left + 9, y + 2);
            if (!v.learned()) g.fill(left + 9, y + 2, left + 25, y + 18, 0xA0000000);
            int nameColor = !v.learned() ? 0x777777 : v.active() ? 0xFFFFFF : 0xAADDFF;
            g.drawString(font, v.name(), left + 30, y + 2, nameColor);
            String kind = v.active() ? "アクティブ" : "パッシブ";
            String info = v.learned() ? kind : "Lv." + v.level() + " で習得";
            g.drawString(font, Component.literal(info).withStyle(v.learned() ? ChatFormatting.DARK_AQUA : ChatFormatting.DARK_GRAY),
                    left + 30, y + 11, 0xFFFFFF);
            if (v.active()) {
                StringBuilder cost = new StringBuilder();
                if (v.stamina() > 0) cost.append("ST ").append((int) v.stamina()).append("  ");
                if (v.mana() > 0) cost.append("MP ").append((int) v.mana()).append("  ");
                if (v.cooldown() > 0) cost.append("CT ").append(fmtSec(v.cooldown())).append("秒");
                String c = cost.toString().trim();
                g.drawString(font, c, left + panelW - 10 - font.width(c), y + 6, 0xAAAAAA);
            }
            if (hover) {
                List<Component> t = new ArrayList<>();
                t.add(v.name().copy().withStyle(ChatFormatting.BOLD));
                t.add(Component.empty().append(v.jobName()).append(Component.literal(" Lv." + v.level()).withStyle(ChatFormatting.GRAY)));
                for (var line : font.split(v.description(), 200)) t.add(Component.literal(toStr(line)));
                // 詠唱・届く距離・広さ（詠唱は、詠唱の速さを入れた今の秒数）
                StringBuilder aim = new StringBuilder();
                if (v.castTime() > 0) aim.append("詠唱 ").append(fmtSec(v.castTime())).append("秒　");
                var spec = com.chigusa.jsncraft.skill.AimSpec.of(v.effect());
                if (spec != null) {
                    double reach = spec.reach(v.radius()), size = spec.circle(v.radius());
                    if (spec.kind() != com.chigusa.jsncraft.skill.AimSpec.Kind.SELF && reach > 0) aim.append("届く距離 ").append(fmtSec((float) reach)).append("ブロック　");
                    if (size > 0) aim.append(spec.kind() == com.chigusa.jsncraft.skill.AimSpec.Kind.WALL ? "幅 " : "広さ 半径").append(fmtSec((float) size)).append("ブロック");
                }
                if (aim.length() > 0) t.add(Component.literal(aim.toString().trim()).withStyle(ChatFormatting.AQUA));
                if (spec != null && v.learned() && v.active()) t.add(Component.literal("キーを押している間ねらって、離すと発動").withStyle(ChatFormatting.DARK_AQUA));
                if (!v.learned()) t.add(Component.literal("まだ覚えていません").withStyle(ChatFormatting.RED));
                else if (v.active()) t.add(Component.literal("クリックでスキルバーにセット").withStyle(ChatFormatting.GREEN));
                else t.add(Component.literal("覚えている間、常に効果があります").withStyle(ChatFormatting.AQUA));
                tip = t;
            }
            y += SKILL_ROW;
        }
        g.disableScissor();
        if (ClientSkills.state().skills().isEmpty()) {
            g.drawCenteredString(font, "今の職業にはスキルがありません", left + panelW / 2, listT + 20, 0xAAAAAA);
        }
        if (tip != null) g.renderComponentTooltip(font, tip, mouseX, mouseY);
    }

    private static String toStr(FormattedCharSequence seq) {
        StringBuilder sb = new StringBuilder();
        seq.accept((index, style, cp) -> {
            sb.appendCodePoint(cp);
            return true;
        });
        return sb.toString();
    }

    private static String fmtSec(float s) {
        return s == Math.floor(s) ? String.valueOf((int) s) : String.format("%.1f", s);
    }

    private boolean clickSkills(double mouseX, double mouseY, int button) {
        int slotY = top + 44;
        if (ClientSkills.pages() > 1) {
            for (int p = 0; p < ClientSkills.pages(); p++) {
                int bx = skillSlotX(ClientSkills.SLOTS) + 6 + p * 16, by = slotY + 5;
                if (mouseX >= bx && mouseX < bx + 14 && mouseY >= by && mouseY < by + 14) {
                    ClientSkills.page = p;
                    return true;
                }
            }
        }
        for (int i = 0; i < ClientSkills.SLOTS; i++) {
            int x = skillSlotX(i);
            if (mouseX >= x && mouseX < x + 24 && mouseY >= slotY && mouseY < slotY + 24) {
                if (button == 1) {
                    PacketDistributor.sendToServer(new com.chigusa.jsncraft.network.SkillPayloads.Assign(ClientSkills.onPage(i), ""));
                } else if (pickedSkill != null) {
                    PacketDistributor.sendToServer(new com.chigusa.jsncraft.network.SkillPayloads.Assign(ClientSkills.onPage(i), pickedSkill));
                    pickedSkill = null;
                }
                return true;
            }
        }
        if (button != 0) return false;
        int listT = slotY + 32 + 10, listB = top + panelH - 14;
        if (mouseY < listT || mouseY >= listB) return false;
        int y = listT - skillScroll;
        for (var v : ClientSkills.state().skills()) {
            if (mouseX >= left + 6 && mouseX < left + panelW - 6 && mouseY >= y && mouseY < y + SKILL_ROW - 2) {
                if (v.active() && v.learned()) pickedSkill = v.id().equals(pickedSkill) ? null : v.id();
                return true;
            }
            y += SKILL_ROW;
        }
        return false;
    }

    // ---- 小道具 ----


    @Nullable
    private static NodeView find(BoardView v, String id) {
        for (NodeView n : v.nodes()) if (n.id().equals(id)) return n;
        return null;
    }

    /** 2点をカギ型の線（縦→横→縦）でつなぐ。隣どうしならまっすぐになる。 */
    private static void connect(GuiGraphics g, int ax, int ay, int bx, int by, int color) {
        int midY = (ay + by) / 2;
        vline(g, ax, ay, midY, color);
        hline(g, ax, bx, midY, color);
        vline(g, bx, midY, by, color);
    }

    private static void hline(GuiGraphics g, int x1, int x2, int y, int color) {
        g.fill(Math.min(x1, x2) - 1, y - 1, Math.max(x1, x2) + 1, y + 1, color);
    }

    private static void vline(GuiGraphics g, int x, int y1, int y2, int color) {
        g.fill(x - 1, Math.min(y1, y2) - 1, x + 1, Math.max(y1, y2) + 1, color);
    }

    private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }
}
