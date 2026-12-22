package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.necro.ModNecro;
import com.chigusa.jsncraft.necro.NecroBoneDragon;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.VexRenderer;
import net.minecraft.client.renderer.entity.WitherSkeletonRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** ネクロマンサーのしもべの見た目：骸骨はスケルトン、死霊騎士はウィザースケルトン、亡霊はヴェックス、骨竜は影刃竜の形に骨の色。 */
@EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NecroRenderers {

    static final class BoneDragonModel extends software.bernie.geckolib.model.DefaultedEntityGeoModel<NecroBoneDragon> {
        private static final ResourceLocation TEX = JsnCraft.id("textures/entity/bone_dragon.png");

        BoneDragonModel() {
            super(JsnCraft.id("blade_dragon"), false);
        }

        @Override
        public ResourceLocation getTextureResource(NecroBoneDragon dragon) {
            return TEX;
        }
    }

    static final class BoneDragon extends software.bernie.geckolib.renderer.GeoEntityRenderer<NecroBoneDragon> {
        BoneDragon(EntityRendererProvider.Context ctx) {
            super(ctx, new BoneDragonModel());
            addRenderLayer(new software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer<>(this));
            withScale(0.6F);
            this.shadowRadius = 0.9F;
        }

        @Override
        protected float getDeathMaxRotation(NecroBoneDragon entity) {
            return 0.0F;
        }
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModNecro.SKELETON.get(), SkeletonRenderer::new);
        event.registerEntityRenderer(ModNecro.KNIGHT.get(), WitherSkeletonRenderer::new);
        event.registerEntityRenderer(ModNecro.WRAITH.get(), VexRenderer::new);
        event.registerEntityRenderer(ModNecro.DRAGON.get(), BoneDragon::new);
    }

    private NecroRenderers() {}
}
