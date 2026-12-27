package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import com.magicbee.ctnhmana.registry.CMBlocks;
import vazkii.botania.common.block.BotaniaBlocks;

import java.util.HashSet;
import java.util.Set;

/** 在地表生成后切出干谷，避免海平面以下自动灌水。植被生成完毕后再处理幸存的花丛。 */
final class GreatRiftFeature extends Feature<NoneFeatureConfiguration> {

    private final boolean decoration;

    GreatRiftFeature(boolean decoration) {
        super(NoneFeatureConfiguration.CODEC);
        this.decoration = decoration;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var origin = context.origin();
        int sea = context.chunkGenerator().getSeaLevel();
        var router = level.getLevel().getChunkSource().randomState().router();
        var cursor = new BlockPos.MutableBlockPos();
        boolean changed = false;
        for (int x = origin.getX(); x < origin.getX() + 16; x++) {
            for (int z = origin.getZ(); z < origin.getZ() + 16; z++) {
                var point = new DensityFunction.SinglePointContext(x, 0, z);
                double strength = router.erosion().compute(point);
                if (strength <= 0) continue;
                int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
                cursor.set(x, top, z);
                if (decoration) {
                    if (level.getBlockState(cursor).is(CMBlocks.ELVEN_GRASS_BLOCK.get())) {
                        changed |= scar(level, cursor.immutable(), context.random().nextInt(100));
                    }
                    continue;
                }
                if (top < sea) continue;
                double roughness = router.ridges().compute(point);
                // 外侧保留侵蚀草岸，随后约三格内陡降，再向谷心收成狭窄的深槽。
                double wall = Mth.smoothstep(Mth.clamp((strength - 0.2) / 0.35, 0, 1));
                double channel = Mth.clamp((strength - 0.55) / 0.45, 0, 1);
                double bed = 20 - 12 * channel + 5 * roughness;
                int floor = Math.max(6, (int) Math.round(Mth.lerp(wall, top, bed)));
                if (floor >= top) continue;
                for (int y = top; y > floor; y--) {
                    cursor.setY(y);
                    var state = level.getBlockState(cursor);
                    if (state.isAir()) continue;
                    if (!state.is(BotaniaBlocks.livingrock) && !state.is(Blocks.DIRT) &&
                            !state.is(CMBlocks.ELVEN_GRASS_BLOCK.get()) &&
                            !state.is(BotaniaBlocks.biomeStoneMountain) &&
                            !state.is(Blocks.SNOW_BLOCK) && !state.is(Blocks.SNOW))
                        break;
                    level.setBlock(cursor, Blocks.AIR.defaultBlockState(), 2);
                    changed = true;
                }
                // 岩层中留出倾斜的紫色侵蚀带，切开的洞穴保持畅通。
                for (int y = floor; y >= floor - 5; y--) {
                    cursor.setY(y);
                    if (!level.getBlockState(cursor).is(BotaniaBlocks.livingrock)) continue;
                    double seam = Math.sin(y * 0.54 + x * 0.13 + z * 0.09 + roughness * 6);
                    if (seam > 0.59 || context.random().nextInt(10) == 0) {
                        level.setBlock(cursor, CMBlocks.ERODED_LIVINGROCK.get().defaultBlockState(), 2);
                    }
                }
            }
        }
        return changed;
    }

    private static boolean scar(WorldGenLevel level, BlockPos pos, int roll) {
        var above = pos.above();
        var plant = level.getBlockState(above);
        boolean wither = roll < 55 && Flowers.TYPES.contains(plant.getBlock());
        if (!wither && (!plant.isAir() || roll >= 38)) return false;
        level.setBlock(pos, CMBlocks.ERODED_ELVEN_GRASS_BLOCK.get().defaultBlockState(), 2);
        if (wither) {
            if (plant.hasProperty(DoublePlantBlock.HALF) && level.getBlockState(above.above()).is(plant.getBlock())) {
                level.setBlock(above.above(), Blocks.AIR.defaultBlockState(), 2);
            }
            level.setBlock(above, CMBlocks.VOID_GRASS.get().defaultBlockState(), 2);
        }
        return true;
    }

    private static final class Flowers {

        private static final Set<Block> TYPES = new HashSet<>();

        static {
            for (var color : DyeColor.values()) {
                TYPES.add(BotaniaBlocks.getFlower(color));
                TYPES.add(BotaniaBlocks.getDoubleFlower(color));
            }
        }
    }
}
