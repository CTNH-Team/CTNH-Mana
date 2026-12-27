package com.magicbee.ctnhmana.common.world;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.NoiseHolder;

/** 普通遗忘之地与荒漠共用选址格。王都跨格，独立保留完整的圆形群系和过渡带。 */
record ForgottenLand(NoiseHolder noise) implements DensityFunction.SimpleFunction {

    static final KeyDispatchDataCodec<ForgottenLand> CODEC = KeyDispatchDataCodec.of(
            NoiseHolder.CODEC.fieldOf("noise").xmap(ForgottenLand::new, ForgottenLand::noise));

    private static final int EXCLUSION_RADIUS = 5000;
    private static final int BASE_RADIUS = 778;
    private static final int EDGE_VARIATION = 55;
    private static final int BLEND = 136;
    private static final int EXTENT = BASE_RADIUS + EDGE_VARIATION + BLEND;
    static final int CAPITAL = 77777;
    static final int CAPITAL_RADIUS = 850;
    private static final int CAPITAL_EXTENT = CAPITAL_RADIUS + BLEND;

    static int cellCenter(int coordinate) {
        return Math.floorDiv(coordinate, DesertBasin.CELL) * DesertBasin.CELL + DesertBasin.CELL / 2;
    }

    static boolean insidePlateau(int dx, int dz, boolean capital, int margin) {
        int radius = capital ? CAPITAL_RADIUS : BASE_RADIUS - EDGE_VARIATION;
        return Math.hypot(dx, dz) <= radius - margin;
    }

    static boolean nearCapital(int x, int z, int margin) {
        int limit = CAPITAL_EXTENT + margin;
        return Math.abs(x - CAPITAL) <= limit && Math.abs(z - CAPITAL) <= limit &&
                Math.hypot(x - CAPITAL, z - CAPITAL) <= limit;
    }

    @Override
    public double compute(FunctionContext context) {
        int x = context.blockX();
        int z = context.blockZ();
        if (nearCapital(x, z, 0)) {
            double distance = Math.hypot(x - CAPITAL, z - CAPITAL);
            return Mth.smoothstep(Mth.clamp((CAPITAL_EXTENT - distance) / BLEND, 0, 1));
        }
        int cx = cellCenter(x);
        int cz = cellCenter(z);
        if (nearCapital(cx, cz, EXTENT)) return 0;
        // 整片群系连同过渡带都必须在禁区之外，额外留出群系采样和地形插值的余量。
        if (Math.hypot(cx, cz) < EXCLUSION_RADIUS + EXTENT + 16) return 0;
        double distance = Math.hypot(x - cx, z - cz);
        if (distance >= EXTENT) return 0;
        var candidate = DesertBasin.center(x, z);
        double sample = noise.getValue(candidate.getX(), 0, candidate.getZ());
        // 每个原本合格的候选格只抽一次，约保留一成。整格共用结果，不会把地形切碎。
        if (sample > -0.27 || Math.floorMod(Double.hashCode(sample), 10) != 0) return 0;
        double radius = BASE_RADIUS + EDGE_VARIATION * Mth.clamp(noise.getValue(x * 0.18, 0, z * 0.18), -1, 1);
        return Mth.smoothstep(Mth.clamp((radius + BLEND - distance) / BLEND, 0, 1));
    }

    @Override
    public double minValue() {
        return 0;
    }

    @Override
    public double maxValue() {
        return 1;
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new ForgottenLand(visitor.visitNoise(noise)));
    }

    @Override
    public KeyDispatchDataCodec<ForgottenLand> codec() {
        return CODEC;
    }
}
