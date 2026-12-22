package com.chigusa.jsncraft.necro;

import com.chigusa.jsncraft.beast.PetCommon;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/**
 * 骸骨兵・骸骨弓兵・冥府の門の群れ：主人について歩き、主人の敵を剣か弓で攻撃する。
 * 日に当たっても燃えない・雪で変わらない・何も落とさない・保存されない。
 */
public class NecroSkeleton extends Skeleton {
    public NecroSkeleton(EntityType<? extends Skeleton> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(3, new PetCommon.FollowGoal(this, 1.25));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new PetCommon.PickTargetGoal(this));
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {}

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (isOnFire() && !isInLava()) clearFire();   // 日に当たっても燃えない
        NecroMinions.tick(this);
    }

    @Override
    protected boolean shouldDropLoot() {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }
}
