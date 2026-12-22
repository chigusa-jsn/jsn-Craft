package com.chigusa.jsncraft.necro;

import com.chigusa.jsncraft.beast.PetCommon;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** 亡霊：壁をすり抜けて飛び、主人の敵に体当たりする（見た目はヴェックス）。 */
public class NecroWraith extends Vex {
    public NecroWraith(EntityType<? extends Vex> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new Charge());
        this.goalSelector.addGoal(2, new Hover());
        this.targetSelector.addGoal(1, new PetCommon.PickTargetGoal(this));
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {}

    @Override
    public void aiStep() {
        super.aiStep();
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

    /** 敵へまっすぐ飛んで体当たり（1秒に1回） */
    class Charge extends Goal {
        private int cd;

        Charge() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return t != null && t.isAlive();
        }

        @Override
        public void stop() {
            setIsCharging(false);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity t = getTarget();
            if (t == null) return;
            Vec3 c = t.getBoundingBox().getCenter();
            getMoveControl().setWantedPosition(c.x, c.y, c.z, 1.2);
            setIsCharging(true);
            if (cd > 0) cd--;
            if (cd <= 0 && getBoundingBox().inflate(0.4).intersects(t.getBoundingBox())) {
                doHurtTarget(t);
                cd = 20;
            }
        }
    }

    /** 敵がいないときは主人の頭の上あたりを漂う（遠すぎたらそばへ） */
    class Hover extends Goal {
        Hover() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() == null && PetCommon.owner(NecroWraith.this) != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ServerPlayer o = PetCommon.owner(NecroWraith.this);
            if (o == null) return;
            if (distanceToSqr(o) > 24 * 24) {
                moveTo(o.getX(), o.getY() + 2, o.getZ(), getYRot(), getXRot());
                return;
            }
            if (tickCount % 20 == 0 || distanceToSqr(o) > 16) {
                double a = (tickCount / 40.0) + getId();
                getMoveControl().setWantedPosition(o.getX() + Math.cos(a) * 2, o.getY() + 2.2, o.getZ() + Math.sin(a) * 2, 0.8);
            }
        }
    }
}
