package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;

import com.magicbee.ctnhmana.client.model.CollapseModel;
import com.magicbee.ctnhmana.common.entity.Collapse;
import com.magicbee.ctnhmana.registry.CMModelLayers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public class CollapseRenderer extends EntityRenderer<Collapse> {

    private final CollapseModel model;

    public CollapseRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new CollapseModel(context.bakeLayer(CMModelLayers.COLLAPSE.LAYER_LOCATION));
    }

    @Override
    public void render(Collapse entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light) {
        if (entity.isInvisible()) return;
        pose.pushPose();
        pose.translate(0, entity.getBbHeight() / 2, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-entity.getViewXRot(partialTick)));
        pose.scale(-1, -1, 1);
        pose.translate(0, -0.5, 0);
        float elapsed = entity.actionAge(partialTick);
        model.render(pose, buffers, light, LivingEntityRenderer.getOverlayCoords(entity, 0),
                entity.tickCount + partialTick,
                entity.action() > 0 ? elapsed : -1, entity.action() < 0 ? elapsed : -1);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Collapse entity) {
        return CollapseModel.TEXTURE;
    }
}
