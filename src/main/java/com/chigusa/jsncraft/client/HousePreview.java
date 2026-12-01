package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.house.HouseKitItem;
import com.chigusa.jsncraft.house.HousePreviewPayload;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** 家キットの完成予想：家の大きさの枠（建てられる=緑、だめ=赤）、ドアの位置（黄）、じゃまなブロック（赤） */
@EventBusSubscriber(modid = JsnCraft.MODID, value = Dist.CLIENT)
public final class HousePreview {
    private static HousePreviewPayload shown;
    private static long until;

    public static void receive(HousePreviewPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        shown = p;
        until = mc.level.getGameTime() + 400;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || shown == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        long now = mc.level.getGameTime();
        boolean holding = mc.player.getMainHandItem().getItem() instanceof HouseKitItem || mc.player.getOffhandItem().getItem() instanceof HouseKitItem;
        if (now > until || !holding) {
            shown = null;
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ps.last().pose();
        BufferBuilder bb = Tesselator.getInstance().begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
        float pulse = 0.6F + 0.3F * (float) Math.sin(now * 0.3);
        int col = shown.ok() ? 0x40FF60 : 0xFF4040;
        BlockPos a = shown.min(), b = shown.max();
        box(bb, m, a.getX(), a.getY(), a.getZ(), b.getX() + 1, b.getY() + 1, b.getZ() + 1, col, pulse);
        // 床の高さにもう一本（家の床がどこになるか）
        box(bb, m, a.getX(), a.getY(), a.getZ(), b.getX() + 1, a.getY() + 1, b.getZ() + 1, col, pulse * 0.6F);
        BlockPos d = shown.door();
        box(bb, m, d.getX() + 0.1F, d.getY(), d.getZ() + 0.1F, d.getX() + 0.9F, d.getY() + 2, d.getZ() + 0.9F, 0xFFD040, 0.95F);
        for (BlockPos q : shown.blocked())
            box(bb, m, q.getX() + 0.02F, q.getY() + 0.02F, q.getZ() + 0.02F, q.getX() + 0.98F, q.getY() + 0.98F, q.getZ() + 0.98F, 0xFF2020, 0.95F);
        MeshData mesh = bb.build();
        if (mesh != null) {
            RenderSystem.disableDepthTest();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferUploader.drawWithShader(mesh);
            RenderSystem.disableBlend();
            RenderSystem.enableDepthTest();
        }
        ps.popPose();
    }

    private static void box(BufferBuilder bb, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int color, float alpha) {
        float r = ((color >> 16) & 0xFF) / 255F, g = ((color >> 8) & 0xFF) / 255F, b = (color & 0xFF) / 255F;
        float[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
        int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] e : edges) {
            bb.addVertex(m, c[e[0]][0], c[e[0]][1], c[e[0]][2]).setColor(r, g, b, alpha);
            bb.addVertex(m, c[e[1]][0], c[e[1]][1], c[e[1]][2]).setColor(r, g, b, alpha);
        }
    }

    private HousePreview() {}
}
