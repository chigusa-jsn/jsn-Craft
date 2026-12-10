package com.chigusa.jsncraft.airship;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.entity.PartEntity;

/** 気球・帆の当たり判定（クリックできるようにするだけ。ぶつからない） */
public class BalloonPart extends PartEntity<Airship> {
    /** {下, 上, 幅}（ブロック）。[種類][段階-1]。潜水艦は無し */
    private static final double[][][] BOX = {
            {{1.1, 2.0, 1.6}, {1.6, 2.8, 2.2}, {2.1, 3.7, 2.8}},
            null,
            {{0.3, 1.2, 1.0}, {0.6, 3.1, 1.6}, {0.8, 4.1, 2.2}}};

    public BalloonPart(Airship parent) {
        super(parent);
        this.noPhysics = true;
    }

    /** 本体の位置に合わせて動かす（本体の tick から毎回呼ぶ） */
    public void follow() {
        Airship p = getParent();
        double[][] k = BOX[p.kind()];
        setPos(p.getX(), p.getY(), p.getZ());
        if (k == null) {
            setBoundingBox(new AABB(p.getX(), p.getY(), p.getZ(), p.getX(), p.getY(), p.getZ()));
            return;
        }
        double[] b = k[p.tier() - 1];
        double h = b[2] / 2;
        setBoundingBox(new AABB(p.getX() - h, p.getY() + b[0], p.getZ() - h, p.getX() + h, p.getY() + b[1], p.getZ() + h));
        xo = p.xo;
        yo = p.yo;
        zo = p.zo;
    }

    @Override
    public boolean isPickable() {
        return !getParent().isRemoved() && getParent().kind() != 1;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        return getParent().interactBalloon(player, hand);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !isInvulnerableTo(source) && getParent().hurt(source, amount);
    }

    @Override
    public boolean is(Entity e) {
        return this == e || getParent() == e;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public ItemStack getPickResult() {
        return getParent().getPickResult();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
