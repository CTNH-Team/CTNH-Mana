package com.magicbee.ctnhmana.common.world;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.NoiseHolder;

import com.mojang.serialization.codecs.RecordCodecBuilder;

/** 在平原与森林交界选定锚点，再沿切线延伸裂谷。地形起伏和群系变化不会切断中心线。 */
final class RiftBorder implements DensityFunction.SimpleFunction {

    static final KeyDispatchDataCodec<RiftBorder> CODEC = KeyDispatchDataCodec.of(
            RecordCodecBuilder.<RiftBorder>mapCodec(instance -> instance.group(
                    NoiseHolder.CODEC.fieldOf("humidity").forGetter((RiftBorder r) -> r.humidity),
                    NoiseHolder.CODEC.fieldOf("fracture").forGetter((RiftBorder r) -> r.fracture))
                    .apply(instance, RiftBorder::new)));

    private static final int CELL = 2048;
    private final NoiseHolder humidity;
    private final NoiseHolder fracture;
    // 每个生成线程只缓存最近一格的选址结果。空区域也缓存，避免每列重复搜索。
    private final ThreadLocal<Segment> last = new ThreadLocal<>();

    private record Segment(int cx, int cz, int x, int z, double nx, double nz, double length) {}

    private RiftBorder(NoiseHolder humidity, NoiseHolder fracture) {
        this.humidity = humidity;
        this.fracture = fracture;
    }

    private double moisture(int x, int z) {
        return humidity.getValue(x * 0.3125, 0, z * 0.3125) - 0.30;
    }

    private Segment locate(int cx, int cz) {
        var empty = new Segment(cx, cz, cx, cz, 0, 0, 0);
        if (fracture.getValue(cx, 0, cz) < 0.12) return empty;
        Segment best = empty;
        double nearest = Double.MAX_VALUE;
        // 搜索实际跨越湿度分界的网格边，再二分定位。锚点偏移最多 384 格，
        // 加上半长 544 格和横向摆动仍在本区域内，两端有足够空间自然收尖。
        for (int x = cx - 384; x <= cx + 384; x += 128) {
            for (int z = cz - 384; z <= cz + 384; z += 128) {
                boolean forest = moisture(x, z) > 0;
                for (int axis = 0; axis < 2; axis++) {
                    int dx = 1 - axis;
                    int dz = axis;
                    if (x + dx * 128 > cx + 384 || z + dz * 128 > cz + 384 ||
                            (moisture(x + dx * 128, z + dz * 128) > 0) == forest)
                        continue;
                    int offset = 0;
                    for (int step = 64; step > 0; step /= 2) {
                        if ((moisture(x + dx * (offset + step), z + dz * (offset + step)) > 0) == forest) {
                            offset += step;
                        }
                    }
                    int ax = x + dx * offset;
                    int az = z + dz * offset;
                    double distance = Math.hypot(ax - cx, az - cz);
                    if (distance >= nearest) continue;
                    double gx = moisture(ax + 32, az) - moisture(ax - 32, az);
                    double gz = moisture(ax, az + 32) - moisture(ax, az - 32);
                    double norm = Math.hypot(gx, gz);
                    if (norm < 0.003) continue;
                    double length = 464 + 80 * Mth.clamp(fracture.getValue(ax + 517, 0, az), -1, 1);
                    best = new Segment(cx, cz, ax, az, gx / norm, gz / norm, length);
                    nearest = distance;
                }
            }
        }
        return best;
    }

    @Override
    public double compute(FunctionContext context) {
        int x = context.blockX();
        int z = context.blockZ();
        int cx = Math.floorDiv(x, CELL) * CELL + CELL / 2;
        int cz = Math.floorDiv(z, CELL) * CELL + CELL / 2;
        Segment line = last.get();
        if (line == null || line.cx != cx || line.cz != cz) {
            line = locate(cx, cz);
            last.set(line);
        }
        if (line.length == 0) return -1;
        double along = (z - line.z) * line.nx - (x - line.x) * line.nz;
        double across = (x - line.x) * line.nx + (z - line.z) * line.nz;
        double remaining = line.length - Math.abs(along);
        if (remaining <= 0 || Math.abs(across) > 72) return -1;

        // 弯曲量只沿纵向采样，同一截面共享中心线，避免弯道突然膨胀成盆地。
        double bend = 32 * Mth.clamp(fracture.getValue(line.x + along, 0, line.z) -
                fracture.getValue(line.x, 0, line.z), -1, 1);
        double detail = fracture.getValue(line.x, 0, line.z + along * 4);
        double radius = 9 + 2 * Mth.clamp(detail, -1, 1);
        double taper = Mth.smoothstep(Mth.clamp(remaining / 64, 0, 1));
        return Mth.clamp((2 - Math.abs(across - bend) / radius) * taper - 1, -1, 1);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new RiftBorder(visitor.visitNoise(humidity), visitor.visitNoise(fracture)));
    }

    @Override
    public double minValue() {
        return -1;
    }

    @Override
    public double maxValue() {
        return 1;
    }

    @Override
    public KeyDispatchDataCodec<RiftBorder> codec() {
        return CODEC;
    }
}
