package com.chigusa.jsncraft.rare;

import com.chigusa.jsncraft.affix.Affixes;
import com.chigusa.jsncraft.affix.AffixDrops;
import com.chigusa.jsncraft.job.JobService;
import com.chigusa.jsncraft.job.JobType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * レアなクリーパー（ゴールデン・シルバー・クリスタル・宝運び3種）。
 * プレイヤーを見つけると逃げる（約4.5マス/秒、ときどき立ち止まる）。決まった時間がたつと消えてしまう。
 */
public class RareCreeper extends PathfinderMob {
    public final RareKind kind;
    /** プレイヤーに見つかってからの tick（-1 = まだ） */
    private int found = -1;
    private int pause;

    public RareCreeper(EntityType<? extends PathfinderMob> type, Level level, RareKind kind) {
        super(type, level);
        this.kind = kind;
        this.xpReward = 20;
        if (kind == RareKind.SILVER || kind == RareKind.GOLD_CARRIER) {
            setPathfindingMalus(PathType.LAVA, 0F);
            setPathfindingMalus(PathType.DANGER_FIRE, 0F);
            setPathfindingMalus(PathType.DAMAGE_FIRE, 0F);
        }
    }

    public static AttributeSupplier.Builder attributes(boolean xp) {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, xp ? 8 : 30)
                .add(Attributes.MOVEMENT_SPEED, xp ? 0.27 : 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, 16F, 1.05, 1.15) {
            @Override
            public boolean canUse() {
                return pause <= 0 && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return pause <= 0 && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean fireImmune() {
        return kind == RareKind.SILVER || kind == RareKind.GOLD_CARRIER || super.fireImmune();
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return found < 0 && dist > 128 * 128;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel sl)) return;
        // キラキラ・音
        if (tickCount % 8 == 0) {
            var p = kind == RareKind.CRYSTAL ? ParticleTypes.PORTAL : kind.xp ? ParticleTypes.WAX_ON : ParticleTypes.HAPPY_VILLAGER;
            sl.sendParticles(p, getX(), getY() + 0.8, getZ(), 2, 0.3, 0.4, 0.3, 0.01);
        }
        if (tickCount % 40 == 0) sl.playSound(null, blockPosition(), kind.xp ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 0.8F, 1.6F);
        Player near = sl.getNearestPlayer(this, 16);
        if (found < 0 && near != null && !near.isSpectator()) {
            found = 0;
            near.displayClientMessage(Component.literal("✦ " + kind.name + " がいる！ 逃げられる前に倒そう！").withStyle(ChatFormatting.GOLD), true);
        }
        if (found >= 0) {
            found++;
            // 2〜3秒走ると、1秒立ち止まってキョロキョロ
            if (pause > 0) {
                pause--;
                getNavigation().stop();
            } else if (found % 50 == 0) {
                pause = 20;
            }
            if (found >= kind.seconds * 20) escape(sl);
        }
    }

    /** 逃げて消える */
    private void escape(ServerLevel sl) {
        switch (kind) {
            case TREASURE -> {
                sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.5, getZ(), 20, 0.3, 0.3, 0.3, 0.1);
                sl.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.HOSTILE, 1F, 2F);
            }
            case GOLD_CARRIER, SILVER -> sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.3, getZ(), 20, 0.3, 0.2, 0.3, 0.1);
            default -> sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 0.5, getZ(), 40, 0.4, 0.6, 0.4, 0.5);
        }
        sl.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8F, 1.4F);
        Player near = sl.getNearestPlayer(this, 32);
        if (near != null) near.displayClientMessage(Component.literal(kind.name + " に逃げられた…").withStyle(ChatFormatting.GRAY), true);
        discard();
    }

    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (isInvulnerableTo(src)) return false;
        if (kind.xp && !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) amount = 1F;   // メタルスライム枠：いつも1
        boolean hit = super.hurt(src, amount);
        if (hit && !level().isClientSide && level() instanceof ServerLevel sl) {
            if (found < 0) found = 0;
            if (kind == RareKind.CRYSTAL || kind == RareKind.SHULKER_CARRIER) blink(sl);
            if (!kind.xp && src.getEntity() instanceof ServerPlayer p) spill(sl, p);
        }
        return hit;
    }

    /** クリスタル・シュルカー運び：叩かれると近くに短くワープ（シュルカー運びは浮く） */
    private void blink(ServerLevel sl) {
        if (kind == RareKind.SHULKER_CARRIER) {
            addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.LEVITATION, 20, 1));
            return;
        }
        for (int i = 0; i < 12; i++) {
            double x = getX() + (random.nextDouble() - 0.5) * 10, z = getZ() + (random.nextDouble() - 0.5) * 10;
            double y = getY() + random.nextInt(5) - 2;
            if (randomTeleport(x, y, z, true)) {
                sl.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 1F, 1.5F);
                return;
            }
        }
    }

    /** 宝運び：叩くと小物をこぼす */
    private void spill(ServerLevel sl, ServerPlayer p) {
        ItemStack s = switch (kind) {
            case GOLD_CARRIER -> new ItemStack(Items.GOLD_NUGGET, 1 + random.nextInt(3));
            case SHULKER_CARRIER -> new ItemStack(random.nextInt(10) == 0 ? Items.SHULKER_SHELL : Items.CHORUS_FRUIT, 1);
            default -> new ItemStack(isSanta() ? Items.COOKIE : Items.EMERALD, 1 + (isSanta() ? random.nextInt(2) : 0));
        };
        drop(sl, s);
        if (random.nextInt(3) == 0) com.chigusa.jsncraft.casino.Chips.give(p, 1 + random.nextInt(2));
    }

    public static boolean isSanta() {
        return java.time.LocalDate.now(java.time.ZoneId.of("Asia/Tokyo")).getMonthValue() == 12;
    }

    private void drop(ServerLevel sl, ItemStack s) {
        ItemEntity e = new ItemEntity(sl, getX(), getY() + 0.8, getZ(), s);
        e.setDeltaMovement(random.nextGaussian() * 0.1, 0.3, random.nextGaussian() * 0.1);
        sl.addFreshEntity(e);
    }

    @Override
    public void die(DamageSource src) {
        super.die(src);
        if (!(level() instanceof ServerLevel sl)) return;
        ServerPlayer killer = src.getEntity() instanceof ServerPlayer p ? p : null;
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY() + 0.8, getZ(), 50, 0.4, 0.5, 0.4, 0.4);
        sl.playSound(null, blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1F, 1.2F);
        if (kind.xp) {
            drop(sl, new ItemStack(kind == RareKind.SILVER ? Items.IRON_INGOT : kind == RareKind.CRYSTAL ? Items.AMETHYST_SHARD : Items.GOLD_INGOT, 2 + random.nextInt(3)));
            if (killer != null) {
                java.util.List<ServerPlayer> who = new java.util.ArrayList<>();
                who.add(killer);
                var party = com.chigusa.jsncraft.party.PartyManager.partyOf(killer);
                if (party != null) for (java.util.UUID id : party.members) {
                    ServerPlayer m = killer.server.getPlayerList().getPlayer(id);
                    if (m != null && m != killer && m.level() == level() && m.distanceTo(this) <= 32) who.add(m);
                }
                for (ServerPlayer m : who) {
                    var jobs = JobService.data(m);
                    for (JobType t : JobType.values()) {
                        ResourceLocation j = jobs.getJob(t);
                        if (j != null) JobService.addXp(m, j, kind.jobXp);
                    }
                    m.sendSystemMessage(Component.literal("✦ " + kind.name + " をやっつけた！ 職業経験値 +" + kind.jobXp + "（戦闘・生活の両方）").withStyle(ChatFormatting.GOLD));
                }
                com.chigusa.jsncraft.compat.PhoneBridge.news(killer, killer.getName().getString() + " が " + kind.name + " を倒した！", "level");
            }
        } else {
            int n = 1 + random.nextInt(3);
            int[] t = AffixDrops.tiers(level().dimension());
            for (int i = 0; i < n; i++) {
                boolean boss = random.nextInt(10) == 0;
                drop(sl, Affixes.unidentified(random, boss ? "boss" : AffixDrops.placeOf(level().dimension()), boss ? t[0] + 1 : t[0], boss ? Math.min(6, t[1] + 1) : t[1], 0));
            }
            if (killer != null) killer.displayClientMessage(Component.literal("✦ " + (kind == RareKind.TREASURE && isSanta() ? "サンタクリーパー" : kind.name) + " のプレゼント！").withStyle(ChatFormatting.GOLD), false);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource src, boolean recent) {
    }

    @Override
    public Vec3 getLeashOffset() {
        return super.getLeashOffset();
    }
}
