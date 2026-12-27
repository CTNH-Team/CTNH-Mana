package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.world.Alfheim;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 复用褪色前的场景纹理，只在深度匹配的黑石表面还原原色，保留光照与遮挡。 */
@Mod.EventBusSubscriber(modid = CTNHMana.MODID, value = Dist.CLIENT)
public final class FieldBlackstoneEffect {

    private static final Map<Long, StoneChunk> STONES = new HashMap<>();
    private static final PoseStack VIEW = new PoseStack();
    private static ShaderInstance shader;

    public static boolean isStone(BlockState state) {
        return state.is(CMBlocks.FIELD_BLACKSTONE.get()) || state.is(CMBlocks.SHELTER_BLACKSTONE.get());
    }

    private static final class StoneChunk {

        final Set<BlockPos> positions = new HashSet<>();
        private List<AABB> runs;

        // 避难所的地板和顶棚连续铺设。只在方块变化后重新合并，保留井口等空隙。
        List<AABB> boxes() {
            if (runs != null) return runs;
            runs = new ArrayList<>();
            for (var p : positions) {
                if (positions.contains(p.west())) continue;
                var end = p.east();
                while (positions.contains(end)) end = end.east();
                runs.add(new AABB(p.getX(), p.getY(), p.getZ(), end.getX(), p.getY() + 1, p.getZ() + 1));
            }
            return runs;
        }
    }

    public static void setShader(ShaderInstance instance) {
        shader = instance;
    }

    @SubscribeEvent
    public static void load(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ClientLevel level) || !level.dimension().equals(Alfheim.LEVEL)) return;
        var chunk = event.getChunk();
        long key = chunk.getPos().toLong();
        STONES.remove(key);
        // findBlocks 先检查区段调色板，没有立场黑石的区段直接跳过。
        chunk.findBlocks(FieldBlackstoneEffect::isStone,
                (pos, state) -> STONES.computeIfAbsent(key, ignored -> new StoneChunk()).positions
                        .add(pos.immutable()));
    }

    @SubscribeEvent
    public static void unload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) STONES.remove(event.getChunk().getPos().toLong());
    }

    @SubscribeEvent
    public static void leave(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) STONES.clear();
    }

    public static void changed(BlockPos pos, BlockState state) {
        long key = ChunkPos.asLong(pos);
        if (isStone(state)) {
            var chunk = STONES.computeIfAbsent(key, ignored -> new StoneChunk());
            if (chunk.positions.add(pos.immutable())) chunk.runs = null;
        } else {
            var chunk = STONES.get(key);
            if (chunk == null || !chunk.positions.remove(pos)) return;
            chunk.runs = null;
            if (chunk.positions.isEmpty()) STONES.remove(key);
        }
    }

    @SubscribeEvent
    public static void capture(RenderLevelStageEvent event) {
        // Forge 的 AFTER_LEVEL 传入投影栈，在世界绘制阶段提前保存相机旋转。
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES && !STONES.isEmpty()) {
            VIEW.last().pose().set(event.getPoseStack().last().pose());
        }
    }

    static void restore(RenderLevelStageEvent event) {
        if (shader == null || STONES.isEmpty()) return;
        var camera = event.getCamera().getPosition();
        var buffer = Tesselator.getInstance().getBuilder();
        boolean started = false;
        for (var entry : STONES.entrySet()) {
            int x0 = ChunkPos.getX(entry.getKey()) << 4;
            int z0 = ChunkPos.getZ(entry.getKey()) << 4;
            var level = event.getCamera().getEntity().level();
            if (!event.getFrustum().isVisible(new AABB(x0, level.getMinBuildHeight(), z0,
                    x0 + 16, level.getMaxBuildHeight(), z0 + 16)))
                continue;
            for (var box : entry.getValue().boxes()) {
                if (!event.getFrustum().isVisible(box)) continue;
                if (!started) {
                    buffer.begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
                    started = true;
                }
                LevelRenderer.addChainedFilledBoxVertices(VIEW, buffer,
                        box.minX - camera.x, box.minY - camera.y, box.minZ - camera.z,
                        box.maxX - camera.x, box.maxY - camera.y, box.maxZ - camera.z, 1, 1, 1, 1);
            }
        }
        if (!started) return;
        RenderSystem.setShader(() -> shader);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.enablePolygonOffset();
        RenderSystem.polygonOffset(-1, -1);
        try {
            BufferUploader.drawWithShader(buffer.end());
        } finally {
            RenderSystem.polygonOffset(0, 0);
            RenderSystem.disablePolygonOffset();
        }
    }
}
