package com.magicbee.ctnhmana.client.render;

import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.kinetics.SeerHandBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;

import static com.simibubi.create.content.kinetics.base.DirectionalKineticBlock.FACING;

public class SeerHandRenderer extends DeployerRenderer {

    private static final PartialModel POLE = part("pole");
    private static final PartialModel POINT = part("point");
    private static final PartialModel HOLD = part("hold");
    private static final PartialModel FIST = part("fist");
    private static final PartialModel EYE = part("eye");
    private static final PartialModel CLOSED = part("closed");
    private static final PartialModel FULL = part("full");

    public SeerHandRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    private static PartialModel part(String name) {
        return PartialModel.of(CTNHMana.id("block/seer_hand/" + name));
    }

    public static void initModels() {}

    @Override
    protected Vec3 getHandOffset(DeployerBlockEntity be, float pt, BlockState state) {
        var movement = super.getHandOffset(be, pt, state);
        // 推杆沿轴伸缩，手掌与持有物一起跨越空间，避免把杆体斜拉穿过外壳。
        if (movement.lengthSqr() > 0.0625 && be instanceof SeerHandBlockEntity hand) {
            return movement.add(Vec3.atLowerCornerOf(hand.offset()));
        }
        return movement;
    }

    @Override
    protected void renderSafe(DeployerBlockEntity be, float pt, PoseStack pose, MultiBufferSource buffers,
                              int light, int overlay) {
        var hand = (SeerHandBlockEntity) be;
        var state = hand.getBlockState();
        var builder = buffers.getBuffer(RenderType.solid());
        KineticBlockEntityRenderer.renderRotatingKineticBlock(hand, getRenderedBlockState(hand), pose, builder, light);
        draw(POLE, state, super.getHandOffset(hand, pt, state), pose, builder, light);
        var movement = getHandOffset(hand, pt, state);
        var grip = hand.getHandPose();
        var model = grip == AllPartialModels.DEPLOYER_HAND_POINTING ? POINT :
                grip == AllPartialModels.DEPLOYER_HAND_HOLDING ? HOLD : FIST;
        draw(model, state, movement, pose, builder, light);
        long blink = Math.floorMod(hand.getLevel().getGameTime() + hand.getBlockPos().asLong(), 97);
        boolean closed = blink < 4 && hand.getHandOffset(pt) == 0;
        draw(hand.isFull() ? FULL : closed ? CLOSED : EYE, state, movement, pose, builder, light);
        renderItem(hand, pt, pose, buffers, light, overlay);
        FilteringRenderer.renderOnBlockEntity(hand, pt, pose, buffers, light, overlay);
    }

    private static void draw(PartialModel model, BlockState state, Vec3 movement, PoseStack pose,
                             VertexConsumer builder, int light) {
        var facing = state.getValue(FACING);
        float pitch = facing == Direction.UP ? -90 : facing == Direction.DOWN ? 90 : 0;
        CachedBuffers.partial(model, state).translate(movement.x, movement.y, movement.z)
                .rotateCentered((float) Math.toRadians(AngleHelper.horizontalAngle(facing)), Direction.UP)
                .rotateCentered((float) Math.toRadians(pitch), Direction.EAST)
                .light(light).renderInto(pose, builder);
    }
}
