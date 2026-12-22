package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import java.util.ArrayList;
import java.util.List;

/** 残影只存在于客户端，不留下实体、碰撞箱或可交互的机器副本。 */
@Mod.EventBusSubscriber(modid = CTNHMana.MODID, value = Dist.CLIENT)
public final class DisplacementEcho {

    private record Echo(ClientLevel level, BlockPos pos, Direction facing, long start) {}

    private static final List<Echo> ECHOES = new ArrayList<>();
    private static final RenderType FRONT = face("front");
    private static final RenderType SIDE = face("side");
    private static final RenderType TOP = face("top");

    private static RenderType face(String name) {
        // 普通面板的透明边缘由 LuV 机壳填充，残影独立渲染，需要自带边框。
        ResourceLocation texture = CTNHMana.id("textures/block/machine/displacement_miner/echo_" + name + ".png");
        return RenderType.entityTranslucent(texture);
    }

    public static void add(BlockPos pos, Direction facing) {
        var level = Minecraft.getInstance().level;
        if (level != null) ECHOES.add(new Echo(level, pos, facing, level.getGameTime()));
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) ECHOES.clear();
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ECHOES.isEmpty()) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        double now = mc.level.getGameTime() + event.getPartialTick();
        ECHOES.removeIf(e -> e.level != mc.level || now - e.start >= 32);
        var camera = event.getCamera().getPosition();
        var pose = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        for (var echo : ECHOES) {
            float age = (float) Math.max(0, now - echo.start) / 32;
            int alpha = (int) (196 * (1 - age) * (1 - age));
            pose.pushPose();
            pose.translate(echo.pos.getX() + 0.5 - camera.x, echo.pos.getY() + 0.5 - camera.y + age * 0.25,
                    echo.pos.getZ() + 0.5 - camera.z);
            pose.mulPose(Axis.YP.rotationDegrees(180 - echo.facing.toYRot()));
            // 最后半秒向中心收束，保留一瞬间的紫色光痕。
            float width = 1 - age * age * age;
            pose.scale(width, 1, width);
            for (var dir : Direction.values()) {
                pose.pushPose();
                if (dir.getAxis().isVertical()) pose.mulPose(Axis.XP.rotationDegrees(dir == Direction.UP ? 90 : -90));
                else pose.mulPose(Axis.YP.rotationDegrees(180 - dir.toYRot()));
                var type = dir == Direction.NORTH ? FRONT : dir.getAxis().isVertical() ? TOP : SIDE;
                var out = buffers.getBuffer(type);
                vertex(out, pose, 0, 0, alpha);
                vertex(out, pose, 1, 0, alpha);
                vertex(out, pose, 1, 1, alpha);
                vertex(out, pose, 0, 1, alpha);
                pose.popPose();
            }
            pose.popPose();
        }
        buffers.endBatch(FRONT);
        buffers.endBatch(SIDE);
        buffers.endBatch(TOP);
    }

    private static void vertex(VertexConsumer out, PoseStack pose, int u, int v, int alpha) {
        out.vertex(pose.last().pose(), u - 0.5f, 0.5f - v, -0.5f)
                .color(190, 140, 255, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 0, -1).endVertex();
    }
}
