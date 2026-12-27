package com.magicbee.ctnhmana.common.world;

import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTMaterialBlocks;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.registry.CMBlocks;

/** 众神死亡的荒野。按同一遗址的局部坐标分区块生成，不跨区块开挖。 */
final class BattlefieldRuinsFeature extends Feature<NoneFeatureConfiguration> {

    BattlefieldRuinsFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (!level.getLevel().dimension().equals(Alfheim.LEVEL)) return false;
        int x = context.origin().getX() & ~15;
        int z = context.origin().getZ() & ~15;
        var site = BurialSite.locate(level.getSeed(), x, z);
        if (site == null) return false;
        if (site.kind() == BurialSite.Kind.PYLON) {
            return site.x() == x + 8 && site.z() == z + 8 && pylon(level, site, context.random());
        }
        if (site.kind() != BurialSite.Kind.TRENCH && site.kind() != BurialSite.Kind.IMPACT) return false;
        if (Math.abs(x + 8 - site.x()) > 32 || Math.abs(z + 8 - site.z()) > 32) return false;

        var axis = site.rotation().rotate(Direction.EAST);
        boolean placed = false;
        for (int px = x; px < x + 16; px++) {
            for (int pz = z; pz < z + 16; pz++) {
                int dx = px - site.x();
                int dz = pz - site.z();
                int u = dx * axis.getStepX() + dz * axis.getStepZ();
                int v = dz * axis.getStepX() - dx * axis.getStepZ();
                if (site.kind() == BurialSite.Kind.TRENCH) {
                    int half = 14 + site.depth();
                    int offset = v - (int) Math.round(2.3 * Math.sin(u * 0.32));
                    if (Math.abs(u) > half || Math.abs(offset) > 2) continue;
                    var ground = ground(level, px, pz);
                    if (ground != null) {
                        trench(level, ground, u, offset, half, axis, context.random());
                        placed = true;
                    }
                } else {
                    // 熔融边缘随极角起伏，玻璃沿放射状裂纹伸出坑沿。
                    double angle = Math.atan2(v, u);
                    double radius = 6 + site.depth() * 0.55 + 1.6 * Math.cos(7 * angle) + Math.sin(11 * angle);
                    double distance = Math.sqrt(u * u + 1.5 * v * v) / radius;
                    if (distance > 1) continue;
                    var ground = ground(level, px, pz);
                    if (ground != null) {
                        impact(level, ground, distance, context.random());
                        placed = true;
                    }
                }
            }
        }
        return placed;
    }

    private static BlockPos ground(WorldGenLevel level, int x, int z) {
        var pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
        var soil = level.getBlockState(pos);
        if (!level.getBiome(pos).is(Alfheim.BURIAL_WILDS) ||
                !(soil.is(CMBlocks.WITHERED_ELVEN_GRASS_BLOCK.get()) ||
                        soil.is(CMBlocks.ERODED_ELVEN_GRASS_BLOCK.get())))
            return null;
        return pos;
    }

    private static void trench(WorldGenLevel level, BlockPos pos, int u, int offset, int half,
                               Direction axis, RandomSource random) {
        // 两端逐级出土。唯一的补给桶在中心区块侧壁，朝向通道。
        int depth = Math.min(3, half - Math.abs(u) + 1);
        if (Math.abs(offset) == 2) {
            if (u == 0 && offset == 2) {
                var barrel = pos.below();
                level.setBlock(barrel, Blocks.BARREL.defaultBlockState()
                        .setValue(BarrelBlock.FACING, axis.getCounterClockWise()), 2);
                RandomizableContainerBlockEntity.setLootTable(level, random, barrel,
                        CTNHMana.id("chests/abandoned_trench"));
            } else if (u % 5 == 0) {
                for (int i = 0; i < depth; i++) {
                    level.setBlock(pos.below(i), GTBlocks.CASING_STEEL_SOLID.get().defaultBlockState(), 2);
                }
                if (random.nextBoolean()) {
                    level.setBlock(pos.above(), CMBlocks.DAMAGED_ORICHALCOS_FRAME.get().defaultBlockState(), 2);
                }
            } else if (random.nextInt(3) == 0) {
                level.setBlock(pos.above(), Blocks.COARSE_DIRT.defaultBlockState(), 2);
            }
            return;
        }
        for (int i = 0; i < depth; i++) level.setBlock(pos.below(i), Blocks.AIR.defaultBlockState(), 2);
        var floor = random.nextInt(5) == 0 ? Blocks.GRAVEL : Blocks.COARSE_DIRT;
        level.setBlock(pos.below(depth), floor.defaultBlockState(), 2);
    }

    private static void impact(WorldGenLevel level, BlockPos pos, double distance, RandomSource random) {
        int depth = (int) (4 * (1 - distance * distance));
        for (int i = 0; i < depth; i++) level.setBlock(pos.below(i), Blocks.AIR.defaultBlockState(), 2);
        var floor = pos.below(depth);
        var rock = CMBlocks.ERODED_LIVINGROCK.get().defaultBlockState();
        if (distance < 0.31 || random.nextInt(6) == 0) {
            level.setBlock(floor, rock, 2);
        } else {
            level.setBlock(floor.below(), rock, 2);
            var glass = random.nextInt(4) == 0 ? Blocks.BLACK_STAINED_GLASS : Blocks.PURPLE_STAINED_GLASS;
            level.setBlock(floor, glass.defaultBlockState(), 2);
        }
    }

    private static boolean pylon(WorldGenLevel level, BurialSite site, RandomSource random) {
        var center = ground(level, site.x(), site.z());
        if (center == null) return false;
        var arm = site.rotation().rotate(Direction.EAST);
        var left = ground(level, site.x() - arm.getStepX(), site.z() - arm.getStepZ());
        var right = ground(level, site.x() + arm.getStepX(), site.z() + arm.getStepZ());
        if (left == null || right == null) return false;
        var frame = GTMaterialBlocks.MATERIAL_BLOCKS.get(TagPrefix.frameGt, GTMaterials.Steel).get()
                .defaultBlockState();
        var broken = CMBlocks.DAMAGED_ORICHALCOS_FRAME.get().defaultBlockState();
        int height = 9 + random.nextInt(5);
        // 双柱塔身，一侧横担断落。残存的绝缘子下悬着断线。
        for (int side : new int[] { -1, 1 }) {
            var base = side < 0 ? left : right;
            level.setBlock(base.above(), GTBlocks.CASING_STEEL_SOLID.get().defaultBlockState(), 2);
            for (int y = base.getY() + 2; y <= center.getY() + height; y++) {
                level.setBlock(base.atY(y), frame, 2);
            }
            int length = side == 1 ? 2 : 5;
            var crossbar = center.above(height);
            for (int i = 2; i <= length; i++) {
                level.setBlock(crossbar.relative(arm, i * side), i == length ? broken : frame, 2);
            }
            var tip = crossbar.relative(arm, side * length);
            level.setBlock(tip.below(), Blocks.WHITE_TERRACOTTA.defaultBlockState(), 2);
            int wire = side == 1 ? 2 : 4 + random.nextInt(3);
            for (int i = 2; i <= wire; i++) level.setBlock(tip.below(i), Blocks.CHAIN.defaultBlockState(), 2);
        }
        for (int h = height; h > 0; h -= 3) level.setBlock(center.above(h), frame, 2);
        level.setBlock(center.above(height + 1), broken, 2);
        for (int i = 3; i <= 6; i++) {
            var end = center.relative(arm, i);
            var base = ground(level, end.getX(), end.getZ());
            if (base != null) level.setBlock(base.above(), i == 3 ? broken : frame, 2);
        }
        return true;
    }
}
