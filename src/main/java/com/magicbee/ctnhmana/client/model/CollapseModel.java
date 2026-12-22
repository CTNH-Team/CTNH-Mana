package com.magicbee.ctnhmana.client.model;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import com.magicbee.ctnhmana.CTNHMana;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

/** 坍缩体的模型和坍缩眼。可编辑源文件见 art/collapse/collapse.bbmodel。 */
public final class CollapseModel {

    public static final ResourceLocation TEXTURE = CTNHMana.id("textures/entity/collapse.png");
    private final ModelPart body;
    private final ModelPart shell;
    private final ModelPart shards;
    private final ModelPart flare;
    private final ModelPart eye;
    private final ModelPart halo;
    private final ModelPart blue;
    private final ModelPart rose;

    public CollapseModel(ModelPart root) {
        body = root.getChild("body");
        shell = body.getChild("shell");
        shards = body.getChild("shards");
        flare = body.getChild("flare");
        eye = root.getChild("singularity");
        halo = root.getChild("halo");
        blue = root.getChild("blue_echo");
        rose = root.getChild("rose_echo");
    }

    private static float flash(float time, float peak, float duration) {
        float t = Mth.clamp(1 - Math.abs(time - peak) / duration, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** 两套动作独立计时，负数表示未播放。模型实例不保存任何单个生物的状态。 */
    public void render(PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                       float ageInTicks, float shot, float shift) {
        if (shift >= 7 && shift < 10) return;
        float blink = shot >= 0 || shift >= 0 ? 0 : flash(ageInTicks % 40, 5, 3);
        float impact = flash(shift, 12, 3);
        float collapse = flash(shift, 8, 6);
        float squeeze = flash(shift, 8, 4);
        float charge = shot < 0 || shot >= 9 ? 0 : Mth.clamp(shot / 8, 0, 1);
        float burst = Math.max(impact, Math.max(blink, flash(shot, 9, 1.5F)));
        float twist = (shift < 8 ? 1 : -1) * collapse;

        pose.pushPose();
        body.translateAndRotate(pose);
        pose.translate(0, 0, 0.12F * flash(shot, 10, 3));
        var solid = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        // 碎片和外壳反向旋入瞳孔，瞬移后向外弹开。
        renderOrbit(shell, pose, solid, light, overlay, 1 + 0.08F * impact - collapse, 65 * twist);
        renderOrbit(shards, pose, solid, light, overlay, 1 + 0.20F * impact - collapse, -135 * twist);

        // 星芒先压成一条水平光缝，中心眼最后消失。
        float size = Math.max(0.04F, 1 - 1.12F * squeeze);
        float focus = size * (1 - 0.42F * charge);
        pose.scale(focus, focus, size);
        pose.pushPose();
        pose.scale(1 + 0.32F * collapse, Math.max(0.03F, 1 - 1.6F * collapse), 1);
        flare.render(pose, solid, LightTexture.FULL_BRIGHT, overlay);
        pose.popPose();
        eye.render(pose, solid, LightTexture.FULL_BRIGHT, overlay);

        // 开火时只有重影和星芒收束，受击偏移才会带动整个外壳。
        var glow = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        float spread = 1 + 0.4F * burst;
        pose.pushPose();
        pose.scale(spread, spread, 1);
        halo.render(pose, glow, LightTexture.FULL_BRIGHT, overlay,
                1, 1, 1, 0.22F + 0.78F * burst);
        pose.popPose();
        float split = (0.38F + 0.85F * burst + 0.65F * impact) * (1 - collapse) * (1 - charge);
        float alpha = 0.36F + 0.64F * burst;
        renderEcho(blue, pose, glow, 1 - split, alpha);
        renderEcho(rose, pose, glow, 1 - split, alpha);
        pose.popPose();
    }

    private static void renderOrbit(ModelPart part, PoseStack pose, VertexConsumer solid, int light, int overlay,
                                    float size, float degrees) {
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
        pose.scale(size, size, size);
        part.render(pose, solid, light, overlay);
        pose.popPose();
    }

    private static void renderEcho(ModelPart layer, PoseStack pose, VertexConsumer glow, float pulse, float alpha) {
        pose.pushPose();
        pose.translate(-layer.x * pulse / 16F, -layer.y * pulse / 16F, 0);
        layer.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 1, 1, alpha);
        pose.popPose();
    }

    public static LayerDefinition createBodyLayer() {
        var mesh = new MeshDefinition();
        var body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0, 8, 0));
        var shell = body.addOrReplaceChild("shell", CubeListBuilder.create(), PartPose.ZERO);
        var shards = body.addOrReplaceChild("shards", CubeListBuilder.create(), PartPose.ZERO);

        shell.addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-5.5F, -5.5F, -4F, 11, 11, 8),
                PartPose.offsetAndRotation(0, 0, 1F, 0, 0, 0.785398F));
        mesh.getRoot().addOrReplaceChild("singularity", CubeListBuilder.create().texOffs(40, 0)
                .addBox(-4.5F, -4.5F, -2.5F, 9, 9, 5),
                PartPose.offsetAndRotation(0, 0, -3F, 0, 0, 0.785398F));
        shell.addOrReplaceChild("echo", CubeListBuilder.create().texOffs(70, 0)
                .addBox(-3.5F, -3.5F, -1F, 7, 7, 2),
                PartPose.offsetAndRotation(0, 0, 5F, 0, 0, 0.785398F));
        // 双面透明像素片，稍微前移以避免和核心表面重叠。
        body.addOrReplaceChild("flare", CubeListBuilder.create().texOffs(0, 30)
                .addBox(-18.5F, -16.5F, 0, 37, 33, 0),
                PartPose.offset(0, 0, -5.65F));
        shell.addOrReplaceChild("spindle", CubeListBuilder.create().texOffs(90, 0)
                .addBox(-1.5F, -7F, -1.5F, 3, 14, 3),
                PartPose.offset(0, 0, 1F));

        // 两侧碎块各自以中心为轴，保留独立旋转的空间。
        shell.addOrReplaceChild("upper_L", CubeListBuilder.create().texOffs(0, 19)
                .addBox(-4.5F, -2F, -3F, 9, 4, 6),
                PartPose.offsetAndRotation(7F, -3.1F, 0, 0, -0.226893F, 0.20944F));
        shell.addOrReplaceChild("lower_L", CubeListBuilder.create().texOffs(76, 25)
                .addBox(-4F, -1.5F, -2.5F, 8, 3, 5),
                PartPose.offsetAndRotation(7F, 3.1F, 0.4F, 0, 0.244346F, -0.226893F));
        shell.addOrReplaceChild("blade_L", CubeListBuilder.create().texOffs(76, 44)
                .addBox(-4.5F, -1F, -1.5F, 9, 2, 3),
                PartPose.offsetAndRotation(11F, 0, -1F, 0, -0.174533F, 0));
        shards.addOrReplaceChild("splinter_L", CubeListBuilder.create().texOffs(110, 0)
                .addBox(-1.5F, -1F, -1F, 3, 2, 2),
                PartPose.offsetAndRotation(14F, 3.5F, 1F, 0, 0.383972F, 0.418879F));
        shards.addOrReplaceChild("dust_L", CubeListBuilder.create().texOffs(110, 14)
                .addBox(-1F, -1F, -1F, 2, 2, 2),
                PartPose.offsetAndRotation(-11F, 7F, -1F, 0, -0.523599F, -0.453786F));
        shards.addOrReplaceChild("shard_L", CubeListBuilder.create().texOffs(110, 25)
                .addBox(-1F, -2F, -1.5F, 2, 4, 3),
                PartPose.offsetAndRotation(5F, 7.5F, 2F, -0.20944F, -0.20944F, 0.314159F));
        shell.addOrReplaceChild("upper_R", CubeListBuilder.create().texOffs(32, 19)
                .addBox(-4.5F, -2F, -3F, 9, 4, 6),
                PartPose.offsetAndRotation(-7F, -3.1F, 0, 0, 0.226893F, -0.20944F));
        shell.addOrReplaceChild("lower_R", CubeListBuilder.create().texOffs(76, 34)
                .addBox(-4F, -1.5F, -2.5F, 8, 3, 5),
                PartPose.offsetAndRotation(-7F, 3.1F, 0.4F, 0, -0.244346F, 0.226893F));
        shell.addOrReplaceChild("blade_R", CubeListBuilder.create().texOffs(76, 50)
                .addBox(-4.5F, -1F, -1.5F, 9, 2, 3),
                PartPose.offsetAndRotation(-11F, 0, -1F, 0, 0.174533F, 0));
        shards.addOrReplaceChild("splinter_R", CubeListBuilder.create().texOffs(110, 6)
                .addBox(-1.5F, -1F, -1F, 3, 2, 2),
                PartPose.offsetAndRotation(-14F, -3.5F, 1F, 0, -0.383972F, 0.418879F));
        shards.addOrReplaceChild("dust_R", CubeListBuilder.create().texOffs(110, 19)
                .addBox(-1F, -1F, -1F, 2, 2, 2),
                PartPose.offsetAndRotation(11F, -7F, -1F, 0, -0.523599F, 0.453786F));
        shards.addOrReplaceChild("shard_R", CubeListBuilder.create().texOffs(110, 33)
                .addBox(-1F, -2F, -1.5F, 2, 4, 3),
                PartPose.offsetAndRotation(-5F, -7.5F, 2F, -0.20944F, -0.20944F, 0.314159F));
        mesh.getRoot().addOrReplaceChild("halo", CubeListBuilder.create().texOffs(0, 64)
                .addBox(-12.5F, -12.5F, 0, 25, 25, 0),
                PartPose.offset(0, 0, -5.76F));
        mesh.getRoot().addOrReplaceChild("blue_echo", CubeListBuilder.create().texOffs(52, 64)
                .addBox(-6.5F, -6.5F, 0, 13, 13, 0),
                PartPose.offsetAndRotation(1.6F, -0.45F, -5.86F, 0, 0, 0.785398F));
        mesh.getRoot().addOrReplaceChild("rose_echo", CubeListBuilder.create().texOffs(80, 64)
                .addBox(-6.5F, -6.5F, 0, 13, 13, 0),
                PartPose.offsetAndRotation(-1.6F, 0.45F, -5.96F, 0, 0, 0.785398F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
