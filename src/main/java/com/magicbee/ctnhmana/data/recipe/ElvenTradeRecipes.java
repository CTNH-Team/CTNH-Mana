package com.magicbee.ctnhmana.data.recipe;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraftforge.common.crafting.StrictNBTIngredient;

import com.magicbee.ctnhmana.data.recipe.builder.botania.ElvenTradeRecipeBuilder;

import java.util.function.Consumer;

import static com.magicbee.ctnhmana.registry.CMItems.ADVANCED_MANA_CAPACITOR;
import static com.magicbee.ctnhmana.registry.CMItems.ADVANCED_MANA_DIODE;
import static com.magicbee.ctnhmana.registry.CMItems.ADVANCED_MANA_INDUCTOR;
import static com.magicbee.ctnhmana.registry.CMItems.ADVANCED_MANA_RESISTOR;
import static com.magicbee.ctnhmana.registry.CMItems.MAGIC_COORDINATE_RELOCATOR;
import static com.magicbee.ctnhmana.registry.CMItems.MANA_CAPACITOR;
import static com.magicbee.ctnhmana.registry.CMItems.MANA_DIODE;
import static com.magicbee.ctnhmana.registry.CMItems.MANA_INDUCTOR;
import static com.magicbee.ctnhmana.registry.CMItems.MANA_RESISTOR;

@SuppressWarnings("removal")
public class ElvenTradeRecipes {

    public static void init(Consumer<FinishedRecipe> provider) {
        // 严格匹配空白重定位器，避免已定位的输出再次匹配同一交易。
        ElvenTradeRecipeBuilder.builder("magic_coordinate_relocator")
                .input(StrictNBTIngredient.of(MAGIC_COORDINATE_RELOCATOR.asStack()))
                .output(MAGIC_COORDINATE_RELOCATOR.get().locatedStack())
                .save(provider);
        ElvenTradeRecipeBuilder.builder("advanced_mana_resistor")
                .input(MANA_RESISTOR.asStack(), MANA_RESISTOR.asStack())
                .output(ADVANCED_MANA_RESISTOR.asStack())
                .save(provider);

        ElvenTradeRecipeBuilder.builder("advanced_mana_diode")
                .input(MANA_DIODE.asStack(), MANA_DIODE.asStack())
                .output(ADVANCED_MANA_DIODE.asStack())
                .save(provider);
        // ElvenTradeRecipeBuilder.builder("advanced_mana_transistor")
        // .input(TRANSISTOR.asStack(), MANA_TRANSISTOR.asStack())
        // .output(ADVANCED_MANA_TRANSISTOR.asStack())
        // .save(provider);
        ElvenTradeRecipeBuilder.builder("advanced_mana_capacitor")
                .input(MANA_CAPACITOR.asStack(), MANA_CAPACITOR.asStack())
                .output(ADVANCED_MANA_CAPACITOR.asStack())
                .save(provider);
        ElvenTradeRecipeBuilder.builder("advanced_mana_inductor")
                .input(MANA_INDUCTOR.asStack(), MANA_INDUCTOR.asStack())
                .output(ADVANCED_MANA_INDUCTOR.asStack())
                .save(provider);
    }
}
