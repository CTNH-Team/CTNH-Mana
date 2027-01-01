package com.magicbee.ctnhmana.data.recipe;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraftforge.common.Tags;

import com.magicbee.ctnhmana.data.recipe.builder.botania.PetalRecipeBuilder;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.CMItems;
import com.magicbee.ctnhmana.registry.CMMaterials;
import vazkii.botania.common.item.BotaniaItems;

import java.util.function.Consumer;

import static com.gregtechceu.gtceu.api.GTValues.*;
import static com.gregtechceu.gtceu.api.data.tag.TagPrefix.dust;
import static com.gregtechceu.gtceu.common.data.GTMaterials.CalciumCarbonate;
import static com.gregtechceu.gtceu.common.data.GTMaterials.NetherQuartz;
import static com.gregtechceu.gtceu.common.data.GTRecipeTypes.*;
import static com.magicbee.ctnhmana.data.recipe.utils.BotaniaIngredients.*;

public final class MagicCrystalRecipes {

    private MagicCrystalRecipes() {}

    public static void init(Consumer<FinishedRecipe> provider) {
        CHEMICAL_RECIPES.recipeBuilder("mana_crystal_matrix")
                .inputItems(dust, NetherQuartz, 4)
                .inputItems(dust, CMMaterials.Fused_Mana)
                .inputFluids(CMMaterials.VoidSubstrate.getFluid(1000))
                .outputFluids(CMMaterials.ManaCrystalMatrix.getFluid(1000))
                .duration(10 * 20).EUt(VA[MV]).save(provider);

        AUTOCLAVE_RECIPES.recipeBuilder("saturated_crystal_matrix")
                .inputFluids(CMMaterials.ManaCrystalMatrix.getFluid(1000))
                .inputItems(dust, CalciumCarbonate, 2)
                .outputFluids(CMMaterials.SaturatedCrystalMatrix.getFluid(1000))
                .duration(16 * 20).EUt(VA[MV]).save(provider);

        CHEMICAL_RECIPES.recipeBuilder("glimmering_mana_crystal")
                .inputFluids(CMMaterials.SaturatedCrystalMatrix.getFluid(1000))
                .inputItems(CMBlocks.IRIDESCENT_CLUSTER.asStack())
                .inputFluids(CMMaterials.GlimmeringSpring.getFluid(1000))
                .outputItems(CMItems.GLIMMERING_MANA_CRYSTAL.asStack())
                .duration(20 * 20).EUt(VA[MV]).save(provider);

        LASER_ENGRAVER_RECIPES.recipeBuilder("active_glimmering_mana_crystal")
                .inputItems(CMItems.GLIMMERING_MANA_CRYSTAL.asStack())
                .inputItems(BotaniaItems.runeMana)
                .outputItems(CMItems.ACTIVE_GLIMMERING_MANA_CRYSTAL.asStack())
                .duration(8 * 20).EUt(VA[HV]).save(provider);

        PetalRecipeBuilder.builder("crystal_epiphyllum")
                .input(WHITE, LIGHTBLUE, CYAN, PURPLE)
                .input(BotaniaItems.manaQuartz.getDefaultInstance())
                .reagent(Tags.Items.SEEDS)
                .output(CMBlocks.CRYSTAL_EPIPHYLLUM.asStack())
                .save(provider);
    }
}
