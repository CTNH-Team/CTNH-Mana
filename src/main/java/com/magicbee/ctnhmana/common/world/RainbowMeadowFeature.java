package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

import com.magicbee.ctnhmana.registry.CMBlocks;
import vazkii.botania.common.block.BotaniaBlocks;

/** 在坡面逐列选取空地。色带使用世界种子，花朵疏密和高矮使用地物的区块随机源。 */
final class RainbowMeadowFeature extends Feature<NoneFeatureConfiguration> {

    private static final DyeColor[] COLORS = {
            DyeColor.RED, DyeColor.ORANGE, DyeColor.YELLOW, DyeColor.LIME,
            DyeColor.GREEN, DyeColor.CYAN, DyeColor.LIGHT_BLUE, DyeColor.BLUE,
            DyeColor.PURPLE, DyeColor.MAGENTA, DyeColor.PINK, DyeColor.WHITE,
            DyeColor.LIGHT_GRAY, DyeColor.GRAY, DyeColor.BLACK, DyeColor.BROWN
    };

    RainbowMeadowFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var random = context.random();
        var origin = context.origin();
        var bands = new SimplexNoise(RandomSource.create(level.getSeed()));
        boolean changed = false;
        for (int dx = 0; dx < 16; dx++) {
            for (int dz = 0; dz < 16; dz++) {
                int roll = random.nextInt(100);
                if (roll >= 43) continue;
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                var pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
                if (!level.getBiome(pos).is(Alfheim.RAINBOW_MEADOW) || !level.isEmptyBlock(pos) ||
                        !level.getBlockState(pos.below()).is(CMBlocks.ELVEN_GRASS_BLOCK.get())) continue;
                if (roll < 14) {
                    changed |= level.setBlock(pos, CMBlocks.RAINBOW_PETALS.get().defaultBlockState(), 2);
                    continue;
                }

                // 小幅混入相邻色，让花带边缘自然交错，避免区块间出现直线接缝。
                double hue = bands.getValue(x / 80.0, z / 80.0) * 9 + 5 + random.nextDouble() * 0.65;
                var color = COLORS[Math.floorMod((int) Math.floor(hue), COLORS.length)];
                if (random.nextInt(10) == 0 && level.isEmptyBlock(pos.above())) {
                    DoublePlantBlock.placeAt(level, BotaniaBlocks.getDoubleFlower(color).defaultBlockState(), pos, 2);
                    changed = true;
                } else {
                    changed |= level.setBlock(pos, BotaniaBlocks.getFlower(color).defaultBlockState(), 2);
                }
            }
        }
        return changed;
    }
}
