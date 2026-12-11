package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.moon.ModMoon;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** 月の空：真っ黒な空にいつも星。大きな地球（満ち欠けあり）と小さな太陽 */
@EventBusSubscriber(modid = JsnCraft.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MoonSky extends DimensionSpecialEffects {
    private static final ResourceLocation EARTH = JsnCraft.id("textures/environment/earth_phases.png");
    private static final ResourceLocation SUN = ResourceLocation.withDefaultNamespace("textures/environment/sun.png");
    private VertexBuffer stars;

    public MoonSky() {
        super(Float.NaN, false, SkyType.NONE, false, false);   // 雲なし
    }

    @SubscribeEvent
    public static void register(RegisterDimensionSpecialEffectsEvent e) {
        e.register(JsnCraft.id("moon"), new MoonSky());
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return Vec3.ZERO;
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelView, Camera camera, Matrix4f projection,
                             boolean isFoggy, Runnable setupFog) {
        if (stars == null) stars = buildStars();
        PoseStack ps = new PoseStack();
        ps.mulPose(modelView);
        FogRenderer.setupNoFog();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        // 星：ゆっくり回る
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees((level.getGameTime() + partialTick) * 0.002F));
        RenderSystem.setShaderColor(1F, 1F, 1F, 0.95F);
        stars.bind();
        stars.drawWithShader(ps.last().pose(), projection, GameRenderer.getPositionShader());
        VertexBuffer.unbind();
        ps.popPose();
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);

        // 太陽（小さめ・明るく）
        RenderSystem.blendFuncSeparate(com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE,
                com.mojang.blaze3d.platform.GlStateManager.SourceFactor.ONE, com.mojang.blaze3d.platform.GlStateManager.DestFactor.ZERO);
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-90F));
        ps.mulPose(Axis.XP.rotationDegrees(40F));
        quad(ps.last().pose(), SUN, 14F, 0F, 0F, 1F, 1F);
        ps.popPose();
        RenderSystem.defaultBlendFunc();

        // 地球：南の空の、地平線から35°くらい。満ち欠けは8日でひと回り
        // かぐや姫が弱ると（HP3割より下）、地球が満地球になって金色に光る
        boolean glow = kaguyaWeak(level);
        int phase = glow ? 0 : ModMoon.earthPhase(level);
        float u0 = (phase % 4) / 4F, v0 = (phase / 4) / 2F;
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(180F));
        ps.mulPose(Axis.XP.rotationDegrees(-55F));
        if (glow) {
            float pulse = 0.85F + 0.15F * (float) Math.sin((level.getGameTime() + partialTick) * 0.15F);
            RenderSystem.setShaderColor(1F, 0.85F * pulse + 0.1F, 0.45F * pulse, 1F);
            quad(ps.last().pose(), EARTH, 26F + 2F * pulse, u0, v0, u0 + 0.25F, v0 + 0.5F);
            RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        } else {
            quad(ps.last().pose(), EARTH, 22F, u0, v0, u0 + 0.25F, v0 + 0.5F);
        }
        ps.popPose();

        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        setupFog.run();
        return true;
    }

    private static boolean weak;
    private static long checked = -1;

    /** 近く（96ブロック）に、HPが3割を切ったかぐや姫がいるか（1秒ごとに調べる） */
    private static boolean kaguyaWeak(net.minecraft.client.multiplayer.ClientLevel level) {
        long t = level.getGameTime();
        if (t / 20 == checked) return weak;
        checked = t / 20;
        weak = false;
        var me = net.minecraft.client.Minecraft.getInstance().player;
        if (me == null) return false;
        for (net.minecraft.world.entity.Entity e : level.entitiesForRendering()) {
            if (!(e instanceof net.minecraft.world.entity.LivingEntity le) || !le.isAlive()) continue;
            if (!net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString().equals("jsnboss:kaguya")) continue;
            if (le.distanceToSqr(me) < 96 * 96 && le.getHealth() < le.getMaxHealth() * 0.3F) { weak = true; break; }
        }
        return weak;
    }

    private static void quad(Matrix4f m, ResourceLocation tex, float s, float u0, float v0, float u1, float v1) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, tex);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.addVertex(m, -s, 100F, -s).setUv(u0, v0);
        b.addVertex(m, s, 100F, -s).setUv(u1, v0);
        b.addVertex(m, s, 100F, s).setUv(u1, v1);
        b.addVertex(m, -s, 100F, s).setUv(u0, v1);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }

    /** 星を一度だけ作る（向きはランダム、大きさは少しずつ違う） */
    private static VertexBuffer buildStars() {
        RandomSource r = RandomSource.create(24601L);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int i = 0; i < 2500; i++) {
            Vector3f d = new Vector3f(r.nextFloat() * 2 - 1, r.nextFloat() * 2 - 1, r.nextFloat() * 2 - 1);
            float len = d.lengthSquared();
            if (len < 0.01F || len > 1F) continue;
            d.normalize().mul(100F);
            float size = 0.12F + r.nextFloat() * 0.18F;
            Vector3f up = Math.abs(d.y) > 90F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
            Vector3f a = new Vector3f(d).cross(up).normalize().mul(size);
            Vector3f c = new Vector3f(d).cross(a).normalize().mul(size);
            b.addVertex(d.x - a.x - c.x, d.y - a.y - c.y, d.z - a.z - c.z);
            b.addVertex(d.x - a.x + c.x, d.y - a.y + c.y, d.z - a.z + c.z);
            b.addVertex(d.x + a.x + c.x, d.y + a.y + c.y, d.z + a.z + c.z);
            b.addVertex(d.x + a.x - c.x, d.y + a.y - c.y, d.z + a.z - c.z);
        }
        VertexBuffer vb = new VertexBuffer(VertexBuffer.Usage.STATIC);
        vb.bind();
        vb.upload(b.buildOrThrow());
        VertexBuffer.unbind();
        return vb;
    }
}
