package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import com.magicbee.ctnhmana.registry.CMBlocks;

/** 大型遗址完成后，在荒野仍然裸露的草皮上散布断轨和零星植被。 */
final class BurialDebrisFeature extends Feature<NoneFeatureConfiguration> {

    BurialDebrisFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (!level.getLevel().dimension().equals(Alfheim.LEVEL)) return false;
        var random = context.random();
        int x = context.origin().getX() & ~15;
        int z = context.origin().getZ() & ~15;
        boolean placed = false;
        if (random.nextInt(32) == 0) {
            for (int attempt = 0; attempt < 4 && !placed; attempt++) {
                placed = brokenTrack(level, random, x, z);
            }
        }

        // 保留大片空地，每簇在七格见方的范围内散开。
        if (random.nextInt(3) != 0) return placed;
        int cx = x + 3 + random.nextInt(10);
        int cz = z + 3 + random.nextInt(10);
        int count = 2 + random.nextInt(4);
        for (int i = 0; i < count; i++) {
            var pos = surface(level, cx + random.nextInt(7) - 3, cz + random.nextInt(7) - 3);
            if (!openGrass(level, pos)) continue;
            var plant = random.nextInt(4) == 0 ? Blocks.DEAD_BUSH.defaultBlockState() :
                    CMBlocks.VOID_GRASS.get().defaultBlockState();
            if (plant.canSurvive(level, pos)) placed |= level.setBlock(pos, plant, 2);
        }
        return placed;
    }

    private static boolean brokenTrack(WorldGenLevel level, RandomSource random, int x, int z) {
        var direction = random.nextBoolean() ? Direction.EAST : Direction.SOUTH;
        var shape = direction == Direction.EAST ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH;
        var rail = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, shape);
        int first = 3 + random.nextInt(3);
        int second = 2 + random.nextInt(3);
        int gap = 1 + random.nextInt(2);
        int shift = random.nextInt(3) - 1;
        int along = 1 + random.nextInt(15 - first - gap - second);
        int across = 2 + random.nextInt(12);
        var start = surface(level, x + (direction == Direction.EAST ? along : across),
                z + (direction == Direction.EAST ? across : along));
        // 两截轨道都要有完整支撑，避免跨坡悬空或在遗址上留下孤立的一格轨道。
        var positions = new BlockPos[first + second];
        for (int i = 0; i < positions.length; i++) {
            var pos = i < first ? start.relative(direction, i) :
                    start.relative(direction, i + gap).relative(direction.getClockWise(), shift);
            if (!openGrass(level, pos) || !rail.canSurvive(level, pos)) return false;
            positions[i] = pos;
        }
        for (var pos : positions) level.setBlock(pos, rail, 2);
        return true;
    }

    private static BlockPos surface(WorldGenLevel level, int x, int z) {
        return new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
    }

    private static boolean openGrass(WorldGenLevel level, BlockPos pos) {
        var soil = level.getBlockState(pos.below());
        return (soil.is(CMBlocks.WITHERED_ELVEN_GRASS_BLOCK.get()) ||
                soil.is(CMBlocks.ERODED_ELVEN_GRASS_BLOCK.get())) &&
                level.isEmptyBlock(pos) && level.getBiome(pos).is(Alfheim.BURIAL_WILDS);
    }
}
