package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.model.data.ModelData;

import com.magicbee.ctnhmana.common.entity.WorldTreeHeart;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public final class WorldTreeHeartRenderer extends EntityRenderer<WorldTreeHeart> {

    private final BlockRenderDispatcher blocks;

    public WorldTreeHeartRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(WorldTreeHeart heart, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        // 用世界时间保持重新进入视距时的相位，旋转轴穿过原方块模型中心。
        float time = heart.level().getGameTime() % 480 + partialTick;
        pose.pushPose();
        pose.translate(0, heart.getBbHeight() / 2 + 0.12 * Math.sin(time * Math.PI / 40), 0);
        pose.mulPose(Axis.YP.rotationDegrees(time * 1.5F));
        pose.mulPose(Axis.ZP.rotationDegrees(12));
        pose.scale(1.75F, 1.75F, 1.75F);
        pose.translate(-0.5, -0.5, -0.5);
        blocks.renderSingleBlock(CMBlocks.WORLD_TREE_HEART.get().defaultBlockState(), pose, buffers,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
        pose.popPose();
        super.render(heart, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(WorldTreeHeart heart) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
