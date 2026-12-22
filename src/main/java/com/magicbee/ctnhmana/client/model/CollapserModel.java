package com.magicbee.ctnhmana.client.model;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import com.magicbee.ctnhmana.CTNHMana;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/** 对应 art/collapser/collapser_motion.bbmodel，手臂和腿部跟随突刺姿态。 */
public final class CollapserModel {

    public static final ResourceLocation TEXTURE = CTNHMana.id("textures/entity/collapser.png");
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart eye;

    public CollapserModel(ModelPart root) {
        body = root.getChild("body");
        head = body.getChild("head");
        eye = root.getChild("eye");
    }

    public void animate(float stride, float swing, float pitch, float yaw, float lunge) {
        head.xRot = pitch * (1 - lunge) - lunge * 0.24F;
        head.yRot = yaw * (1 - lunge);
        body.getChild("right_arm").xRot = Mth.lerp(lunge, -1.4F - swing + stride * 0.15F, -0.38F);
        body.getChild("left_arm").xRot = Mth.lerp(lunge, -1.4F - swing - stride * 0.15F, 0.31F);
        body.getChild("right_leg").xRot = Mth.lerp(lunge, stride, 0.56F);
        body.getChild("left_leg").xRot = Mth.lerp(lunge, -stride, -0.63F);
    }

    public void draw(PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                     float pulse, float flash, float alpha) {
        boolean ghost = alpha < 1;
        VertexConsumer solid = buffers.getBuffer(ghost ? RenderType.entityTranslucent(TEXTURE) :
                RenderType.entityCutoutNoCull(TEXTURE));
        body.render(pose, solid, light, overlay, ghost ? 0.63F : 1, ghost ? 0.71F : 1, 1, alpha);
        pose.pushPose();
        head.translateAndRotate(pose);
        var glow = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        var aura = eye.getChild("aura");
        aura.xScale = aura.yScale = 1 + pulse * 0.6F;
        eye.getChild("cyan").x = 0.66F + 0.46F * pulse;
        eye.getChild("rose").x = -0.66F - 0.46F * pulse;
        var star = eye.getChild("flash");
        star.visible = flash > 0;
        star.xScale = star.yScale = Math.max(0.01F, flash);
        eye.render(pose, glow, LightTexture.FULL_BRIGHT, overlay, 1, 1, 1, alpha);
        pose.popPose();
    }

    public static LayerDefinition createBodyLayer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        var head = body.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0, -8, 0));
        var eye = root.addOrReplaceChild("eye", CubeListBuilder.create(), PartPose.ZERO);
        body.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16)
                .addBox(-4F, 0, -2F, 8, 12, 4),
                PartPose.offset(0, -8F, 0));
        body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(40, 16)
                .addBox(-2F, -2F, -2F, 4, 12, 4),
                PartPose.offset(6F, -6F, 0));
        body.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-2F, 0, -2F, 4, 12, 4),
                PartPose.offset(2F, 4F, 0));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 32)
                .addBox(-2F, -2F, -2F, 4, 12, 4),
                PartPose.offset(-6F, -6F, 0));
        body.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-2F, 0, -2F, 4, 12, 4),
                PartPose.offset(-2F, 4F, 0));
        head.addOrReplaceChild("veil", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-3.5F, -4F, -3.5F, 7, 8, 7),
                PartPose.offset(0, -4F, 0));
        head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(30, 0)
                .addBox(-3F, -1F, -3F, 6, 2, 6),
                PartPose.offset(0, -8.4F, 0));
        head.addOrReplaceChild("brow", CubeListBuilder.create().texOffs(56, 0)
                .addBox(-2.5F, -2F, -1F, 5, 4, 2),
                PartPose.offsetAndRotation(0, -7F, -3.28F, -0.279253F, 0, 0));
        head.addOrReplaceChild("r_hood", CubeListBuilder.create().texOffs(56, 7)
                .addBox(-1.5F, -3.5F, -4F, 3, 7, 8),
                PartPose.offsetAndRotation(3.6F, -5.45F, 0, 0, 0, -0.331613F));
        head.addOrReplaceChild("r_cheek", CubeListBuilder.create().texOffs(56, 23)
                .addBox(-1F, -2F, -3.5F, 2, 4, 7),
                PartPose.offsetAndRotation(3.25F, -1.65F, 0.1F, 0, 0, -0.15708F));
        head.addOrReplaceChild("r_pin", CubeListBuilder.create().texOffs(72, 0)
                .addBox(-1.5F, -1.5F, -1F, 3, 3, 2),
                PartPose.offsetAndRotation(3.6F, -7.95F, 0.15F, 0, 0, -0.785398F));
        head.addOrReplaceChild("r_trim", CubeListBuilder.create().texOffs(104, 0)
                .addBox(-1F, -3F, -0.5F, 2, 6, 1),
                PartPose.offsetAndRotation(3.31F, -5.52F, -3.85F, 0, 0, -0.331613F));
        head.addOrReplaceChild("l_hood", CubeListBuilder.create().texOffs(79, 7)
                .addBox(-1.5F, -3.5F, -4F, 3, 7, 8),
                PartPose.offsetAndRotation(-3.6F, -5.45F, 0, 0, 0, 0.331613F));
        head.addOrReplaceChild("l_cheek", CubeListBuilder.create().texOffs(75, 23)
                .addBox(-1F, -2F, -3.5F, 2, 4, 7),
                PartPose.offsetAndRotation(-3.25F, -1.65F, 0.1F, 0, 0, 0.15708F));
        head.addOrReplaceChild("l_pin", CubeListBuilder.create().texOffs(83, 0)
                .addBox(-1.5F, -1.5F, -1F, 3, 3, 2),
                PartPose.offsetAndRotation(-3.6F, -7.95F, 0.15F, 0, 0, 0.785398F));
        head.addOrReplaceChild("l_trim", CubeListBuilder.create().texOffs(111, 0)
                .addBox(-1F, -3F, -0.5F, 2, 6, 1),
                PartPose.offsetAndRotation(-3.31F, -5.52F, -3.85F, 0, 0, 0.331613F));
        head.addOrReplaceChild("ruff", CubeListBuilder.create().texOffs(56, 35)
                .addBox(-4.5F, -1F, -3F, 9, 2, 6),
                PartPose.offset(0, 0, 0.1F));
        head.addOrReplaceChild("tuft", CubeListBuilder.create().texOffs(88, 36)
                .addBox(-2.5F, -1F, -1F, 5, 2, 2),
                PartPose.offsetAndRotation(3.1F, -0.85F, -3.7F, 0, 0, -0.261799F));
        head.addOrReplaceChild("tuft_tip", CubeListBuilder.create().texOffs(104, 36)
                .addBox(-1.5F, -1F, -1F, 3, 2, 2),
                PartPose.offsetAndRotation(5.1F, -0.75F, -3.65F, 0, 0, 0.558505F));
        head.addOrReplaceChild("ruff_feather", CubeListBuilder.create().texOffs(104, 40)
                .addBox(-2F, -0.5F, -1F, 4, 1, 2),
                PartPose.offsetAndRotation(4.8F, -1.55F, -3.55F, 0, 0, -0.244346F));
        eye.addOrReplaceChild("singularity", CubeListBuilder.create().texOffs(93, 0)
                .addBox(-1.5F, -1.5F, -1F, 3, 3, 2),
                PartPose.offsetAndRotation(0, -3.5F, -4.1F, 0, 0, 0.785398F));
        eye.addOrReplaceChild("starlight", CubeListBuilder.create().texOffs(56, 46)
                .addBox(-7.5F, -4.5F, 0, 15, 9, 0),
                PartPose.offset(0, -3.5F, -5.16F));
        eye.addOrReplaceChild("aura", CubeListBuilder.create().texOffs(16, 35)
                .addBox(-5.5F, -5.5F, 0, 11, 11, 0),
                PartPose.offset(0, -3.5F, -5.25F));
        eye.addOrReplaceChild("cyan", CubeListBuilder.create().texOffs(28, 48)
                .addBox(-2.5F, -2.5F, 0, 5, 5, 0),
                PartPose.offsetAndRotation(0.66F, -3.66F, -5.305F, 0, 0, 0.785398F));
        eye.addOrReplaceChild("rose", CubeListBuilder.create().texOffs(28, 54)
                .addBox(-2.5F, -2.5F, 0, 5, 5, 0),
                PartPose.offsetAndRotation(-0.66F, -3.34F, -5.36F, 0, 0, 0.785398F));
        eye.addOrReplaceChild("flash", CubeListBuilder.create().texOffs(0, 49)
                .addBox(-6.5F, -6.5F, 0, 13, 13, 0),
                PartPose.offset(0, -3.5F, -5.415F));
        return LayerDefinition.create(mesh, 128, 64);
    }
}
