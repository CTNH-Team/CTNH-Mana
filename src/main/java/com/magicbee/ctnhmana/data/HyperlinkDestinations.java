package com.magicbee.ctnhmana.data;

import com.gregtechceu.gtceu.api.machine.MetaMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/** 所有维度共用主世界的航点表。只保存位置，不持有机器、区块或玩家引用。 */
public final class HyperlinkDestinations extends SavedData {

    private static final int MAX_CHUNK_LOADS = 3;
    private static final int[] VERTICAL_OFFSETS = { 0, 1, -1, 2, -2 };

    public interface Destination {
        boolean hasLinkedCard();
    }

    private final Set<GlobalPos> positions = new HashSet<>();

    private static HyperlinkDestinations get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(HyperlinkDestinations::load,
                HyperlinkDestinations::new, "ctnhmana_hyperlink_destinations");
    }

    private static HyperlinkDestinations load(CompoundTag tag) {
        var data = new HyperlinkDestinations();
        for (var entry : tag.getList("Positions", Tag.TAG_COMPOUND)) {
            GlobalPos.CODEC.parse(NbtOps.INSTANCE, entry).result().ifPresent(data.positions::add);
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        var entries = new ListTag();
        for (var pos : positions) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, pos).result().ifPresent(entries::add);
        }
        tag.put("Positions", entries);
        return tag;
    }

    /** 卸载区块时保留航点，只有拔卡、拆机或迁移才移除。 */
    public static void update(MetaMachine machine) {
        if (machine.getLevel() instanceof ServerLevel level && level.getServer().isSameThread() &&
                machine instanceof Destination destination) {
            get(level).record(GlobalPos.of(level.dimension(), machine.getPos().immutable()), destination.hasLinkedCard());
        }
    }

    public static void remove(MetaMachine machine) {
        if (machine.getLevel() instanceof ServerLevel level) remove(level, machine.getPos());
    }

    public static void remove(ServerLevel level, BlockPos pos) {
        get(level).record(GlobalPos.of(level.dimension(), pos), false);
    }

    private void record(GlobalPos pos, boolean present) {
        if (present ? positions.add(pos) : positions.remove(pos)) setDirty();
    }

    public static boolean navigate(ServerPlayer player) {
        var data = get(player.serverLevel());
        // 区块加载会修改索引，必须从快照无放回抽样。限制单次施法的冷区块读取次数。
        var candidates = new ArrayList<>(data.positions);
        int loads = 0;
        while (!candidates.isEmpty()) {
            int index = player.getRandom().nextInt(candidates.size());
            var point = candidates.get(index);
            var last = candidates.remove(candidates.size() - 1);
            if (index < candidates.size()) candidates.set(index, last);
            var level = player.serverLevel().getServer().getLevel(point.dimension());
            var pos = point.pos();
            if (level == null || level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos))
                continue;
            if (!level.hasChunkAt(pos)) {
                if (++loads > MAX_CHUNK_LOADS) continue;
                // 原版同步请求 FULL 区块只会留下短时 UNKNOWN 票据，无需持久强加载。
                level.getChunkAt(pos);
            }
            if (!(MetaMachine.getMachine(level, pos) instanceof Destination machine) || !machine.hasLinkedCard()) {
                data.record(point, false);
                continue;
            }
            var landing = landing(level, player, pos);
            if (landing == null) continue;
            // Forge 可能否决跨维度旅行，原版布尔返回值并不反映这类取消。
            if (!player.teleportTo(level, landing.x, landing.y, landing.z, Set.of(),
                    player.getYRot(), player.getXRot()) || player.serverLevel() != level ||
                    player.position().distanceToSqr(landing) > 0.01) return false;
            player.fallDistance = 0;
            player.setDeltaMovement(Vec3.ZERO);
            return true;
        }
        return false;
    }

    private static Vec3 landing(ServerLevel level, ServerPlayer player, BlockPos origin) {
        for (int radius = 1; radius <= 3; radius++) {
            for (int dy : VERTICAL_OFFSETS) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                        var feet = origin.offset(dx, dy, dz);
                        if (!level.hasChunkAt(feet) || level.isOutsideBuildHeight(feet.above()) ||
                                level.isOutsideBuildHeight(feet.below()) || !level.getWorldBorder().isWithinBounds(feet))
                            continue;
                        var floor = level.getBlockState(feet.below());
                        if (!floor.isFaceSturdy(level, feet.below(), Direction.UP) ||
                                floor.is(Blocks.MAGMA_BLOCK) || floor.is(Blocks.CACTUS) ||
                                floor.is(Blocks.CAMPFIRE) || floor.is(Blocks.SOUL_CAMPFIRE) ||
                                !level.isEmptyBlock(feet) || !level.isEmptyBlock(feet.above())) continue;
                        var center = Vec3.atBottomCenterOf(feet);
                        var box = player.getDimensions(Pose.STANDING).makeBoundingBox(center);
                        if (level.noCollision(player, box) && !level.containsAnyLiquid(box)) return center;
                    }
                }
            }
        }
        return null;
    }
}
