package com.magicbee.ctnhmana.data.recipe;

import net.minecraft.data.recipes.FinishedRecipe;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.multiblock.WishPool;

import java.util.function.Consumer;

import static com.magicbee.ctnhmana.registry.CMRecipeTypes.WISHING_RECIPES;

public class WishingWillRecipes {

    public static void init(Consumer<FinishedRecipe> provider) {
        // 共用许愿蜂查找配方。运行时先补充所选卡池的额外输入，再计算整批消耗和奖励。
        WISHING_RECIPES.recipeBuilder(CTNHMana.id(WishPool.RUNE_FEAST.id))
                .inputItems(WishPool.COST.get(), 1)
                .duration(WishPool.DURATION)
                .save(provider);
    }
}
