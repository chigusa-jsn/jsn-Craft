package com.chigusa.jsncraft.client;

import com.chigusa.jsncraft.rare.RareCreeper;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** ぷっくりクリーパー：大きい頭・細めの体・短い足4本。背中の袋とサンタの帽子は出し分け */
public class RareCreeperModel extends HierarchicalModel<RareCreeper> {
    private final ModelPart root, head, legFL, legFR, legBL, legBR;
    public final ModelPart bag, hat;

    public RareCreeperModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.legFL = root.getChild("leg_fl");
        this.legFR = root.getChild("leg_fr");
        this.legBL = root.getChild("leg_bl");
        this.legBR = root.getChild("leg_br");
        this.bag = root.getChild("bag");
        this.hat = head.getChild("hat");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        PartDefinition head = r.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-6F, -10F, -6F, 12F, 10F, 12F), PartPose.offset(0F, 14F, 0F));
        r.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 22).addBox(-4F, 0F, -4F, 8F, 7F, 8F), PartPose.offset(0F, 14F, 0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(32, 22).addBox(-1.5F, 0F, -1.5F, 3F, 3F, 3F);
        r.addOrReplaceChild("leg_fl", leg, PartPose.offset(2.5F, 21F, -2.5F));
        r.addOrReplaceChild("leg_fr", leg, PartPose.offset(-2.5F, 21F, -2.5F));
        r.addOrReplaceChild("leg_bl", leg, PartPose.offset(2.5F, 21F, 2.5F));
        r.addOrReplaceChild("leg_br", leg, PartPose.offset(-2.5F, 21F, 2.5F));
        r.addOrReplaceChild("bag", CubeListBuilder.create().texOffs(48, 0).addBox(-4F, -6F, 0F, 8F, 10F, 4F)
                .texOffs(72, 0).addBox(-1.5F, -8F, 1F, 3F, 2F, 2F), PartPose.offset(0F, 14F, 4F));
        PartDefinition hat = head.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-6.5F, -11F, -6.5F, 13F, 2F, 13F)
                .texOffs(52, 40).addBox(-4F, -14F, -4F, 8F, 3F, 8F)
                .texOffs(84, 40).addBox(-2F, -16F, -1F, 4F, 2F, 4F)
                .texOffs(100, 40).addBox(-1F, -18F, 1F, 2F, 2F, 2F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(RareCreeper e, float limbSwing, float limbAmount, float age, float yaw, float pitch) {
        head.yRot = yaw * Mth.DEG_TO_RAD;
        head.xRot = pitch * Mth.DEG_TO_RAD * 0.5F;
        float a = Mth.cos(limbSwing * 0.8F) * 1.6F * limbAmount;
        legFL.xRot = a;
        legBR.xRot = a;
        legFR.xRot = -a;
        legBL.xRot = -a;
        // 走るとき、袋がゆれる
        bag.xRot = 0.1F + Mth.cos(limbSwing * 0.8F) * 0.12F * limbAmount;
    }
}
