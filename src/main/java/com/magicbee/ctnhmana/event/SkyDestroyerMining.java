package com.magicbee.ctnhmana.event;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.item.equipment.SkyDestroyerItem;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = CTNHMana.MODID)
public final class SkyDestroyerMining {

    private static final int BLOCKS_PER_TICK = 64;
    private static final Map<ServerPlayer, Job> JOBS = new WeakHashMap<>();

    private record Job(ResourceKey<Level> dimension, ItemStack tool, BlockPos center, BlockState original,
                       Iterator<BlockPos.MutableBlockPos> positions) {}

    private SkyDestroyerMining() {}

    public static void start(ServerPlayer player, ItemStack tool, BlockPos center, int radius) {
        // 额外方块也走原版 destroyBlock，正在工作的玩家不能递归开启第二轮群挖。
        if (radius == 0 || JOBS.containsKey(player)) return;
        var level = player.serverLevel();
        BlockState original = level.getBlockState(center);
        if (!original.is(BlockTags.MINEABLE_WITH_PICKAXE) || original.hasBlockEntity()) return;
        var hit = player.pick(player.getBlockReach() + 1, 1, false);
        Direction face = hit instanceof BlockHitResult block && block.getBlockPos().equals(center) ?
                block.getDirection() : Direction.orderedByNearest(player)[0];
        Direction first = face.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        Direction second = face.getAxis() == Direction.Axis.Y ? Direction.SOUTH : Direction.UP;
        var positions = BlockPos.spiralAround(center, radius, first, second).iterator();
        JOBS.put(player, new Job(level.dimension(), tool, center.immutable(), original, positions));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Job job = JOBS.get(player);
        if (job == null) return;
        var level = player.serverLevel();
        // 开挖钩子早于实际移除。中心方块未破坏、玩家换手或离开时不继续。
        if (!player.isAlive() || player.isSpectator() || level.dimension() != job.dimension ||
                !level.hasChunkAt(job.center) || level.getBlockState(job.center) == job.original ||
                !job.center.closerToCenterThan(player.getEyePosition(), player.getBlockReach() + 2) ||
                !SkyDestroyerItem.isArea(job.tool)) {
            JOBS.remove(player);
            return;
        }
        for (int i = 0; i < BLOCKS_PER_TICK && job.positions.hasNext(); i++) {
            if (player.getMainHandItem() != job.tool || SkyDestroyerItem.exhausted(job.tool)) {
                JOBS.remove(player);
                return;
            }
            BlockPos pos = job.positions.next().immutable();
            if (pos.equals(job.center) || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos))
                continue;
            BlockState state = level.getBlockState(pos);
            if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE) || state.hasBlockEntity() ||
                    state.getDestroySpeed(level, pos) < 0 || !job.tool.isCorrectToolForDrops(state) ||
                    !level.mayInteract(player, pos))
                continue;
            player.gameMode.destroyBlock(pos);
        }
        if (!job.positions.hasNext()) JOBS.remove(player);
    }
}
