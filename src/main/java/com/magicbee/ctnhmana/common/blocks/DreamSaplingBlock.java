package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.AbstractMegaTreeGrower;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

import com.magicbee.ctnhmana.CTNHMana;

public class DreamSaplingBlock extends SaplingBlock {

    public DreamSaplingBlock(Properties properties) {
        super(new Grower(), properties);
    }

    // 原版巨树逻辑负责检查四株、清出树苗位置，并在空间不足时还原它们。
    private static final class Grower extends AbstractMegaTreeGrower {

        private static final ResourceKey<ConfiguredFeature<?, ?>> SMALL = ResourceKey
                .create(Registries.CONFIGURED_FEATURE, CTNHMana.id("dream_spruce"));
        private static final ResourceKey<ConfiguredFeature<?, ?>> GIANT = ResourceKey
                .create(Registries.CONFIGURED_FEATURE, CTNHMana.id("giant_dream_spruce"));

        @Override
        protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredFeature(RandomSource random, boolean hasFlowers) {
            return SMALL;
        }

        @Override
        protected ResourceKey<ConfiguredFeature<?, ?>> getConfiguredMegaFeature(RandomSource random) {
            return GIANT;
        }
    }
}
