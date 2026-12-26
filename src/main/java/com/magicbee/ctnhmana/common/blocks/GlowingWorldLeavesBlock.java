package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** 只在客户端抽中的外露面产生光粒，不扫描整片树冠。 */
public final class GlowingWorldLeavesBlock extends Block {

    private final ParticleOptions particle;

    private GlowingWorldLeavesBlock(Properties properties, ParticleOptions particle) {
        super(properties);
        this.particle = particle;
    }

    public static GlowingWorldLeavesBlock scorched(Properties properties) {
        return new GlowingWorldLeavesBlock(properties, DustParticleOptions.REDSTONE);
    }

    public static GlowingWorldLeavesBlock corroded(Properties properties) {
        return new GlowingWorldLeavesBlock(properties, ParticleTypes.REVERSE_PORTAL);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) != 0) return;
        Direction face = Direction.getRandom(random);
        if (!level.isEmptyBlock(pos.relative(face))) return;
        level.addParticle(particle,
                pos.getX() + 0.2 + random.nextDouble() * 0.6 + face.getStepX() * 0.85,
                pos.getY() + 0.2 + random.nextDouble() * 0.6 + face.getStepY() * 0.85,
                pos.getZ() + 0.2 + random.nextDouble() * 0.6 + face.getStepZ() * 0.85,
                face.getStepX() * 0.01, face.getStepY() * 0.01, face.getStepZ() * 0.01);
    }
}
