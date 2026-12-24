package com.magicbee.ctnhmana.common.world;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.NoiseHolder;

/**
 * 湖盆和群系共用一个水平距离场。负值朝向湖心，-0.35 为水线，-0.15 为草岸外缘。
 * 噪声由世界种子初始化，不读区块，也不依赖地物的生成顺序。
 */
record LakeBasin(NoiseHolder noise) implements DensityFunction.SimpleFunction {

    static final KeyDispatchDataCodec<LakeBasin> CODEC = KeyDispatchDataCodec.of(
            NoiseHolder.CODEC.fieldOf("noise").xmap(LakeBasin::new, LakeBasin::noise));
    private static final int CELL = 512;

    private double sample(double x, double z) {
        return Mth.clamp(noise.getValue(x, 0, z) * 1.6, -1, 1);
    }

    @Override
    public double compute(FunctionContext context) {
        int x = context.blockX();
        int z = context.blockZ();
        int cx = Math.floorDiv(x, CELL) * CELL + CELL / 2;
        int cz = Math.floorDiv(z, CELL) * CELL + CELL / 2;
        // 缩小水域，保留草岸宽度和湖盆间的陆地。
        double dx = x - cx - 44 * sample(cx, cz);
        double dz = z - cz - 44 * sample(cx + 211, cz - 127);
        double rx = 83 + 22 * sample(cx - 73, cz + 173);
        double rz = 83 + 22 * sample(cx + 151, cz + 239);
        double distance = (Math.sqrt(dx * dx / (rx * rx) + dz * dz / (rz * rz)) - 1) * Math.min(rx, rz);
        distance += 12 * sample(x, z) + 4 * sample(x * 2.8, z * 2.8);
        // 在单元边界前平滑回到陆地值，避免新区块边界出现直墙。
        double edge = Math.max(Math.abs(x - cx), Math.abs(z - cz));
        double blend = Mth.smoothstep(Mth.clamp((edge - 186) / 28, 0, 1));
        double land = 0.14 + 0.10 * sample(x * 0.32, z * 0.32);
        double basin = distance >= 0 ? Mth.clampedLerp(-0.35, land, distance / 64) :
                -0.35 + Math.max(-0.72, distance / 48);
        return Mth.lerp(blend, basin, land);
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new LakeBasin(visitor.visitNoise(noise)));
    }

    @Override
    public double minValue() {
        return -1.08;
    }

    @Override
    public double maxValue() {
        return 0.24;
    }

    @Override
    public KeyDispatchDataCodec<LakeBasin> codec() {
        return CODEC;
    }
}
