package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.fishing.deco.AquariumBlockEntity;
import com.chigusa.jsncraft.fishing.deco.FishDeco;
import com.chigusa.jsncraft.fishing.deco.GyotakuBlock;
import com.chigusa.jsncraft.fishing.deco.GyotakuBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** 水槽（中の魚が泳ぐ）と魚拓（和紙に墨の魚）の描画 */
public final class FishDecoRenderers {

    public static class Aquarium implements BlockEntityRenderer<AquariumBlockEntity> {
        public Aquarium(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(AquariumBlockEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            if (be.getLevel() == null) return;
            float time = (be.getLevel().getGameTime() + pt) * 0.03F + (be.getBlockPos().asLong() % 100);
            var ir = Minecraft.getInstance().getItemRenderer();
            int i = 0;
            // 水槽の正面に合わせて、泳ぐ向きを回す
            ps.pushPose();
            ps.translate(0.5, 0, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(-be.getBlockState().getOptionalValue(com.chigusa.jsncraft.fishing.deco.AquariumBlock.FACING).orElse(net.minecraft.core.Direction.SOUTH).toYRot()));
            ps.translate(-0.5, 0, -0.5);
            for (ItemStack fish : be.fish()) {
                float t = time + i * 2.1F;
                float x = 0.5F + Mth.sin(t) * 0.26F;
                float z = 0.5F + Mth.cos(t * 0.7F + i) * 0.18F;
                float y = 0.36F + i * 0.2F + Mth.sin(t * 1.7F) * 0.03F;
                boolean right = Mth.cos(t) > 0;
                ps.pushPose();
                ps.translate(x, y, z);
                ps.mulPose(Axis.YP.rotationDegrees(right ? 0 : 180));
                ps.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 3) * 6));
                ps.scale(0.4F, 0.4F, 0.4F);
                ir.renderStatic(fish, ItemDisplayContext.FIXED, light, overlay, ps, buffers, be.getLevel(), i);
                ps.popPose();
                i++;
            }
            ps.popPose();
        }
    }

    public static class Gyotaku implements BlockEntityRenderer<GyotakuBlockEntity> {
        private static final ResourceLocation PAPER = JsnCraft.id("textures/gyotaku/paper.png");

        public Gyotaku(BlockEntityRendererProvider.Context ctx) {
        }

        @Override
        public void render(GyotakuBlockEntity be, float pt, PoseStack ps, MultiBufferSource buffers, int light, int overlay) {
            String fish = be.fish();
            ps.pushPose();
            ps.translate(0.5, 0.5, 0.5);
            ps.mulPose(Axis.YP.rotationDegrees(-be.getBlockState().getValue(GyotakuBlock.FACING).toYRot()));
            quad(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(PAPER)), -0.4375F, -0.3125F, 0.4375F, 0.3125F, -0.5F + 1 / 16F + 0.001F, light);
            if (!fish.isEmpty()) {
                String name = fish.startsWith("fish/") ? fish.substring(5) : fish;
                ResourceLocation tex = JsnCraft.id("textures/gyotaku/" + name + ".png");
                quad(ps, buffers.getBuffer(RenderType.entityCutoutNoCull(tex)), -0.34F, -0.3F, 0.34F, 0.3F, -0.5F + 1 / 16F + 0.003F, light);
            }
            ps.popPose();
        }

        private static void quad(PoseStack ps, VertexConsumer vc, float x0, float y0, float x1, float y1, float z, int light) {
            PoseStack.Pose p = ps.last();
            vc.addVertex(p, x0, y0, z).setColor(0xFFFFFFFF).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, 1);
            vc.addVertex(p, x1, y0, z).setColor(0xFFFFFFFF).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, 1);
            vc.addVertex(p, x1, y1, z).setColor(0xFFFFFFFF).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, 1);
            vc.addVertex(p, x0, y1, z).setColor(0xFFFFFFFF).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, 0, 0, 1);
        }
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent
        public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(FishDeco.AQUARIUM_BE.get(), Aquarium::new);
            event.registerBlockEntityRenderer(FishDeco.GYOTAKU_BE.get(), Gyotaku::new);
        }
    }

    private FishDecoRenderers() {}
}
