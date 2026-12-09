package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** 魚屋の大将の見た目。 */
public class FishmongerRenderer extends HumanoidMobRenderer<com.chigusa.jsncraft.fishing.FishmongerEntity, PlayerModel<com.chigusa.jsncraft.fishing.FishmongerEntity>> {

    private static final ResourceLocation TEXTURE = JsnCraft.id("textures/entity/fishmonger.png");

    public FishmongerRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(com.chigusa.jsncraft.fishing.FishmongerEntity entity) {
        return TEXTURE;
    }
}
