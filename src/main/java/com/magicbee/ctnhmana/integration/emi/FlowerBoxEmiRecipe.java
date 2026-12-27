package com.magicbee.ctnhmana.integration.emi;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.flowerbox.FlowerElements;
import com.magicbee.ctnhmana.common.item.rune.RuneElementType;
import com.magicbee.ctnhmana.registry.CMBlocks;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import vazkii.botania.common.lib.BotaniaTags;

import java.util.List;

public class FlowerBoxEmiRecipe implements EmiRecipe {

    private static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(CTNHMana.id("flower_box"),
            EmiStack.of(CMBlocks.FLOWER_BOX.get())) {

        @Override
        public Component getName() {
            return CMBlocks.FLOWER_BOX.get().getName();
        }
    };

    private final ResourceLocation id;
    private final EmiStack flower;
    private final List<EmiStack> outputs;

    static void register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addWorkstation(CATEGORY, EmiStack.of(CMBlocks.FLOWER_BOX.get()));
        for (var type : RuneElementType.values()) registry.addEmiStack(new ElementEmiStack(type));
        for (var item : ForgeRegistries.ITEMS) {
            if (!FlowerElements.defaults().containsKey(item) &&
                    !item.builtInRegistryHolder().is(BotaniaTags.Items.GENERATING_SPECIAL_FLOWERS))
                continue;
            var elements = FlowerElements.of(new ItemStack(item));
            if (!elements.isEmpty()) registry.addRecipe(new FlowerBoxEmiRecipe(item, elements));
        }
    }

    private FlowerBoxEmiRecipe(Item item, List<RuneElementType> elements) {
        var key = ForgeRegistries.ITEMS.getKey(item);
        id = CTNHMana.id("/flower_box/" + key.getNamespace() + "/" + key.getPath());
        flower = EmiStack.of(item);
        outputs = elements.stream().<EmiStack>map(ElementEmiStack::new).toList();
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
    public List<EmiIngredient> getInputs() {
        return List.of(flower);
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    // 输出是互斥选项，禁止配方树把它们当成同时生成的副产物。
    @Override
    public boolean supportsRecipeTree() {
        return false;
    }

    @Override
    public int getDisplayWidth() {
        return 164;
    }

    @Override
    public int getDisplayHeight() {
        return 72;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(flower, 7, 1).catalyst(true);
        widgets.addSlot(EmiStack.of(CMBlocks.FLOWER_BOX.get()), 7, 20).catalyst(true);
        widgets.addFillingArrow(32, 11, 1000);
        int x = 110 - outputs.size() * 10;
        for (var output : outputs) {
            widgets.addSlot(output, x, 11).recipeContext(this);
            x += 20;
        }
        widgets.addText(FlowerElements.ratio.translate(), 7, 43, 0xFF30263F, false);
        widgets.addText(FlowerElements.choice.translate(), 7, 57, 0xFF564567, false);
    }
}
