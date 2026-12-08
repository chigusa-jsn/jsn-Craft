package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

import java.util.ArrayList;
import java.util.List;

/** ダウン中の画面（赤いふち・残り時間・起こしてもらっている進み具合）と、自分の墓の方向（ウェイポイント） */
public final class DownedHud {
    private static boolean down;
    private static int ticks;
    private static float revive = -1;
    private static long received;

    private record Grave(String dim, int x, int y, int z, long time) {}

    private static final List<Grave> GRAVES = new ArrayList<>();

    public static void state(boolean d, int t, float r) {
        down = d;
        ticks = t;
        revive = r;
        Minecraft mc = Minecraft.getInstance();
        received = mc.level == null ? 0 : mc.level.getGameTime();
        if (mc.player != null) mc.player.setForcedPose(d ? Pose.SWIMMING : null);
    }

    public static void graves(List<String> list) {
        GRAVES.clear();
        for (String s : list) {
            String[] a = s.split("\\|");
            if (a.length < 5) continue;
            try {
                GRAVES.add(new Grave(a[0], Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]), Long.parseLong(a[4])));
            } catch (NumberFormatException ignored) {
            }
        }
    }

    public static boolean isDownedLocal(Player p) {
        Minecraft mc = Minecraft.getInstance();
        return down && p == mc.player;
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight();
        if (down) {
            // 赤いふち
            int a = 0x70 + (int) (Math.sin(mc.level.getGameTime() * 0.15) * 0x20);
            int c = (a << 24) | 0x900000;
            g.fill(0, 0, w, 14, c);
            g.fill(0, h - 14, w, h, c);
            g.fill(0, 0, 14, h, c);
            g.fill(w - 14, 0, w, h, c);
            long passed = mc.level.getGameTime() - received;
            int left = revive >= 0 ? ticks : Math.max(0, ticks - (int) passed);
            g.pose().pushPose();
            g.pose().translate(w / 2F, h / 2F - 40, 0);
            g.pose().scale(2F, 2F, 1F);
            g.drawCenteredString(mc.font, "§c§lダウン中", 0, 0, 0xFFFFFF);
            g.pose().popPose();
            g.drawCenteredString(mc.font, "§fあと §e" + (left + 19) / 20 + " §f秒", w / 2, h / 2 - 16, 0xFFFFFF);
            if (revive >= 0) {
                int bw = 120, x = w / 2 - bw / 2, y = h / 2 - 2;
                g.fill(x - 1, y - 1, x + bw + 1, y + 7, 0xC0000000);
                g.fill(x, y, x + Math.round(bw * Math.min(1, revive)), y + 6, 0xFF55DD77);
                g.drawCenteredString(mc.font, "§a起こしてもらっている…", w / 2, y + 10, 0xFFFFFF);
            } else {
                g.drawCenteredString(mc.font, "§7仲間に右クリックしてもらい、10秒そばにいてもらおう", w / 2, h / 2 - 2, 0xFFFFFF);
                g.drawCenteredString(mc.font, "§8チャットの［あきらめる］か /giveup で、すぐに墓へ", w / 2, h / 2 + 10, 0xFFFFFF);
            }
        }
        // 墓のウェイポイント：同じディメンションのいちばん新しい墓
        Grave best = null;
        String dim = mc.level.dimension().location().toString();
        for (Grave gv : GRAVES) if (gv.dim().equals(dim) && (best == null || gv.time() > best.time())) best = gv;
        if (best != null && !down) {
            double dx = best.x() + 0.5 - mc.player.getX(), dz = best.z() + 0.5 - mc.player.getZ();
            int dist = (int) Math.sqrt(dx * dx + dz * dz);
            if (dist < 3) return;
            double ang = Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot();
            ang = ((ang % 360) + 540) % 360 - 180;   // -180〜180（0 = まっすぐ前）
            String[] arrows = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
            String arrow = arrows[(int) Math.floorMod(Math.round(ang / 45), 8)];
            String text = "§7✝ 墓 §f" + arrow + " " + dist + "m §8(" + best.x() + ", " + best.y() + ", " + best.z() + ")";
            g.drawString(mc.font, text, w / 2 - mc.font.width(text) / 2, 4, 0xFFFFFF, true);
        }
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Register {
        @SubscribeEvent
        public static void onLayers(RegisterGuiLayersEvent event) {
            event.registerAboveAll(JsnCraft.id("downed"), DownedHud::render);
        }
    }

    private DownedHud() {}
}
