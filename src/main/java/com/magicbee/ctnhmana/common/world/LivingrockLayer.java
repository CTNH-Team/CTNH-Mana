package com.magicbee.ctnhmana.common.world;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.worldgen.BiomeWeightModifier;
import com.gregtechceu.gtceu.api.data.worldgen.GTOreDefinition;
import com.gregtechceu.gtceu.api.data.worldgen.SimpleWorldGenLayer;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.GTOres;

import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.registry.CMMaterials;
import vazkii.botania.common.block.BotaniaBlocks;

import java.util.Set;

/** 仅替换亚尔夫海姆的天然活石。矿石变体由 CMTagPrefixes.oreLivingrock 决定。 */
public final class LivingrockLayer {

    private static SimpleWorldGenLayer layer;
    private static final int VEIN_WEIGHT = 70;
    private static GTOreDefinition dragonstone;

    public static void registerLayer() {
        layer = new SimpleWorldGenLayer("ctnhmana_alfheim", () -> new BlockMatchTest(BotaniaBlocks.livingrock),
                Set.of(Alfheim.LEVEL.location()));
    }

    // 群系由数据包提供，查询时再取当前注册表中的 Holder。
    private static HolderSet<Biome> lakeBiomes() {
        return HolderSet.direct(GTRegistries.builtinRegistry().lookupOrThrow(Registries.BIOME)
                .getOrThrow(Alfheim.GLIMMERING_LAKE));
    }

    private static HolderSet<Biome> desertBiomes() {
        var biomes = GTRegistries.builtinRegistry().lookupOrThrow(Registries.BIOME);
        return HolderSet.direct(biomes.getOrThrow(Alfheim.IRIDESCENT_DESERT), biomes.getOrThrow(Alfheim.DESERT_OASIS));
    }

    // GT 不会连续选择同一层。主矿层与含蕴魔的薄层交替，薄层内每个矿位独立抽取伴生矿。
    private static void livingrockVein(GTOreDefinition vein, Material primary, Material... companions) {
        vein.layer(layer)
                .weight(VEIN_WEIGHT)
                .clusterSize(UniformInt.of(18, 26))
                .density(0.22F)
                .discardChanceOnAirExposure(0)
                .heightRangeUniform(12, 40)
                .layeredVeinGenerator(generator -> generator.buildLayerPattern(pattern -> pattern
                        .layer(stratum -> stratum.weight(2).mat(primary).size(3, 5))
                        .layer(stratum -> {
                            stratum.weight(1).mat(CMMaterials.Fused_Mana).size(1, 1 + companions.length);
                            for (var companion : companions) stratum.mat(companion);
                        })));
    }

    public static void registerVeins() {
        // GTOres.init 在重载时会重新挂回已创建的矿脉。
        if (dragonstone != null) return;
        dragonstone = GTOres.create(CTNHMana.id("dragonstone_vein"), vein -> {
            vein.biomeWeightModifier(new BiomeWeightModifier(LivingrockLayer::lakeBiomes, -VEIN_WEIGHT));
            livingrockVein(vein, CMMaterials.Dragonstone);
        });
        GTOres.create(CTNHMana.id("glimmering_lake_gold_vein"), vein -> {
            vein.biomes(LivingrockLayer::lakeBiomes);
            livingrockVein(vein, GTMaterials.Gold, CMMaterials.Dragonstone);
        });
        GTOres.create(CTNHMana.id("iridescent_desert_oilsands_vein"), vein -> {
            vein.biomes(LivingrockLayer::desertBiomes);
            livingrockVein(vein, GTMaterials.Oilsands, CMMaterials.RainbowOilsands);
        });
    }

    private LivingrockLayer() {}
}
