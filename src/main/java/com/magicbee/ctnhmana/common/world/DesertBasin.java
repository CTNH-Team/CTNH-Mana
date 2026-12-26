package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.NoiseHolder;

/** 荒漠和绿洲共用同一中心。0～1 混合外围地形，1～2 向绿洲收平沙丘，2 为绿洲。 */
record DesertBasin(NoiseHolder noise) implements DensityFunction.SimpleFunction {

    static final KeyDispatchDataCodec<DesertBasin> CODEC = KeyDispatchDataCodec.of(
            NoiseHolder.CODEC.fieldOf("noise").xmap(DesertBasin::new, DesertBasin::noise));
    static final int CELL = 2688;
    private static final int BLEND = 112;
    private static final int MAX_RADIUS = 650;
    private static final ThreadLocal<BlockPos> LAST = new ThreadLocal<>();

    // 只缓存与种子无关的候选坐标；实际是否出现由当前世界的噪声决定。
    static BlockPos center(int x, int z) {
        int cx = Math.floorDiv(x, CELL) * CELL;
        int cz = Math.floorDiv(z, CELL) * CELL;
        var cached = LAST.get();
        if (cached != null && cached.getX() >= cx && cached.getX() < cx + CELL &&
                cached.getZ() >= cz && cached.getZ() < cz + CELL) return cached;
        var random = RandomSource.create(341873128712L * cx + 132897987541L * cz + 731);
        int margin = MAX_RADIUS + BLEND + 8;
        int span = CELL - 2 * margin;
        var center = new BlockPos(cx + margin + random.nextInt(span), 0, cz + margin + random.nextInt(span));
        LAST.set(center);
        return center;
    }

    @Override
    public double compute(FunctionContext context) {
        int x = context.blockX();
        int z = context.blockZ();
        var center = center(x, z);
        int cx = center.getX();
        int cz = center.getZ();
        double distance = Math.hypot(x - cx, z - cz);
        // 包含过渡带在内，避开中心荒野及其外缘。
        if (distance >= MAX_RADIUS + BLEND || Math.hypot(cx, cz) < 2024 ||
                ForgottenLand.nearCapital(cx, cz, MAX_RADIUS + BLEND) || noise.getValue(cx, 0, cz) < 0) return 0;
        double edge = Mth.clamp(noise.getValue(x * 0.24, 0, z * 0.24), -1, 1);
        double radius = 575 + 75 * edge;
        if (distance > radius) return Mth.smoothstep(Mth.clamp((radius + BLEND - distance) / BLEND, 0, 1));
        if (distance >= 110) return 1;
        double shore = 40 + 6 * Mth.clamp(noise.getValue(x * 1.3, 0, z * 1.3), -1, 1);
        return 2 - Mth.smoothstep(Mth.clamp((distance - shore) / 60, 0, 1));
    }

    @Override
    public double minValue() { return 0; }

    @Override
    public double maxValue() { return 2; }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new DesertBasin(visitor.visitNoise(noise)));
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
