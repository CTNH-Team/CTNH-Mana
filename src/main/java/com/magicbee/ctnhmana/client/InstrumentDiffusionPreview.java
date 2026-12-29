package com.magicbee.ctnhmana.client;

import com.gregtechceu.gtceu.api.machine.MetaMachine;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.multiblock.SacredInstrumentMachine;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/** 仅向使用终端的玩家投影本机每次注入的水平列，不改变光环或区块数据。 */
@Mod.EventBusSubscriber(modid = CTNHMana.MODID, value = Dist.CLIENT)
public final class InstrumentDiffusionPreview {

    private static final List<Tile> TILES = footprint();
    private static BlockPos center;
    private static long expires;

    private InstrumentDiffusionPreview() {}

    public static void toggle(BlockPos pos) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        center = pos.equals(center) && level.getGameTime() < expires ? null : pos.immutable();
        expires = level.getGameTime() + 20 * 10;
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) center = null;
    }

    private record Tile(float x, float z, float width, float depth, int color) {}

    private static List<Tile> footprint() {
        var pulses = SacredInstrumentMachine.PULSES;
        int peak = pulses.stream().mapToInt(SacredInstrumentMachine.Pulse::strength).max().orElseThrow();
        List<Tile> tiles = new ArrayList<>();
        for (var pulse : pulses) {
            int x = pulse.x(), z = pulse.z();
            int alpha = 25 + 95 * pulse.strength() / peak;
            tiles.add(new Tile(x + 0.025f, z + 0.025f, 0.95f, 0.95f, alpha << 24 | 0xFFD24A));
            // 只描外轮廓，沿圆周保留实际覆盖的阶梯形边缘。
            for (int side : new int[] { -1, 1 }) {
                float edge = side > 0 ? 0.94f : 0;
                if (pulses.stream().noneMatch(p -> p.x() == x + side && p.z() == z))
                    tiles.add(new Tile(x + edge, z, 0.06f, 1, 0xE0FFF0A0));
                if (pulses.stream().noneMatch(p -> p.x() == x && p.z() == z + side))
                    tiles.add(new Tile(x, z + edge, 1, 0.06f, 0xE0FFF0A0));
            }
        }
        return List.copyOf(tiles);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (center == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var level = Minecraft.getInstance().level;
        if (level == null || level.getGameTime() >= expires || !level.hasChunkAt(center) ||
                !(MetaMachine.getMachine(level, center) instanceof SacredInstrumentMachine)) {
            center = null;
            return;
        }

        var camera = event.getCamera().getPosition();
        var pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(center.getX() - camera.x, center.getY() + 1.015 - camera.y, center.getZ() - camera.z);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        try {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            var tess = Tesselator.getInstance();
            var buffer = tess.getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (var tile : TILES) draw(buffer, pose.last().pose(), tile);
            tess.end();
        } finally {
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
            pose.popPose();
        }
    }

    private static void draw(BufferBuilder buffer, Matrix4f matrix, Tile tile) {
        float x = tile.x, z = tile.z, endX = x + tile.width, endZ = z + tile.depth;
        buffer.vertex(matrix, x, 0, z).color(tile.color).endVertex();
        buffer.vertex(matrix, x, 0, endZ).color(tile.color).endVertex();
        buffer.vertex(matrix, endX, 0, endZ).color(tile.color).endVertex();
        buffer.vertex(matrix, endX, 0, z).color(tile.color).endVertex();
    }
}
