package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.JsnCraft;
import com.chigusa.jsncraft.network.SkillPayloads;
import com.chigusa.jsncraft.skill.AimSpec;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

/**
 * 魔法のねらい表示（使う人にだけ見える）。
 * スキルのキーを押している間、地面に「魔法が出る場所と広さ」と、自分のまわりに「届く距離」の輪を出す。
 * キーを離すと発動。右クリックでやめる。ためのある魔法は、ため終わるまで円がその場所に残る。
 */
@EventBusSubscriber(modid = JsnCraft.MODID, value = Dist.CLIENT)
public final class AimClient {
    /** ねらっている枠（-1 でなし）と、そのキー（1〜5 の番号） */
    private static int slot = -1, key = -1;
    private static AimSpec spec;
    private static SkillPayloads.SkillView view;

    /** ため中に残しておく円 */
    private static Vec3 lockPos;
    private static double lockSize;
    private static AimSpec.Kind lockKind;
    private static long lockUntil;
    private static int lockColor;

    public static boolean aiming() {
        return slot >= 0;
    }

    /** キーを押した：ねらいを始める（ねらいの無い魔法なら false） */
    public static boolean begin(int keyIndex, int slotIndex, SkillPayloads.SkillView v) {
        AimSpec s = v == null ? null : AimSpec.of(v.effect());
        if (s == null || ClientSkills.cooldownLeft(slotIndex) > 0) return false;
        slot = slotIndex;
        key = keyIndex;
        spec = s;
        view = v;
        Minecraft.getInstance().player.displayClientMessage(Component.literal("ねらって、キーを離すと発動（右クリックでやめる）").withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    public static void cancel() {
        slot = -1;
        key = -1;
        spec = null;
        view = null;
    }

    public static void clearLock() {
        lockPos = null;
    }

    /** 毎tick：キーが離されたら発動 */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (slot < 0) return;
        if (mc.player == null || mc.screen != null || !ClientSkills.skillMode) {
            cancel();
            return;
        }
        if (mc.options.keyHotbarSlots[key].isDown()) return;
        Target t = target(mc.player, spec, view);
        PacketDistributor.sendToServer(t == null ? new SkillPayloads.Cast(slot)
                : new SkillPayloads.Cast(slot, t.pos == null ? Double.NaN : t.pos.x, t.pos == null ? 0 : t.pos.y, t.pos == null ? 0 : t.pos.z,
                t.entity == null ? -1 : t.entity.getId()));
        // ためのある魔法は、ため終わるまで円を残す
        if (view.castTime() > 0 && mc.level != null) {
            lockKind = spec.kind();
            lockSize = spec.circle(view.radius());
            lockPos = spec.kind() == AimSpec.Kind.SELF ? null : t == null ? null : t.pos != null ? t.pos : t.entity != null ? t.entity.position() : null;
            if (spec.kind() == AimSpec.Kind.SELF) lockPos = Vec3.ZERO;   // 自分のまわり（動いてもついてくる）
            lockUntil = mc.level.getGameTime() + Math.round(view.castTime() * 20) + 2;
            lockColor = color(view.effect());
        }
        cancel();
    }

    /** 右クリックでやめる */
    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered e) {
        if (slot >= 0 && e.isUseItem()) {
            cancel();
            e.setCanceled(true);
            e.setSwingHand(false);
            Minecraft.getInstance().player.displayClientMessage(Component.literal("やめた").withStyle(ChatFormatting.GRAY), true);
        }
    }

    // ------------------------------------------------------------------ どこをねらっているか（サーバーと同じ考え方）

    private record Target(Vec3 pos, Entity entity) {}

    private static Target target(LocalPlayer p, AimSpec s, SkillPayloads.SkillView v) {
        double reach = s.reach(v.radius());
        return switch (s.kind()) {
            case GROUND, WALL -> new Target(ground(p, reach), null);
            case BLINK -> new Target(blink(p, reach), null);
            case ENEMY -> {
                Entity e = pick(p, reach, en -> en instanceof LivingEntity le && le.isAlive() && !(le instanceof Player)
                        && !(le instanceof OwnableEntity o && o.getOwnerUUID() != null));
                yield new Target(null, e);
            }
            case ALLY -> new Target(null, ally(p, reach));
            case SELF -> new Target(null, null);
        };
    }

    private static Vec3 ground(LocalPlayer p, double range) {
        var level = p.level();
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 t = hit.getType() == HitResult.Type.MISS ? hit.getLocation() : hit.getLocation().subtract(look.scale(0.1));
        for (int i = 0; i < 12; i++) {
            BlockPos below = BlockPos.containing(t.x, t.y - 0.5, t.z);
            if (!level.getBlockState(below).getCollisionShape(level, below).isEmpty()) break;
            t = t.subtract(0, 1, 0);
        }
        return new Vec3(t.x, Math.floor(t.y + 0.01), t.z);
    }

    private static Vec3 blink(LocalPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        BlockHitResult bh = p.level().clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 d = bh.getLocation().subtract(look.scale(0.7)).subtract(0, p.getEyeHeight(), 0);
        return new Vec3(d.x, d.y, d.z);
    }

    private static Entity pick(LocalPlayer p, double range, java.util.function.Predicate<Entity> ok) {
        Vec3 eye = p.getEyePosition(), end = eye.add(p.getLookAngle().scale(range));
        BlockHitResult bh = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (bh.getType() != HitResult.Type.MISS) end = bh.getLocation();
        EntityHitResult eh = ProjectileUtil.getEntityHitResult(p.level(), p, eye, end, new AABB(eye, end).inflate(1.5), ok, 0.8F);
        return eh == null ? null : eh.getEntity();
    }

    private static Entity ally(LocalPlayer p, double range) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Entity best = null;
        double bestDot = 0.92;
        for (Player o : p.level().players()) {
            if (o == p || !o.isAlive() || o.isSpectator() || o.distanceTo(p) > range) continue;
            double dot = o.getBoundingBox().getCenter().subtract(eye).normalize().dot(look);
            if (dot > bestDot && p.hasLineOfSight(o)) {
                bestDot = dot;
                best = o;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ 描く

    private static int color(String effect) {
        if (effect.startsWith("holy_")) return 0xFFE070;
        if (effect.startsWith("spirit_")) return 0x60E0A0;
        return 0x80B0FF;
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;
        boolean lockOn = lockPos != null && mc.level.getGameTime() < lockUntil;
        if (slot < 0 && !lockOn) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 me = p.getPosition(pt);
        PoseStack ps = e.getPoseStack();
        Vec3 cam = e.getCamera().getPosition();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = buf.getBuffer(RenderType.lightning());
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ps.last().pose();
        float pulse = 0.75F + 0.25F * (float) Math.sin((mc.level.getGameTime() + pt) * 0.4);
        if (slot >= 0) {
            int col = color(view.effect());
            double reach = spec.reach(view.radius()), size = spec.circle(view.radius());
            Target t = target(p, spec, view);
            if (spec.kind() != AimSpec.Kind.SELF) ring(vc, m, me.x, me.y + 0.06, me.z, reach, 0.06, 0xFFFFFF, 0.35F);   // 届く距離
            switch (spec.kind()) {
                case GROUND -> {
                    disk(vc, m, t.pos.x, t.pos.y + 0.05, t.pos.z, size, col, 0.18F * pulse);
                    ring(vc, m, t.pos.x, t.pos.y + 0.06, t.pos.z, size, 0.12, col, 0.9F);
                }
                case WALL -> wall(vc, m, t.pos, p.getLookAngle(), size, col);
                case BLINK -> {
                    disk(vc, m, t.pos.x, t.pos.y + 0.05, t.pos.z, 0.6, col, 0.35F * pulse);
                    ring(vc, m, t.pos.x, t.pos.y + 0.06, t.pos.z, 0.6, 0.08, col, 0.9F);
                }
                case ENEMY, ALLY -> {
                    if (t.entity != null) {
                        Vec3 ep = t.entity.getPosition(pt);
                        double r = Math.max(0.6, t.entity.getBbWidth() * 0.8);
                        ring(vc, m, ep.x, ep.y + 0.06, ep.z, r, 0.1, spec.kind() == AimSpec.Kind.ALLY ? 0x80FF80 : 0xFF6060, 0.95F * pulse);
                        if (size > 0) ring(vc, m, ep.x, ep.y + 0.07, ep.z, size, 0.08, col, 0.6F);
                    }
                }
                case SELF -> {
                    disk(vc, m, me.x, me.y + 0.05, me.z, size, col, 0.14F * pulse);
                    ring(vc, m, me.x, me.y + 0.06, me.z, size, 0.12, col, 0.9F);
                }
            }
        }
        if (lockOn) {   // ため中：決めた場所に円を残す
            Vec3 c = lockKind == AimSpec.Kind.SELF ? me : lockPos;
            double r = lockKind == AimSpec.Kind.WALL || lockSize <= 0 ? 1.0 : lockSize;
            disk(vc, m, c.x, c.y + 0.05, c.z, r, lockColor, 0.22F * pulse);
            ring(vc, m, c.x, c.y + 0.06, c.z, r, 0.14, lockColor, 1F);
        }
        ps.popPose();
        buf.endBatch(RenderType.lightning());
    }

    private static void quad(VertexConsumer vc, Matrix4f m, double[] a, double[] b, double[] c, double[] d, int col, float alpha) {
        float r = (col >> 16 & 255) / 255F, g = (col >> 8 & 255) / 255F, bl = (col & 255) / 255F;
        for (double[] v : new double[][]{a, b, c, d}) vc.addVertex(m, (float) v[0], (float) v[1], (float) v[2]).setColor(r, g, bl, alpha);
    }

    /** 輪（太さ w） */
    private static void ring(VertexConsumer vc, Matrix4f m, double x, double y, double z, double r, double w, int col, float alpha) {
        int n = Math.max(24, (int) (r * 10));
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            double ri = Math.max(0, r - w);
            quad(vc, m, new double[]{x + Math.cos(a0) * ri, y, z + Math.sin(a0) * ri}, new double[]{x + Math.cos(a0) * r, y, z + Math.sin(a0) * r},
                    new double[]{x + Math.cos(a1) * r, y, z + Math.sin(a1) * r}, new double[]{x + Math.cos(a1) * ri, y, z + Math.sin(a1) * ri}, col, alpha);
        }
    }

    /** うすい円（中身） */
    private static void disk(VertexConsumer vc, Matrix4f m, double x, double y, double z, double r, int col, float alpha) {
        int n = Math.max(24, (int) (r * 10));
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            quad(vc, m, new double[]{x, y, z}, new double[]{x + Math.cos(a0) * r, y, z + Math.sin(a0) * r},
                    new double[]{x + Math.cos(a1) * r, y, z + Math.sin(a1) * r}, new double[]{x, y, z}, col, alpha);
        }
    }

    /** 壁：目線と直角に、幅 w の帯 */
    private static void wall(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 look, double w, int col) {
        Vec3 side = new Vec3(-look.z, 0, look.x).normalize().scale(w / 2);
        Vec3 fwd = new Vec3(look.x, 0, look.z).normalize().scale(0.4);
        double y = c.y + 0.06;
        Vec3 a = c.subtract(side).subtract(fwd), b = c.add(side).subtract(fwd), d = c.subtract(side).add(fwd), e = c.add(side).add(fwd);
        quad(vc, m, new double[]{a.x, y, a.z}, new double[]{b.x, y, b.z}, new double[]{e.x, y, e.z}, new double[]{d.x, y, d.z}, col, 0.7F);
    }

    private AimClient() {}
}
