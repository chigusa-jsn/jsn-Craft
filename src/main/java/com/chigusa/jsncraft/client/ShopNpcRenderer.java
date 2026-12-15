package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.npc.ModEntities;
import com.chigusa.jsncraft.npc.ShopNpcEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ショップNPC の見た目：プレイヤー名が入っていれば、その人のスキン（細い腕／太い腕もえらべる）。
 * 名前がないとき・読みこみ中は、受付嬢のスキン。
 */
public class ShopNpcRenderer extends HumanoidMobRenderer<ShopNpcEntity, PlayerModel<ShopNpcEntity>> {
    private static final ResourceLocation DEFAULT = JsnCraft.id("textures/entity/receptionist.png");
    /** プレイヤー名 → スキン（読みこみ中は null が入る） */
    private static final Map<String, PlayerSkin> SKINS = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> ASKED = new ConcurrentHashMap<>();
    private final PlayerModel<ShopNpcEntity> wide, slim;

    public ShopNpcRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5F);
        slim = model;
        wide = new PlayerModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false);
    }

    private static PlayerSkin skin(String name) {
        if (name.isEmpty() || !name.matches("[A-Za-z0-9_]{1,16}")) return null;
        PlayerSkin s = SKINS.get(name);
        if (s != null) return s;
        if (ASKED.putIfAbsent(name, true) == null) {
            SkullBlockEntity.fetchGameProfile(name).thenAccept(opt -> opt.ifPresent(profile ->
                    Minecraft.getInstance().getSkinManager().getOrLoad(profile).thenAccept(skin -> SKINS.put(name, skin))));
        }
        return null;
    }

    @Override
    public void render(ShopNpcEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        String name = e.skin();
        boolean useSlim = name.isEmpty() || e.slim();
        if (name.startsWith("preset:")) {
            useSlim = false;
            for (String[] p : com.chigusa.jsncraft.npc.NpcSkins.PRESETS) if (name.equals("preset:" + p[1])) useSlim = p[2].equals("slim");
        }
        model = useSlim ? slim : wide;
        super.render(e, yaw, pt, ps, buf, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ShopNpcEntity e) {
        String name = e.skin();
        if (name.startsWith("preset:")) return JsnCraft.id("textures/entity/" + name.substring(7) + ".png");
        if (name.startsWith("file:")) {
            ResourceLocation r = NpcSkinsClient.texture(name.substring(5));
            return r == null ? DEFAULT : r;
        }
        PlayerSkin s = skin(name);
        return s == null ? DEFAULT : s.texture();
    }

    @EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Reg {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.SHOP_NPC.get(), ShopNpcRenderer::new);
        }

        private Reg() {}
    }
}
