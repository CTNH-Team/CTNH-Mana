package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;

/** 觉恋野餐。坐标以底板中心为准，长边沿 Z，正面朝北。 */
@Mod.EventBusSubscriber(modid = CTNHMana.MODID)
public final class Picnic {

    static final int WIDTH = 281, HEIGHT = 201, DEPTH = 294;
    static final int X = 51451 - WIDTH / 2, Y = 80, Z = 82482 - DEPTH / 2;
    static final int BORDER = 48;

    private Picnic() {}

    private static boolean inside(int x, int z) {
        return x >= X && x < X + WIDTH && z >= Z && z < Z + DEPTH;
    }

    private static boolean protectedSpawn(MobSpawnEvent event, MobSpawnType reason) {
        if (!inside(Mth.floor(event.getX()), Mth.floor(event.getZ())) ||
                event.getLevel().getLevel().dimension() != Level.OVERWORLD)
            return false;
        var mob = event.getEntity();
        if (mob.getType().getCategory() != MobCategory.MONSTER && !(mob instanceof Enemy)) return false;
        return switch (reason) {
            case NATURAL, CHUNK_GENERATION, PATROL, REINFORCEMENT, EVENT, JOCKEY -> true;
            default -> false;
        };
    }

    @SubscribeEvent
    public static void checkSpawn(MobSpawnEvent.PositionCheck event) {
        if (protectedSpawn(event, event.getSpawnType())) event.setResult(Event.Result.DENY);
    }

    // 巡逻队等特殊生成器可能跳过位置检查。保留刷怪笼、指令、刷怪蛋与主动召唤。
    @SubscribeEvent
    public static void finalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (protectedSpawn(event, event.getSpawnType())) event.setSpawnCancelled(true);
    }

    static void place(ChunkAccess chunk) {
        int left = chunk.getPos().getMinBlockX();
        int north = chunk.getPos().getMinBlockZ();

        var pos = new BlockPos.MutableBlockPos();
        for (int z = north; z < north + 16; z++) {
            for (int x = left; x < left + 16; x++) {
                int dx = Math.max(0, Math.max(X - x, x - (X + WIDTH - 1)));
                int dz = Math.max(0, Math.max(Z - z, z - (Z + DEPTH - 1)));
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance >= BORDER) continue;
                grade(chunk, pos, x, z, distance);
            }
        }
        if (left + 15 >= X && left < X + WIDTH && north + 15 >= Z && north < Z + DEPTH) {
            PicnicScene.place(chunk);
        }
    }

    // 用实际地表做平滑过渡，避免海上悬空或山体穿模。保留地下洞穴与矿层。
    private static void grade(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, double distance) {
        int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        int ground = top;
        while (ground > chunk.getMinBuildHeight()) {
            var state = chunk.getBlockState(pos.set(x, ground, z));
            if (state.blocksMotion() && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS)) break;
            ground--;
        }
        double t = distance / BORDER;
        int target = Y + (int) Math.round((ground - Y) * t * t * (3 - 2 * t));
        if (distance > BORDER / 2 && target == ground) return;
        // 水下过渡保留水面；蓝图内部的空气也必须清干净。
        int clearAbove = distance > 0 && ground < 63 ? Math.max(target, 62) : target;
        for (int y = top; y > clearAbove; y--) {
            pos.set(x, y, z);
            var state = chunk.getBlockState(pos);
            if (!state.isAir()) {
                if (state.hasBlockEntity()) chunk.removeBlockEntity(pos);
                chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), false);
            }
        }
        int start = Math.max(chunk.getMinBuildHeight(), Math.min(ground + 1, target - 3));
        for (int y = start; y <= target; y++) {
            pos.set(x, y, z);
            var block = y < target - 3 ? Blocks.STONE : y == target && y >= 63 ? Blocks.GRASS_BLOCK : Blocks.DIRT;
            if (chunk.getBlockState(pos).hasBlockEntity()) chunk.removeBlockEntity(pos);
            chunk.setBlockState(pos, block.defaultBlockState(), false);
        }
    }
}
