package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 唯一地标的骨架。只保存枝段和叶簇，不持有世界、区块或注册对象。 */
final class WorldTreeShape {

    enum Condition {
        LIVING,
        SCORCHED,
        CORRODED
    }

    record Limb(Vec3 from, Vec3 to, double base, double tip, boolean root, Condition condition) {

        Direction.Axis axis() {
            Vec3 delta = to.subtract(from);
            double x = Math.abs(delta.x);
            double z = Math.abs(delta.z);
            if (Math.abs(delta.y) >= Math.max(x, z)) return Direction.Axis.Y;
            return x > z ? Direction.Axis.X : Direction.Axis.Z;
        }
    }

    record Crown(Vec3 center, double radius, double height, Condition condition) {}

    record SurfaceRoot(double angle, double length, Condition condition) {}

    record BurnPit(Vec3 center, int radius, int depth, boolean canopy) {}

    record FallenBranch(int ax, int az, int bx, int bz, double radius, Condition condition) {}

    // 使用实际地面坐标，保留树干附近的四截老断木。外围倒木沿树冠投影散开，东侧多留劈裂的侧枝。
    static final List<FallenBranch> FALLEN_BRANCHES = List.of(
            new FallenBranch(54, -62, 98, -45, 3.6, Condition.SCORCHED),
            new FallenBranch(81, 7, 61, 56, 3.6, Condition.CORRODED),
            new FallenBranch(-67, 61, -29, 76, 3.6, Condition.SCORCHED),
            new FallenBranch(-34, -88, 14, -81, 3.6, Condition.CORRODED),
            new FallenBranch(90, -117, 145, -89, 4.8, Condition.SCORCHED),
            new FallenBranch(119, -102, 145, -111, 2.1, Condition.CORRODED),
            new FallenBranch(128, -54, 165, -18, 3.1, Condition.CORRODED),
            new FallenBranch(154, 4, 144, 62, 4.5, Condition.SCORCHED),
            new FallenBranch(149, 33, 171, 54, 2.0, Condition.SCORCHED),
            new FallenBranch(109, 64, 83, 121, 4.2, Condition.CORRODED),
            new FallenBranch(96, 93, 114, 115, 2.3, Condition.SCORCHED),
            new FallenBranch(54, 141, 15, 123, 3.2, Condition.SCORCHED),
            new FallenBranch(-31, 150, -85, 123, 4.0, Condition.CORRODED),
            new FallenBranch(-122, 111, -162, 148, 3.4, Condition.SCORCHED),
            new FallenBranch(-131, 59, -182, 33, 4.6, Condition.SCORCHED),
            new FallenBranch(-158, 45, -185, 56, 2.0, Condition.CORRODED),
            new FallenBranch(-207, -12, -174, -37, 2.7, Condition.CORRODED),
            new FallenBranch(-142, -43, -120, -97, 3.7, Condition.SCORCHED),
            new FallenBranch(-94, -142, -41, -131, 3.9, Condition.CORRODED),
            new FallenBranch(5, -158, 51, -122, 3.4, Condition.SCORCHED));

    static final WorldTreeShape INSTANCE = new WorldTreeShape();
    final List<Limb> limbs;
    final List<Crown> crowns;
    final List<SurfaceRoot> surfaceRoots;
    final List<BurnPit> burnPits;

    private WorldTreeShape() {
        var wood = new ArrayList<Limb>();
        var foliage = new ArrayList<Crown>();
        var shallow = new ArrayList<SurfaceRoot>();
        var burns = new ArrayList<BurnPit>();
        // 固定造型，绝不使用各区块自己的随机序列。正南望向树心时，东侧是受创最重的右半边。
        var random = new Random(0xA1F4E1L);
        for (int i = 0; i < 15; i++) {
            double angle = i * Math.PI * 2 / 15 + random.nextDouble() * 0.15;
            // 根部半径最大为 12，中心最高 Y=42，连同外皮仍低于最深的弹坑。
            var start = polar(angle, 13, 38 + random.nextInt(5));
            var arch = polar(angle + 0.07, 34, 33 + random.nextInt(7));
            var knee = polar(angle - 0.09, 59 + random.nextInt(15), 23 + random.nextInt(8));
            var end = polar(angle, 88 + random.nextInt(28), 7 + random.nextInt(12));
            var state = i % 5 == 2 || start.x > 5 && i % 2 == 0 ? Condition.CORRODED : Condition.LIVING;
            // 沿现有主根分出五条表根，不额外消耗随机数，保留原有树冠和深根的形状。
            if (i % 3 == 0) shallow.add(new SurfaceRoot(angle, 44 + end.horizontalDistance(), state));
            wood.add(new Limb(start, arch, 12, 9, true, state));
            wood.add(new Limb(arch, knee, 9, 6, true, state));
            wood.add(new Limb(knee, end, 6, 2, true, state));
            wood.add(new Limb(knee, polar(angle + 0.27, 86, 17), 4, 1, true, state));
            wood.add(new Limb(arch, polar(angle - 0.17, 47, 9), 7, 2, true, state));
        }

        // 由下至上逐层收窄。东侧的主枝在不同距离断裂，仅剩少数挂叶的枝梢。
        for (int i = 0; i < 32; i++) {
            double angle = i * 2.399963 + random.nextDouble() * 0.2;
            double y = 156 + i * 3.25;
            boolean east = Math.cos(angle) > 0.08;
            boolean broken = east && i % 4 != 0 || !east && i % 11 == 0;
            double reach = (105 - Math.max(0, i - 11) * 2.8) * (0.88 + random.nextDouble() * 0.22);
            if (broken) reach *= 0.36 + random.nextDouble() * 0.38;
            var state = broken ? (i % 3 == 0 ? Condition.CORRODED : Condition.SCORCHED) :
                    (east || i % 7 == 0 ? Condition.CORRODED : Condition.LIVING);
            Vec3 start = new Vec3(-Math.max(0, y - 174) * 0.16, y, 0);
            Vec3 elbow = polar(angle, reach * 0.49, y + 13 + random.nextInt(12));
            double tipY = Math.min(299, elbow.y + (broken ? -8 : 15) + random.nextInt(12));
            Vec3 tip = polar(angle + 0.12, reach, tipY);
            // 火坑跟随枝条骨架，复用既有点位，不改变后续枝叶的随机序列。
            if (east && broken) {
                burns.add(new BurnPit(elbow.lerp(tip, 0.58), 5 + i % 3, 3, false));
            } else if (!broken) {
                // 偏离枝尖，让弹坑落在叶肉上。西侧仍保留更多完好的树冠。
                burns.add(new BurnPit(tip.add(0, 0, i % 2 == 0 ? 8 : -8), (east ? 13 : 9) + i % 4, 6, true));
            }
            double thickness = 8.5 - i * 0.11;
            wood.add(new Limb(start, elbow, thickness, thickness * 0.69, false, state));
            wood.add(new Limb(elbow, tip, thickness * 0.69, broken ? 3 : 1.8, false, state));
            if (!broken) foliage.add(new Crown(tip, 20 + random.nextInt(9), 11, state));
            for (int fork = -1; fork <= 1; fork += 2) {
                var split = elbow.lerp(tip, fork == 1 ? 0.31 : 0.63);
                double twigY = Math.min(299, split.y + 10 + random.nextInt(13));
                var twig = polar(angle + fork * 0.32, reach * 0.88, twigY);
                wood.add(new Limb(split, twig, 3.6, 1.3, false, state));
                var point = twig.add(fork * 6, 6, -fork * 5);
                wood.add(new Limb(twig, point, 1.6, 0.85, false, state));
                if (!broken || fork == 1 && i % 3 == 0) {
                    foliage.add(new Crown(twig, broken ? 9 : 17, broken ? 5 : 10, state));
                    if (east || fork == 1 && i % 3 == 0) {
                        burns.add(new BurnPit(twig.add(fork * 4, 0, 0), broken ? 5 : 8, broken ? 3 : 4, true));
                    }
                }
            }
        }

        // 顶冠偏向存活的西侧，中间保留劈开的断顶。
        Vec3 peak = new Vec3(-27, 297, -6);
        wood.add(new Limb(new Vec3(-11, 237, 0), peak, 10, 3, false, Condition.LIVING));
        foliage.add(new Crown(peak, 29, 13, Condition.LIVING));
        burns.add(new BurnPit(peak.add(-11, 0, 7), 15, 7, true));
        burns.add(new BurnPit(peak.add(-3, 0, -16), 9, 5, true));
        wood.add(new Limb(new Vec3(-5, 222, 0), new Vec3(9, 264, 8), 7, 2, false, Condition.SCORCHED));

        // 脱离主干的树皮上端仍然连在木质部，下缘自然垂落。
        for (int i = 0; i < 7; i++) {
            double angle = -1.6 + i * 0.46;
            int y = 157 + random.nextInt(53);
            var hinge = polar(angle, 11, y);
            var fold = polar(angle, 29, y - 13);
            var flap = polar(angle + 0.09, 31, y - 32 - random.nextInt(16));
            wood.add(new Limb(hinge, fold, 4, 3, false, Condition.CORRODED));
            wood.add(new Limb(fold, flap, 3, 1, false, Condition.SCORCHED));
        }
        limbs = List.copyOf(wood);
        crowns = List.copyOf(foliage);
        surfaceRoots = List.copyOf(shallow);
        burnPits = List.copyOf(burns);
    }

    private static Vec3 polar(double angle, double radius, double y) {
        return new Vec3(radius * Math.cos(angle), y, radius * Math.sin(angle));
    }
}
