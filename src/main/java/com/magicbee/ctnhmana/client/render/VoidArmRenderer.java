package com.magicbee.ctnhmana.client.render;

import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

import com.magicbee.ctnhmana.CTNHMana;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;

import java.util.Map;

public class VoidArmRenderer extends ArmRenderer {

    private static final PartialModel COG = part("cog");
    private static final Map<PartialModel, PartialModel> PARTS = Map.of(
            AllPartialModels.ARM_BASE, part("base"),
            AllPartialModels.ARM_LOWER_BODY, part("lower_body"),
            AllPartialModels.ARM_UPPER_BODY, part("upper_body"),
            AllPartialModels.ARM_CLAW_BASE, part("claw"),
            AllPartialModels.ARM_CLAW_BASE_GOGGLES, part("claw_goggles"),
            AllPartialModels.ARM_CLAW_GRIP_UPPER, part("upper_grip"),
            AllPartialModels.ARM_CLAW_GRIP_LOWER, part("lower_grip"));

    public VoidArmRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    private static PartialModel part(String name) {
        return PartialModel.of(CTNHMana.id("block/void_mechanical_arm/" + name));
    }

    /** 在模型烘焙前加载所有分件。 */
    public static void initModels() {}

    public static PartialModel replacePart(PartialModel original) {
        return PARTS.getOrDefault(original, original);
    }

    @Override
    protected SuperByteBuffer getRotatedModel(ArmBlockEntity be, BlockState state) {
        return CachedBuffers.partial(COG, state);
    }

    @Override
    protected void renderSafe(ArmBlockEntity be, float pt, PoseStack pose, MultiBufferSource buffers,
                              int light, int overlay) {
        // 本方块未注册 Flywheel 实例，父类跳过齿轮时由这里补画。
        if (VisualizationManager.supportsVisualization(be.getLevel())) {
            renderRotatingBuffer(be, getRotatedModel(be, be.getBlockState()), pose,
                    buffers.getBuffer(RenderType.solid()), light);
        }
        super.renderSafe(be, pt, pose, buffers, light, overlay);
    }
}
