package com.magicbee.ctnhmana.integration.emi;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.multiblock.loom.Rune;
import com.magicbee.ctnhmana.registry.CMItems;
import com.magicbee.ctnhmana.registry.CMMachines;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.magicbee.ctnhmana.registry.CMMultiblockMachines.RUNIC_LOOM;

/** 单枚符文的基础成本索引。只在 EMI 注册，实际产物由主控按整轮资源抽取。 */
public final class RuneWeavingEmiRecipe implements EmiRecipe {

    @CN("随机抽取 · 单枚基础消耗")
    @EN("Random draw · Base cost per rune")
    public static Lang baseCost;
    @CN("锁定媒介（暂未开放）")
    @EN("Locking medium (unavailable)")
    public static Lang lock;
    @CN("基岩仅作占位，锻刻时无需投入")
    @EN("Placeholder only. No bedrock is required.")
    public static Lang placeholder;

    private static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(CTNHMana.id("rune_weaving_guide"),
            EmiStack.of(RUNIC_LOOM.asStack())) {

        @Override
        public Component getName() {
            return RUNIC_LOOM.getBlock().getName();
        }
    };

    private final ResourceLocation id;
    private final List<EmiIngredient> inputs = new ArrayList<>();
    private final List<EmiStack> outputs;

    static void register(EmiRegistry registry) {
        registry.addCategory(CATEGORY);
        registry.addWorkstation(CATEGORY, EmiStack.of(RUNIC_LOOM.asStack()));
        registry.addWorkstation(CATEGORY, EmiStack.of(CMMachines.ELEMENT_ENERGY_HATCH.asStack()));
        registry.addWorkstation(CATEGORY, EmiStack.of(CMMachines.SPIRIT_CATALYST_HATCH.asStack()));
        for (var rune : Rune.values()) registry.addRecipe(new RuneWeavingEmiRecipe(rune));
    }

    private RuneWeavingEmiRecipe(Rune rune) {
        id = CTNHMana.id("/rune_weaving/" + rune.name().toLowerCase(Locale.ROOT));
        inputs.add(EmiStack.of(CMItems.EMPTY_RUNE.get()));
        inputs.add(EmiStack.of(rune.essence()));
        rune.forEachCost((type, amount) -> inputs.add(new ElementEmiStack(type).setAmount(amount)));
        outputs = List.of(EmiStack.of(rune.result()));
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
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return outputs;
    }

    @Override
    public boolean supportsRecipeTree() {
        // 抽取概率随库存而变，不能让材料树按确定产出反推数量。
        return false;
    }

    @Override
    public int getDisplayWidth() {
        return 174;
    }

    @Override
    public int getDisplayHeight() {
        return 60 + 18 * ((inputs.size() - 2 + 1) / 2);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addText(baseCost.translate(), 4, 2, 0xFF473247, false);
        widgets.addSlot(inputs.get(0), 26, 15);
        widgets.addSlot(inputs.get(1), 46, 15);
        widgets.addFillingArrow(76, 16, 1500);
        widgets.addSlot(outputs.get(0), 116, 15).recipeContext(this);

        for (int i = 2; i < inputs.size(); i++) {
            var element = inputs.get(i);
            int x = 4 + (i - 2) % 2 * 84;
            int y = 36 + (i - 2) / 2 * 18;
            widgets.addSlot(element, x, y);
            widgets.addText(Component.literal("×" + element.getAmount()), x + 21, y + 5, 0xFF473247, false);
        }
        // 占位图标不加入输入或催化剂列表，查询基岩用途时也不会列出这些页面。
        int bottom = getDisplayHeight() - 20;
        widgets.addSlot(EmiStack.of(Blocks.BEDROCK), 4, bottom).appendTooltip(placeholder.translate());
        widgets.addText(lock.translate(), 25, bottom + 5, 0xFF695474, false);
    }
}
