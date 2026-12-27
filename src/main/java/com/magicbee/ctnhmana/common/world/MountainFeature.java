package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import com.magicbee.ctnhmana.registry.CMBlocks;
import vazkii.botania.common.block.BotaniaBlocks;
import vazkii.botania.common.block.BotaniaFlowerBlocks;

/** 山顶和地下共用一次装饰，定位实际洞顶、洞底，跳过山脚未掏空的部分。 */
final class MountainFeature extends Feature<NoneFeatureConfiguration> {

    MountainFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var random = context.random();
        var origin = context.origin();
        boolean changed = false;
        if (random.nextInt(3) == 0) {
            // 优先尝试大池，山脚空间不足时换位置并缩小一格。整圈池岸留在本区块内。
            for (int radius = 5; radius >= 4 && !changed; radius--) {
                int rim = radius + 1;
                int x = rim + random.nextInt(16 - 2 * rim);
                int z = rim + random.nextInt(16 - 2 * rim);
                changed = pond(level, origin.offset(x, 0, z), radius, random);
            }
        }
        for (int i = 0; i < 16; i++) {
            int x = origin.getX() + random.nextInt(16);
            int z = origin.getZ() + random.nextInt(16);
            if (i < 4) {
                var top = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
                if (stone(level, top) && level.getBiome(top).is(Alfheim.METAMORPHIC_MOUNTAINS) &&
                        level.isEmptyBlock(top.above()) && random.nextBoolean()) {
                    // 裸岩上只在异构花脚下保留一格可生长的土壤。
                    level.setBlock(top, CMBlocks.ELVEN_GRASS_BLOCK.get().defaultBlockState(), 2);
                    flower(level, top.above());
                    changed = true;
                }
            }
            var center = new BlockPos(x, 82, z);
            var floor = floor(level, center);
            if (floor == null) continue;
            if (i < 10) {
                var ceiling = center.above();
                while (ceiling.getY() < 115 && level.isEmptyBlock(ceiling)) ceiling = ceiling.above();
                int room = ceiling.getY() - floor.getY() - 3;
                if (room >= 2 && stone(level, ceiling)) {
                    int length = Math.min(room, 2 + random.nextInt(6));
                    for (int j = 1; j <= length; j++) {
                        var vine = j == length ? CMBlocks.ELVEN_BERRIES.get().defaultBlockState() :
                                CMBlocks.ELVEN_VINES.get().defaultBlockState();
                        level.setBlock(ceiling.below(j), vine.setValue(CaveVines.BERRIES,
                                j == length || random.nextInt(3) == 0), 2);
                    }
                    changed = true;
                }
            }
            // 按簇选择苔藓种类，避免两种绿色在洞底逐格交错。
            boolean glimmering = random.nextBoolean();
            var moss = glimmering ? CMBlocks.GLIMMERING_MOSS.get() : Blocks.MOSS_BLOCK;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (random.nextInt(4) == 0 || ((x + dx) >> 4) != (x >> 4) ||
                            ((z + dz) >> 4) != (z >> 4))
                        continue;
                    var ground = floor(level, center.offset(dx, 0, dz));
                    if (ground == null) continue;
                    level.setBlock(ground, moss.defaultBlockState(), 2);
                    if (random.nextInt(32) == 0) flower(level, ground.above());
                    else if (!glimmering && random.nextInt(6) == 0) {
                        level.setBlock(ground.above(), Blocks.MOSS_CARPET.defaultBlockState(), 2);
                    }
                    changed = true;
                }
            }
        }
        return changed;
    }

    private static void flower(WorldGenLevel level, BlockPos pos) {
        var flower = BotaniaFlowerBlocks.marimorphosis.defaultBlockState();
        if (flower.canSurvive(level, pos)) level.setBlock(pos, flower, 2);
    }

    private static boolean stone(WorldGenLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(BotaniaBlocks.biomeStoneMountain);
    }

    private static BlockPos floor(WorldGenLevel level, BlockPos center) {
        if (!level.isEmptyBlock(center) || !level.getBiome(center).is(Alfheim.DEEP_OASIS)) return null;
        var pos = center.below();
        while (pos.getY() > 67 && level.isEmptyBlock(pos)) pos = pos.below();
        return level.getBlockState(pos).is(CMBlocks.ELVEN_GRASS_BLOCK.get()) ? pos : null;
    }

    private static boolean pond(WorldGenLevel level, BlockPos center, int radius, RandomSource random) {
        // 先找到整圈岸线最低点，确认池底和侧壁连续后再开挖，避免向山外泄水。
        int rim = radius + 1;
        int low = 82;
        int high = 0;
        var ground = new BlockPos[2 * rim + 1][2 * rim + 1];
        for (int x = -rim; x <= rim; x++) {
            for (int z = -rim; z <= rim; z++) {
                if (x * x + z * z > rim * rim) continue;
                var pos = floor(level, center.offset(x, 0, z).atY(82));
                if (pos == null) return false;
                ground[x + rim][z + rim] = pos;
                low = Math.min(low, pos.getY());
                high = Math.max(high, pos.getY());
            }
        }
        if (high - low > 3) return false;
        for (var row : ground) {
            for (var pos : row) {
                if (pos == null) continue;
                // 最上层已由地表规则铺成精灵草，只检查草皮以下的岩层。
                for (int y = low - 2; y < pos.getY(); y++) {
                    if (!stone(level, pos.atY(y))) return false;
                }
            }
        }
        for (int x = -rim; x <= rim; x++) {
            for (int z = -rim; z <= rim; z++) {
                var pos = ground[x + rim][z + rim];
                if (pos == null) continue;
                if (x * x + z * z <= radius * radius) {
                    for (int y = pos.getY(); y > low; y--)
                        level.setBlock(pos.atY(y), Blocks.AIR.defaultBlockState(), 2);
                    level.setBlock(pos.atY(low), Blocks.WATER.defaultBlockState(), 2);
                    if (x * x + z * z <= (radius - 2) * (radius - 2)) {
                        level.setBlock(pos.atY(low - 1), Blocks.WATER.defaultBlockState(), 2);
                    }
                } else {
                    var bank = random.nextInt(4) == 0 ? BotaniaBlocks.enchantedSoil : CMBlocks.GLIMMERING_MOSS.get();
                    level.setBlock(pos, bank.defaultBlockState(), 2);
                }
            }
        }
        // 水面完成后沿浅水环分散放置，留出池心。每个池至少有一株。
        int start = random.nextInt(8);
        for (int i = 0; i < 8; i++) {
            if (i > 0 && random.nextInt(3) != 0) continue;
            double angle = (start + i) * Math.PI / 4;
            int x = (int) Math.round(Math.cos(angle) * (radius - 1));
            int z = (int) Math.round(Math.sin(angle) * (radius - 1));
            var pos = center.offset(x, 0, z).atY(low + 1);
            var lily = CMBlocks.OASIS_LILY.get().defaultBlockState();
            if (level.isEmptyBlock(pos) && lily.canSurvive(level, pos)) level.setBlock(pos, lily, 2);
        }
        return true;
    }
}
