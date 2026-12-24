package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.blockentity.RuneStandBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

public class RuneStandRenderer implements BlockEntityRenderer<RuneStandBlockEntity> {

    private static final ResourceLocation FILL = CTNHMana.id("textures/block/rune_stand_fill.png");

    public RuneStandRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(RuneStandBlockEntity stand, float partial, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        var stack = stand.rune();
        var level = stand.getLevel();
        if (level == null || stack.isEmpty()) return;

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        // 四个刻度窗共用同一张贴图，从底部向上显露，少量符文也能看到亮边。
        var out = buffers.getBuffer(RenderType.entityCutout(FILL));
        float fill = Math.max(1 / 16F, (float) stack.getCount() / RuneStandBlockEntity.CAPACITY);
        float top = (3 + 8 * fill) / 16;
        for (int i = 0; i < 4; i++) {
            point(pose, out, -0.125F, 3 / 16F, 0, 1);
            point(pose, out, 0.125F, 3 / 16F, 1, 1);
            point(pose, out, 0.125F, top, 1, 1 - fill);
            point(pose, out, -0.125F, top, 0, 1 - fill);
            pose.mulPose(Axis.YP.rotationDegrees(90));
        }

        float time = level.getGameTime() % 3600 + partial;
        pose.translate(0, 1.25 + Math.sin(time * Math.PI / 40) * 0.045, 0);
        pose.mulPose(Axis.YP.rotationDegrees(time * 2));
        pose.scale(0.56F, 0.56F, 0.56F);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED,
                LightTexture.FULL_BRIGHT, overlay, pose, buffers, level, 0);
        pose.popPose();
    }

    private static void point(PoseStack pose, VertexConsumer out, float x, float y, float u, float v) {
        out.vertex(pose.last().pose(), x, y, 5.02F / 16).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.last().normal(), 0, 0, 1).endVertex();
    }
}
