package com.magicbee.ctnhmana.common.world;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction.NoiseHolder;

/** 荒野地形权重。群系与地形共用同一条边界，只有边界外才逐渐恢复普通地形。 */
record BurialWilds(NoiseHolder noise) implements DensityFunction.SimpleFunction {

    static final KeyDispatchDataCodec<BurialWilds> CODEC = KeyDispatchDataCodec.of(
            NoiseHolder.CODEC.fieldOf("noise").xmap(BurialWilds::new, BurialWilds::noise));
    private static final int RADIUS = 1024;
    private static final int WARP = 40;
    private static final int TRANSITION = 192;

    @Override
    public double compute(FunctionContext context) {
        int x = context.blockX();
        int z = context.blockZ();
        double distance = Math.sqrt((double) x * x + (double) z * z);
        if (distance <= RADIUS - WARP) return 1;
        if (distance >= RADIUS + WARP + TRANSITION) return 0;
        double edge = RADIUS + WARP * Mth.clamp(noise.getValue(x, 0, z) * 1.8, -1, 1);
        return 1 - Mth.smoothstep(Mth.clamp((distance - edge) / TRANSITION, 0, 1));
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new BurialWilds(visitor.visitNoise(noise)));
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
    public KeyDispatchDataCodec<BurialWilds> codec() {
        return CODEC;
    }
}
