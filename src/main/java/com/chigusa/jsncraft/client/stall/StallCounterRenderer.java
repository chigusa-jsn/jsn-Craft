package com.chigusa.jsncraft.client.stall;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.stall.ModStall;
import com.chigusa.jsncraft.stall.StallBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** 露店の帳場：並べた商品のどれか1つを、上でくるくる回して見せる（数秒ごとにランダムで入れかわる） */
public class StallCounterRenderer implements BlockEntityRenderer<StallBlockEntity> {
    private static final int SWITCH = 80;
    private final ItemRenderer items;

    public StallCounterRenderer(BlockEntityRendererProvider.Context ctx) {
        this.items = ctx.getItemRenderer();
    }

    @Override
    public void render(StallBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        if (be.shown.isEmpty() || be.getLevel() == null) return;
        long t = be.getLevel().getGameTime();
        long slot = t / SWITCH;
        // 屋台ごと・時間ごとにちがう順番（同じ商品が続かないように少しずらす）
        long h = slot * 0x9E3779B97F4A7C15L ^ be.getBlockPos().asLong() * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        int i = (int) Math.floorMod(h, be.shown.size());
        ItemStack s = be.shown.get(i);
        float age = (t % SWITCH) + pt;
        // 入れかわるときは小さくなって、また大きくなる
        float pop = Math.min(1F, Math.min(age, SWITCH - age) / 6F);
        ps.pushPose();
        ps.translate(0.5, 1.35 + Math.sin((t + pt) * 0.08) * 0.05, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees((t + pt) * 3F));
        ps.scale(0.55F * pop, 0.55F * pop, 0.55F * pop);
        items.renderStatic(s, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, ps, buf, be.getLevel(), (int) be.getBlockPos().asLong());
        ps.popPose();
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Reg {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(ModStall.COUNTER_BE.get(), StallCounterRenderer::new);
        }

        private Reg() {}
    }
}
