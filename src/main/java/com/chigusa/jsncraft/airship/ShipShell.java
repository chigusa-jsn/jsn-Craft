package com.chigusa.jsncraft.airship;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** 乗り物の大砲の弾：飛空艇は火の玉、潜水艦は魚雷。まっすぐ飛び、当たると小さく爆ぜる（ブロックは壊さない） */
public class ShipShell extends ThrowableItemProjectile {
    private static final EntityDataAccessor<Boolean> TORPEDO = SynchedEntityData.defineId(ShipShell.class, EntityDataSerializers.BOOLEAN);
    public static final float DAMAGE = 10F;
    private Vec3 speed = Vec3.ZERO;

    public ShipShell(EntityType<? extends ShipShell> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(TORPEDO, false);
    }

    public static ShipShell fire(Level level, Entity owner, Airship ship, Vec3 from, Vec3 dir, boolean torpedo) {
        ShipShell s = new ShipShell(ModAirships.SHELL.get(), level);
        s.setOwner(owner);
        s.entityData.set(TORPEDO, torpedo);
        s.setItem(new net.minecraft.world.item.ItemStack(torpedo ? ModAirships.TORPEDO.get() : Items.FIRE_CHARGE));
        s.setPos(from);
        s.speed = dir.normalize().scale(torpedo ? 1.2 : 1.6);
        s.setDeltaMovement(s.speed);
        level.addFreshEntity(s);
        return s;
    }

    public boolean torpedo() {
        return entityData.get(TORPEDO);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.FIRE_CHARGE;
    }

    @Override
    protected double getDefaultGravity() {
        return 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (speed.lengthSqr() > 0) setDeltaMovement(speed);   // 水の中でも遅くならない
            if (tickCount > 80) discard();
        } else {
            level().addParticle(torpedo() ? ParticleTypes.BUBBLE : ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0, 0);
            if (torpedo() && !isInWater()) level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0, 0);
        }
    }

    @Override
    protected boolean canHitEntity(Entity e) {
        Entity owner = getOwner();
        if (owner != null && (e == owner || e == owner.getVehicle() || e.getVehicle() == owner.getVehicle() && owner.getVehicle() != null)) return false;
        return super.canHitEntity(e);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel sl)) return;
        Entity owner = getOwner();
        Vec3 p = hit.getLocation();
        for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, new AABB(p, p).inflate(2.5))) {
            if (owner != null && (le == owner || le.getVehicle() == owner.getVehicle() && owner.getVehicle() != null)) continue;
            if (le instanceof net.minecraft.world.entity.player.Player pl && owner instanceof net.minecraft.world.entity.player.Player op && !op.canHarmPlayer(pl)) continue;
            float dmg = hit instanceof EntityHitResult eh && eh.getEntity() == le ? DAMAGE : DAMAGE * 0.5F;
            le.hurt(damageSources().explosion(this, owner), dmg);
            if (!torpedo()) le.igniteForSeconds(3);
        }
        sl.sendParticles(torpedo() ? ParticleTypes.BUBBLE_COLUMN_UP : ParticleTypes.EXPLOSION, p.x, p.y, p.z, torpedo() ? 40 : 2, 0.5, 0.5, 0.5, 0.1);
        sl.sendParticles(torpedo() ? ParticleTypes.BUBBLE : ParticleTypes.FLAME, p.x, p.y, p.z, 20, 0.6, 0.6, 0.6, 0.05);
        sl.playSound(null, p.x, p.y, p.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.7F, torpedo() ? 0.7F : 1.3F);
        discard();
    }
}
