package com.magicbee.ctnhmana.data.recipe;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;

import net.minecraft.data.recipes.FinishedRecipe;

import com.magicbee.ctnhmana.registry.CMItems;

import java.util.function.Consumer;

import static com.gregtechceu.gtceu.api.data.tag.TagPrefix.*;
import static com.magicbee.ctnhmana.registry.CMMaterials.*;
import static com.magicbee.ctnhmana.registry.CMRecipeTypes.*;
import static vazkii.botania.common.item.BotaniaItems.*;

public class GaiaReactorRecipes {

    // 临时停用，主控组装、专属加工和 AHCC 的原料选择共用此开关。
    public static final boolean ENABLED = false;

    public static void init(Consumer<FinishedRecipe> provider) {
        if (!ENABLED) return;
        GAIA_REACTOR_RECIPES.recipeBuilder("gaia_1")
                .inputItems(terrasteel)
                .outputFluids(Mana.getFluid(100))
                .outputItems(lifeEssence, 4)
                .outputItems(manaDiamond, 5)
                .outputItems(manaPearl, 5)
                .outputItems(ChemicalHelper.get(ingot, ManaSteel), 10)
                .chancedOutput(runeAir.getDefaultInstance(), (int) 2500f, 1)
                .chancedOutput(runeEarth.getDefaultInstance(), (int) 2500f, 1)
                .chancedOutput(runeFire.getDefaultInstance(), (int) 2500f, 1)
                .chancedOutput(runeWater.getDefaultInstance(), (int) 2500f, 1)
                .chancedOutput(runeSpring.getDefaultInstance(), (int) 1000f, 1)
                .chancedOutput(runeSummer.getDefaultInstance(), (int) 1000f, 1)
                .chancedOutput(runeAutumn.getDefaultInstance(), (int) 1000f, 1)
                .chancedOutput(runeWinter.getDefaultInstance(), (int) 1000f, 1)
                .EUt(192000 / 400)
                .duration(400)
                .save(provider);
        GAIA_REACTOR_RECIPES.recipeBuilder("gaia_2")
                .inputItems(gaiaIngot)
                .outputFluids(Mana.getFluid(1000))
                .outputItems(lifeEssence, 16)
                .outputItems(manaDiamond, 8)
                .outputItems(manaPearl, 8)
                .outputItems(dragonstone, 4)
                .outputItems(ChemicalHelper.get(ingot, ManaSteel), 12)
                .outputItems(ChemicalHelper.get(ingot, TerraSteel), 2)
                .chancedOutput(runeAir.getDefaultInstance(), (int) 5000f, 1)
                .chancedOutput(runeFire.getDefaultInstance(), (int) 5000f, 1)
                .chancedOutput(runeEarth.getDefaultInstance(), (int) 5000f, 1)
                .chancedOutput(runeWater.getDefaultInstance(), (int) 5000f, 1)
                .chancedOutput(runeSpring.getDefaultInstance(), (int) 3000f, 1)
                .chancedOutput(runeSummer.getDefaultInstance(), (int) 3000f, 1)
                .chancedOutput(runeAutumn.getDefaultInstance(), (int) 3000f, 1)
                .chancedOutput(runeWinter.getDefaultInstance(), (int) 3000f, 1)
                .chancedOutput(runeMana.getDefaultInstance(), (int) 2000f, 1)
                .chancedOutput(runeLust.getDefaultInstance(), (int) 2000f, 1)
                .chancedOutput(runeGluttony.getDefaultInstance(), (int) 2000f, 1)
                .chancedOutput(runeGreed.getDefaultInstance(), (int) 2000f, 1)
                .chancedOutput(runeSloth.getDefaultInstance(), (int) 2000f, 1)
                .chancedOutput(runePride.getDefaultInstance(), (int) 2000f, 1)
                .chancedOutput(runeWrath.getDefaultInstance(), (int) 2000f, 1)
                .chancedOutput(runeEnvy.getDefaultInstance(), (int) 2000f, 1)
                .EUt(1536000 / 800)
                .duration(800)
                .save(provider);
        GAIA_REACTOR_RECIPES.recipeBuilder("gaia_3")
                .inputItems(ChemicalHelper.get(ingot, AlfSteel))
                .outputFluids(Mana.getFluid(4500))
                .outputItems(ChemicalHelper.get(ingot, Elementium), 4)
                .outputItems(runeMana, 2)
                .chancedOutput(CMItems.ASGARD_RUNE.asStack(), (int) 2000f, 1)
                .chancedOutput(CMItems.VANAHEIM_RUNE.asStack(), (int) 2000f, 1)
                .chancedOutput(CMItems.ALFHEIM_RUNE.asStack(), (int) 2000f, 1)
                .chancedOutput(CMItems.MIDGARD_RUNE.asStack(), (int) 2000f, 1)
                .chancedOutput(CMItems.JOETUNHEIM_RUNE.asStack(), (int) 2000f, 1)
                .chancedOutput(CMItems.MUSPELHEIM_RUNE.asStack(), (int) 2000f, 1)
                .chancedOutput(CMItems.NIFLHEIM_RUNE.asStack(), (int) 2000f, 1)
                .chancedOutput(CMItems.NIDAVELLIR_RUNE.asStack(), (int) 2000f, 1)
                .chancedOutput(CMItems.HELHEIM_RUNE.asStack(), (int) 2000f, 1)
                .chancedOutput(ChemicalHelper.get(ingot, AlfSteel), (int) 2000f, 1)
                .EUt(9126000 / 1200)
                .duration(1200)
                .save(provider);
    }
}
