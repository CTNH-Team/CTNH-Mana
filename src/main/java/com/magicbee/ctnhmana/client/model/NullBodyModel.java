package com.magicbee.ctnhmana.client.model;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

import com.magicbee.ctnhmana.common.entity.NullBody;

public class NullBodyModel extends HierarchicalModel<NullBody> {

    private final ModelPart root;

    public NullBodyModel(ModelPart root) {
        this.root = root;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    // 与 art/null_body 中的六个实体部件共用比例，雪花由通用渲染层绘制。
    public static LayerDefinition createBodyLayer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8),
                PartPose.offset(0, -1, 0));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4, -1, -2, 8, 13, 4),
                PartPose.ZERO);
        for (int side : new int[] { -1, 1 }) {
            root.addOrReplaceChild("arm" + side, CubeListBuilder.create().texOffs(40, 16)
                    .addBox(-1.5F, 0, -2, 3, 16, 4), PartPose.offset(5.5F * side, -1, 0));
            root.addOrReplaceChild("leg" + side, CubeListBuilder.create().texOffs(0, 16)
                    .addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(2 * side, 12, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(NullBody body, float stride, float speed, float age, float yaw, float pitch) {
        root.getChild("head").zRot = 0.13F + (age % 32 < 2 ? 0.19F : 0);
        root.getChild("head").yRot = yaw * 0.0174533F;
        root.getChild("head").xRot = pitch * 0.0174533F;
        for (int side : new int[] { -1, 1 }) {
            root.getChild("arm" + side).zRot = side * (body.castEnd() > 0 ? 1.2F : 0.07F);
            root.getChild("leg" + side).xRot = side * 0.12F * (float) Math.sin(age * 0.15);
        }
    }
}
