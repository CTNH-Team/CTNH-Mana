package com.magicbee.ctnhmana.common.world;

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

    public static void registerVeins() {
        // GTOres.init 在重载时会重新挂回已创建的矿脉。
        if (dragonstone != null) return;
        dragonstone = GTOres.create(CTNHMana.id("dragonstone_vein"), vein -> vein
                .layer(layer)
                .weight(VEIN_WEIGHT)
                // 湖区的纯龙石矿脉权重归零，其他群系保持原来的分布。
                .biomeWeightModifier(new BiomeWeightModifier(LivingrockLayer::lakeBiomes, -VEIN_WEIGHT))
                .clusterSize(UniformInt.of(18, 26))
                .density(0.22F)
                .discardChanceOnAirExposure(0)
                .heightRangeUniform(12, 40)
                .layeredVeinGenerator(generator -> generator.buildLayerPattern(pattern -> pattern
                        .layer(stratum -> stratum.weight(1).mat(CMMaterials.Dragonstone).size(2, 4)))));

        // GT 分层生成器不会连续选中同一层，用厚金矿层和薄龙石层交替形成伴生矿脉。
        GTOres.create(CTNHMana.id("glimmering_lake_gold_vein"), vein -> vein
                .layer(layer)
                .biomes(LivingrockLayer::lakeBiomes)
                .weight(VEIN_WEIGHT)
                .clusterSize(UniformInt.of(18, 26))
                .density(0.22F)
                .discardChanceOnAirExposure(0)
                .heightRangeUniform(12, 40)
                .layeredVeinGenerator(generator -> generator.buildLayerPattern(pattern -> pattern
                        .layer(stratum -> stratum.weight(2).mat(GTMaterials.Gold).size(3, 5))
                        .layer(stratum -> stratum.weight(1).mat(CMMaterials.Dragonstone).size(1, 2)))));
    }

    private LivingrockLayer() {}
}
