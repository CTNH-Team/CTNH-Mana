package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.entity.NullBody;
import com.magicbee.ctnhmana.common.entity.NullInterference;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Mod.EventBusSubscriber(modid = CTNHMana.MODID, value = Dist.CLIENT)
public final class NullField {

    private static final RenderType EYE = texture("eye");
    private static final RenderType BOUNDARY = texture("boundary");
    private static final RenderType GLYPH = texture("glyph");
    private static final Map<BlockPos, Long> EYES = new HashMap<>();
    private static final Set<NullBody> BODIES = new HashSet<>();

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof NullBody body) BODIES.add(body);
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof NullBody body) BODIES.remove(body);
    }

    private static RenderType texture(String name) {
        return RenderType.entityTranslucent(CTNHMana.id("textures/entity/null_body/" + name + ".png"));
    }

    public static void update(Map<BlockPos, Long> eyes) {
        EYES.clear();
        EYES.putAll(eyes);
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            EYES.clear();
            BODIES.clear();
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (BODIES.isEmpty() && EYES.isEmpty()) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null) return;
        var pose = event.getPoseStack();
        var camera = event.getCamera().getPosition();
        var buffers = mc.renderBuffers().bufferSource();
        double now = level.getGameTime() + event.getPartialTick();
        // 结界锚定机器，不随施法者移动，也不受施法者自身的视锥裁剪影响。
        for (var body : BODIES) {
            if (body.level() != level || !body.isAlive() || body.castEnd() <= now) continue;
            var center = Vec3.atCenterOf(body.center()).subtract(camera);
            float age = Mth.clamp((float) (NullBody.CAST_TICKS + now - body.castEnd()), 0, NullBody.CAST_TICKS);
            pose.pushPose();
            pose.translate(center.x, center.y + 0.515, center.z);
            field(pose, buffers, age);
            pose.popPose();
        }
        EYES.values().removeIf(until -> until <= now);
        for (var pos : EYES.keySet()) {
            if (!level.hasChunkAt(pos) || level.getBlockEntity(pos) == null) continue;
            var state = level.getBlockState(pos);
            var shape = state.getShape(level, pos);
            var box = (shape.isEmpty() ? Shapes.block() : shape).bounds();
            var relative = box.getCenter().add(pos.getX(), pos.getY(), pos.getZ()).subtract(camera);
            Direction face = null;
            double best = 0;
            for (var dir : Direction.values()) {
                double towardCamera = -relative.get(dir.getAxis()) * dir.getAxisDirection().getStep();
                if (towardCamera <= best) continue;
                var neighbor = pos.relative(dir);
                if (level.getBlockState(neighbor).isSolidRender(level, neighbor)) continue;
                best = towardCamera;
                face = dir;
            }
            if (face == null) continue;
            pose.pushPose();
            pose.translate(relative.x, relative.y, relative.z);
            if (face.getAxis().isVertical()) pose.mulPose(Axis.XP.rotationDegrees(face == Direction.UP ? -90 : 90));
            else pose.mulPose(Axis.YP.rotationDegrees(-face.toYRot()));
            pose.translate(0, 0, face.getAxis().choose(box.getXsize(), box.getYsize(), box.getZsize()) * 0.5 + 0.006);
            float size = (float) Math.min(0.45, box.getSize() * 0.5);
            float phase = (float) ((now + Math.floorMod(pos.asLong(), 73)) % 73);
            float blink = Math.min(1, Math.abs(phase - 3) / 3);
            pose.scale(1, 0.09F + 0.91F * blink, 1);
            quad(pose, buffers.getBuffer(EYE), size, 245);
            pose.popPose();
        }
        buffers.endBatch(BOUNDARY);
        buffers.endBatch(GLYPH);
        buffers.endBatch(EYE);
    }

    private static void field(PoseStack pose, MultiBufferSource buffers, float age) {
        float open = 1 - (float) Math.pow(1 - Math.min(1, age / 18), 3);
        float flash = Mth.clamp((age - 89) / 10, 0, 1);
        float radius = NullInterference.RADIUS * open;
        float spin = age * 1.4F + 90 * flash * flash;
        pose.mulPose(Axis.XP.rotationDegrees(90));
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(spin));
        quad(pose, buffers.getBuffer(BOUNDARY), radius * 128 / 120, (int) (165 + 90 * flash));
        pose.popPose();
        pose.pushPose();
        pose.translate(0, 0, -0.08 - 0.18 * Math.sin(age * 0.08));
        pose.mulPose(Axis.ZP.rotationDegrees(-spin * 1.5F));
        quad(pose, buffers.getBuffer(GLYPH), radius * (0.85F - 0.74F * flash), (int) (175 + 80 * flash));
        pose.popPose();
        // 中央眼睛在收束时放大，外围八只眼睛沿边界升起。
        pose.translate(0, 0, -0.18);
        quad(pose, buffers.getBuffer(EYE), open * (1.5F + flash * 1.6F), 240);
        for (int i = 0; i < 8; i++) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(spin + i * 45));
            pose.translate(radius * 0.94, 0, -0.75 - flash);
            pose.mulPose(Axis.YP.rotationDegrees(90));
            pose.mulPose(Axis.ZP.rotationDegrees(90));
            quad(pose, buffers.getBuffer(EYE), open * (0.72F + flash), (int) (145 + 110 * flash));
            pose.popPose();
        }
    }

    private static void quad(PoseStack pose, VertexConsumer out, float size, int alpha) {
        vertex(pose, out, size, 0, 0, alpha);
        vertex(pose, out, size, 0, 1, alpha);
        vertex(pose, out, size, 1, 1, alpha);
        vertex(pose, out, size, 1, 0, alpha);
    }

    private static void vertex(PoseStack pose, VertexConsumer out, float size, int u, int v, int alpha) {
        out.vertex(pose.last().pose(), (2 * u - 1) * size, (1 - 2 * v) * size, 0)
                .color(255, 255, 255, alpha).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.last().normal(), 0, 0, 1).endVertex();
    }
}
