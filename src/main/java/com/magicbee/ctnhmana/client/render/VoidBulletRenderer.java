package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import com.magicbee.ctnhmana.client.model.CollapseModel;
import com.magicbee.ctnhmana.common.entity.projectile.VoidBullet;
import com.magicbee.ctnhmana.registry.CMModelLayers;
import com.mojang.blaze3d.vertex.PoseStack;

public class VoidBulletRenderer extends EntityRenderer<VoidBullet> {

    private final ModelPart eye;
    private final ModelPart blue;
    private final ModelPart rose;

    public VoidBulletRenderer(EntityRendererProvider.Context context) {
        super(context);
        var root = context.bakeLayer(CMModelLayers.COLLAPSE.LAYER_LOCATION);
        eye = root.getChild("singularity");
        blue = root.getChild("blue_echo");
        rose = root.getChild("rose_echo");
    }

    @Override
    public void render(VoidBullet bullet, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light) {
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.scale(0.38F, -0.38F, -0.38F);
        var glow = buffers.getBuffer(RenderType.entityTranslucent(CollapseModel.TEXTURE));
        eye.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        blue.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        rose.render(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(VoidBullet bullet) {
        return CollapseModel.TEXTURE;
    }
}
