package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.airship.Airship;
import com.chigusa.jsncraft.airship.AirshipModels;
import com.chigusa.jsncraft.airship.ModAirships;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** 飛空艇の見た目：船体は木の色、気球は染料の色を掛ける。プロペラが回る。 */
public class AirshipRenderer extends EntityRenderer<Airship> {
    public static final ModelLayerLocation[] LAYERS = {
            new ModelLayerLocation(JsnCraft.id("airship"), "tier1"),
            new ModelLayerLocation(JsnCraft.id("airship"), "tier2"),
            new ModelLayerLocation(JsnCraft.id("airship"), "tier3")};
    public static final ModelLayerLocation[] SUB_LAYERS = {
            new ModelLayerLocation(JsnCraft.id("submarine"), "tier1"),
            new ModelLayerLocation(JsnCraft.id("submarine"), "tier2"),
            new ModelLayerLocation(JsnCraft.id("submarine"), "tier3")};
    public static final ModelLayerLocation[] SHIP_LAYERS = {
            new ModelLayerLocation(JsnCraft.id("ship"), "tier1"),
            new ModelLayerLocation(JsnCraft.id("ship"), "tier2"),
            new ModelLayerLocation(JsnCraft.id("ship"), "tier3")};
    private final ModelPart[] roots = new ModelPart[3];
    /** 0 飛空艇 / 1 潜水艦 / 2 船 */
    private final int kind;
    private final boolean sub;

    public AirshipRenderer(EntityRendererProvider.Context ctx) {
        this(ctx, 0);
    }

    public AirshipRenderer(EntityRendererProvider.Context ctx, int kind) {
        super(ctx);
        this.kind = kind;
        this.sub = kind == 1;
        for (int i = 0; i < 3; i++) roots[i] = ctx.bakeLayer((kind == 1 ? SUB_LAYERS : kind == 2 ? SHIP_LAYERS : LAYERS)[i]);
        shadowRadius = 1.2F;
    }

    @Override
    public ResourceLocation getTextureLocation(Airship ship) {
        if (kind == 2) return JsnCraft.id("textures/entity/ship/ship_" + ship.tier() + ".png");
        return sub ? JsnCraft.id("textures/entity/submarine/submarine_" + ship.tier() + ".png")
                : JsnCraft.id("textures/entity/airship/airship_" + ship.tier() + ".png");
    }

    @Override
    public void render(Airship ship, float yaw, float pt, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        float bob = Mth.sin((ship.tickCount + pt) * (sub ? 0.05F : kind == 2 ? 0.1F : 0.08F)) * (sub ? 0.03F : 0.04F);
        pose.translate(0, bob, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(pt, ship.yRotO, ship.getYRot())));
        if (kind == 2) pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin((ship.tickCount + pt) * 0.06F) * 1.5F));   // 船はゆっくり左右に揺れる
        pose.scale(-1, -1, 1);
        int t = ship.tier();
        ModelPart root = roots[t - 1];
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(ship)));
        float prop = Mth.lerp(pt, ship.propAnglePrev, ship.propAngle) * Mth.DEG_TO_RAD;
        int hull = 0xFF000000 | ship.hullColor();
        int balloon = 0xFF000000 | ship.balloonColor();
        boolean glint = ship.hullGlint();
        for (String name : (sub ? com.chigusa.jsncraft.airship.SubmarineModels.PARTS : kind == 2 ? com.chigusa.jsncraft.airship.ShipModels.PARTS : AirshipModels.PARTS)[t - 1]) {
            ModelPart part = root.getChild(name);
            int color = -1;
            if (name.startsWith("hull_")) color = hull;
            else if (name.startsWith("balloon_")) color = balloon;
            else if (name.startsWith("prop_")) part.zRot = name.equals("prop_0") ? prop : -prop * 1.3F;
            part.render(pose, vc, light, OverlayTexture.NO_OVERLAY, color);
            if (glint && name.startsWith("hull_")) part.render(pose, buffers.getBuffer(RenderType.entityGlint()), light, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
        super.render(ship, yaw, pt, pose, buffers, light);
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Setup {
        @SubscribeEvent
        public static void onLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(LAYERS[0], AirshipModels::tier1);
            event.registerLayerDefinition(LAYERS[1], AirshipModels::tier2);
            event.registerLayerDefinition(LAYERS[2], AirshipModels::tier3);
            event.registerLayerDefinition(SUB_LAYERS[0], com.chigusa.jsncraft.airship.SubmarineModels::tier1);
            event.registerLayerDefinition(SUB_LAYERS[1], com.chigusa.jsncraft.airship.SubmarineModels::tier2);
            event.registerLayerDefinition(SUB_LAYERS[2], com.chigusa.jsncraft.airship.SubmarineModels::tier3);
            event.registerLayerDefinition(SHIP_LAYERS[0], com.chigusa.jsncraft.airship.ShipModels::tier1);
            event.registerLayerDefinition(SHIP_LAYERS[1], com.chigusa.jsncraft.airship.ShipModels::tier2);
            event.registerLayerDefinition(SHIP_LAYERS[2], com.chigusa.jsncraft.airship.ShipModels::tier3);
        }

        @SubscribeEvent
        public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModAirships.AIRSHIP.get(), AirshipRenderer::new);
            event.registerEntityRenderer(ModAirships.SUBMARINE.get(), c -> new AirshipRenderer(c, 1));
            event.registerEntityRenderer(ModAirships.SHIP.get(), c -> new AirshipRenderer(c, 2));
            event.registerEntityRenderer(ModAirships.SHELL.get(), c -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(c, 1.2F, true));
        }

        @SubscribeEvent
        public static void onScreens(RegisterMenuScreensEvent event) {
            event.register(com.chigusa.jsncraft.fishing.FishShopReg.MENU.get(), FishShopScreen::new);
            event.register(ModAirships.MENU.get(), AirshipScreen::new);
        }
    }
}
