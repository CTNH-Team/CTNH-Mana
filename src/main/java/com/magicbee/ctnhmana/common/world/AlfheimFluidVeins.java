package com.magicbee.ctnhmana.common.world;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.worldgen.bedrockfluid.BedrockFluidDefinition;
import com.gregtechceu.gtceu.api.data.worldgen.bedrockfluid.FluidVeinWorldEntry;
import com.gregtechceu.gtceu.api.registry.GTRegistries;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.event.DestructionSeason;
import com.magicbee.ctnhmana.registry.CMMaterials;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.Set;

public final class AlfheimFluidVeins {

    private static final ResourceLocation GLIMMERING = CTNHMana.id("glimmering_spring_deposit");
    private static final ResourceLocation CURSED = CTNHMana.id("cursed_spring_deposit");

    @Key("gtceu.jei.bedrock_fluid.glimmering_spring_deposit")
    @CN("闪光之泉（闪光之湖、沙漠绿洲、深岩绿洲，非毁灭季）")
    @EN("Glimmering Spring (Glimmering Lake and both oases, outside the Destruction Season)")
    public static Lang glimmeringSpring;

    @Key("gtceu.jei.bedrock_fluid.cursed_spring_deposit")
    @CN("咒光之泉（闪光之湖、沙漠绿洲、深岩绿洲，毁灭季）")
    @EN("Cursed Spring (Glimmering Lake and both oases, Destruction Season)")
    public static Lang cursedSpring;

    @Key("gtceu.jei.bedrock_fluid.void_substrate_deposit")
    @CN("空无基质（遗忘之地，全年）")
    @EN("Void Substrate (Forgotten Land, all seasons)")
    public static Lang voidSubstrate;

    private AlfheimFluidVeins() {}

    public static void register() {
        // 只给目标群系增加权重。两种泉水共用一个矿脉，咒光之泉不参与随机抽取。
        vein(GLIMMERING, CMMaterials.GlimmeringSpring)
                .biomes(100, Alfheim.GLIMMERING_LAKE, Alfheim.DESERT_OASIS, Alfheim.DEEP_OASIS).register();
        vein(CURSED, CMMaterials.CursedSpring).register();
        vein(CTNHMana.id("void_substrate_deposit"), CMMaterials.VoidSubstrate)
                .biomes(100, Alfheim.FORGOTTEN_LAND).register();
    }

    private static BedrockFluidDefinition.Builder vein(ResourceLocation id, Material material) {
        return BedrockFluidDefinition.builder(id).dimensions(Set.of(Alfheim.LEVEL))
                .fluid(material::getFluid).weight(0).yield(100, 200)
                .depletionAmount(1).depletionChance(100).depletedYield(20);
    }

    public static FluidVeinWorldEntry seasonalEntry(ServerLevel level, FluidVeinWorldEntry entry) {
        String id = entry.getVeinId();
        if (!GLIMMERING.toString().equals(id) && !CURSED.toString().equals(id)) return entry;
        var target = DestructionSeason.isActive(level) ? CURSED : GLIMMERING;
        if (target.toString().equals(id)) return entry;
        var definition = GTRegistries.BEDROCK_FLUID_DEFINITIONS.get(target);
        if (definition == null) return entry;
        return new FluidVeinWorldEntry(definition, entry.getFluidYield(), entry.getOperationsRemaining());
    }
}
