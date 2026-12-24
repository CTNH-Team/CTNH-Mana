package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.entity.projectile.WitherAconiteProjectile;
import com.mojang.blaze3d.vertex.PoseStack;

/**
 * 凋灵兔葵投掷物渲染器：复用落地陷阱的透明贴图，始终朝向相机。
 */
public class WitherAconiteProjectileRenderer extends EntityRenderer<WitherAconiteProjectile> {

    private static final ResourceLocation TEXTURE = CTNHMana.id("textures/block/wither_aconite_trap.png");

    public WitherAconiteProjectileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(WitherAconiteProjectile entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int light) {
        poseStack.pushPose();
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        var pose = poseStack.last();
        var vertices = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        // 以实体中心为原点绘制一张双面花片。
        for (int i = 0; i < 4; i++) {
            int u = i == 1 || i == 2 ? 1 : 0;
            int v = i < 2 ? 1 : 0;
            vertices.vertex(pose.pose(), (u - 0.5F) * 0.6F, (0.5F - v) * 0.6F, 0)
                    .color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light).normal(pose.normal(), 0, 0, 1).endVertex();
        }
        poseStack.popPose();
        super.render(entity, yaw, partialTick, poseStack, buffer, light);
    }

    @Override
    public ResourceLocation getTextureLocation(WitherAconiteProjectile entity) {
        return TEXTURE;
    }
}
