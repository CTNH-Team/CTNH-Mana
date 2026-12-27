package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

import com.magicbee.ctnhmana.registry.CMBlocks;
import vazkii.botania.common.block.BotaniaBlocks;

/** 城内按统一规划建造，城外保留断续的旧街和低矮地基。 */
final class ForgottenTracesFeature extends Feature<NoneFeatureConfiguration> {

    private static final ImprovedNoise EROSION = new ImprovedNoise(RandomSource.create(0xF06707L));

    ForgottenTracesFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (!level.getLevel().dimension().equals(Alfheim.LEVEL)) return false;
        int minX = context.origin().getX() & ~15;
        int minZ = context.origin().getZ() & ~15;
        var city = new ForgottenCity(level, minX + 8, minZ + 8);
        boolean placed = false;
        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                if (city.buildColumn(x, z)) {
                    placed = true;
                    continue;
                }
                int u = Math.floorMod(x, 64);
                int v = Math.floorMod(z, 64);
                boolean road = u < 4 || v < 4;
                boolean wall = u >= 9 && u <= 24 && v >= 9 && v <= 21 &&
                        (u == 9 || u == 24 || v == 9 || v == 21);
                if (!road && !wall) continue;
                double trace = EROSION.noise(x * 0.055, 0, z * 0.055);
                if (trace < (road ? 0.08 : 0.19)) continue;
                var ground = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                if (!level.getBiome(ground).is(Alfheim.FORGOTTEN_LAND) ||
                        !level.getBlockState(ground).is(CMBlocks.FORGOTTEN_PATH.get()))
                    continue;
                var stone = trace > 0.38 ? CMBlocks.ERODED_LIVINGROCK.get() : BotaniaBlocks.livingrock;
                placed |= level.setBlock(ground, stone.defaultBlockState(), 2);
                if (wall && trace > 0.43) level.setBlock(ground.above(), stone.defaultBlockState(), 2);
            }
        }
        if (placed) city.furnish(minX, minZ);
        return placed;
    }
}
