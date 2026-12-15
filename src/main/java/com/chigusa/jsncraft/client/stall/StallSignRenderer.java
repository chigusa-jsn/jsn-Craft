package com.chigusa.jsncraft.client.stall;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.stall.ModStall;
import com.chigusa.jsncraft.stall.StallBlockEntity;
import com.chigusa.jsncraft.stall.StallSignBlock;
import com.chigusa.jsncraft.stall.StallSignBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** 露店の看板：近くの帳場の看板（背景色・ドット絵 32×16・文字2行）を、板の表と裏に描く */
public class StallSignRenderer implements BlockEntityRenderer<StallSignBlockEntity> {
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath(JsnCraft.MODID, "textures/misc/white.png");
    private static final int W = StallBlockEntity.PIX_W, H = StallBlockEntity.PIX_H;
    private final Font font;

    public StallSignRenderer(BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public void render(StallSignBlockEntity be, float partial, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        StallBlockEntity c = be.counter();
        if (c == null || c.ownerName().isEmpty()) return;
        Direction f = be.getBlockState().getValue(StallSignBlock.FACING);
        int width = be.getBlockState().getBlock() instanceof StallSignBlock sb ? sb.width() : 2;
        for (int side = 0; side < 2; side++) {
            ps.pushPose();
            ps.translate(0.5, 0.5, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(-f.toYRot() + side * 180));
            // 表：左はしは -0.5。裏から見ると左右が逆なので、裏は -(width - 0.5) から
            ps.translate(side == 0 ? -0.5 : -(width - 0.5), 0.5, 1 / 16F + 0.004F);
            ps.scale(1 / 16F, -1 / 16F, 1 / 16F);
            draw(c, ps, buf, light, width * 16);
            ps.popPose();
        }
    }

    private void draw(StallBlockEntity c, PoseStack ps, MultiBufferSource buf, int light, int cw) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        PoseStack.Pose pose = ps.last();
        fill(vc, pose, 0, 0, cw, H, 0, StallBlockEntity.PALETTE[c.bg()], light);
        // ドット絵は真ん中に
        ps.pushPose();
        ps.translate((cw - W) / 2F, 0, 0);
        pose = ps.last();
        byte[] px = c.pixels();
        for (int y = 0; y < H; y++) {
            int x = 0;
            while (x < W) {
                int v = px[y * W + x];
                int x1 = x + 1;
                while (x1 < W && px[y * W + x1] == v) x1++;   // 同じ色はまとめて1枚に
                if (v != 0) fill(vc, pose, x, y, x1, y + 1, 0.02F, StallBlockEntity.PALETTE[v - 1], light);
                x = x1;
            }
        }
        ps.popPose();
        String l1 = c.line1().isEmpty() ? c.ownerName() + "の店" : c.line1();
        int tc = StallBlockEntity.PALETTE[c.fg()];
        text(ps, buf, l1, StallBlockEntity.LINE1_Y, StallBlockEntity.LINE1_SCALE, tc, light, cw);
        text(ps, buf, c.line2(), StallBlockEntity.LINE2_Y, StallBlockEntity.LINE2_SCALE, tc, light, cw);
    }

    private void text(PoseStack ps, MultiBufferSource buf, String t, float y, float scale, int color, int light, int cw) {
        if (t.isEmpty()) return;
        float sc = scale;
        float maxW = cw * 0.94F / scale;
        if (font.width(t) > maxW) sc *= maxW / font.width(t);
        ps.pushPose();
        ps.translate(cw / 2F, y, 0.05F);
        ps.scale(sc, sc, sc);
        font.drawInBatch(t, -font.width(t) / 2F, 0, color, false, ps.last().pose(), buf, Font.DisplayMode.POLYGON_OFFSET, 0, light);
        ps.popPose();
    }

    private static void fill(VertexConsumer vc, PoseStack.Pose pose, float x0, float y0, float x1, float y1, float z, int argb, int light) {
        int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
        v(vc, pose, x0, y1, z, r, g, b, light);
        v(vc, pose, x1, y1, z, r, g, b, light);
        v(vc, pose, x1, y0, z, r, g, b, light);
        v(vc, pose, x0, y0, z, r, g, b, light);
    }

    private static void v(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, int r, int g, int b, int light) {
        vc.addVertex(pose, x, y, z).setColor(r, g, b, 255).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }

    @Override
    public AABB getRenderBoundingBox(StallSignBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(3);
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Reg {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(ModStall.SIGN_BE.get(), StallSignRenderer::new);
        }

        private Reg() {}
    }
}
