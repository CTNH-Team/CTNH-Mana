package com.magicbee.ctnhmana.integration.emi;

import com.lowdragmc.lowdraglib.emi.ModularEmiRecipe;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.gui.WishPanel;
import com.magicbee.ctnhmana.common.multiblock.WishPool;
import com.magicbee.ctnhmana.registry.CMMultiblockMachines;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;

public final class WishEmiRecipe extends ModularEmiRecipe<WidgetGroup> {

    private static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(CTNHMana.id("wishing_well"),
            EmiStack.of(CMMultiblockMachines.WISHINGWILLER.asStack())) {
        @Override
        public Component getName() {
            return CMMultiblockMachines.WISHINGWILLER.getBlock().getName();
        }
    };
    private final ResourceLocation id;

    static void register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addWorkstation(CATEGORY, EmiStack.of(CMMultiblockMachines.WISHINGWILLER.asStack()));
        for (var pool : WishPool.values()) registry.addRecipe(new WishEmiRecipe(pool));
    }

    private WishEmiRecipe(WishPool pool) {
        super(() -> WishPanel.banner(pool, 240));
        id = CTNHMana.id("/wishing_well/" + pool.id);
        inputs.add(EmiStack.of(WishPool.COST.get()));
        var extra = pool.extraCost();
        if (!extra.isEmpty()) inputs.add(EmiStack.of(extra));
        for (var reward : pool.rewards()) outputs.add(EmiStack.of(reward));
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return CATEGORY;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public int getDisplayHeight() {
        return 177;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        super.addWidgets(widgets);
        for (int i = 0; i < inputs.size(); i++) {
            widgets.addSlot(inputs.get(i), 6, 140 + 18 * i - 9 * (inputs.size() - 1));
        }
        for (int i = 0; i < outputs.size(); i++) {
            widgets.addSlot(outputs.get(i), 46 + i % 10 * 18, 122 + i / 10 * 18).recipeContext(this);
        }
    }

    @Override
    public boolean supportsRecipeTree() {
        return false;
    }
}
