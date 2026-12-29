package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.blockentity.InstrumentCrystalBlockEntity;
import com.magicbee.ctnhmana.common.blocks.InstrumentCrystalBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import vazkii.botania.client.model.BotaniaModelLayers;
import vazkii.botania.client.model.ManaPylonModel;

public class InstrumentCrystalRenderer implements BlockEntityRenderer<InstrumentCrystalBlockEntity> {

    private static final ResourceLocation TEXTURE = CTNHMana.id("textures/model/instrument_crystal.png");
    private final ManaPylonModel model;
    private final ModelPart[] shards;

    public InstrumentCrystalRenderer(BlockEntityRendererProvider.Context context) {
        var root = context.bakeLayer(BotaniaModelLayers.PYLON_MANA);
        model = new ManaPylonModel(root);
        shards = new ModelPart[] { root.getChild("shardlf"), root.getChild("shardrf"),
                root.getChild("shardlb"), root.getChild("shardrb") };
    }

    @Override
    public void render(InstrumentCrystalBlockEntity crystal, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        if (crystal.getLevel() == null) return;
        float time = crystal.getLevel().getGameTime() + partialTick + (crystal.getBlockPos().hashCode() & 255);
        float power = crystal.getBlockState().getValue(InstrumentCrystalBlock.LIGHT) / 15f;
        var surface = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        pose.pushPose();
        pose.translate(0.5, 1.5, 0.5);
        pose.scale(1, -1, -1);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(time * 1.5f));
        model.renderRing(pose, surface, light, overlay);
        pose.popPose();

        pose.translate(0, Mth.sin(time / 20f) / 17.5f, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-time));
        model.renderCrystal(pose, surface, light, overlay);
        // 仅晶体叠加自发光，白天仍能分辨光环强弱。围板保留环境明暗。
        if (power > 0) {
            float scale = 1 + 0.055f * power;
            pose.translate(0, 1 - scale, 0);
            pose.scale(scale, scale, scale);
            var glow = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
            float alpha = power * (0.52f + 0.06f * Mth.sin(time / 10f));
            for (var shard : shards) {
                shard.render(pose, glow, LightTexture.FULL_BRIGHT, overlay, 1, 1, 1, alpha);
            }
        }
        pose.popPose();
    }
}
