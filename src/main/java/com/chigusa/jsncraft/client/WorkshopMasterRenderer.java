package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;

import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/** 工房の親方の見た目。 */
public class WorkshopMasterRenderer extends HumanoidMobRenderer<com.chigusa.jsncraft.affix.WorkshopMasterEntity, PlayerModel<com.chigusa.jsncraft.affix.WorkshopMasterEntity>> {

    private static final ResourceLocation TEXTURE = JsnCraft.id("textures/entity/workshop_master.png");

    public WorkshopMasterRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(com.chigusa.jsncraft.affix.WorkshopMasterEntity entity) {
        return TEXTURE;
    }
}
