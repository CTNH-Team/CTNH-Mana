package com.magicbee.ctnhmana.integration.emi;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.data.recipe.ElementRitualRecipes;
import com.magicbee.ctnhmana.data.recipe.ElementRitualRecipes.Ritual;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.multiblock.Botania;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.ArrayList;
import java.util.List;

public class ElementRitualEmiRecipe implements EmiRecipe {

    @CN("支架自由摆放 · 森林法杖启动")
    @EN("Free layout · Use forest wand")
    public static Lang layout;
    @CN("额外献祭 1 名流浪商人（3 格内）")
    @EN("Sacrifice 1 trader within 3 blocks")
    public static Lang trader;

    private static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(CTNHMana.id("element_ritual"),
            EmiStack.of(Botania.ELEMENT_RITUAL_ALTAR.asStack())) {

        @Override
        public Component getName() {
            return Botania.ELEMENT_RITUAL_ALTAR.getBlock().getName();
        }
    };

    private final Ritual ritual;
    private final List<EmiIngredient> inputs = new ArrayList<>();
    private final List<EmiStack> outputs;
    private final int elementStart;
    private final int radius;

    static void register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addWorkstation(CATEGORY, EmiStack.of(Botania.ELEMENT_RITUAL_ALTAR.asStack()));
        registry.addWorkstation(CATEGORY, EmiStack.of(CMBlocks.ELEMENT_RELAY.get()));
        registry.addWorkstation(CATEGORY, EmiStack.of(CMBlocks.RUNE_STAND.get()));
        for (var recipe : ElementRitualRecipes.ALL) registry.addRecipe(new ElementRitualEmiRecipe(recipe));
    }

    private ElementRitualEmiRecipe(Ritual ritual) {
        this.ritual = ritual;
        inputs.add(EmiStack.of(ritual.core()));
        // 以实际堆叠上限拆分展示槽。工具和装满的桶仍各占一格，种子保留标签轮换。
        for (var entry : ritual.offerings()) {
            var choices = entry.ingredient().getItems();
            int limit = choices.length == 1 ? Math.max(1, choices[0].getMaxStackSize()) : 1;
            for (int left = entry.count(); left > 0; left -= limit) {
                inputs.add(EmiIngredient.of(entry.ingredient()).setAmount(Math.min(left, limit)));
            }
        }
        elementStart = inputs.size();
        radius = elementStart <= 9 ? 1 : elementStart <= 25 ? 2 : 3;
        ritual.cost().forEach((type, amount) -> inputs.add(new ElementEmiStack(type).setAmount(amount)));
        outputs = List.of(EmiStack.of(ritual.result()));
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return CATEGORY;
    }

    @Override
    public ResourceLocation getId() {
        return CTNHMana.id("/element_ritual/" + ritual.id());
    }

    @Override
    public List<EmiIngredient> getInputs() {
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public int getDisplayWidth() {
        return 166;
    }

    @Override
    public int getDisplayHeight() {
        return 18 * (2 * radius + 1) + 18 * ((ritual.cost().size() + 1) / 2) + 18 + (ritual.trader() ? 12 : 0);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        int centerY = radius * 18;
        widgets.addSlot(inputs.get(0), 54, centerY);
        // 每圈先排上下、左右，再成对填角和边。坐标只影响 EMI，不参与配方匹配。
        int i = 1;
        for (int ring = 1; ring <= radius; ring++) {
            for (int k = 0; k < 2 * ring; k++) {
                int offset = k == 0 ? 0 : (k % 2 == 1 ? (k + 1) / 2 : -k / 2);
                for (int[] point : new int[][] { { offset, -ring }, { -offset, ring },
                        { -ring, -offset }, { ring, offset } }) {
                    if (i == elementStart) break;
                    widgets.addSlot(inputs.get(i++), 54 + point[0] * 18, centerY + point[1] * 18);
                }
            }
        }
        widgets.addFillingArrow(134, centerY - 18, 1500);
        widgets.addSlot(outputs.get(0), 137, centerY).recipeContext(this);
        widgets.addText(Component.literal(ritual.ticks() / 20 + "s"), 136, centerY + 20, 0xFF473247, false);
        int n = 0;
        while (i < inputs.size()) {
            var element = inputs.get(i++);
            int x = 8 + n % 2 * 80;
            int y = 2 * centerY + 20 + n / 2 * 18;
            widgets.addSlot(element, x, y);
            widgets.addText(Component.literal("×" + element.getAmount()), x + 20, y + 5, 0xFF473247, false);
            n++;
        }
        if (ritual.trader()) widgets.addText(trader.translate(), 4, getDisplayHeight() - 24, 0xFF922A32, false);
        widgets.addText(layout.translate(), 4, getDisplayHeight() - 12, 0xFF473247, false);
    }
}
