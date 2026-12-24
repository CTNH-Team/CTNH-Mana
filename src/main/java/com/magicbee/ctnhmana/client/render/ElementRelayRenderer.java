package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.blockentity.ElementRelayBlockEntity;
import com.magicbee.ctnhmana.common.item.rune.RuneElementType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import java.util.EnumMap;

/** 火花始终悬浮在活石座上，非空时用一枚环绕的小图标显示当前元素。 */
public class ElementRelayRenderer implements BlockEntityRenderer<ElementRelayBlockEntity> {

    private static final ResourceLocation SPARK = CTNHMana.id("textures/block/element_relay_spark.png");
    private final BlockEntityRendererProvider.Context context;
    private final EnumMap<RuneElementType, ResourceLocation> icons = new EnumMap<>(RuneElementType.class);

    public ElementRelayRenderer(BlockEntityRendererProvider.Context context) {
        this.context = context;
        for (var type : RuneElementType.values()) {
            icons.put(type, CTNHMana.id("textures/gui/element/" + type.getSerializedName() + ".png"));
        }
    }

    @Override
    public void render(ElementRelayBlockEntity relay, float partial, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (relay.getLevel() == null) return;
        double time = (relay.getLevel().getGameTime() % 240 + partial) * Math.PI / 120;
        double pulse = Math.sin(time * 4);
        pose.pushPose();
        pose.translate(0.5, 1.12 + 0.035 * Math.sin(time * 3), 0.5);
        pose.mulPose(context.getEntityRenderer().cameraOrientation());
        draw(pose, buffers.getBuffer(RenderType.entityTranslucent(SPARK)),
                (float) (0.53 + 0.04 * pulse), (int) (215 + 35 * pulse));
        if (relay.element() != null) {
            pose.translate(0.26 * Math.cos(time * 2), 0.22 * Math.sin(time * 2), 0.01);
            draw(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(icons.get(relay.element()))), 0.19F, 255);
        }
        pose.popPose();
    }

    private static void draw(PoseStack pose, VertexConsumer out, float size, int alpha) {
        point(pose, out, 0, 1, size, alpha);
        point(pose, out, 1, 1, size, alpha);
        point(pose, out, 1, 0, size, alpha);
        point(pose, out, 0, 0, size, alpha);
    }

    private static void point(PoseStack pose, VertexConsumer out, int u, int v, float size, int alpha) {
        out.vertex(pose.last().pose(), (u - 0.5F) * size, (0.5F - v) * size, 0)
                .color(255, 255, 255, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 0, 1).endVertex();
    }
}
