package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

import com.magicbee.ctnhmana.common.world.WorldTreeShape.BurnPit;
import com.magicbee.ctnhmana.common.world.WorldTreeShape.Condition;
import com.magicbee.ctnhmana.common.world.WorldTreeShape.Crown;
import com.magicbee.ctnhmana.common.world.WorldTreeShape.FallenBranch;
import com.magicbee.ctnhmana.common.world.WorldTreeShape.Limb;
import com.magicbee.ctnhmana.common.world.WorldTreeShape.SurfaceRoot;
import com.magicbee.ctnhmana.registry.CMBlocks;

/** 在荒野中分区块拼接世界树。地标以世界原点为根，不跨区块读写。 */
final class WorldTreeFeature extends Feature<NoneFeatureConfiguration> {

    private static final int HEART_Y = WorldTreeCollapse.CENTER.getY();
    private static final int HEIGHT = 320;
    // 水平坐标按原型反向采样，避免直接放大方块产生两格宽的锯齿。高度和地下根系不缩放。
    private static final int WIDTH_SCALE = 2;
    private static final int EXTENT = 160 * WIDTH_SCALE;
    private static final ImprovedNoise SCARS = new ImprovedNoise(RandomSource.create(0x51CA7L));

    WorldTreeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        int x = context.origin().getX() & ~15;
        int z = context.origin().getZ() & ~15;
        if (x >= EXTENT || x < -EXTENT || z >= EXTENT || z < -EXTENT ||
                !context.level().getLevel().dimension().equals(Alfheim.LEVEL))
            return false;
        return new Slice(x, z).generate(context.level());
    }

    private static BlockState wood(Condition state, boolean root, Direction.Axis axis) {
        var block = switch (state) {
            case LIVING -> root ? CMBlocks.WORLD_TREE_ROOT : CMBlocks.WORLD_TREE_LOG;
            case SCORCHED -> root ? CMBlocks.SCORCHED_WORLD_TREE_ROOT : CMBlocks.SCORCHED_WORLD_TREE_LOG;
            case CORRODED -> root ? CMBlocks.CORRODED_WORLD_TREE_ROOT : CMBlocks.CORRODED_WORLD_TREE_LOG;
        };
        return block.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static BlockState leaves(Condition state) {
        return switch (state) {
            case LIVING -> CMBlocks.WORLD_TREE_LEAVES.get().defaultBlockState();
            case CORRODED -> CMBlocks.CORRODED_WORLD_TREE_LEAVES.get().defaultBlockState();
            case SCORCHED -> CMBlocks.SCORCHED_WORLD_TREE_LEAVES.get().defaultBlockState();
        };
    }

    // 每个区块独立合成，叶簇、枝条、主干和空腔相互覆盖时只向世界写一次。
    private static final class Slice {

        private final int minX;
        private final int minZ;
        private final BlockState[][] layers = new BlockState[HEIGHT][];

        Slice(int x, int z) {
            minX = x;
            minZ = z;
        }

        private static int index(int x, int z) {
            return ((z & 15) << 4) | (x & 15);
        }

        private void put(int x, int y, int z, BlockState state) {
            // 树冠外围的大部分区块只有几层叶片，不分配整柱 320 层的缓存。
            if (layers[y] == null) layers[y] = new BlockState[256];
            layers[y][index(x, z)] = state;
        }

        boolean generate(WorldGenLevel level) {
            var tree = WorldTreeShape.INSTANCE;
            for (var root : tree.surfaceRoots) surfaceRoot(level, root);
            for (var branch : WorldTreeShape.FALLEN_BRANCHES) fallenBranch(level, branch);
            for (var crown : tree.crowns) crown(crown);
            for (var limb : tree.limbs) limb(limb);
            trunk();
            for (var pit : tree.burnPits) burnPit(pit);
            // 与旧存档共用原位标记。四个区块就绪后由服务器一次性换成树心实体并围上铁栏。
            if (minX == 0 && minZ == 0) put(0, HEART_Y, 0, CMBlocks.WORLD_TREE_HEART.get().defaultBlockState());

            var pos = new BlockPos.MutableBlockPos();
            boolean placed = false;
            int limit = Math.min(HEIGHT, level.getMaxBuildHeight());
            for (int y = 1; y < limit; y++) {
                if (layers[y] == null) continue;
                for (int i = 0; i < 256; i++) {
                    var state = layers[y][i];
                    if (state == null) continue;
                    pos.set(minX + (i & 15), y, minZ + (i >> 4));
                    var previous = level.getBlockState(pos);
                    if (previous == state || previous.is(Blocks.BEDROCK)) continue;
                    placed |= level.setBlock(pos, state, 2);
                }
            }
            return placed;
        }

        // 主干内起步，沿草皮水平生长后逐渐下潜。以世界坐标算弯度，跨区块仍连续。
        private void surfaceRoot(WorldGenLevel level, SurfaceRoot root) {
            double ux = Math.cos(root.angle());
            double uz = Math.sin(root.angle());
            double length = root.length();
            double along = (minX + 7.5) * ux + (minZ + 7.5) * uz;
            double across = (minZ + 7.5) * ux - (minX + 7.5) * uz;
            if (along < 32 || along > length + 12 || Math.abs(across) > 25) return;
            var axis = Math.abs(ux) > Math.abs(uz) ? Direction.Axis.X : Direction.Axis.Z;
            var state = wood(root.condition(), true, axis);
            var pos = new BlockPos.MutableBlockPos();
            for (int x = minX; x < minX + 16; x++) {
                for (int z = minZ; z < minZ + 16; z++) {
                    double distance = x * ux + z * uz;
                    if (distance < 44 || distance > length) continue;
                    double bend = 5 * Math.sin(distance * 0.077 + root.angle()) + 2 * Math.sin(distance * 0.16);
                    double offset = z * ux - x * uz - bend;
                    double radius = Mth.clampedLerp(6, 1.7, (distance - 44) / (length - 44));
                    if (Math.abs(offset) > radius) continue;

                    int surface = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
                    var soil = level.getBlockState(pos.set(x, surface, z));
                    boolean grass = soil.is(CMBlocks.WITHERED_ELVEN_GRASS_BLOCK.get()) ||
                            soil.is(CMBlocks.ERODED_ELVEN_GRASS_BLOCK.get());
                    double dive = Mth.smoothstep(Mth.clamp((distance - length * 0.67) / (length * 0.33), 0, 1));
                    // 弹坑中的地狱岩、火和岩层保持原状，根须在其下方继续向深处延伸。
                    int ceiling = grass ? surface : surface - 2;
                    double depth = Mth.lerp(dive, ceiling, 22.0);
                    double half = Math.sqrt(radius * radius - offset * offset);
                    // 中央与草皮齐平，两侧逐渐埋入土中。下潜时保留足够厚度，避免根尖断开。
                    int top = Math.min(ceiling, Mth.floor(depth + 0.7 - 0.35 * (radius - half)));
                    int bottom = Math.max(1, Math.min(top - 2, Mth.floor(depth - radius - half)));
                    for (int y = bottom; y <= top; y++) put(x, y, z, state);
                }
            }
        }

        // 只查询当前列的原地表。先铺折枝，再写树身，避免误把自己的树冠当作地面。
        private void fallenBranch(WorldGenLevel level, FallenBranch branch) {
            int ax = branch.ax();
            int az = branch.az();
            int bx = branch.bx();
            int bz = branch.bz();
            int width = Mth.ceil(branch.radius());
            int x0 = Math.max(minX, Math.min(ax, bx) - width);
            int x1 = Math.min(minX + 15, Math.max(ax, bx) + width);
            int z0 = Math.max(minZ, Math.min(az, bz) - width);
            int z1 = Math.min(minZ + 15, Math.max(az, bz) + width);
            if (x0 > x1 || z0 > z1) return;
            var site = BurialSite.locate(level.getSeed(), minX, minZ);
            var extra = BurialSite.extraPit(level.getSeed(), minX, minZ, site);
            int dx = bx - ax;
            int dz = bz - az;
            var state = wood(branch.condition(), false,
                    Math.abs(dx) > Math.abs(dz) ? Direction.Axis.X : Direction.Axis.Z);
            var pos = new BlockPos.MutableBlockPos();
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    double t = ((x - ax) * dx + (z - az) * dz) / (square(dx) + square(dz));
                    if (t < 0 || t > 1) continue;
                    double section = square(branch.radius() * (1 - 0.61 * t)) -
                            square(x - ax - dx * t) - square(z - az - dz * t);
                    if (section < 0) continue;
                    // 外圈断木绕开散布的弹坑，并为尚未生成的装置和瞭望站留出地基。
                    if ((site != null && site.covers(x, z, 0)) || (extra != null && extra.covers(x, z, 0))) continue;
                    int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) - 1;
                    while (ground > 1) {
                        var block = level.getBlockState(pos.set(x, ground, z));
                        if (!block.isAir() && !block.is(BlockTags.LOGS) && !block.is(BlockTags.LEAVES) &&
                                !block.canBeReplaced())
                            break;
                        ground--;
                    }
                    int half = Mth.floor(Math.sqrt(section));
                    for (int y = ground; y <= Math.min(ground + 2 * half + 1, HEIGHT - 1); y++) {
                        if (y > 0) put(x, y, z, state);
                    }
                }
            }
        }

        private void crown(Crown crown) {
            var c = crown.center().multiply(WIDTH_SCALE, 1, WIDTH_SCALE);
            double radius = crown.radius() * WIDTH_SCALE;
            double height = crown.height();
            int x0 = Math.max(minX, Mth.floor(c.x - radius));
            int x1 = Math.min(minX + 15, Mth.ceil(c.x + radius));
            int z0 = Math.max(minZ, Mth.floor(c.z - radius));
            int z1 = Math.min(minZ + 15, Mth.ceil(c.z + radius));
            if (x0 > x1 || z0 > z1) return;
            int bottom = Mth.floor(c.y - height);
            int top = Math.min(HEIGHT - 1, Mth.ceil(c.y + height));
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    double horizontal = (square(x - c.x) + square(z - c.z)) / square(radius);
                    if (horizontal >= 1) continue;
                    for (int y = bottom; y <= top; y++) {
                        double dist = horizontal + square((y - c.y) / height);
                        if (dist > 1 || dist > 0.81 + 0.42 * SCARS.noise(x * 0.21, y * 0.21, z * 0.21)) continue;
                        // 共用世界坐标的伤痕，重叠叶簇不会把贯穿树冠的烧蚀孔重新填满。
                        double scar = SCARS.noise(x * 0.074, y * 0.092, z * 0.074) + (x > 0 ? 0.22 : 0);
                        if (scar > 0.44) continue;
                        var state = scar > 0.22 ? Condition.SCORCHED :
                                scar < -0.28 ? Condition.CORRODED : crown.condition();
                        put(x, y, z, leaves(state));
                    }
                }
            }
        }

        // 点在枝段上的投影给出半径插值，避免分段画球造成的台阶和接缝。
        private void limb(Limb limb) {
            var a = limb.from();
            var b = limb.to();
            double r = limb.base();
            double scale = limb.root() ? 1 : WIDTH_SCALE;
            int x0 = Math.max(minX, Mth.floor((Math.min(a.x, b.x) - r) * scale));
            int x1 = Math.min(minX + 15, Mth.ceil((Math.max(a.x, b.x) + r) * scale));
            int z0 = Math.max(minZ, Mth.floor((Math.min(a.z, b.z) - r) * scale));
            int z1 = Math.min(minZ + 15, Mth.ceil((Math.max(a.z, b.z) + r) * scale));
            if (x0 > x1 || z0 > z1) return;
            var delta = b.subtract(a);
            double lengthSq = delta.lengthSqr();
            int bottom = Math.max(1, Mth.floor(Math.min(a.y, b.y) - r));
            int top = Math.min(HEIGHT - 1, Mth.ceil(Math.max(a.y, b.y) + r));
            var axis = limb.axis();
            var primary = wood(limb.condition(), limb.root(), axis);
            var damaged = wood(limb.condition() == Condition.CORRODED ? Condition.SCORCHED : Condition.CORRODED,
                    limb.root(), axis);
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    double dx = x / scale - a.x;
                    double dz = z / scale - a.z;
                    double dot = dx * delta.x + dz * delta.z;
                    for (int y = bottom; y <= top; y++) {
                        double t = Mth.clamp((dot + (y - a.y) * delta.y) / lengthSq, 0, 1);
                        double dist = square(dx - t * delta.x) + square(y - a.y - t * delta.y) +
                                square(dz - t * delta.z);
                        if (dist > square(Mth.lerp(t, r, limb.tip()))) continue;
                        double scar = SCARS.noise(x * 0.1, y * 0.07, z * 0.1);
                        put(x, y, z, scar > 0.39 ? damaged : primary);
                    }
                }
            }
        }

        private boolean treeAt(int column, int y) {
            if (y < 1 || y >= HEIGHT || layers[y] == null) return false;
            var state = layers[y][column];
            return state != null && !state.isAir() && !state.is(Blocks.FIRE) && !state.is(Blocks.NETHERRACK);
        }

        // 在枝叶合成完毕后雕刻，防止其他叶簇盖住火焰。只处理当前区块的树体缓存。
        private void burnPit(BurnPit pit) {
            var center = pit.center().multiply(WIDTH_SCALE, 1, WIDTH_SCALE);
            int reach = pit.radius() + 2;
            int left = Math.max(minX, Mth.floor(center.x) - reach);
            int right = Math.min(minX + 15, Mth.ceil(center.x) + reach);
            int north = Math.max(minZ, Mth.floor(center.z) - reach);
            int south = Math.min(minZ + 15, Mth.ceil(center.z) + reach);
            if (left > right || north > south) return;
            for (int x = left; x <= right; x++) {
                for (int z = north; z <= south; z++) {
                    // 心室和主干内壁留出保护带。
                    if (x * x + z * z < 48 * 48) continue;
                    double radius = pit.radius() + 2 * SCARS.noise(x * 0.16, center.y, z * 0.16);
                    double dist = (square(x - center.x) + square(z - center.z)) / square(radius);
                    if (dist > 1) continue;

                    int column = index(x, z);
                    // 叶簇重叠时从天空向下找外露叶面，枝干上的旧坑仍以枝条自身高度为准。
                    int top = pit.canopy() ? HEIGHT - 1 : Math.min(HEIGHT - 2, Mth.floor(center.y) + 14);
                    while (top >= center.y - 2 && (layers[top] == null || layers[top][column] == null ||
                            layers[top][column].isAir()))
                        top--;
                    if (top < center.y - 2 || treeAt(column, top + 1)) continue;
                    if (!treeAt(column, top) ||
                            pit.canopy() && layers[top][column].hasProperty(RotatedPillarBlock.AXIS)) {
                        continue;
                    }
                    // 顺着表面挖出碗状凹陷，薄枝与原有烧蚀孔边缘至少保留一层支撑。
                    int target = top - Mth.floor(pit.depth() * (1 - dist));
                    int floor = top;
                    while (floor > target && treeAt(column, floor - 1) && treeAt(column, floor - 2)) {
                        if (pit.canopy() && layers[floor - 1][column].hasProperty(RotatedPillarBlock.AXIS)) break;
                        floor--;
                    }
                    var original = layers[floor][column];
                    for (int y = floor + 1; y <= top; y++) put(x, y, z, Blocks.AIR.defaultBlockState());
                    double embers = SCARS.noise(x * 0.47, floor * 0.19, z * 0.47);
                    if (floor < top && (dist < 0.08 || dist < 0.6 && embers > 0.14)) {
                        put(x, floor, z, Blocks.NETHERRACK.defaultBlockState());
                        if (dist < 0.04 || embers > 0.26) put(x, floor + 1, z, Blocks.FIRE.defaultBlockState());
                    } else if (original.hasProperty(RotatedPillarBlock.AXIS)) {
                        put(x, floor, z, wood(Condition.SCORCHED, false, original.getValue(RotatedPillarBlock.AXIS)));
                    } else {
                        put(x, floor, z, leaves(Condition.SCORCHED));
                    }
                }
            }
        }

        private static double square(double value) {
            return value * value;
        }

        private void trunk() {
            int extent = 48 * WIDTH_SCALE;
            if (minX > extent || minX + 15 < -extent || minZ > extent || minZ + 15 < -extent) return;
            for (int y = 1; y <= 257; y++) {
                // 下部沉入基岩上方，根颈处最粗，断顶向西偏折。
                double radius = y < 58 ? 6 + y * 0.45 : 32.1 - (y - 58) * 0.12;
                double cx = -Math.max(0, y - 174) * 0.16 + 1.8 * Math.sin(y * 0.06);
                double cz = 1.8 * Math.sin(y * 0.042);
                double fork = Math.sin(y * 0.091) * 0.32 + y * 0.012;
                double scale = Mth.clampedLerp(1.0, WIDTH_SCALE, (y - 45) / 25.0);
                int x0 = Math.max(minX, Mth.floor((cx - radius - 6) * scale));
                int x1 = Math.min(minX + 15, Mth.ceil((cx + radius + 6) * scale));
                int z0 = Math.max(minZ, Mth.floor((cz - radius - 6) * scale));
                int z1 = Math.min(minZ + 15, Mth.ceil((cz + radius + 6) * scale));
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) {
                        double dx = x / scale - cx;
                        double dz = z / scale - cz;
                        double distance = Math.sqrt(dx * dx + dz * dz);
                        double angle = Math.atan2(dz, dx);
                        double grain = SCARS.noise(x * 0.11, y * 0.036, z * 0.11);
                        double rim = radius + 2.4 * Math.sin(angle * 9 + fork) + 3.6 * grain;
                        if (distance > rim) continue;
                        // 东面自半高开始撕裂，保留伸出的断枝和挂皮。伤痕也沿另一侧活木攀升。
                        double wound = dx + 5 * grain + 3 * Math.sin(y * 0.14);
                        double torn = Mth.clamp((y - 147) / 45.0, 0, 1);
                        if (wound > radius * (1.4 - 0.94 * torn) && y > 147) continue;
                        double vein = Math.sin(6 * angle + fork + grain * 1.7);
                        boolean root = y < 53 + 4 * grain;
                        Condition condition = Condition.LIVING;
                        if (vein < -0.86 || wound > 3 && grain < -0.18) {
                            condition = Condition.CORRODED;
                        } else if (wound > radius * (0.79 - 0.68 * torn) || grain > 0.47) {
                            condition = Condition.SCORCHED;
                        }
                        // 地上的活木脉络沿树干延伸，深色根块只出现在地下。
                        if (vein > 0.89 && wound < radius * 0.55) {
                            condition = Condition.LIVING;
                        }
                        put(x, y, z, wood(condition, root, Direction.Axis.Y));
                    }
                }
            }
            hollow();
        }

        private void hollow() {
            // 最后封合心室。南侧裂口只切开外皮，东侧断面侵入保护层时补回实木。
            var lining = wood(Condition.LIVING, false, Direction.Axis.Y);
            for (int x = minX; x < minX + 16; x++) {
                for (int z = minZ; z < minZ + 16; z++) {
                    double dx = (double) x / WIDTH_SCALE;
                    double dz = (double) z / WIDTH_SCALE;
                    if (Math.abs(dx) > 20 || dz < -20 || dz > 44) continue;
                    for (int y = 105; y <= 188; y++) {
                        double ripple = Mth.clamp(SCARS.noise(x * 0.13, y * 0.11, z * 0.13), -1, 1);
                        double chamber = (square(dx) + square(dz)) / 196.0 + square((y - 149) / 19.0);
                        // 空腔最大归一化半径约 1.09，半径 1.4 以内保留至少四格厚的木壁。
                        if (chamber <= square(1.4)) {
                            if (chamber < 1 + 0.19 * ripple) {
                                put(x, y, z, Blocks.AIR.defaultBlockState());
                            } else if (layers[y] == null || layers[y][index(x, z)] == null) {
                                put(x, y, z, lining);
                            }
                            continue;
                        }
                        double width = 8.2 - Math.abs(y - HEART_Y) * 0.19 + 2 * ripple;
                        if (dz >= 0 && Math.abs(dx - 2.7 * Math.sin((y - HEART_Y) * 0.13)) < width) {
                            put(x, y, z, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }
    }
}
