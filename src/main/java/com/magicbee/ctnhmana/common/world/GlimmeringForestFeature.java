package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.blockentity.PixieHomeBlockEntity;
import com.magicbee.ctnhmana.registry.CMBlocks;
import vazkii.botania.common.block.BotaniaBlocks;

/** 借用巨杉生成器的树冠和树干，仅在确实长成的树上添加挂屋。 */
final class GlimmeringForestFeature extends Feature<NoneFeatureConfiguration> {

    GlimmeringForestFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var origin = context.origin();
        var random = context.random();
        var tree = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .get(CTNHMana.id("glimmering_spruce"));
        if (tree == null) return false;
        boolean changed = false;
        for (int i = 0; i < 7; i++) {
            var pos = ground(level, origin, random);
            if (pos == null || !tree.place(level, context.chunkGenerator(), random, pos)) continue;
            changed = true;
            if (random.nextInt(4) == 0) hangHome(level, pos, random);
        }
        if (random.nextBoolean()) {
            for (int i = 0; i < 4; i++) {
                var pos = ground(level, origin, random);
                if (pos != null && fallenLog(level, pos, random)) {
                    changed = true;
                    break;
                }
            }
        }
        // 小片出露的微光石沿林地地表起伏，不覆盖树根和倒木。
        for (int i = 0; i < 2; i++) {
            var pos = ground(level, origin, random);
            if (pos == null) continue;
            for (var p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
                if (p.distManhattan(pos) == 2 && random.nextInt(3) != 0) continue;
                if (level.isEmptyBlock(p) && level.getBlockState(p.below()).is(CMBlocks.ELVEN_GRASS_BLOCK.get())) {
                    level.setBlock(p.below(), BotaniaBlocks.shimmerrock.defaultBlockState(), 2);
                    changed = true;
                }
            }
        }
        return changed;
    }

    private static BlockPos ground(WorldGenLevel level, BlockPos origin, RandomSource random) {
        var pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                origin.offset(random.nextInt(16), 0, random.nextInt(16)));
        return level.getBiome(pos).is(Alfheim.GLIMMERING_FOREST) &&
                level.getBlockState(pos.below()).is(CMBlocks.ELVEN_GRASS_BLOCK.get()) ? pos : null;
    }

    private static void hangHome(WorldGenLevel level, BlockPos base, RandomSource random) {
        var direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (int i = 0; i < 4; i++) {
            if (tryHang(level, base.above(5 + random.nextInt(5)), direction)) return;
            direction = direction.getClockWise();
        }
    }

    private static boolean tryHang(WorldGenLevel level, BlockPos trunk, Direction direction) {
        // 巨杉树干是 2×2，东、南两面的外沿比生成原点多一格。
        if (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE) trunk = trunk.relative(direction);
        var branch = trunk.relative(direction);
        var pos = branch.below();
        if (!level.getBlockState(trunk).is(BotaniaBlocks.dreamwoodLogGlimmering) ||
                !level.isEmptyBlock(branch) || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.below()))
            return false;
        level.setBlock(branch, BotaniaBlocks.dreamwoodLogGlimmering.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, direction.getAxis()), 2);
        level.setBlock(pos, CMBlocks.PIXIE_HOME.get().defaultBlockState(), 2);
        if (level.getBlockEntity(pos) instanceof PixieHomeBlockEntity home) home.seed();
        return true;
    }

    private static boolean fallenLog(WorldGenLevel level, BlockPos start, RandomSource random) {
        var side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int length = 3 + random.nextInt(4);
        for (int i = 0; i < length; i++) {
            var pos = start.relative(side, i);
            if (!level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above()) ||
                    !level.getBlockState(pos.below()).is(CMBlocks.ELVEN_GRASS_BLOCK.get()))
                return false;
        }
        var log = BotaniaBlocks.dreamwoodLogGlimmering.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, side.getAxis());
        int cluster = random.nextInt(length - 1);
        for (int i = 0; i < length; i++) {
            var pos = start.relative(side, i);
            level.setBlock(pos, log, 2);
            if (i == cluster || i == cluster + 1) {
                var mushroom = BotaniaBlocks.getMushroom(DyeColor.byId(random.nextInt(16)));
                level.setBlock(pos.above(), mushroom.defaultBlockState(), 2);
            }
        }
        return true;
    }
}
