package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import com.magicbee.ctnhmana.CTNHMana;
import com.mojang.serialization.Codec;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

/** 维度和群系本身由 data/ctnhmana 下的数据包注册。 */
public final class Alfheim {

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES,
            CTNHMana.MODID);
    public static final DeferredRegister<WorldCarver<?>> CARVERS = DeferredRegister
            .create(ForgeRegistries.WORLD_CARVERS, CTNHMana.MODID);
    public static final DeferredRegister<Codec<? extends DensityFunction>> DENSITIES = DeferredRegister
            .create(Registries.DENSITY_FUNCTION_TYPE, CTNHMana.MODID);

    static {
        DENSITIES.register("lake_basin", () -> LakeBasin.CODEC.codec());
        DENSITIES.register("rift_border", () -> RiftBorder.CODEC.codec());
        DENSITIES.register("burial_wilds", () -> BurialWilds.CODEC.codec());
        DENSITIES.register("desert_basin", () -> DesertBasin.CODEC.codec());
        DENSITIES.register("forgotten_land", () -> ForgottenLand.CODEC.codec());
        FEATURES.register("forgotten_traces", ForgottenTracesFeature::new);
        FEATURES.register("desert_details", DesertFeature::new);
        FEATURES.register("great_rift", () -> new GreatRiftFeature(false));
        FEATURES.register("rift_scars", () -> new GreatRiftFeature(true));
        FEATURES.register("world_tree", WorldTreeFeature::new);
        FEATURES.register("burning_burial_pit", BurningBurialPitFeature::new);
        FEATURES.register("damaged_device", DamagedDeviceFeature::new);
        FEATURES.register("damaged_watchtower", DamagedWatchtowerFeature::new);
        FEATURES.register("battlefield_ruins", BattlefieldRuinsFeature::new);
        FEATURES.register("burial_debris", BurialDebrisFeature::new);
        CARVERS.register("alfheim_caves", AlfheimCaveCarver::new);
        FEATURES.register("lake_details", LakeFeature::new);
        FEATURES.register("rainbow_meadow", RainbowMeadowFeature::new);
        FEATURES.register("mountain_details", MountainFeature::new);
        FEATURES.register("glimmering_forest", GlimmeringForestFeature::new);
    }

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, CTNHMana.id("alfheim"));
    public static final ResourceKey<Biome> FORGOTTEN_LAND = ResourceKey.create(Registries.BIOME,
            CTNHMana.id("forgotten_land"));

    @Key("biome.ctnhmana.forgotten_land")
    @CN("遗忘之地")
    @EN("Forgotten Land")
    public static Lang forgottenLandName;

    public static final ResourceKey<Biome> IRIDESCENT_DESERT = ResourceKey.create(Registries.BIOME,
            CTNHMana.id("iridescent_desert"));
    public static final ResourceKey<Biome> DESERT_OASIS = ResourceKey.create(Registries.BIOME,
            CTNHMana.id("desert_oasis"));

    @Key("biome.ctnhmana.iridescent_desert")
    @CN("虹境荒漠")
    @EN("Iridescent Desert")
    public static Lang desertName;

    @Key("biome.ctnhmana.desert_oasis")
    @CN("沙漠绿洲")
    @EN("Desert Oasis")
    public static Lang desertOasisName;

    public static final ResourceKey<Biome> BURIAL_WILDS = ResourceKey.create(Registries.BIOME,
            CTNHMana.id("burial_wilds"));

    @Key("biome.ctnhmana.burial_wilds")
    @CN("众神死亡的荒野")
    @EN("Wastes of the Fallen Gods")
    public static Lang burialWildsName;

    public static final ResourceKey<Biome> GREAT_RIFT = ResourceKey.create(Registries.BIOME, CTNHMana.id("great_rift"));

    @Key("biome.ctnhmana.great_rift")
    @CN("大裂隙")
    @EN("Great Rift")
    public static Lang riftName;

    public static final ResourceKey<Biome> RAINBOW_MEADOW = ResourceKey.create(Registries.BIOME,
            CTNHMana.id("rainbow_meadow"));

    @Key("biome.ctnhmana.rainbow_meadow")
    @CN("虹彩花海")
    @EN("Rainbow Meadow")
    public static Lang meadowName;

    public static final ResourceKey<Biome> ETERNAL_PLAINS = ResourceKey.create(Registries.BIOME,
            CTNHMana.id("eternal_plains"));
    public static final ResourceKey<Biome> GLIMMERING_FOREST = ResourceKey.create(Registries.BIOME,
            CTNHMana.id("glimmering_forest"));

    @Key("biome.ctnhmana.glimmering_forest")
    @CN("微光森林")
    @EN("Glimmering Forest")
    public static Lang forestName;
    public static final ResourceKey<Biome> GLIMMERING_LAKE = ResourceKey.create(Registries.BIOME,
            CTNHMana.id("glimmering_lake"));
    public static final ResourceKey<Biome> METAMORPHIC_MOUNTAINS = ResourceKey.create(Registries.BIOME,
            CTNHMana.id("metamorphic_mountains"));
    public static final ResourceKey<Biome> DEEP_OASIS = ResourceKey.create(Registries.BIOME, CTNHMana.id("deep_oasis"));

    @Key("biome.ctnhmana.metamorphic_mountains")
    @CN("异构山")
    @EN("Metamorphic Mountains")
    public static Lang mountainName;

    @Key("biome.ctnhmana.deep_oasis")
    @CN("深岩绿洲")
    @EN("Deep Rock Oasis")
    public static Lang oasisName;

    @Key("biome.ctnhmana.glimmering_lake")
    @CN("闪光之湖")
    @EN("Glimmering Lake")
    public static Lang lakeName;

    @Key("ctnhmana.ore_vein.dragonstone_vein")
    @CN("龙石矿脉")
    @EN("Dragonstone Vein")
    public static Lang dragonstoneVein;

    @Key("ctnhmana.ore_vein.glimmering_lake_gold_vein")
    @CN("闪光之湖金矿脉")
    @EN("Glimmering Lake Gold Vein")
    public static Lang lakeGoldVein;

    @Key("ctnhmana.ore_vein.iridescent_desert_oilsands_vein")
    @CN("虹境荒漠油砂矿脉")
    @EN("Iridescent Desert Oilsands Vein")
    public static Lang desertOilsandsVein;

    @Key("dimension.ctnhmana.alfheim")
    @CN("亚尔夫海姆")
    @EN("Alfheim")
    public static Lang dimensionName;

    @Key("biome.ctnhmana.eternal_plains")
    @CN("永恒平原")
    @EN("Eternal Plains")
    public static Lang plainsName;

    private Alfheim() {}
}
