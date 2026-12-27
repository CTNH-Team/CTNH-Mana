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

        VanillaRecipeHelper.addShapedRecipe(provider, FADED_BOOKSHELF.getId(),
                FADED_BOOKSHELF.asStack(), "PPP", "BBB", "PPP", 'P', plank, 'B', Items.BOOK);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_GLASS_PANE.getId(),
                FADED_GLASS_PANE.asStack(16), "GGG", "GGG", 'G', FADED_GLASS.get());
        VanillaRecipeHelper.addShapedRecipe(provider, FORGOTTEN_LANTERN.getId(),
                FORGOTTEN_LANTERN.asStack(), "NNN", "NFN", "NNN", 'N', Items.IRON_NUGGET,
                'F', FADED_MYSTICAL_FLOWER.get());

        var bricks = FADED_LIVINGROCK_BRICKS.get();
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_LIVINGROCK_BRICKS.getId(),
                FADED_LIVINGROCK_BRICKS.asStack(4), "SS", "SS", 'S', FADED_STONE.get());
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_LIVINGROCK_BRICK_STAIRS.getId(),
                FADED_LIVINGROCK_BRICK_STAIRS.asStack(4), "B  ", "BB ", "BBB", 'B', bricks);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_LIVINGROCK_BRICK_SLAB.getId(),
                FADED_LIVINGROCK_BRICK_SLAB.asStack(6), "BBB", 'B', bricks);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_LIVINGROCK_BRICK_WALL.getId(),
                FADED_LIVINGROCK_BRICK_WALL.asStack(6), "BBB", "BBB", 'B', bricks);
        VanillaRecipeHelper.addShapedRecipe(provider, CHISELED_FADED_LIVINGROCK_BRICKS.getId(),
                CHISELED_FADED_LIVINGROCK_BRICKS.asStack(), "S", "S", 'S', FADED_LIVINGROCK_BRICK_SLAB.get());
        VanillaRecipeHelper.addSmeltingRecipe(provider, CRACKED_FADED_LIVINGROCK_BRICKS.getId(),
                FADED_LIVINGROCK_BRICKS.asStack(), CRACKED_FADED_LIVINGROCK_BRICKS.asStack(), 0.1F);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_LIVINGROCK_PILLAR.getId(),
                FADED_LIVINGROCK_PILLAR.asStack(2), "B", "B", 'B', bricks);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_PAVING_STONE.getId(),
                FADED_PAVING_STONE.asStack(2), "BB", 'B', bricks);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_STAR_CHART_BRICK.getId(),
                FADED_STAR_CHART_BRICK.asStack(8), "BBB", "BAB", "BBB", 'B', bricks, 'A', Items.AMETHYST_SHARD);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_TILES.getId(),
                FADED_TILES.asStack(4), "BB", "BB", 'B', bricks);
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_TILE_STAIRS.getId(),
                FADED_TILE_STAIRS.asStack(4), "T  ", "TT ", "TTT", 'T', FADED_TILES.get());
        VanillaRecipeHelper.addShapedRecipe(provider, FADED_TILE_SLAB.getId(),
                FADED_TILE_SLAB.asStack(6), "TTT", 'T', FADED_TILES.get());
    }
}
