package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

import com.magicbee.ctnhmana.common.kinetics.ArcaneCogwheelBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

public class ArcaneCogwheelRenderer extends KineticBlockEntityRenderer<ArcaneCogwheelBlockEntity> {

    public ArcaneCogwheelRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(ArcaneCogwheelBlockEntity be, float pt, PoseStack pose, MultiBufferSource buffers,
                              int light, int overlay) {
        renderRotatingBuffer(be, getRotatedModel(be, be.getBlockState()), pose,
                buffers.getBuffer(RenderType.solid()), light);
    }
}
