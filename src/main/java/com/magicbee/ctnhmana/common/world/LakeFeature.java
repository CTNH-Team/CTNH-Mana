package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import com.magicbee.ctnhmana.registry.CMBlocks;
import vazkii.botania.common.block.BotaniaBlocks;

/** 按实际水线装饰浅滩与草岸，矿脉由 GT 的活石矿层统一生成。 */
public final class LakeFeature extends Feature<NoneFeatureConfiguration> {

    LakeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var random = context.random();
        var origin = context.origin();
        // 1.20.1 的 Level 默认水位为 63。按维度生成器取水位，最上层水源在 sea - 1。
        int sea = context.chunkGenerator().getSeaLevel();
        boolean changed = placeShorePlants(level, origin, sea, random);
        boolean altar = false;
        // 同时在相邻平原调用此地物，保证跨群系的水岸也有装饰。仅检查水面附近的两层。
        for (int i = 0; i < 48; i++) {
            int x = origin.getX() + random.nextInt(16);
            int z = origin.getZ() + random.nextInt(16);
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
            if (y < sea || y > sea + 1) continue;
            var pos = new BlockPos(x, y, z);
            if (!level.isEmptyBlock(pos) || !level.getBlockState(pos.below()).is(CMBlocks.ELVEN_GRASS_BLOCK.get()))
                continue;
            if (!nearWater(level, pos.atY(sea - 1), false)) continue;
            boolean placeAltar = !altar && random.nextInt(28) == 0;
            if (!placeAltar && !nearWater(level, pos.atY(sea - 1), true)) continue;
            var block = placeAltar ? BotaniaBlocks.livingrockAltar : CMBlocks.ELVEN_ALOE.get();
            level.setBlock(pos, block.defaultBlockState(), 2);
            if (!placeAltar) aloeCluster(level, pos, sea, random);
            altar |= placeAltar;
            changed = true;
        }

        changed |= placeSparklingGrass(level, origin, sea, random);
        return changed;
    }

    // 以湖床高度为准沿坡面成丛生长。两格都要是水，避免覆盖已有水生植物。
    private static boolean placeSparklingGrass(WorldGenLevel level, BlockPos origin, int sea, RandomSource random) {
        var grass = CMBlocks.SPARKLING_GRASS.get().defaultBlockState();
        boolean changed = false;
        for (int group = 0; group < 3; group++) {
            int cx = origin.getX() + 2 + random.nextInt(12);
            int cz = origin.getZ() + 2 + random.nextInt(12);
            if (level.getHeight(Heightmap.Types.OCEAN_FLOOR, cx, cz) > sea - 2) continue;
            for (int i = 0; i < 8; i++) {
                int x = cx + random.nextInt(5) - 2;
                int z = cz + random.nextInt(5) - 2;
                int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                if (y > sea - 2) continue;
                var pos = new BlockPos(x, y, z);
                if (!level.getBlockState(pos).is(Blocks.WATER) || !level.getBlockState(pos.above()).is(Blocks.WATER) ||
                        !grass.canSurvive(level, pos))
                    continue;
                DoublePlantBlock.placeAt(level, grass, pos, 2);
                changed = true;
            }
        }
        return changed;
    }

    private static boolean placeShorePlants(WorldGenLevel level, BlockPos origin, int sea, RandomSource random) {
        // 以奇数步长遍历 16×16 水面，每列至多检查一次，窄浅滩也不会被随机抽样漏掉。
        int start = random.nextInt(256);
        int step = 2 * random.nextInt(128) + 1;
        int clusters = 0;
        int flowers = 0;
        var flower = CMBlocks.ORNAMENTAL_HYDROANGEAS.get().defaultBlockState();
        var pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 256 && (clusters < 3 || flowers < 2); i++) {
            int index = (start + i * step) & 255;
            pos.set(origin.getX() + (index & 15), sea - 1, origin.getZ() + (index >> 4));
            if (level.getBlockState(pos).is(Blocks.WATER)) {
                if (clusters < 3 && !level.getFluidState(pos.below()).isSource() &&
                        reedCluster(level, pos, random))
                    clusters++;
                continue;
            }

            // 给水绣球单独留出岸边位置，不与芦荟争抢同一次随机抽样。
            if (flowers >= 2) continue;
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ());
            if (y < sea || y > sea + 2) continue;
            var shore = pos.atY(y);
            if (level.isEmptyBlock(shore) && level.getBlockState(shore.below()).is(CMBlocks.ELVEN_GRASS_BLOCK.get()) &&
                    nearWater(level, pos, false) && flower.canSurvive(level, shore) &&
                    level.setBlock(shore, flower, 2))
                flowers++;
        }
        return clusters > 0 || flowers > 0;
    }

    // 沿一格深的浅滩连片生长，下半株保留水源，上半株露出水面。
    private static boolean reedCluster(WorldGenLevel level, BlockPos origin, RandomSource random) {
        var reed = CMBlocks.ELVEN_REED.get().defaultBlockState();
        var pos = origin;
        int count = 0;
        for (int attempt = 0; attempt < 12 && count < 5; attempt++) {
            var next = attempt == 0 ? pos : pos.relative(Direction.Plane.HORIZONTAL.getRandomDirection(random));
            if (!level.getBlockState(next).is(Blocks.WATER) || !level.getFluidState(next).isSource() ||
                    !level.isEmptyBlock(next.above()) || !reed.canSurvive(level, next)) {
                if (attempt == 0) return false;
                continue;
            }
            DoublePlantBlock.placeAt(level, reed, next, 2);
            pos = next;
            count++;
        }
        return count > 0;
    }

    // 从临水的母株沿平缓草岸向陆地延伸，不覆盖已有植物和花药台。
    private static void aloeCluster(WorldGenLevel level, BlockPos origin, int sea, RandomSource random) {
        for (int i = 0; i < 6; i++) {
            int x = origin.getX() + random.nextInt(5) - 2;
            int z = origin.getZ() + random.nextInt(5) - 2;
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
            if (y < sea || y > sea + 2) continue;
            var pos = new BlockPos(x, y, z);
            if (level.isEmptyBlock(pos) && level.getBlockState(pos.below()).is(CMBlocks.ELVEN_GRASS_BLOCK.get())) {
                level.setBlock(pos, CMBlocks.ELVEN_ALOE.get().defaultBlockState(), 2);
            }
        }
    }

    private static boolean nearWater(WorldGenLevel level, BlockPos pos, boolean shallow) {
        for (var direction : Direction.Plane.HORIZONTAL) {
            for (int distance = 1; distance <= 2; distance++) {
                var water = pos.relative(direction, distance);
                if (!level.getFluidState(water).is(FluidTags.WATER)) continue;
                if (!shallow || !level.getFluidState(water.below(2)).is(FluidTags.WATER)) return true;
            }
        }
        return false;
    }
}
