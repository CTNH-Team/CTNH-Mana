package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.event.DestructionSeason;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.CMEntities;
import vazkii.botania.common.block.BotaniaBlocks;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.UUID;

/** 亚尔夫海姆只有一颗自然树心。实体卸载不触发破坏，碎裂进度独立于实体保存。 */
@Mod.EventBusSubscriber(modid = CTNHMana.MODID)
public final class WorldTreeCollapse extends SavedData {

    static final BlockPos CENTER = new BlockPos(0, 140, 0);
    private static final int DURATION = 60;
    private static final int RADIUS = 288;
    private static final int CHUNKS = RADIUS / 16;
    private static final int WIDTH = CHUNKS * 2;
    private static final int MIN_Y = 64;
    private static final int VOLUME = (320 - MIN_Y) * 256;
    private static final int BLOCK_BUDGET = 2048;
    private static final ImprovedNoise RUPTURE = new ImprovedNoise(RandomSource.create(0xC011A95EL));
    private UUID heart;
    private int remaining;
    // 每项编码区块编号和区块内下一格的偏移，未加载的区块轮到时移到队尾。
    private final ArrayDeque<Integer> pending = new ArrayDeque<>();
    private int skipped;
    private long retryAt;

    private static WorldTreeCollapse get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(tag -> {
            var data = new WorldTreeCollapse();
            if (tag.hasUUID("Heart")) data.heart = tag.getUUID("Heart");
            data.remaining = tag.getInt("Remaining");
            for (int cursor : tag.getIntArray("Pending")) data.pending.add(cursor);
            return data;
        }, WorldTreeCollapse::new, "ctnhmana_world_tree");
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (heart != null) tag.putUUID("Heart", heart);
        tag.putInt("Remaining", remaining);
        tag.putIntArray("Pending", pending.stream().mapToInt(Integer::intValue).toArray());
        return tag;
    }

    public static void shatter(ServerLevel level, UUID id) {
        if (!level.dimension().equals(Alfheim.LEVEL)) return;
        var data = get(level);
        if (!id.equals(data.heart)) return;
        data.remaining = DURATION;
        data.queueTree();
        data.setDirty();
        level.playSound(null, CENTER, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 5, 0.55F);
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) ||
                !level.dimension().equals(Alfheim.LEVEL))
            return;
        var data = get(level);
        if (data.heart == null) {
            if (level.isPositionEntityTicking(CENTER)) data.awaken(level);
            return;
        }
        int budget = BLOCK_BUDGET;
        if (data.remaining > 0) {
            data.remaining--;
            budget -= fracture(level, DURATION - data.remaining);
            data.setDirty();
            if (data.remaining == 0) DestructionSeason.set(level, true);
        }
        if (!data.pending.isEmpty() && level.getGameTime() >= data.retryAt) data.collapse(level, budget);
    }

    private void awaken(ServerLevel level) {
        // 心室跨过 X/Z 零点。等整个围栏的区块自然加载后再放置，避免读写未生成的邻区块。
        if (!level.hasChunkAt(CENTER.west()) || !level.hasChunkAt(CENTER.north()) ||
                !level.hasChunkAt(CENTER.north().west()))
            return;
        if (!level.getBlockState(CENTER).is(CMBlocks.WORLD_TREE_HEART.get())) return;
        var entity = CMEntities.WORLD_TREE_HEART.get().create(level);
        if (entity == null) return;
        entity.setPos(0.5, CENTER.getY() - 0.3, 0.5);
        if (!level.addFreshEntity(entity)) return;
        heart = entity.getUUID();
        setDirty();
        level.removeBlock(CENTER, false);
        // 留出完整的悬浮空间。只在空气中补栏杆和基座，兼容玩家改造过的旧心室。
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                var base = CENTER.offset(x, -3, z);
                if (level.isEmptyBlock(base)) {
                    var floor = Math.abs(x) == 2 && Math.abs(z) == 2 ? Blocks.GLOWSTONE : BotaniaBlocks.livingrock;
                    level.setBlockAndUpdate(base, floor.defaultBlockState());
                }
                if (Math.abs(x) != 3 && Math.abs(z) != 3) continue;
                for (int y = 1; y <= 5; y++) {
                    var pos = base.above(y);
                    if (!level.isEmptyBlock(pos)) continue;
                    var bars = Block.updateFromNeighbourShapes(Blocks.IRON_BARS.defaultBlockState(), level, pos);
                    level.setBlockAndUpdate(pos, bars);
                }
            }
        }
    }

    // 树心碎裂后先出现十二道贯穿主干的裂口，大片枝叶的崩落与入季倒计时独立。
    private static int fracture(ServerLevel level, int step) {
        var pos = new BlockPos.MutableBlockPos();
        int removed = 0;
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6 + 0.06 * Math.sin(step * 0.14 + i);
            double slope = (i % 5 - 2) * 0.36;
            int x = Mth.floor(step * Math.cos(angle));
            int z = Mth.floor(step * Math.sin(angle));
            int y = CENTER.getY() + Mth.floor(step * slope + 2 * Math.sin(step * 0.21 + i));
            int width = 5 + (i % 3);
            int before = removed;
            for (int side = -width; side <= width; side++) {
                int px = x - Mth.floor(side * Math.sin(angle));
                int pz = z + Mth.floor(side * Math.cos(angle));
                if (level.getChunkSource().getChunkNow(px >> 4, pz >> 4) == null) continue;
                for (int dy = -width; dy <= width; dy++) {
                    if (side * side + dy * dy > width * width) continue;
                    pos.set(px, y + dy, pz);
                    if (!isTree(level.getBlockState(pos).getBlock())) continue;
                    if (level.setBlock(pos, Blocks.AIR.defaultBlockState(),
                            Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS))
                        removed++;
                }
            }
            if (before != removed) level.sendParticles(ParticleTypes.EXPLOSION, x + 0.5, y, z + 0.5, 2, 1, 1, 1, 0);
        }
        return removed;
    }

    private void queueTree() {
        var chunks = new ArrayList<Integer>();
        for (int index = 0; index < WIDTH * WIDTH; index++) {
            if (distanceSq(index) <= (RADIUS + 12) * (RADIUS + 12)) chunks.add(index);
        }
        chunks.sort(Comparator.comparingInt(WorldTreeCollapse::distanceSq));
        for (int index : chunks) pending.add(index * VOLUME);
    }

    private static int distanceSq(int index) {
        int x = (index % WIDTH - CHUNKS) * 16 + 8;
        int z = (index / WIDTH - CHUNKS) * 16 + 8;
        return x * x + z * z;
    }

    private void collapse(ServerLevel level, int budget) {
        var pos = new BlockPos.MutableBlockPos();
        int sections = 16;
        int attempts = Math.min(pending.size(), 32);
        while (attempts-- > 0 && sections > 0 && budget > 0) {
            Integer cursor = pending.removeFirst();
            int index = cursor / VOLUME;
            int cx = index % WIDTH - CHUNKS;
            int cz = index / WIDTH - CHUNKS;
            var chunk = level.getChunkSource().getChunkNow(cx, cz);
            if (chunk == null) {
                pending.addLast(cursor);
                // 一整轮都没有加载的区块时暂停检查，避免无人探索树冠时持续轮询。
                if (++skipped >= pending.size()) {
                    skipped = 0;
                    retryAt = level.getGameTime() + 60;
                    return;
                }
                continue;
            }
            skipped = 0;
            int offset = cursor % VOLUME;
            while (offset < VOLUME && sections > 0 && budget > 0) {
                sections--;
                int end = (offset / 4096 + 1) * 4096;
                var section = chunk.getSection(chunk.getSectionIndex(MIN_Y + (offset >> 8)));
                // 用区块段调色板跳过空气和普通地形，避免逐格扫描整个树冠包围盒。
                if (!section.maybeHas(state -> isTree(state.getBlock()))) {
                    offset = end;
                    continue;
                }
                boolean hit = false;
                while (offset < end && budget > 0) {
                    int local = offset++;
                    int x = local & 15;
                    int z = (local >> 4) & 15;
                    int y = MIN_Y + (local >> 8);
                    var block = section.getBlockState(x, y & 15, z).getBlock();
                    if (!isTree(block)) continue;
                    pos.set(cx * 16 + x, y, cz * 16 + z);
                    if (!ruptures(pos, block)) continue;
                    if (level.setBlock(pos, Blocks.AIR.defaultBlockState(),
                            Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS)) {
                        budget--;
                        hit = true;
                    }
                }
                if (hit)
                    level.sendParticles(ParticleTypes.EXPLOSION, pos.getX(), pos.getY(), pos.getZ(), 3, 2, 2, 2, 0);
            }
            if (offset < VOLUME) pending.addFirst(index * VOLUME + offset);
            setDirty();
        }
    }

    // 使用世界坐标生成连续的断面。叶片更易成片剥落，留下部分相连的主干和枝条。
    private static boolean ruptures(BlockPos pos, Block block) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        if (x * x + z * z > RADIUS * RADIUS) return false;
        double damage = RUPTURE.noise(x * 0.032, y * 0.043, z * 0.032) +
                0.25 * RUPTURE.noise(x * 0.13, y * 0.14, z * 0.13);
        boolean leaves = block == CMBlocks.WORLD_TREE_LEAVES.get() ||
                block == CMBlocks.SCORCHED_WORLD_TREE_LEAVES.get() ||
                block == CMBlocks.CORRODED_WORLD_TREE_LEAVES.get();
        return damage > (leaves ? -0.10 : 0.12);
    }

    private static boolean isTree(Block block) {
        return block == CMBlocks.WORLD_TREE_LOG.get() || block == CMBlocks.SCORCHED_WORLD_TREE_LOG.get() ||
                block == CMBlocks.CORRODED_WORLD_TREE_LOG.get() || block == CMBlocks.WORLD_TREE_ROOT.get() ||
                block == CMBlocks.SCORCHED_WORLD_TREE_ROOT.get() || block == CMBlocks.CORRODED_WORLD_TREE_ROOT.get() ||
                block == CMBlocks.WORLD_TREE_LEAVES.get() || block == CMBlocks.SCORCHED_WORLD_TREE_LEAVES.get() ||
                block == CMBlocks.CORRODED_WORLD_TREE_LEAVES.get();
    }
}
