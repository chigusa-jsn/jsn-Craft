package com.chigusa.jsncraft.client.casino;

import com.chigusa.jsncraft.casino.CasinoGame;
import com.chigusa.jsncraft.casino.game.Crane;
import com.chigusa.jsncraft.gacha.FigureItem;
import com.chigusa.jsncraft.gacha.GachaPool;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * クレーンゲーム（上から見た図）：コインを入れる → 「→」を押している間 右へ → 「↑」を押している間 奥へ → 離すとアームが下りる。
 * ボタンはマウスでも、キーボードの → と ↑ でも押せる。
 */
public class CraneScreen extends MiniGameScreen {
    private static final double S = 1.6, SPEED = 1.15;
    private static final int IDLE = 0, READY_X = 1, MOVE_X = 2, READY_Y = 3, MOVE_Y = 4, DOWN = 5, RESULT = 6;

    record P(String id, int tier, double x, double y, ItemStack stack) {}

    private List<P> field = new ArrayList<>(), nextField;
    private int state = IDLE, stateAt;
    private double cx = Crane.CHUTE_X, cy = Crane.CHUTE_Y, px, py;
    private CompoundTag result;
    private String message = "§7コインを入れてね（1回 " + Crane.PRICE + "枚）";
    private Button payButton;
    private boolean waitingPay;
    private ItemStack gotStack = ItemStack.EMPTY;
    private int gotAt = -100;

    public CraneScreen(BlockPos pos) {
        super("クレーンゲーム", pos, CasinoGame.CRANE, 362, 232);
    }

    private int fx() {
        return left + 12;
    }

    private int fy() {
        return top + 26;
    }

    @Override
    protected void init() {
        super.init();
        payButton = addRenderableWidget(Button.builder(Component.literal("§lコインを入れる §e" + Crane.PRICE + "枚"), b -> pay())
                .bounds(left + 12, top + h - 26, 130, 18).build());
    }

    private void pay() {
        if (state != IDLE || waitingPay) return;
        if (CasinoClient.chips < Crane.PRICE) {
            message = "§cチップが足りないよ";
            return;
        }
        waitingPay = true;
        act("pay");
    }

    private static net.minecraft.core.HolderLookup.Provider reg() {
        return net.minecraft.client.Minecraft.getInstance().level.registryAccess();
    }

    private static List<P> read(ListTag l) {
        List<P> out = new ArrayList<>();
        for (Tag t : l) {
            CompoundTag c = (CompoundTag) t;
            ItemStack st = c.contains("item") ? ItemStack.parseOptional(reg(), c.getCompound("item")) : FigureItem.of(c.getString("id"));
            out.add(new P(c.getString("id"), c.getInt("tier"), c.getDouble("x"), c.getDouble("y"), st));
        }
        return out;
    }

    @Override
    protected void onData(CompoundTag d) {
        String ev = d.getString("ev");
        switch (ev) {
            case "open" -> {
                field = read(d.getList("field", Tag.TAG_COMPOUND));
                if (d.getBoolean("paid")) go(READY_X);
            }
            case "noChips" -> {
                waitingPay = false;
                message = "§cチップが足りないよ";
            }
            case "paid" -> {
                waitingPay = false;
                cx = Crane.CHUTE_X;
                cy = Crane.CHUTE_Y;
                go(READY_X);
                message = "§f「→」を押している間、右に動くよ";
                CasinoUi.sound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.6F);
            }
            case "result" -> {
                result = d;
                nextField = read(d.getList("field", Tag.TAG_COMPOUND));
            }
            default -> {}
        }
    }

    private void go(int s) {
        state = s;
        stateAt = ticks;
    }

    // ---------------- 操作 ----------------
    private boolean inButton(double mx, double my, int k) {
        int bx = left + 284 + k * 0, by = top + 60 + k * 58;
        return mx >= bx && mx < bx + 66 && my >= by && my < by + 48;
    }

    private void press(int k) {
        if (k == 0 && state == READY_X) {
            go(MOVE_X);
            CasinoUi.sound(SoundEvents.WOODEN_BUTTON_CLICK_ON, 1.4F);
        }
        if (k == 1 && state == READY_Y) {
            go(MOVE_Y);
            CasinoUi.sound(SoundEvents.WOODEN_BUTTON_CLICK_ON, 1.4F);
        }
    }

    private void release(int k) {
        if (k == 0 && state == MOVE_X) {
            go(READY_Y);
            message = "§f次は「↑」を押している間、奥に動くよ";
        }
        if (k == 1 && state == MOVE_Y) drop();
    }

    private void drop() {
        go(DOWN);
        result = null;
        CompoundTag d = new CompoundTag();
        d.putString("op", "drop");
        d.putDouble("x", cx);
        d.putDouble("y", cy);
        act(d);
        message = "§fアームが下りる…";
        CasinoUi.sound(SoundEvents.PISTON_EXTEND, 1.6F);
    }

    private int held = -1;

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int k = 0; k < 2; k++)
            if (inButton(mx, my, k)) {
                held = k;
                press(k);
                return true;
            }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (held >= 0) {
            release(held);
            held = -1;
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int key, int sc, int mods) {
        if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_D) {
            press(0);
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W) {
            press(1);
            return true;
        }
        return super.keyPressed(key, sc, mods);
    }

    @Override
    public boolean keyReleased(int key, int sc, int mods) {
        if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_D) release(0);
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W) release(1);
        return super.keyReleased(key, sc, mods);
    }

    // ---------------- 動き ----------------
    private static final int DOWN_T = 16, CLOSE_T = 8, RISE_T = 14, OPEN_T = 10;

    private int carryTicks() {
        if (result == null) return 0;
        return (int) Math.max(8, Math.hypot(result.getDouble("x") - Crane.CHUTE_X, result.getDouble("y") - Crane.CHUTE_Y) / 1.6);
    }

    @Override
    public void tick() {
        super.tick();
        px = cx;
        py = cy;
        if (state == MOVE_X) {
            cx = Math.min(Crane.FW - 6, cx + SPEED);
            if (cx >= Crane.FW - 6) release(0);
            if (ticks % 4 == 0) CasinoUi.sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.8F);
        } else if (state == MOVE_Y) {
            cy = Math.max(6, cy - SPEED);
            if (cy <= 6) {
                held = -1;
                drop();
            }
            if (ticks % 4 == 0) CasinoUi.sound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.8F);
        } else if (state == DOWN && ticks - stateAt >= DOWN_T && result != null) {
            go(RESULT);
            CasinoUi.sound(SoundEvents.IRON_TRAPDOOR_CLOSE, 1.6F);
        } else if (state == RESULT) {
            int t = ticks - stateAt, end = CLOSE_T + RISE_T + carryTicks() + OPEN_T;
            String o = result.getString("outcome");
            if (t == CLOSE_T + 3 && o.equals("slip")) CasinoUi.sound(SoundEvents.WOOL_PLACE, 1.0F);
            if (t == CLOSE_T + RISE_T + (int) (carryTicks() * result.getDouble("slipT")) && o.equals("drop"))
                CasinoUi.sound(SoundEvents.WOOL_PLACE, 1.0F);
            if (t == end) {
                field = nextField;
                go(IDLE);
                switch (o) {
                    case "win", "lucky" -> {
                        int tier = result.getInt("tier");
                        gotStack = ItemStack.parseOptional(reg(), result.getCompound("prize"));
                        gotAt = ticks;
                        message = (o.equals("lucky") ? "§d§lラッキー！ " : "§a§lゲット！ ") + "§f" + gotStack.getHoverName().getString();
                        CasinoUi.sound(tier >= 3 ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, 1.2F);
                    }
                    case "slip" -> message = "§eつかんだけど、すべっちゃった…";
                    case "drop" -> message = "§e運ぶとちゅうで落ちた！ §7（出口に近づいたかも）";
                    default -> message = "§7なにもつかめなかった…";
                }
            }
        }
    }

    // ---------------- 描く ----------------
    private double sx(double x) {
        return fx() + x * S;
    }

    private double sy(double y) {
        return fy() + y * S;
    }

    private void drawItem(GuiGraphics g, ItemStack s, double x, double y, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 100);
        g.pose().scale(scale, scale, 1);
        g.renderItem(s, -8, -8);
        g.pose().popPose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderTransparentBackground(g);
        CasinoUi.panel(g, left, top, w, h);
        g.drawCenteredString(font, "§d§l🧸 クレーンゲーム 🧸", left + w / 2, top + 10, 0xFFFFFF);
        int x0 = fx(), y0 = fy(), fw = (int) (Crane.FW * S), fh = (int) (Crane.FH * S);
        // 箱の中
        g.fill(x0 - 3, y0 - 3, x0 + fw + 3, y0 + fh + 3, 0xFFE6B836);
        g.fill(x0, y0, x0 + fw, y0 + fh, 0xFFF6D8E6);
        for (int yy = 0; yy < fh; yy += 16)
            for (int xx = ((yy / 16) % 2) * 16; xx < fw; xx += 32) g.fill(x0 + xx, y0 + yy, Math.min(x0 + fw, x0 + xx + 16), Math.min(y0 + fh, y0 + yy + 16), 0xFFF0CCDC);
        // 出口
        circle(g, sx(Crane.CHUTE_X), sy(Crane.CHUTE_Y), Crane.CHUTE_R * S + 2, 0xFFE6B836);
        circle(g, sx(Crane.CHUTE_X), sy(Crane.CHUTE_Y), Crane.CHUTE_R * S, 0xFF201018);
        g.drawCenteredString(font, "§e出口", (int) sx(Crane.CHUTE_X), (int) sy(Crane.CHUTE_Y) - 4, 0xFFFFFF);
        // アームの位置
        double ax = px + (cx - px) * pt, ay = py + (cy - py) * pt, height = 0; // 0 = 上, 1 = 下
        boolean closed = false;
        int carried = -1;
        double carryX = ax, carryY = ay;
        String o = result == null ? "" : result.getString("outcome");
        int target = result == null ? -1 : result.contains("target") ? result.getInt("target") : -1;
        if (state == DOWN) height = Math.min(1, (ticks - stateAt + pt) / DOWN_T);
        else if (state == RESULT) {
            double t = ticks - stateAt + pt;
            double rx = result.getDouble("x"), ry = result.getDouble("y");
            int ct = carryTicks();
            closed = t >= CLOSE_T * 0.5;
            if (t < CLOSE_T) {
                height = 1;
                ax = rx;
                ay = ry;
            } else if (t < CLOSE_T + RISE_T) {
                height = 1 - (t - CLOSE_T) / RISE_T;
                ax = rx;
                ay = ry;
            } else {
                double f = Math.min(1, (t - CLOSE_T - RISE_T) / ct);
                ax = rx + (Crane.CHUTE_X - rx) * f;
                ay = ry + (Crane.CHUTE_Y - ry) * f;
                if (f >= 1) closed = false;
            }
            boolean holding = (o.equals("win") || o.equals("lucky")) && closed
                    || o.equals("drop") && t < CLOSE_T + RISE_T + ct * result.getDouble("slipT")
                    || o.equals("slip") && t < CLOSE_T + 3;
            if (target >= 0 && holding && t >= CLOSE_T) {
                carried = target;
                carryX = ax;
                carryY = ay;
            }
        }
        // 景品（運んでいるものは、アームといっしょに）
        for (int i = 0; i < field.size(); i++) {
            P z = field.get(i);
            if (i == carried) continue;
            if (state == RESULT && i == target && (o.equals("win") || o.equals("lucky")) && ticks - stateAt > CLOSE_T + RISE_T) continue;
            circle(g, sx(z.x()), sy(z.y()) + 6, 10, (GachaPool.COLOR[z.tier()] & 0x00FFFFFF) | 0x70000000);
            drawItem(g, z.stack(), sx(z.x()), sy(z.y()), 1.5F);
        }
        double scale = 1 + (1 - height) * 0.35;
        // 影
        circle(g, sx(ax), sy(ay), 9 * (0.6 + height * 0.4), 0x50000000);
        if (carried >= 0) {
            P z = field.get(carried);
            drawItem(g, z.stack(), sx(carryX), sy(carryY) - (1 - height) * 10, 1.5F * (float) scale);
        }
        // アーム（上から：まるい台と3本のつめ）
        double clawY = sy(ay) - (1 - height) * 10;
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        for (int k = 0; k < 3; k++) {
            double a = -Math.PI / 2 + k * 2 * Math.PI / 3 + ticks * 0.0;
            double r = (closed ? 6 : 13) * scale;
            line(g, sx(ax), clawY, sx(ax) + Math.cos(a) * r, clawY + Math.sin(a) * r, 2.5 * scale, 0xFF8A8A9A);
            circle(g, sx(ax) + Math.cos(a) * r, clawY + Math.sin(a) * r, 2 * scale, 0xFF5A5A6A);
        }
        circle(g, sx(ax), clawY, 6 * scale, 0xFF3A3A4A);
        circle(g, sx(ax), clawY, 3.5 * scale, 0xFFE6B836);
        g.pose().popPose();
        // ボタン
        String[] lab = {"→", "↑"};
        boolean[] on = {state == READY_X || state == MOVE_X, state == READY_Y || state == MOVE_Y};
        for (int k = 0; k < 2; k++) {
            int bx = left + 284, by = top + 60 + k * 58;
            boolean down = (k == 0 && state == MOVE_X) || (k == 1 && state == MOVE_Y);
            g.fill(bx, by + 4, bx + 66, by + 48, 0xFF101010);
            g.fill(bx, by + (down ? 4 : 0), bx + 66, by + 44 + (down ? 4 : 0), on[k] ? (k == 0 ? 0xFFE04040 : 0xFF4070E0) : 0xFF4A4A4A);
            g.pose().pushPose();
            g.pose().translate(bx + 33, by + 12 + (down ? 4 : 0), 0);
            g.pose().scale(2.5F, 2.5F, 1);
            g.drawCenteredString(font, lab[k], 0, 0, on[k] ? 0xFFFFFFFF : 0xFF8A8A8A);
            g.pose().popPose();
        }
        g.drawString(font, "§7押している間", left + 284, top + 44, 0xFFFFFF);
        g.drawString(font, "§7だけ動くよ", left + 284, top + 172, 0xFFFFFF);
        g.drawString(font, "§8(キー → ↑ でもOK)", left + 276, top + 184, 0xFFFFFF);
        // ゲットした景品
        if (ticks - gotAt < 80 && !gotStack.isEmpty()) {
            int gx = x0 + fw / 2, gy = y0 + fh / 2;
            g.pose().pushPose();
            g.pose().translate(0, 0, 500);
            g.fill(gx - 60, gy - 30, gx + 60, gy + 34, 0xE0101010);
            g.drawCenteredString(font, "§e§lGET!", gx, gy - 24, 0xFFFFFF);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(0, 0, 500);
            drawItem(g, gotStack, gx, gy + 6, 2.5F);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(0, 0, 900);
            g.drawCenteredString(font, gotStack.getHoverName(), gx, gy + 24, 0xFFFFFF);
            g.pose().popPose();
        }
        g.drawString(font, "チップ：§e" + CasinoUi.fmt(CasinoClient.chips), left + 150, top + h - 21, 0xFFFFFF);
        g.drawString(font, message, left + 12, top + h - 40, 0xFFFFFF);
        payButton.active = state == IDLE && !waitingPay;
        super.render(g, mx, my, pt);
    }

    @Override
    public void onClose() {
        // コインを入れたまま閉じても、次に開けば続きから
        super.onClose();
    }
}
