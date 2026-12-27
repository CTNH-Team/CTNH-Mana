package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.client.model.CressonModel;
import com.magicbee.ctnhmana.common.entity.Cresson;
import com.magicbee.ctnhmana.common.entity.Kingdom;
import com.magicbee.ctnhmana.common.entity.projectile.CressonMissile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

public class CressonRenderer extends EntityRenderer<Cresson> {

    private static final ResourceLocation MIST = CTNHMana.id("textures/entity/passive_mist.png");
    private final CressonModel model = new CressonModel();

    public CressonRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(Cresson boss, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (boss.isInvisible()) return;
        float age = boss.tickCount + partial;
        if (boss.isAlive()) mist(pose, buffers, age, Kingdom.RADIUS + 0.5F);
        float shift = boss.shiftAge(partial);
        if (shift >= 7 && shift < 10) return;
        pose.pushPose();
        pose.translate(0, boss.getBbHeight() / 2, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - boss.getViewYRot(partial)));
        pose.mulPose(Axis.XP.rotationDegrees(-boss.getViewXRot(partial)));
        // 与坍缩体相同的收缩、消失和反向回弹节奏。国度独立于本体缩放。
        float collapse = pulse(shift, 8, 6);
        float rebound = pulse(shift, 12, 3);
        float size = boss.getBbHeight() / 3.4F * (1 - collapse + 0.16F * rebound);
        pose.mulPose(Axis.ZP.rotationDegrees((shift < 8 ? 65 : -65) * collapse));
        pose.scale(size, size * (1 - 0.8F * collapse), size);
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(CressonModel.TEXTURE)),
                LivingEntityRenderer.getOverlayCoords(boss, 0), age, boss.flashAge(partial), false);
        pose.popPose();
        super.render(boss, yaw, partial, pose, buffers, light);
    }

    private static float pulse(float time, float peak, float duration) {
        float t = Mth.clamp(1 - Math.abs(time - peak) / duration, 0, 1);
        return t * t * (3 - 2 * t);
    }

    @Override
    public ResourceLocation getTextureLocation(Cresson entity) {
        return CressonModel.TEXTURE;
    }

    // 国度始终平行于地面，不跟随眼睛的俯仰。两层星云取独立贴图的上下半幅。
    private static void mist(PoseStack pose, MultiBufferSource buffers, float age, float radius) {
        var out = buffers.getBuffer(RenderType.entityTranslucent(MIST));
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            float phase = age * 0.062832F + i;
            pose.translate(0, 0.07 + 0.10 * i + Math.sin(phase) * 0.045, 0);
            pose.mulPose(Axis.YP.rotationDegrees((i == 0 ? 10 : -15) * (float) Math.sin(phase)));
            float r = radius * (1.03F + 0.035F * (float) Math.cos(phase));
            float v = i * 0.5F;
            point(pose, out, -r, -r, 0, v);
            point(pose, out, -r, r, 0, v + 0.5F);
            point(pose, out, r, r, 1, v + 0.5F);
            point(pose, out, r, -r, 1, v);
            pose.popPose();
        }
    }

    private static void point(PoseStack pose, VertexConsumer out, float x, float z, float u, float v) {
        out.vertex(pose.last().pose(), x, 0, z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.last().normal(), 0, 1, 0).endVertex();
    }

    public static class Field extends EntityRenderer<Kingdom> {

        public Field(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(Kingdom field, float yaw, float partial, PoseStack pose, MultiBufferSource buffers,
                           int light) {
            mist(pose, buffers, field.tickCount + partial, field.radius() + 0.5F);
        }

        @Override
        public ResourceLocation getTextureLocation(Kingdom entity) {
            return MIST;
        }
    }

    public static class Missile extends EntityRenderer<CressonMissile> {

        private final CressonModel model = new CressonModel();

        public Missile(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(CressonMissile missile, float yaw, float partial, PoseStack pose, MultiBufferSource buffers,
                           int light) {
            Vec3 v = missile.getDeltaMovement();
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(-v.x, -v.z)));
            pose.mulPose(Axis.XP.rotation((float) Math.atan2(v.y, v.horizontalDistance())));
            pose.mulPose(Axis.ZP.rotationDegrees((missile.tickCount + partial) * 16));
            model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(CressonModel.TEXTURE)),
                    OverlayTexture.NO_OVERLAY, 0, -1, true);
            pose.popPose();
        }

        @Override
        public ResourceLocation getTextureLocation(CressonMissile entity) {
            return CressonModel.TEXTURE;
        }
    }
}
