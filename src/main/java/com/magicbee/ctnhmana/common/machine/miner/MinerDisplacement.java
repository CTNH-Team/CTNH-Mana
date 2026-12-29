package com.magicbee.ctnhmana.common.machine.miner;

import com.gregtechceu.gtceu.api.machine.MetaMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.level.BlockEvent;

import com.magicbee.ctnhmana.data.HyperlinkDestinations;
import com.magicbee.ctnhmana.networking.packets.DisplacementPacket;
import com.mojang.authlib.GameProfile;
import org.jetbrains.annotations.Nullable;

import static com.lowdragmc.lowdraglib.networking.LDLNetworking.NETWORK;

final class MinerDisplacement {

    static final int HISTORY_SIZE = 5;
    private static final int MAX_RETRIES = 10;
    private static final int MIN_DISTANCE = 10;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS;

    private MinerDisplacement() {}

    /** 原始候选加至多十次重选。只为选中的一列检查地形，避免重选额外加载区块。 */
    static @Nullable BlockPos next(DisplacementMiner machine, ServerLevel level) {
        var random = level.getRandom();
        if (machine.spiralIndex == 0) {
            machine.spiralOrigin = machine.getPos().asLong();
            machine.spiralRotation = random.nextInt(8);
        }
        var column = chooseColumn(machine);
        if (column == null) return null;
        int y = machine.getPos().getY();
        int sign = random.nextBoolean() ? 1 : -1;
        int distance = random.nextInt(3) + 1;
        for (int i = 0; i < 6; i++) {
            int offset = (distance - 1 + i / 2) % 3 + 1;
            var pos = new BlockPos(column.getX(), y + (i % 2 == 0 ? sign : -sign) * offset, column.getZ());
            if (pos.getY() < level.getMinBuildHeight() + 3 || pos.getY() >= level.getMaxBuildHeight() - 3 ||
                    !level.getWorldBorder().isWithinBounds(pos))
                continue;
            var state = level.getBlockState(pos);
            if (state.hasBlockEntity() || !state.getFluidState().isEmpty() || state.getDestroySpeed(level, pos) < 0 ||
                    state.is(Tags.Blocks.ORES))
                continue;
            if (!state.isAir() && !state.is(BlockTags.BASE_STONE_OVERWORLD) && !state.is(BlockTags.BASE_STONE_NETHER) &&
                    !state.is(Blocks.END_STONE) && !state.is(Blocks.DIRT) && !state.is(Blocks.GRAVEL))
                continue;
            if (mayBreak(machine, level, pos) && level.getBlockState(pos) == state) return pos;
        }
        return null;
    }

    private static @Nullable BlockPos chooseColumn(DisplacementMiner machine) {
        // 7 格网格上，每个落点仅挡住周围 8 个相邻格。暂缓的步号不重复，轮流复查。
        int[] pending = machine.deferredSteps;
        int revisit = Math.min(machine.deferredCount, MAX_RETRIES);
        for (int i = 0; i <= MAX_RETRIES; i++) {
            int step;
            if (i < revisit || machine.deferredCount == pending.length) {
                step = pending[0];
                System.arraycopy(pending, 1, pending, 0, --machine.deferredCount);
            } else {
                step = ++machine.spiralIndex;
            }
            var column = spiralColumn(machine, step);
            if (!nearLanding(machine, column)) return column;
            pending[machine.deferredCount++] = step;
        }
        return null;
    }

    private static boolean nearLanding(DisplacementMiner machine, BlockPos column) {
        // 纵向抖动只有 1～3 格，用水平距离避免仅靠改变高度绕过避让。
        for (int i = 0; i < machine.landingCount; i++) {
            long pos = machine.recentLandings[i];
            long dx = column.getX() - BlockPos.getX(pos);
            long dz = column.getZ() - BlockPos.getZ(pos);
            if (dx * dx + dz * dz < MIN_DISTANCE * MIN_DISTANCE) return true;
        }
        return false;
    }

    private static BlockPos spiralColumn(DisplacementMiner machine, int index) {
        int ring = (int) Math.ceil((Math.sqrt(1.0 + index) - 1) / 2);
        int width = 2 * ring;
        int step = index - (width - 1) * (width - 1);
        int side = step / width;
        int t = step % width;
        int dx = switch (side) {
            case 0 -> ring;
            case 1 -> ring - t - 1;
            case 2 -> -ring;
            default -> -ring + t + 1;
        };
        int dz = switch (side) {
            case 0 -> -ring + t + 1;
            case 1 -> ring;
            case 2 -> ring - t - 1;
            default -> -ring;
        };
        if ((machine.spiralRotation & 4) != 0) dx = -dx;
        for (int i = 0; i < (machine.spiralRotation & 3); i++) {
            int oldX = dx;
            dx = -dz;
            dz = oldX;
        }
        var origin = BlockPos.of(machine.spiralOrigin);
        return origin.offset(dx * 7, 0, dz * 7);
    }

    static boolean mayBreak(DisplacementMiner machine, ServerLevel level, BlockPos pos) {
        var player = actor(machine, level);
        return level.mayInteract(player, pos) && !MinecraftForge.EVENT_BUS.post(
                new BlockEvent.BreakEvent(level, pos, level.getBlockState(pos), player));
    }

    private static FakePlayer actor(DisplacementMiner machine, ServerLevel level) {
        var owner = machine.getOwnerUUID();
        var player = owner == null ? FakePlayerFactory.getMinecraft(level) :
                FakePlayerFactory.get(level, new GameProfile(owner, "[Displacement]"));
        player.setPos(Vec3.atCenterOf(machine.getPos()));
        return player;
    }

    /** 先准备新机器，再提交迁移。中途失败保留原机，不触发普通拆机时的库存与覆盖板掉落。 */
    static boolean move(DisplacementMiner machine, ServerLevel level, BlockPos to) {
        var from = machine.getPos();
        var facing = machine.getFrontFacing();
        BlockState casing = machine.getBlockState();
        var saved = machine.getHolder().self().saveWithoutMetadata();
        // Forge 以方块坐标作为票据所有者，同区块迁移也必须先取得新票据。
        if (!DisplacementMiner.setTicket(level, to, true)) return false;
        boolean committed = false;
        BlockSnapshot snapshot = null;
        boolean placed = false;
        try {
            snapshot = BlockSnapshot.create(level.dimension(), level, to);
            placed = level.setBlock(to, casing, FLAGS);
            if (!placed) return false;
            if (MinecraftForge.EVENT_BUS.post(new BlockEvent.EntityPlaceEvent(snapshot, level.getBlockState(to.below()),
                    actor(machine, level))))
                return false;
            if (!(MetaMachine.getMachine(level, to) instanceof DisplacementMiner next)) return false;
            next.getHolder().self().load(saved);
            next.markDirty();
            if (MetaMachine.getMachine(level, from) != machine || level.getBlockState(from) != casing) return false;
            // 与移动结构一样先卸下方块实体。原位置的 onRemove 不应把已迁移的物品再掉一次。
            level.removeBlockEntity(from);
            if (!level.setBlock(from, Blocks.AIR.defaultBlockState(), FLAGS)) {
                if (level.getBlockState(from) == casing && casing.getBlock() instanceof EntityBlock block) {
                    var restored = block.newBlockEntity(from, casing);
                    if (restored != null) {
                        restored.load(saved);
                        level.setBlockEntity(restored);
                        if (MetaMachine.getMachine(level, from) instanceof DisplacementMiner original) {
                            original.restoreTicketState(machine);
                        }
                        restored.setChanged();
                    }
                }
                return false;
            }
            committed = true;
            // 移动不会走原机器的拆除回调，提交成功后再替换航点。
            HyperlinkDestinations.remove(level, from);
            HyperlinkDestinations.update(next);
            next.arrived();
        } finally {
            if (committed) {
                machine.force(level, false);
            } else {
                try {
                    if (placed) {
                        HyperlinkDestinations.remove(level, to);
                        level.removeBlockEntity(to);
                        snapshot.restore(true, false);
                    }
                } finally {
                    DisplacementMiner.setTicket(level, to, false);
                }
            }
        }
        level.updateNeighborsAt(from, casing.getBlock());
        level.updateNeighborsAt(to, casing.getBlock());
        NETWORK.sendToTrackingChunk(new DisplacementPacket(from, facing), level.getChunkAt(from));
        for (var pos : new BlockPos[] { from, to }) {
            level.sendParticles(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    96, 0.42, 0.42, 0.42, 0.65);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    42, 0.35, 0.35, 0.35, 0.12);
            level.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 1, 0.7f);
        }
        return true;
    }
}
