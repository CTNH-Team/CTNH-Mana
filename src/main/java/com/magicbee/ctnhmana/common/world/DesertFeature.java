package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import com.magicbee.ctnhmana.common.blockentity.PixieHomeBlockEntity;
import com.magicbee.ctnhmana.common.blocks.IridescentClusterBlock;
import com.magicbee.ctnhmana.registry.CMBlocks;
import vazkii.botania.common.block.BotaniaBlocks;

/** 荒漠沙丘上的迷彩仙人掌，以及中心绿洲的池塘和祭坛。 */
final class DesertFeature extends Feature<NoneFeatureConfiguration> {

    DesertFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (!level.getLevel().dimension().equals(Alfheim.LEVEL)) return false;
        int minX = context.origin().getX() & ~15;
        int minZ = context.origin().getZ() & ~15;
        var center = DesertBasin.nearestOasis(DesertBasin.center(minX, minZ), minX + 8, minZ + 8);
        var random = context.random();
        boolean placed = false;
        if (Math.abs(minX + 8 - center.getX()) <= 36 && Math.abs(minZ + 8 - center.getZ()) <= 36) {
            for (int x = minX; x < minX + 16; x++) {
                for (int z = minZ; z < minZ + 16; z++) {
                    int dx = x - center.getX();
                    int dz = z - center.getZ();
                    var bank = new BlockPos(x, 74, z);
                    if (!level.getBiome(bank).is(Alfheim.DESERT_OASIS)) continue;
                    // 每列独立计算同一条岸线，分区块放置时不会多出水墙或重复的祭坛。
                    double angle = Math.atan2(dz, dx);
                    double shore = 1 + 0.09 * Math.sin(3 * angle) + 0.06 * Math.cos(5 * angle);
                    double distance = Math.sqrt(dx * dx / 289.0 + dz * dz / 144.0) / shore;
                    if (distance < 1) {
                        pool(level, bank, distance);
                        placed = true;
                    } else if (dx == 21 && Math.abs(dz) == 2) {
                        var altar = dz < 0 ? BotaniaBlocks.runeAltar : BotaniaBlocks.desertAltar;
                        level.setBlock(bank, BotaniaBlocks.livingrock.defaultBlockState(), 2);
                        level.setBlock(bank.above(), altar.defaultBlockState(), 2);
                        placed = true;
                    } else if (oasisHome(level, bank, dx + 21, dz - 3) ||
                            oasisHome(level, bank, dx - 7, dz + 16)) {
                                placed = true;
                            } else
                        if (distance < 1.35 && random.nextInt(9) == 0) {
                            var aloe = CMBlocks.ELVEN_ALOE.get().defaultBlockState();
                            if (level.isEmptyBlock(bank.above()) && aloe.canSurvive(level, bank.above())) {
                                placed |= level.setBlock(bank.above(), aloe, 2);
                            }
                        }
                }
            }
        }

        // 绿洲以外的沙丘仍有野生晶簇，不再生成沙屋。
        if (random.nextInt(5) == 0) {
            int x = minX + 5 + random.nextInt(6);
            int z = minZ + 5 + random.nextInt(6);
            var pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
            if (sandSurface(level, pos)) {
                for (int i = 0; i < 7; i++) {
                    int px = x + random.nextInt(9) - 4;
                    int pz = z + random.nextInt(9) - 4;
                    var crystal = new BlockPos(px, level.getHeight(Heightmap.Types.WORLD_SURFACE, px, pz), pz);
                    if (sandSurface(level, crystal)) {
                        level.setBlock(crystal, CMBlocks.IRIDESCENT_CLUSTER.get().defaultBlockState()
                                .setValue(IridescentClusterBlock.AGE, random.nextInt(3)), 2);
                    }
                }
                placed = true;
            }
        }

        var cactus = CMBlocks.CAMOUFLAGE_CACTUS.get().defaultBlockState();
        for (int i = 0; i < 2; i++) {
            if (random.nextInt(3) != 0) continue;
            int x = minX + 1 + random.nextInt(14);
            int z = minZ + 1 + random.nextInt(14);
            var pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
            if (!sandSurface(level, pos)) continue;
            int height = 1 + random.nextInt(3);
            for (int h = 0; h < height; h++) {
                var part = pos.above(h);
                if (!level.isEmptyBlock(part) || !cactus.canSurvive(level, part)) break;
                placed |= level.setBlock(part, cactus, 2);
            }
        }
        return placed;
    }

    // 西岸、北岸各一户。按相对坐标逐列铺设晶砂和晶簇，跨区块也能落在住户的采集范围内。
    private static boolean oasisHome(WorldGenLevel level, BlockPos bank, int x, int z) {
        boolean house = x == 0 && z == 0;
        boolean cluster = (x == -3 && z == 1) || (x == 2 && z == -2) || (x == -1 && z == -3);
        if (!house && !cluster) return false;
        var pos = bank.above();
        if (!level.isEmptyBlock(pos) || !level.getBiome(pos).is(Alfheim.DESERT_OASIS)) return false;
        level.setBlock(bank, CMBlocks.IRIDESCENT_SAND.getDefaultState(), 2);
        if (house) {
            level.setBlock(pos, CMBlocks.SAND_PIXIE_HOME.getDefaultState(), 2);
            if (level.getBlockEntity(pos) instanceof PixieHomeBlockEntity home) home.seed();
        } else {
            level.setBlock(pos, CMBlocks.IRIDESCENT_CLUSTER.getDefaultState()
                    .setValue(IridescentClusterBlock.AGE, Math.floorMod(x + z, 3)), 2);
        }
        return true;
    }

    private static boolean sandSurface(WorldGenLevel level, BlockPos pos) {
        return level.getBiome(pos).is(Alfheim.IRIDESCENT_DESERT) &&
                level.getBlockState(pos.below()).is(CMBlocks.IRIDESCENT_SAND.get());
    }

    private static void pool(WorldGenLevel level, BlockPos bank, double distance) {
        int depth = 1 + Mth.floor(4 * (1 - distance * distance));
        var bed = bank.below(depth);
        level.setBlock(bed.below(), CMBlocks.IRIDESCENT_SANDSTONE.get().defaultBlockState(), 2);
        level.setBlock(bed, CMBlocks.IRIDESCENT_SAND.get().defaultBlockState(), 2);
        for (int h = 1; h <= depth; h++) level.setBlock(bed.above(h), Blocks.WATER.defaultBlockState(), 2);
    }
}
