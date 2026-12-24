package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.entity.projectile.TerraWave;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

public class TerraWaveRenderer extends EntityRenderer<TerraWave> {

    private static final ResourceLocation WAVE = CTNHMana.id("textures/entity/terra_wave.png");
    private static final ResourceLocation BURST = CTNHMana.id("textures/entity/terra_burst.png");

    public TerraWaveRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(TerraWave wave, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light) {
        pose.pushPose();
        var buffer = buffers.getBuffer(RenderType.entityTranslucent(getTextureLocation(wave)));
        if (wave.isBurst()) {
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            int frame = Math.min(16, (int) ((wave.burstTicks() + partialTick) * 50 / 60));
            float u = frame % 5 / 5F;
            float v = frame / 5 / 4F;
            vertex(pose, buffer, -3, 3, 0, u, v, 255);
            vertex(pose, buffer, -3, -3, 0, u, v + 0.25F, 255);
            vertex(pose, buffer, 3, -3, 0, u + 0.2F, v + 0.25F, 255);
            vertex(pose, buffer, 3, 3, 0, u + 0.2F, v, 255);
            pose.popPose();
            return;
        }
        var motion = wave.getDeltaMovement();
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(motion.x, motion.z)));
        pose.mulPose(Axis.XP.rotation((float) -Math.atan2(motion.y, motion.horizontalDistance())));
        pose.mulPose(Axis.ZP.rotationDegrees(24));
        // 弧刃略向上倾斜，从施法者视角也能看到刃面和两道余辉。
        for (int i = 0; i < 3; i++) {
            float width = 1.65F - i * 0.14F;
            int alpha = i == 0 ? 255 : 105 / i;
            vertex(pose, buffer, -width, 0.36F, 0.58F, 1, 0, alpha);
            vertex(pose, buffer, width, 0.36F, 0.58F, 1, 1, alpha);
            vertex(pose, buffer, width, -0.36F, -0.58F, 0, 1, alpha);
            vertex(pose, buffer, -width, -0.36F, -0.58F, 0, 0, alpha);
            pose.translate(0, 0, -0.38);
        }
        pose.popPose();
    }

    private static void vertex(PoseStack pose, VertexConsumer buffer, float x, float y, float z,
                               float u, float v, int alpha) {
        buffer.vertex(pose.last().pose(), x, y, z)
                .color(255, 255, 255, alpha).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.last().normal(), 0, 0, 1).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(TerraWave wave) {
        return wave.isBurst() ? BURST : WAVE;
    }
}
