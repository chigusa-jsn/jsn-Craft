package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.rare.ModRare;
import com.chigusa.jsncraft.rare.RareCreeper;
import com.chigusa.jsncraft.rare.RareKind;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** レアなクリーパーの見た目。宝運びは12月だけサンタになる */
public class RareCreeperRenderer extends MobRenderer<RareCreeper, RareCreeperModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(JsnCraft.id("rare_creeper"), "main");

    public RareCreeperRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new RareCreeperModel(ctx.bakeLayer(LAYER)), 0.45F);
    }

    @Override
    public void render(RareCreeper e, float yaw, float pt, PoseStack pose, MultiBufferSource buf, int light) {
        model.bag.visible = !e.kind.xp;
        model.hat.visible = e.kind == RareKind.TREASURE && RareCreeper.isSanta();
        super.render(e, yaw, pt, pose, buf, light);
    }

    @Override
    public ResourceLocation getTextureLocation(RareCreeper e) {
        String id = e.kind == RareKind.TREASURE && RareCreeper.isSanta() ? "santa_creeper" : e.kind.id;
        return JsnCraft.id("textures/entity/rare/" + id + ".png");
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Register {
        @SubscribeEvent
        public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
            e.registerLayerDefinition(LAYER, RareCreeperModel::create);
        }

        @SubscribeEvent
        public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
            for (RareKind k : RareKind.values()) e.registerEntityRenderer(ModRare.TYPES.get(k).get(), RareCreeperRenderer::new);
        }
    }
}
