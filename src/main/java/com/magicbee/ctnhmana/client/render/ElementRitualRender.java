package com.magicbee.ctnhmana.client.render;

import com.gregtechceu.gtceu.api.machine.feature.IMachineFeature;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRender;
import com.gregtechceu.gtceu.client.renderer.machine.DynamicRenderType;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.common.flowerbox.FlowerElements;
import com.magicbee.ctnhmana.common.multiblock.ElementRitualAltar;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.mojang.serialization.Codec;
import vazkii.botania.common.item.WandOfTheForestItem;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

public class ElementRitualRender extends DynamicRender<IMachineFeature, ElementRitualRender> {

    public static final DynamicRenderType<IMachineFeature, ElementRitualRender> TYPE = new DynamicRenderType<>(
            Codec.unit(ElementRitualRender::new));

    private final Map<BlockPos, Integer> preview = new HashMap<>();
    private WeakReference<ElementRitualAltar> target = new WeakReference<>(null);
    private long lastPreview;

    @Override
    public DynamicRenderType<IMachineFeature, ElementRitualRender> getType() {
        return TYPE;
    }

    @Override
    public AABB getRenderBoundingBox(IMachineFeature feature) {
        return new AABB(feature.self().getPos()).inflate(5);
    }

    @Override
    public void render(IMachineFeature feature, float partial, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (!(feature.self() instanceof ElementRitualAltar altar) || altar.getLevel() == null) return;
        var level = altar.getLevel();
        var mc = Minecraft.getInstance();
        double time = level.getGameTime() % 7200 + partial;
        double tick = altar.getProgress() + partial;
        double progress = tick / Math.max(1, altar.getMaxProgress());
        var focus = new Vec3(0, 2.12 + 0.04 * Math.sin(time * 0.09), 0);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        if (!altar.display().isEmpty()) {
            pose.pushPose();
            pose.translate(0, focus.y, 0);
            pose.mulPose(Axis.YP.rotationDegrees((float) (time * 2 + (altar.running() ? tick * 4 : 0))));
            pose.scale(0.56F, 0.56F, 0.56F);
            mc.getItemRenderer().renderStatic(altar.display(), ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT,
                    overlay, pose, buffers, level, 0);
            pose.popPose();
        }
        if (altar.isFormed()) {
            var out = buffers.getBuffer(RenderType.lightning());
            for (var relay : altar.relays()) {
                var offset = relay.getBlockPos().subtract(altar.getPos());
                var spark = new Vec3(offset.getX(), 1.12, offset.getZ());
                int color = relay.element() == null ? 0xDBC989 : FlowerElements.color(relay.element());
                // 四角成型后各展开一条折线桥，外层深蓝，中央按节点元素着色。
                var foot = new Vec3(offset.getX() * 0.32, 0.56, offset.getZ() * 0.32);
                var joint = new Vec3(offset.getX() * 0.72, 0.56, offset.getZ() * 0.72);
                var end = spark.add(0, -0.38, 0);
                for (var point : new Vec3[] { foot, end }) {
                    beam(pose, out, point, joint, 0.055, 0x493653, 170);
                    beam(pose, out, point.add(0, 0.048, 0), joint.add(0, 0.048, 0), 0.014, color, 210);
                }
                if (altar.running() && tick >= ElementRitualAltar.ABSORB && relay.element() != null &&
                        altar.recipe() != null && altar.recipe().cost().containsKey(relay.element())) {
                    beam(pose, out, spark, focus, 0.014, color, 160);
                    double t = time % 20 / 20;
                    beam(pose, out, spark.lerp(focus, t), spark.lerp(focus, t + 0.04), 0.036, color, 250);
                }
            }
            if (altar.running()) {
                if (tick < ElementRitualAltar.ABSORB) {
                    for (long pos : altar.origins()) {
                        var start = source(BlockPos.of(pos), altar.getPos());
                        double t = tick / ElementRitualAltar.ABSORB;
                        beam(pose, out, start, focus, 0.012, 0xE1ABEE, 120);
                        beam(pose, out, start.lerp(focus, t), start.lerp(focus, t + 0.03), 0.05, 0xFFEBBD, 245);
                    }
                }
                // 最后一秒，符文环向成品收束。
                double radius = 1.19 * Math.min(1, Math.max(0, (altar.getMaxProgress() - tick) / 20));
                double angle = time * 0.018 + 4 * progress * progress;
                for (int i = 0; i < 48; i++) {
                    double a = angle + i * Math.PI / 24;
                    int color = i < 48 * progress ? 0xF6D383 : 0xB279C0;
                    beam(pose, out, polar(a, radius), polar(a + 0.127, radius), 0.009, color, 180);
                    if (i % 4 == 0) {
                        beam(pose, out, polar(a, radius), polar(a, radius * 0.86), 0.016, color, 220);
                        beam(pose, out, polar(a, radius * 0.86), polar(a + 0.09, radius * 0.92), 0.012, color, 220);
                    }
                }
            } else if (mc.player != null && mc.hitResult instanceof BlockHitResult hit &&
                    (hit.getBlockPos().equals(altar.getPos()) || hit.getBlockPos().equals(altar.getPos().above())) &&
                    (mc.player.getMainHandItem().getItem() instanceof WandOfTheForestItem ||
                            mc.player.getOffhandItem().getItem() instanceof WandOfTheForestItem)) {
                                if (target.get() != altar || Math.abs(level.getGameTime() - lastPreview) >= 10) {
                                    target = new WeakReference<>(altar);
                                    lastPreview = level.getGameTime();
                                    preview.clear();
                                    var match = altar.findMatch();
                                    if (match != null) {
                                        for (var stand : match.sources().keySet()) {
                                            preview.put(stand.getBlockPos(),
                                                    match.missing().keySet().stream()
                                                            .anyMatch(i -> i.test(stand.rune())) ?
                                                                    0xFF8B37 : 0x82FF9A);
                                        }
                                    }
                                }
                                preview.forEach((pos, color) -> beam(pose, out, source(pos, altar.getPos()), focus,
                                        0.009, color, 155));
                            }
        }
        pose.popPose();
    }

    private static Vec3 source(BlockPos pos, BlockPos base) {
        return Vec3.atBottomCenterOf(pos.subtract(base)).add(-0.5, 1.05, -0.5);
    }

    private static Vec3 polar(double a, double r) {
        return new Vec3(r * Math.cos(a), 1.96, r * Math.sin(a));
    }

    // 两片交叉的发光四边形，俯视与侧视均可见。
    private static void beam(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, double width, int color, int alpha) {
        Vec3 axis = b.subtract(a).normalize();
        Vec3 side = axis.cross(Math.abs(axis.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize()
                .scale(width);
        strip(pose, out, a, b, side, color, alpha);
        strip(pose, out, a, b, axis.cross(side), color, alpha);
    }

    private static void strip(PoseStack pose, VertexConsumer out, Vec3 a, Vec3 b, Vec3 side, int color, int alpha) {
        for (var v : new Vec3[] { a.add(side), b.add(side), b.subtract(side), a.subtract(side) }) {
            out.vertex(pose.last().pose(), (float) v.x, (float) v.y, (float) v.z)
                    .color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha).endVertex();
        }
    }
}
