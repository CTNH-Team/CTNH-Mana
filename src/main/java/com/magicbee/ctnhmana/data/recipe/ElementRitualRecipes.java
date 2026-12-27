package com.magicbee.ctnhmana.data.recipe;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.api.item.tool.ToolHelper;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.Tags;

import com.magicbee.ctnhmana.common.item.rune.RuneElementType;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.wintercogs.ae2omnicells.common.init.OCItems;
import io.github.lounode.extrabotany.common.item.ExtraBotanyItems;
import tech.luckyblock.mcmod.ctnhenergy.registry.CEItems;
import vazkii.botania.common.block.BotaniaBlocks;
import wayoftime.bloodmagic.common.block.BloodMagicBlocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.github.L_Ender.cataclysm.init.ModItems.ATHAME;
import static com.github.L_Ender.cataclysm.init.ModItems.FLAME_EYE;
import static com.gregtechceu.gtceu.api.GTValues.ZPM;
import static com.gregtechceu.gtceu.api.data.tag.TagPrefix.*;
import static com.gregtechceu.gtceu.common.data.GTItems.QUANTUM_EYE;
import static com.hollingsworth.arsnouveau.setup.registry.ItemsRegistry.WILDEN_SPIKE;
import static com.magicbee.ctnhmana.common.item.rune.RuneElementType.*;
import static com.magicbee.ctnhmana.registry.CMItems.*;
import static com.magicbee.ctnhmana.registry.CMMaterials.*;
import static net.minecraft.world.item.Items.DIAMOND_SWORD;
import static net.minecraft.world.item.Items.NETHER_STAR;
import static vazkii.botania.common.block.BotaniaFlowerBlocks.*;
import static vazkii.botania.common.item.BotaniaItems.*;
import static wayoftime.bloodmagic.common.item.BloodMagicItems.*;

@SuppressWarnings("removal")
public final class ElementRitualRecipes {

    public record Offering(Ingredient ingredient, int count) {}

    public record Ritual(String id, ItemStack core, List<Offering> offerings, Map<RuneElementType, Integer> cost,
                         int ticks, ItemStack result, boolean trader) {}

    // 旧仪式中的对称摆位已折算成件数。相同物品合并，实际堆叠上限由 EMI 和支架分别处理。
    private static class Materials {

        private final Map<Item, Integer> counts = new LinkedHashMap<>();
        private final List<Offering> alternatives = new ArrayList<>();

        Materials add(ItemLike item) {
            return add(item, 1);
        }

        Materials add(ItemLike item, int count) {
            counts.merge(item.asItem(), count, Integer::sum);
            return this;
        }

        Materials add(Ingredient ingredient) {
            alternatives.add(new Offering(ingredient, 1));
            return this;
        }

        List<Offering> build() {
            var entries = new ArrayList<Offering>();
            counts.forEach((item, count) -> entries.add(new Offering(Ingredient.of(item), count)));
            entries.addAll(alternatives);
            return List.copyOf(entries);
        }
    }

    // 四项按主到次分配。整数除法的余数交给主元素，保证费用总额与原 Mana 完全一致。
    private static Map<RuneElementType, Integer> split(int mana, RuneElementType first, RuneElementType second,
                                                       RuneElementType third, RuneElementType fourth) {
        int b = mana * 30 / 100;
        int c = mana * 20 / 100;
        int d = mana * 10 / 100;
        var cost = new LinkedHashMap<RuneElementType, Integer>();
        cost.put(first, mana - b - c - d);
        cost.put(second, b);
        cost.put(third, c);
        cost.put(fourth, d);
        if (cost.size() != 4 || d <= 0) throw new IllegalArgumentException("Expected four distinct ritual elements");
        return Collections.unmodifiableMap(cost);
    }

    // 保留原测试配方的单一火元素费用，和奥利哈精魄为核心的正式仪式分开。
    public static final List<Ritual> ALL = List.of(
            bloodAltar(),
            new Ritual("concerto_rose", new ItemStack(Items.POPPY), new Materials()
                    .add(runeSpring, 32).add(MUSPELHEIM_RUNE.get(), 16).add(runeFire, 16)
                    .add(manaDiamond).add(Items.NOTE_BLOCK).build(),
                    Map.of(FIRE, 100_000, WIND, 30_000, EARTH, 30_000, SIN, 30_000),
                    200, CMBlocks.CONCERTO_ROSE.asStack(), false),
            new Ritual("terra_broadsword", new ItemStack(terraSword), new Materials()
                    .add(ExtraBotanyItems.orichalcos, 4).add(BotaniaBlocks.terrasteelBlock, 4)
                    .add(ChemicalHelper.get(ingot, AlfSteel).getItem(), 2)
                    .add(runeEarth, 64).add(runeAutumn, 64).add(runeMana, 8).add(MIDGARD_RUNE.get(), 16)
                    .add(GIGA_MANA_SPIRIT.get(), 128).build(),
                    Map.of(EARTH, 1_000_000, FIRE, 100_000, WATER, 100_000, WIND, 100_000),
                    200, TERRA_BROADSWORD.asStack(), false),
            new Ritual("anatta_lotus", new ItemStack(endoflame), new Materials().add(runeFire, 12).build(),
                    Map.of(FIRE, 10_000), 200, CMBlocks.ANATTA_LOTUS.asStack(), false),
            new Ritual("yuriko", new ItemStack(pureDaisy), new Materials()
                    .add(runeSummer, 6).add(runeAutumn, 6).add(ChemicalHelper.get(ingot, YURIKO).getItem(), 4)
                    .add(terraSword).add(manaDiamond).add(whitePetal).build(),
                    split(79_631, WIND, EARTH, WATER, SIN), 200, YURIKO_RING.asStack(), true),
            new Ritual("twist_rune", ENDSLATE.asStack(), new Materials()
                    .add(SPEED_RUNE_2_ITEM.get(), 4).add(SPEED_RUNE_ITEM.get(), 4)
                    .add(SACRIFICE_RUNE_ITEM.get(), 4).add(SACRIFICE_RUNE_2_ITEM.get(), 4)
                    .add(ChemicalHelper.get(block, PRIMOVOLITHEST).getItem(), 4).add(Zenith_essence.getBucket(), 3)
                    .build(),
                    split(500_000, SIN, FIRE, EARTH, WIND), 200, TWIST_RUNE.asStack(), false),
            new Ritual("sacrificial_dagger", new ItemStack(ChemicalHelper.get(gemChipped, GTMaterials.Glass).getItem()),
                    new Materials().add(enderDagger).add(ATHAME.get())
                            .add(ToolHelper.get(GTToolType.KNIFE, GTMaterials.RoseGold).getItem(), 2)
                            .add(WILDEN_SPIKE.get()).add(DIAMOND_SWORD).add(runeGreed).add(runeWrath).add(redString)
                            .build(),
                    split(1_000_000, SIN, FIRE, WIND, EARTH), 200, new ItemStack(SACRIFICIAL_DAGGER.get()), true),
            new Ritual("horizon_rune", BROKEN_RUNE.asStack(), new Materials()
                    .add(MUSPELHEIM_RUNE.get(), 2).add(NIFLHEIM_RUNE.get(), 2).add(runeLust, 2).add(runePride, 2)
                    .add(ChemicalHelper.get(ingot, Plus_Mana).getItem(), 4).add(QUANTUM_EYE.asItem(), 12)
                    .add(Zenith_essence.getBucket(), 3).build(),
                    split(500_000, WIND, WATER, FIRE, SIN), 200, HORIZEN_RUNE.asStack(), false),
            new Ritual("starlight_rune_from_proliferation", PROLIFERATION_RUNE.asStack(), new Materials()
                    .add(NETHER_STAR, 4).add(STARLIGHT_RUNE.get()).add(Zenith_essence.getBucket(), 2).build(),
                    split(250_000, WIND, WATER, EARTH, FIRE), 200, STARLIGHT_RUNE.asStack(2), false),
            new Ritual("twist_rune_from_proliferation", PROLIFERATION_RUNE.asStack(), new Materials()
                    .add(STEADFAST_CORE.get()).add(VENGEFUL_CORE.get()).add(CORROSIVE_CORE.get())
                    .add(DESTRUCTIVE_CORE.get()).add(TWIST_RUNE.get()).add(Zenith_essence.getBucket(), 2).build(),
                    split(250_000, SIN, FIRE, EARTH, WIND), 200, TWIST_RUNE.asStack(2), false),
            new Ritual("horizen_rune_from_proliferation", PROLIFERATION_RUNE.asStack(), new Materials()
                    .add(QUANTUM_EYE.asItem(), 4).add(HORIZEN_RUNE.get()).add(Zenith_essence.getBucket(), 2).build(),
                    split(250_000, WIND, WATER, FIRE, SIN), 200, HORIZEN_RUNE.asStack(2), false),
            new Ritual("brunmeflower", ORICHALCOS_SPIRIT.asStack(), new Materials()
                    .add(FLAME_EYE.get(), 2).add(endoflame, 7).add(thermalily, 4)
                    .add(MUSPELHEIM_RUNE.get(), 4).add(runeFire, 8).add(Ingredient.of(Tags.Items.SEEDS)).build(),
                    split(3_000, FIRE, SIN, EARTH, WIND), 200, CMBlocks.ANATTA_LOTUS.asStack(), false),
            quasarRune());

    private static Ritual bloodAltar() {
        return new Ritual("blood_altar", new ItemStack(thermalily), new Materials()
                .add(runeGreed).add(runeEnvy).add(runeLust).add(runeWrath).add(runeSloth).add(runeGluttony)
                .add(runeMana).add(runePride).add(ChemicalHelper.get(block, GTMaterials.Redstone).getItem(), 2)
                .add(ChemicalHelper.get(plate, GTMaterials.BlackSteel).getItem(), 2)
                .add(ChemicalHelper.get(plate, GTMaterials.RedSteel).getItem())
                .add(ChemicalHelper.get(plateDense, GTMaterials.Obsidian).getItem(), 5)
                .add(redString).add(superLavaPendant).add(ExtraBotanyItems.shadowium).build(),
                split(666_666, SIN, FIRE, EARTH, WATER), 1200, new ItemStack(BloodMagicBlocks.BLOOD_ALTAR.get()),
                false);
    }

    // 原配方位于 Core 的 TwistedFusionRecipes，依赖的物品均可从 Mana 已有依赖直接引用。
    private static Ritual quasarRune() {
        return new Ritual("quasar_rune", new ItemStack(terraSword), new Materials()
                .add(HORIZEN_RUNE.get(), 2).add(STARLIGHT_RUNE.get(), 2).add(TWIST_RUNE.get(), 2)
                .add(PROLIFERATION_RUNE.get(), 2).add(OCItems.OMNI_CELL_COMPONENT_1M.get(), 3)
                .add(OCItems.COMPLEX_OMNI_CELL_COMPONENT_1M.get(), 3)
                .add(OCItems.QUANTUM_OMNI_CELL_COMPONENT_1K.get(), 3)
                .add(CEItems.EU_CELL[ZPM].get(), 3).add(Zenith_essence.getBucket())
                .add(MIDGARD_RUNE.get()).add(NIFLHEIM_RUNE.get()).add(ALFHEIM_RUNE.get())
                .add(HELHEIM_RUNE.get()).add(VANAHEIM_RUNE.get()).add(JOETUNHEIM_RUNE.get())
                .add(MUSPELHEIM_RUNE.get()).add(NIDAVELLIR_RUNE.get()).add(ASGARD_RUNE.get()).build(),
                split(5_000_000, WIND, FIRE, WATER, EARTH), 200, QUASAR_RUNE.asStack(), false);
    }
}
