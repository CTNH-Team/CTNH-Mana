package com.magicbee.ctnhmana.data.recipe;

import com.gregtechceu.gtceu.data.recipe.VanillaRecipeHelper;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.function.Consumer;

import static com.magicbee.ctnhmana.registry.CMBlocks.*;

public final class FadedDreamwoodRecipes {

    private FadedDreamwoodRecipes() {}

    public static void init(Consumer<FinishedRecipe> provider) {
        // 限定失色梦之木，避免普通木材也能合成遗忘之城的建材。
        var plank = FADED_DREAMWOOD_PLANKS.get();
        var logs = Ingredient.of(FADED_DREAMWOOD.get(), STRIPPED_FADED_DREAMWOOD.get(),
                FADED_DREAMWOOD_WOOD.get(), STRIPPED_FADED_DREAMWOOD_WOOD.get());
        VanillaRecipeHelper.addShapelessRecipe(provider, FADED_DREAMWOOD_PLANKS.getId(),
                FADED_DREAMWOOD_PLANKS.asStack(4), logs);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_DREAMWOOD_WOOD.getId(),
                FADED_DREAMWOOD_WOOD.asStack(3), "LL", "LL", 'L', FADED_DREAMWOOD.get());
        VanillaRecipeHelper.addShapedRecipe(provider, STRIPPED_FADED_DREAMWOOD_WOOD.getId(),
                STRIPPED_FADED_DREAMWOOD_WOOD.asStack(3), "LL", "LL", 'L', STRIPPED_FADED_DREAMWOOD.get());
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_DREAMWOOD_STAIRS.getId(),
                FADED_DREAMWOOD_STAIRS.asStack(4), "P  ", "PP ", "PPP", 'P', plank);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_DREAMWOOD_SLAB.getId(),
                FADED_DREAMWOOD_SLAB.asStack(6), "PPP", 'P', plank);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_DREAMWOOD_FENCE.getId(),
                FADED_DREAMWOOD_FENCE.asStack(3), "PSP", "PSP", 'P', plank, 'S', Items.STICK);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_DREAMWOOD_FENCE_GATE.getId(),
                FADED_DREAMWOOD_FENCE_GATE.asStack(), "SPS", "SPS", 'P', plank, 'S', Items.STICK);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_DOOR.getId(),
                FADED_DOOR.asStack(3), "PP", "PP", "PP", 'P', plank);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_DREAMWOOD_TRAPDOOR.getId(),
                FADED_DREAMWOOD_TRAPDOOR.asStack(2), "PPP", "PPP", 'P', plank);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_DREAMWOOD_PRESSURE_PLATE.getId(),
                FADED_DREAMWOOD_PRESSURE_PLATE.asStack(), "PP", 'P', plank);
        VanillaRecipeHelper.addShapelessRecipe(provider, FADED_DREAMWOOD_BUTTON.getId(),
                FADED_DREAMWOOD_BUTTON.asStack(), plank);
    }
}
