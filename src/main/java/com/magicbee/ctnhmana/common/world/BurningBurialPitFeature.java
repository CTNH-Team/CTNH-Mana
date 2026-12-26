package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

import com.magicbee.ctnhmana.registry.CMBlocks;

import java.util.List;

/** 众神死亡的荒野。先切出弹坑，随后生成的世界树根与断枝可以横跨坑口。 */
final class BurningBurialPitFeature extends Feature<NoneFeatureConfiguration> {

    private record Pit(int x, int z, int radiusX, int radiusZ, int depth) {}

    // 固定布局，避开中央树干和南侧裂口。
    private static final List<Pit> PITS = List.of(
            new Pit(85, 46, 13, 10, 7),
            new Pit(91, -20, 21, 16, 11),
            new Pit(37, -90, 10, 13, 6),
            new Pit(-55, -81, 16, 12, 8),
            new Pit(-103, 11, 19, 22, 12),
            new Pit(-76, 42, 9, 8, 5),
            new Pit(-26, 104, 17, 13, 9),
            new Pit(66, 92, 11, 15, 7),
            new Pit(12, -111, 12, 10, 7),
            new Pit(-26, -113, 10, 12, 6),
            new Pit(-99, -89, 14, 11, 9),
            new Pit(-112, -36, 12, 14, 8),
            new Pit(-91, 99, 15, 10, 7),
            new Pit(14, 94, 12, 16, 8),
            new Pit(116, 9, 10, 12, 6),
            new Pit(104, -73, 13, 11, 8));
    private static final ImprovedNoise SCARS = new ImprovedNoise(RandomSource.create(0xB071A1L));

    BurningBurialPitFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (!level.getLevel().dimension().equals(Alfheim.LEVEL)) return false;
        int minX = context.origin().getX() & ~15;
        int minZ = context.origin().getZ() & ~15;
        boolean changed = false;
        var site = BurialSite.locate(level.getSeed(), minX, minZ);
        if (site != null && site.kind() == BurialSite.Kind.PIT) {
            changed = placePit(level, minX, minZ,
                    new Pit(site.x(), site.z(), site.radiusX(), site.radiusZ(), site.depth()));
        }
        var extra = BurialSite.extraPit(level.getSeed(), minX, minZ, site);
        if (extra != null) {
            changed |= placePit(level, minX, minZ,
                    new Pit(extra.x(), extra.z(), extra.radiusX(), extra.radiusZ(), extra.depth()));
        }
        if (Math.abs(minX) <= 144 && Math.abs(minZ) <= 144) {
            for (var pit : PITS) changed |= placePit(level, minX, minZ, pit);
        }
        return changed;
    }

    private static boolean placePit(WorldGenLevel level, int minX, int minZ, Pit pit) {
        boolean changed = false;
        int left = Math.max(minX, pit.x - pit.radiusX - 3);
        int right = Math.min(minX + 15, pit.x + pit.radiusX + 3);
        int north = Math.max(minZ, pit.z - pit.radiusZ - 3);
        int south = Math.min(minZ + 15, pit.z + pit.radiusZ + 3);
        if (left > right || north > south) return false;
        var cursor = new BlockPos.MutableBlockPos();
        for (int x = left; x <= right; x++) {
            for (int z = north; z <= south; z++) {
                double dx = (double) (x - pit.x) / pit.radiusX;
                double dz = (double) (z - pit.z) / pit.radiusZ;
                double distance = Math.sqrt(dx * dx + dz * dz);
                // 用世界坐标扭曲边缘，避免跨区块时轮廓或火带突然断开。
                double radial = distance * (1 + 0.14 * SCARS.noise(x * 0.18, 0, z * 0.18));
                if (radial > 1) continue;
                if (!level.getBiome(cursor.set(x, 74, z)).is(Alfheim.BURIAL_WILDS)) continue;
                carve(level, cursor, x, z, radial, pit.depth);
                changed = true;
            }
        }
        return changed;
    }

    private static void carve(WorldGenLevel level, BlockPos.MutableBlockPos cursor, int x, int z,
                              double radial, int depth) {
        int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        // 外圈保留一圈隆起的枯土。若原地表在湖下，用岩石填到水线以封住侧向来水。
        double bowl = Mth.smoothstep(Mth.clamp((0.84 - radial) / 0.74, 0, 1));
        int rim = radial > 0.78 && radial < 0.95 ? 1 : 0;
        int floor = Math.max(level.getMinBuildHeight() + 5, surface + rim - (int) Math.round(depth * bowl));
        for (int y = surface; y > floor; y--) {
            level.setBlock(cursor.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
        }
        var rock = CMBlocks.ERODED_LIVINGROCK.get().defaultBlockState();
        for (int y = Math.min(ground, floor - 2); y < floor; y++) {
            level.setBlock(cursor.set(x, y, z), rock, 2);
        }

        double patch = SCARS.noise(x * 0.24, 11, z * 0.24);
        double cinders = SCARS.noise(x * 0.69, 37, z * 0.69);
        var cap = CMBlocks.WITHERED_ELVEN_GRASS_BLOCK.get().defaultBlockState();
        boolean fire = false;
        if (radial < 0.12 || radial < 0.7 && patch > 0.16) {
            cap = Blocks.NETHERRACK.defaultBlockState();
            fire = radial < 0.08 || cinders > 0.04;
        } else if (patch < -0.38) {
            cap = CMBlocks.ERODED_ELVEN_GRASS_BLOCK.get().defaultBlockState();
        } else if (radial < 0.5 || radial < 0.82 && cinders < -0.08) {
            cap = rock;
        }
        level.setBlock(cursor.set(x, floor, z), cap, 2);
        if (fire) level.setBlock(cursor.set(x, floor + 1, z), Blocks.FIRE.defaultBlockState(), 2);
    }
}
