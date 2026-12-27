package com.magicbee.ctnhmana.common.world;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;

/** 每个 8×8 区块区域保留原有主遗址，并可在空地上增补一处燃烧坑。 */
record BurialSite(int x, int z, Kind kind, int radiusX, int radiusZ, int depth, Rotation rotation) {

    enum Kind {
        PIT,
        DEVICE,
        WATCHTOWER,
        TRENCH,
        IMPACT,
        PYLON
    }

    int clearance() {
        return switch (kind) {
            case PIT -> Math.max(radiusX, radiusZ) + 5;
            case TRENCH -> 28;
            case IMPACT -> 16;
            default -> 8;
        };
    }

    boolean covers(int px, int pz, int padding) {
        int radius = clearance() + padding;
        return (px - x) * (px - x) + (pz - z) * (pz - z) <= radius * radius;
    }

    static BurialSite extraPit(long seed, int x, int z, BurialSite primary) {
        int cellX = Math.floorDiv(x, 128);
        int cellZ = Math.floorDiv(z, 128);
        // 独立随机序列，不改变已有遗址的位置、方向和类型。各区块按同一顺序试选坑位。
        var random = RandomSource.create(seed ^ 0xB071A1FEL ^ (341873128712L * cellX + 132897987541L * cellZ));
        if (!random.nextBoolean()) return null;
        int rx = 9 + random.nextInt(15);
        int rz = 9 + random.nextInt(15);
        int margin = Math.max(rx, rz) + 5;
        for (int attempt = 0; attempt < 12; attempt++) {
            int cx = cellX * 128 + margin + random.nextInt(128 - 2 * margin);
            int cz = cellZ * 128 + margin + random.nextInt(128 - 2 * margin);
            // 让整个坑口避开树下的固定遗址带。
            if ((long) cx * cx + (long) cz * cz < (160 + margin) * (160 + margin)) continue;
            if (primary != null && primary.covers(cx, cz, margin)) continue;
            return new BurialSite(cx, cz, Kind.PIT, rx, rz, 5 + random.nextInt(8), Rotation.NONE);
        }
        return null;
    }

    static BurialSite locate(long seed, int x, int z) {
        int cellX = Math.floorDiv(x, 128);
        int cellZ = Math.floorDiv(z, 128);
        var random = RandomSource.create(seed ^ (341873128712L * cellX + 132897987541L * cellZ));
        // 中心在区块中央，距区域边缘至少 40 格，最大半径加上破碎边缘也不会跨区。
        int cx = cellX * 128 + 40 + 16 * random.nextInt(4);
        int cz = cellZ * 128 + 40 + 16 * random.nextInt(4);
        int roll = random.nextInt(8);
        long distanceSq = (long) cx * cx + (long) cz * cz;
        if (distanceSq < 160 * 160) return null;
        // 只使用原先留空的区域。给长战壕留出余量，避开树冠和群系过渡带。
        if (roll == 7 && (distanceSq < 360 * 360 || distanceSq > 950 * 950)) return null;
        var kind = switch (roll) {
            case 0, 1, 2, 3 -> Kind.PIT;
            case 4, 5 -> Kind.DEVICE;
            case 6 -> Kind.WATCHTOWER;
            default -> switch (random.nextInt(3)) {
                case 0 -> Kind.TRENCH;
                case 1 -> Kind.IMPACT;
                default -> Kind.PYLON;
            };
        };
        return new BurialSite(cx, cz, kind, 9 + random.nextInt(15), 9 + random.nextInt(15),
                5 + random.nextInt(8), Rotation.getRandom(random));
    }
}
