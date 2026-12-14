package com.chigusa.jsncraft.client.race;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.race.ModRace;
import com.chigusa.jsncraft.race.RaceMonitorBlock;
import com.chigusa.jsncraft.race.RaceMonitorBlockEntity;
import com.chigusa.jsncraft.race.RaceNames;
import com.chigusa.jsncraft.race.RacePayloads;
import com.chigusa.jsncraft.race.RaceService;
import com.chigusa.jsncraft.race.RaceSim;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * 競馬の大型モニター：左下のモニターから、並んだ全部のモニターの大きさで画面を描く。
 * 中身は 320×180 の画面として描いて、モニターの大きさに合わせて拡大する。
 */
public class RaceMonitorRenderer implements BlockEntityRenderer<RaceMonitorBlockEntity> {
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath(JsnCraft.MODID, "textures/misc/white.png");
    private static final int PX = 64, VW = 320, VH = 180;
    private final Font font;

    public RaceMonitorRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    // ---------------- 描く道具 ----------------
    private PoseStack ps;
    private MultiBufferSource buf;

    private void fill(float x0, float y0, float x1, float y1, int argb, int layer) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        PoseStack.Pose pose = ps.last();
        float z = layer * 0.4F;
        int a = 255, r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
        v(vc, pose, x0, y1, z, r, g, b, a);
        v(vc, pose, x1, y1, z, r, g, b, a);
        v(vc, pose, x1, y0, z, r, g, b, a);
        v(vc, pose, x0, y0, z, r, g, b, a);
    }

    private static void v(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, int r, int g, int b, int a) {
        vc.addVertex(pose, x, y, z).setColor(r, g, b, a).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 0, 1);
    }

    private void text(String s, float x, float y, int color, float scale, int align) {
        ps.pushPose();
        ps.translate(x, y, 2.4F);
        ps.scale(scale, scale, 1);
        float w = font.width(s);
        float dx = align == 0 ? 0 : align == 1 ? -w / 2 : -w;
        font.drawInBatch(s, dx, 0, color, false, ps.last().pose(), buf, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
        ps.popPose();
    }

    // ---------------- 本体 ----------------
    @Override
    public void render(RaceMonitorBlockEntity be, float partial, PoseStack poseStack, MultiBufferSource buffer, int light, int overlay) {
        be.measure();
        if (!be.master) return;
        Direction f = be.getBlockState().getValue(RaceMonitorBlock.FACING);
        int w = be.width, h = be.height;
        ps = poseStack;
        buf = buffer;
        ps.pushPose();
        ps.translate(0.5, 0.5, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(-f.toYRot()));
        ps.translate(-0.5, -0.5 + h, -0.375 + 0.003);
        ps.scale(1F / PX, -1F / PX, 1F / PX);
        float cw = w * PX, ch = h * PX;
        fill(0, 0, cw, ch, 0xFF050A06, 0);
        float s = Math.min(cw / VW, ch / VH);
        ps.translate((cw - VW * s) / 2, (ch - VH * s) / 2, 0);
        ps.scale(s, s, 1);
        draw(partial);
        ps.popPose();
    }

    private void draw(float partial) {
        RacePayloads.Board b = RaceBoard.board;
        fill(0, 0, VW, VH, 0xFF061008, 1);
        if (b == null || RaceBoard.horses == null) {
            text("§6§l競馬", VW / 2F, 70, 0xFFFFFF, 3, 1);
            text("§7準備中…", VW / 2F, 105, 0xFFFFFF, 1.2F, 1);
            return;
        }
        // 上の帯
        fill(0, 0, VW, 16, 0xFF123E22, 2);
        fill(0, 16, VW, 17, 0xFFF0C040, 2);
        text("§e§l第" + b.raceNo() + "レース", 6, 4, 0xFFFFFF, 1, 0);
        int left = RaceBoard.ticksLeft() / 20;
        String ph = switch (b.phase()) {
            case RaceService.BETTING -> "§a受付中  §fのこり " + left / 60 + ":" + String.format("%02d", left % 60);
            case RaceService.RACING -> "§c§lレース中！";
            default -> "§6§l結果発表";
        };
        text(ph, VW / 2F, 4, 0xFFFFFF, 1, 1);
        text("§7かけた人 " + b.players() + "人", VW - 6, 4, 0xFFFFFF, 1, 2);
        if (b.phase() == RaceService.BETTING) odds(b);
        else {
            track(partial);
            if (b.phase() == RaceService.RESULT) results(b);
        }
    }

    private static int silkText(int i) {
        return i == 0 || i == 4 || i == 7 ? 0xFF000000 : 0xFFFFFFFF;
    }

    /** 受付中：出走表とオッズ */
    private void odds(RacePayloads.Board b) {
        int x = 6, y = 21;
        text("§7枠", x + 2, y, 0xFFFFFF, 0.8F, 0);
        text("§7馬の名前", x + 22, y, 0xFFFFFF, 0.8F, 0);
        text("§7調子", x + 116, y, 0xFFFFFF, 0.8F, 0);
        text("§7単勝", x + 192, y, 0xFFFFFF, 0.8F, 2);
        text("§7複勝", x + 222, y, 0xFFFFFF, 0.8F, 2);
        for (int i = 0; i < 8; i++) {
            int yy = 31 + i * 18;
            if (i % 2 == 0) fill(x, yy - 2, x + 224, yy + 14, 0xFF0C2014, 2);
            fill(x + 1, yy, x + 15, yy + 12, RaceNames.COLORS[i], 3);
            text(String.valueOf(i + 1), x + 8, yy + 2, silkText(i), 1, 1);
            text(RaceBoard.names[i], x + 22, yy + 2, 0xFFFFFFFF, 1, 0);
            text("§e" + "★".repeat(RaceSim.stars(RaceBoard.horses[i])), x + 116, yy + 3, 0xFFFFFF, 0.7F, 0);
            float ow = b.oddsWin().get(i), op = b.oddsPlace().get(i);
            text((ow < 5 ? "§a" : ow < 20 ? "§f" : "§d") + ow, x + 192, yy + 2, 0xFFFFFF, 1, 2);
            text("§b" + op, x + 222, yy + 2, 0xFFFFFF, 1, 2);
        }
        // 右：これまでの結果
        int rx = 234;
        fill(rx, 21, VW - 4, VH - 6, 0xFF0A1A10, 2);
        text("§6これまでの1着", rx + 41, 24, 0xFFFFFF, 0.9F, 1);
        var hist = b.history();
        for (int k = 0; k * 3 + 2 < hist.size() && k < 8; k++) {
            int no = hist.get(k * 3), win = hist.get(k * 3 + 1), odd = hist.get(k * 3 + 2);
            int yy = 38 + k * 16;
            text("§7" + no + "R", rx + 4, yy + 2, 0xFFFFFF, 0.9F, 0);
            fill(rx + 28, yy, rx + 40, yy + 12, RaceNames.COLORS[win], 3);
            text(String.valueOf(win + 1), rx + 34, yy + 2, silkText(win), 1, 1);
            text("§f" + odd / 10 + "." + odd % 10 + "倍", rx + 80, yy + 2, 0xFFFFFF, 0.9F, 2);
        }
    }

    /** レース中：先頭に合わせて流れる中継 */
    private void track(float partial) {
        RaceSim.Result sim = RaceBoard.sim;
        if (sim == null) {
            text("§7まもなくスタート…", VW / 2F, 80, 0xFFFFFF, 1.5F, 1);
            return;
        }
        RacePayloads.Board b = RaceBoard.board;
        double t = b.phase() == RaceService.RACING ? RaceBoard.elapsed(partial) : sim.ticks();
        int t0 = (int) Math.min(sim.ticks(), Math.max(0, Math.floor(t)));
        double fr = Math.min(1, Math.max(0, t - t0));
        double[] pos = sim.pos()[Math.min(t0, sim.pos().length - 1)], next = sim.pos()[Math.min(t0 + 1, sim.pos().length - 1)];
        double lead = 0;
        double[] p = new double[8];
        for (int i = 0; i < 8; i++) {
            p[i] = pos[i] + (next[i] - pos[i]) * fr;
            lead = Math.max(lead, p[i]);
        }
        int tx = 4, ty = 22, tw = VW - 8, lane = 14, th = lane * 8 + 6;
        double view = 80;
        double cam = Math.max(view * 0.7, Math.min(RaceSim.LENGTH + 10, lead + 10)) - view * 0.75;
        // 空と観客席
        fill(tx, ty, tx + tw, ty + 6, 0xFF2A4A2A, 2);
        for (int k = 0; k < 40; k++) {
            float xx = (float) (tx + ((k * 37 - cam * 2.5) % tw + tw) % tw);
            fill(xx, ty + 1, xx + 3, ty + 5, (k % 3 == 0 ? 0xFFE0A040 : k % 3 == 1 ? 0xFF6080E0 : 0xFFE06060), 3);
        }
        int gy = ty + 6;
        fill(tx, gy, tx + tw, gy + th, 0xFF3A8A3A, 2);
        for (int i = 0; i < 8; i += 2) fill(tx, gy + 3 + i * lane, tx + tw, gy + 3 + (i + 1) * lane, 0xFF358035, 3);
        fill(tx, gy, tx + tw, gy + 2, 0xFFF0F0F0, 3);
        fill(tx, gy + th - 2, tx + tw, gy + th, 0xFFF0F0F0, 3);
        for (int m = (int) (cam / 25) * 25; m < cam + view + 25; m += 25) {
            float x = (float) (tx + (m - cam) / view * tw);
            if (x < tx || x > tx + tw - 1) continue;
            fill(x, gy + 2, x + 1, gy + th - 2, 0xFF4A9A4A, 3);
            if (m % 100 == 0 && m < RaceSim.LENGTH) text("§f" + (int) (RaceSim.LENGTH - m) + "m", x + 2, gy + th + 2, 0xFFFFFF, 0.8F, 0);
        }
        float gx = (float) (tx + (RaceSim.LENGTH - cam) / view * tw);
        if (gx >= tx && gx <= tx + tw - 3) {
            for (int y = gy + 2; y < gy + th - 2; y += 4) fill(gx, y, gx + 3, y + 2, (y / 4 % 2 == 0) ? 0xFFFFFFFF : 0xFF000000, 4);
            text("§lGOAL", gx + 1, ty - 1, 0xFFFFFF, 0.8F, 1);
        }
        for (int i = 0; i < 8; i++) {
            float x = (float) (tx + (p[i] - cam) / view * tw);
            float y = gy + 3 + i * lane + 2;
            if (x < tx + 16 || x > tx + tw - 4) continue;
            horse(x, y, i, (int) (p[i] * 0.8) % 2 == 0);
        }
        // 順位
        Integer[] idx = new Integer[8];
        for (int i = 0; i < 8; i++) idx[i] = i;
        java.util.Arrays.sort(idx, (a, c) -> Double.compare(p[c], p[a]));
        int ry = gy + th + 12;
        text("§7順位", tx, ry + 1, 0xFFFFFF, 0.9F, 0);
        float rx = tx + 26;
        for (int k = 0; k < 8; k++) {
            int i = idx[k];
            fill(rx, ry - 1, rx + 13, ry + 10, RaceNames.COLORS[i], 3);
            text(String.valueOf(i + 1), rx + 6.5F, ry + 1, silkText(i), 1, 1);
            rx += 16;
        }
        text("§fのこり §e" + (int) Math.max(0, RaceSim.LENGTH - lead) + "m", rx + 8, ry + 1, 0xFFFFFF, 1, 0);
    }

    private void horse(float x, float y, int i, boolean frame) {
        int body = 0xFF6A3A1A, dark = 0xFF3A1A08;
        fill(x - 12, y + 2, x, y + 7, body, 4);
        fill(x - 2, y - 1, x + 2, y + 4, body, 4);
        fill(x, y - 2, x + 4, y + 1, body, 4);
        fill(x - 14, y + 2, x - 12, y + 6, dark, 4);
        if (frame) {
            fill(x - 11, y + 7, x - 9, y + 10, dark, 4);
            fill(x - 3, y + 7, x - 1, y + 10, dark, 4);
        } else {
            fill(x - 9, y + 7, x - 7, y + 10, dark, 4);
            fill(x - 5, y + 7, x - 3, y + 10, dark, 4);
        }
        fill(x - 8, y - 2, x - 3, y + 2, RaceNames.COLORS[i], 5);
        fill(x - 7, y - 4, x - 4, y - 2, 0xFFE8C8A0, 5);
        text(String.valueOf(i + 1), x - 22, y, 0xFFFFFFFF, 0.9F, 0);
    }

    /** 結果発表 */
    private void results(RacePayloads.Board b) {
        int[] o = RaceBoard.sim.order();
        float x = VW / 2F - 95, y = 34, w = 190, h = 112;
        fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFFF0C030, 6);
        fill(x, y, x + w, y + h, 0xFF101010, 7);
        // layer 7 は文字より手前になるので、文字は少し前に出す
        ps.pushPose();
        ps.translate(0, 0, 3.0F);
        text("§6§l結果", x + w / 2, y + 6, 0xFFFFFF, 1.4F, 1);
        for (int k = 0; k < 3; k++) {
            int i = o[k];
            float yy = y + 26 + k * 18;
            text((k == 0 ? "§e§l" : "§f") + (k + 1) + "着", x + 12, yy + 2, 0xFFFFFF, 1.1F, 0);
            fill(x + 42, yy, x + 56, yy + 13, RaceNames.COLORS[i], 1);
            text(String.valueOf(i + 1), x + 49, yy + 3, silkText(i), 1, 1);
            text(RaceBoard.names[i], x + 62, yy + 3, 0xFFFFFFFF, 1, 0);
        }
        text("§7単勝 §f" + (o[0] + 1) + "番 §e" + b.oddsWin().get(o[0]) + "倍", x + w / 2, y + 88, 0xFFFFFF, 1, 1);
        ps.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(RaceMonitorBlockEntity be) {
        BlockPos p = be.getBlockPos();
        return new AABB(p).inflate(RaceMonitorBlockEntity.MAX);
    }

    @Override
    public boolean shouldRenderOffScreen(RaceMonitorBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Reg {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(ModRace.MONITOR_BE.get(), RaceMonitorRenderer::new);
        }

        private Reg() {}
    }
}
