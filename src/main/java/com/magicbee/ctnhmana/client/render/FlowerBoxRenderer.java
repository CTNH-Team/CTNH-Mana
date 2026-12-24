package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.blockentity.FlowerBoxBlockEntity;
import com.magicbee.ctnhmana.common.flowerbox.FlowerElements;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

public class FlowerBoxRenderer implements BlockEntityRenderer<FlowerBoxBlockEntity> {

    private static final ResourceLocation FILL = CTNHMana.id("textures/block/flower_box_fill.png");

    public FlowerBoxRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(FlowerBoxBlockEntity box, float partial, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        // 用原花的方块模型显示植株，客户端无需构造花实体或重复运行产魔逻辑。
        if (!box.recovering() && box.flower().getItem() instanceof BlockItem flower) {
            pose.pushPose();
            pose.translate(0, 2 / 16F, 0);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(flower.getBlock().defaultBlockState(),
                    pose, buffers, light, overlay);
            pose.popPose();
        }
        if (box.element() == null) return;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        int color = FlowerElements.color(box.element());
        float fill = Math.min(1F, (float) box.stored() / FlowerBoxBlockEntity.CAPACITY);
        var out = buffers.getBuffer(RenderType.entityCutout(FILL));
        for (int side = 0; side < 4; side++) {
            // 上沿显示所选属性，即使尚未生产也可辨认。下窗从底部开始填充。
            strip(pose, out, color, 1, 7, 1);
            if (fill > 0) strip(pose, out, color, 3, 2, Math.max(0.5F, 4 * fill));
            pose.mulPose(Axis.YP.rotationDegrees(90));
        }
        pose.popPose();
    }

    private static void strip(PoseStack pose, VertexConsumer out, int color, float half, float y, float height) {
        point(pose, out, color, -half, y, 0, 0.25F);
        point(pose, out, color, half, y, half / 8, 0.25F);
        point(pose, out, color, half, y + height, half / 8, (4 - height) / 16);
        point(pose, out, color, -half, y + height, 0, (4 - height) / 16);
    }

    private static void point(PoseStack pose, VertexConsumer out, int color, float x, float y, float u, float v) {
        out.vertex(pose.last().pose(), x / 16, y / 16, 7.01F / 16)
                .color(color >> 16, color >> 8 & 255, color & 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.last().normal(), 0, 0, 1).endVertex();
    }
}
