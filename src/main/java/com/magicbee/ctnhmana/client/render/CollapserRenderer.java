package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.client.model.CollapserModel;
import com.magicbee.ctnhmana.common.entity.Collapser;
import com.magicbee.ctnhmana.registry.CMModelLayers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public class CollapserRenderer extends EntityRenderer<Collapser> {

    private final CollapserModel model;

    public CollapserRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new CollapserModel(context.bakeLayer(CMModelLayers.COLLAPSER.LAYER_LOCATION));
        shadowRadius = 0.45F;
    }

    private static void orient(PoseStack pose, float yaw, float lean) {
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.translate(0, 1 + lean * 0.08F, 0);
        pose.scale(-1, -1, 1);
        pose.mulPose(Axis.XP.rotationDegrees(25 * lean));
    }

    @Override
    public void render(Collapser mob, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (mob.isInvisible()) return;
        Vec3 current = mob.getPosition(partial);
        for (var echo : mob.echoes()) {
            float fade = 1 - (mob.tickCount + partial - echo.tick()) / 6;
            if (fade <= 0) continue;
            Vec3 offset = echo.position().subtract(current);
            pose.pushPose();
            pose.translate(offset.x, offset.y, offset.z);
            orient(pose, echo.yaw(), 1);
            model.animate(0, 0, 0, 0, 1);
            model.draw(pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 0.55F, fade * 0.5F);
            pose.popPose();
        }

        float age = mob.dashAge(partial);
        float end = Collapser.WINDUP - 1 + Mth.ceil(mob.dashLength() / Collapser.SPEED);
        float lean = Mth.clamp(Math.min((age - 3) / 2, (end + 3 - age) / 3), 0, 1);
        float flash = Mth.clamp(Math.min(age - 3, 1 - (age - 4) / (end - 2)), 0, 1);
        float blink = Math.max(0, 1 - Math.abs((mob.tickCount + partial) % 40 - 5) / 3);
        float bodyYaw = age >= 0 ? mob.dashYaw() : Mth.rotLerp(partial, mob.yBodyRotO, mob.yBodyRot);
        float headYaw = Mth.rotLerp(partial, mob.yHeadRotO, mob.yHeadRot);
        float stride = Mth.cos(mob.walkAnimation.position(partial) * 0.6662F) * mob.walkAnimation.speed(partial);
        pose.pushPose();
        orient(pose, bodyYaw, lean);
        model.animate(stride, Mth.sin(mob.getAttackAnim(partial) * Mth.PI),
                (float) Math.toRadians(mob.getViewXRot(partial)),
                age >= 0 ? 0 : (float) Math.toRadians(Mth.wrapDegrees(headYaw - bodyYaw)), lean);
        model.draw(pose, buffers, light, LivingEntityRenderer.getOverlayCoords(mob, 0), age >= 0 ? flash : blink, flash,
                1);
        pose.popPose();
        super.render(mob, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Collapser entity) {
        return CollapserModel.TEXTURE;
    }
}
