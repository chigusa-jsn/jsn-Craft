package com.chigusa.jsncraft.down;

import com.chigusa.jsncraft.JsnCraft;
import com.mojang.brigadier.Command;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * ダウン：HPが0になっても、すぐには死なずに30秒倒れる。
 * ・ダウン中は這うことしかできない（スキル・攻撃・アイテム・ブロックはさわれない）。ダメージも受けず、モンスターにも狙われない
 * ・仲間がしゃがんで右クリック → しゃがんだまま5秒そばにいると、HP30%で起き上がる
 * ・ヒーラーのレイズ／リザレクションで、すぐ起こせる
 * ・30秒たつか「あきらめる」（/giveup）で、本当に死ぬ（→ 墓）
 * ・奈落・/kill などは、ダウンせずにそのまま死ぬ
 */
@EventBusSubscriber(modid = JsnCraft.MODID)
public final class Downed {
    public static final int DOWN_TICKS = 30 * 20, REVIVE_TICKS = 5 * 20;
    public static final float ALLY_REVIVE_HP = 0.3F;

    /** ダウン中の人 → 残り tick */
    private static final Map<UUID, Integer> DOWN = new HashMap<>();
    /** ダウンのきっかけになった攻撃（本当に死ぬときに使う） */
    private static final Map<UUID, DamageSource> CAUSE = new HashMap<>();
    /** 起こしている人 → 起こされている人 */
    private static final Map<UUID, UUID> REVIVER = new HashMap<>();
    private static final Map<UUID, Integer> REVIVE_PROGRESS = new HashMap<>();
    /** 本当に死なせるところ（ダウンさせない） */
    private static final Set<UUID> LET_DIE = new HashSet<>();

    private static final ResourceLocation SLOW = JsnCraft.id("downed_slow"), NO_JUMP = JsnCraft.id("downed_no_jump");

    public static boolean isDowned(Player p) {
        if (p.level().isClientSide) return com.chigusa.jsncraft.client.DownedHud.isDownedLocal(p);
        return DOWN.containsKey(p.getUUID());
    }

    // ---------------- ダウンする ----------------

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        UUID id = p.getUUID();
        if (LET_DIE.remove(id)) return;
        if (DOWN.containsKey(id)) return;
        DamageSource src = e.getSource();
        if (p.isCreative() || p.isSpectator()) return;
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || src.is(DamageTypes.FELL_OUT_OF_WORLD)) return;
        e.setCanceled(true);
        goDown(p, src);
    }

    private static void goDown(ServerPlayer p, DamageSource src) {
        UUID id = p.getUUID();
        DOWN.put(id, DOWN_TICKS);
        CAUSE.put(id, src);
        p.setHealth(1F);
        p.clearFire();
        p.stopUsingItem();
        p.setForcedPose(Pose.SWIMMING);
        p.setSprinting(false);
        modifier(p, true);
        // 近くのモンスターは狙うのをやめる
        for (Mob m : p.serverLevel().getEntitiesOfClass(Mob.class, new AABB(p.blockPosition()).inflate(32), m -> m.getTarget() == p)) m.setTarget(null);
        ServerLevel level = p.serverLevel();
        level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1F, 0.6F);
        Component giveUp = Component.literal("［あきらめる］").withStyle(s -> s.withColor(ChatFormatting.RED)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/giveup"))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("すぐに死んで、墓から持ち物を取り戻す"))));
        p.sendSystemMessage(Component.literal("✚ ダウンした！ 30秒以内に仲間に起こしてもらおう（しゃがんで右クリック）　").withStyle(ChatFormatting.RED).append(giveUp));
        for (ServerPlayer o : level.players()) {
            if (o != p && o.distanceTo(p) < 64) {
                o.displayClientMessage(Component.literal("✚ " + p.getName().getString() + " がダウンした！ しゃがんで右クリックで起こそう").withStyle(ChatFormatting.RED), true);
            }
        }
        send(p);
    }

    /** ダウンから起き上がる */
    public static void getUp(ServerPlayer p, float hpRatio, Component msg) {
        UUID id = p.getUUID();
        if (DOWN.remove(id) == null) return;
        CAUSE.remove(id);
        clearRevivers(id);
        p.setForcedPose(null);
        modifier(p, false);
        p.setHealth(Math.max(1F, p.getMaxHealth() * hpRatio));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4, false, false));   // 起き上がった直後は少しだけ守る
        ServerLevel level = p.serverLevel();
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 20, 0.4, 0.6, 0.4, 0);
        level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 1.6F);
        if (msg != null) p.displayClientMessage(msg, true);
        send(p);
    }

    /** 本当に死ぬ */
    public static void bleedOut(ServerPlayer p) {
        UUID id = p.getUUID();
        if (DOWN.remove(id) == null) return;
        DamageSource src = CAUSE.remove(id);
        clearRevivers(id);
        p.setForcedPose(null);
        modifier(p, false);
        send(p);
        LET_DIE.add(id);
        p.setHealth(0F);
        p.die(src != null ? src : p.damageSources().generic());
        LET_DIE.remove(id);
    }

    private static void modifier(ServerPlayer p, boolean on) {
        AttributeInstance speed = p.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeInstance jump = p.getAttribute(Attributes.JUMP_STRENGTH);
        if (speed != null) {
            speed.removeModifier(SLOW);
            if (on) speed.addTransientModifier(new AttributeModifier(SLOW, -0.7, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (jump != null) {
            jump.removeModifier(NO_JUMP);
            if (on) jump.addTransientModifier(new AttributeModifier(NO_JUMP, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static void clearRevivers(UUID target) {
        REVIVER.entrySet().removeIf(en -> en.getValue().equals(target));
        REVIVE_PROGRESS.remove(target);
    }

    private static void send(ServerPlayer p) {
        Integer t = DOWN.get(p.getUUID());
        Integer pr = REVIVE_PROGRESS.get(p.getUUID());
        PacketDistributor.sendToPlayer(p, new DownPayloads.State(t != null, t == null ? 0 : t, pr == null ? -1F : pr / (float) REVIVE_TICKS));
    }

    // ---------------- 毎 tick ----------------

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        UUID id = p.getUUID();
        Integer left = DOWN.get(id);
        if (left != null) {
            p.setForcedPose(Pose.SWIMMING);
            if (p.getHealth() < 1F) p.setHealth(1F);
            // 起こしてもらっている間は、時間が止まる
            if (!REVIVE_PROGRESS.containsKey(id)) left--;
            DOWN.put(id, left);
            if (p.tickCount % 10 == 0) {
                p.serverLevel().sendParticles(new DustParticleOptions(new Vector3f(0.8F, 0.1F, 0.1F), 1.2F), p.getX(), p.getY() + 0.3, p.getZ(), 3, 0.3, 0.1, 0.3, 0);
                send(p);
            }
            if (left <= 0) bleedOut(p);
        }
        // 起こしている人
        UUID target = REVIVER.get(id);
        if (target != null) {
            ServerPlayer t = p.server.getPlayerList().getPlayer(target);
            if (t == null || !DOWN.containsKey(target) || !p.isShiftKeyDown() || p.distanceTo(t) > 3.0 || DOWN.containsKey(id) || t.level() != p.level()) {
                REVIVER.remove(id);
                REVIVE_PROGRESS.remove(target);
                if (t != null) send(t);
                return;
            }
            int pr = REVIVE_PROGRESS.merge(target, 1, Integer::sum);
            if (pr % 5 == 0) {
                p.displayClientMessage(Component.literal("✚ " + t.getName().getString() + " を起こしている… " + bar(pr / (float) REVIVE_TICKS)).withStyle(ChatFormatting.GREEN), true);
                send(t);
            }
            if (pr >= REVIVE_TICKS) {
                REVIVER.remove(id);
                getUp(t, ALLY_REVIVE_HP, Component.literal("✚ " + p.getName().getString() + " に起こしてもらった！").withStyle(ChatFormatting.GREEN));
                p.displayClientMessage(Component.literal("✚ " + t.getName().getString() + " を起こした！").withStyle(ChatFormatting.GREEN), true);
            }
        }
    }

    private static String bar(float f) {
        int n = Math.round(Math.max(0, Math.min(1, f)) * 10);
        return "■".repeat(n) + "□".repeat(10 - n);
    }

    // ---------------- 起こす ----------------

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(e.getTarget() instanceof ServerPlayer t)) return;
        if (!DOWN.containsKey(t.getUUID()) || DOWN.containsKey(p.getUUID())) return;
        e.setCanceled(true);
        if (!p.isShiftKeyDown()) {
            p.displayClientMessage(Component.literal("しゃがんだまま右クリックで起こせます").withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        REVIVER.put(p.getUUID(), t.getUUID());
        REVIVE_PROGRESS.putIfAbsent(t.getUUID(), 0);
        t.displayClientMessage(Component.literal("✚ " + p.getName().getString() + " が起こしてくれている…").withStyle(ChatFormatting.GREEN), true);
    }

    // ---------------- ダウン中はできないこと ----------------

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHurt(LivingIncomingDamageEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && DOWN.containsKey(p.getUUID())) {
            DamageSource s = e.getSource();
            if (s.is(DamageTypes.FELL_OUT_OF_WORLD) || s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                bleedOut(p);
                e.setCanceled(true);
                return;
            }
            e.setCanceled(true);
            return;
        }
        // ダウン中の人の攻撃は当たらない
        if (e.getSource().getEntity() instanceof ServerPlayer a && DOWN.containsKey(a.getUUID())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent e) {
        if (e.getNewAboutToBeSetTarget() instanceof ServerPlayer p && DOWN.containsKey(p.getUUID())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent e) {
        if (isDownedAny(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightBlock(PlayerInteractEvent.RightClickBlock e) {
        if (isDownedAny(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightItem(PlayerInteractEvent.RightClickItem e) {
        if (isDownedAny(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeftBlock(PlayerInteractEvent.LeftClickBlock e) {
        if (isDownedAny(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteractEntity(PlayerInteractEvent.EntityInteract e) {
        if (isDownedAny(e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (isDownedAny(e.getPlayer())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onUse(LivingEntityUseItemEvent.Start e) {
        if (e.getEntity() instanceof Player p && isDownedAny(p)) e.setCanceled(true);
    }

    private static boolean isDownedAny(Player p) {
        return p != null && isDowned(p);
    }

    // ---------------- ログアウト・あきらめる ----------------

    /** ダウンしたままログアウトしたら、そのまま死ぬ（墓ができる） */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            if (DOWN.containsKey(p.getUUID())) bleedOut(p);
            REVIVER.remove(p.getUUID());
        }
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("giveup").executes(ctx -> {
            ServerPlayer p = ctx.getSource().getPlayerOrException();
            if (!DOWN.containsKey(p.getUUID())) {
                ctx.getSource().sendFailure(Component.literal("ダウンしていません"));
                return 0;
            }
            bleedOut(p);
            return Command.SINGLE_SUCCESS;
        }));
    }

    private Downed() {}
}
