package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.magicbee.ctnhmana.client.render.DreamTreeModel;
import org.joml.Vector3f;

/** 始终以双格植物放置，粒子只由上半截产生。 */
public final class GlimmerGrassBlock extends DoublePlantBlock {

    private static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(0.13F, 0.02F, 0.20F), 0.85F);
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.46F, 0.10F, 0.70F), 0.65F);

    public GlimmerGrassBlock(Properties properties) {
        super(properties);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(HALF) != DoubleBlockHalf.UPPER || !DreamTreeModel.inSeason() || random.nextInt(3) != 0)
            return;
        level.addParticle(random.nextBoolean() ? SHADOW : VIOLET,
                pos.getX() + random.nextDouble(), pos.getY() - 0.6 + random.nextDouble() * 1.5,
                pos.getZ() + random.nextDouble(), 0, 0.045, 0);
    }
}
