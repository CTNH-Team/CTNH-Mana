package com.magicbee.ctnhmana.data.recipe;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.data.recipe.CustomTags;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;

import com.magicbee.ctnhmana.data.recipe.builder.botania.TerraPlateRecipeBuilder;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.CMItems;
import com.magicbee.ctnhmana.registry.CMMachines;
import com.magicbee.ctnhmana.registry.CMMaterials;
import com.magicbee.ctnhmana.registry.CMMultiblockMachines;
import com.magicbee.ctnhmana.registry.CMRecipeTypes;
import com.magicbee.ctnhmana.registry.multiblock.Botania;
import com.simibubi.create.AllItems;
import vazkii.botania.common.block.BotaniaBlocks;
import vazkii.botania.common.block.BotaniaFlowerBlocks;
import vazkii.botania.common.item.BotaniaItems;
import wayoftime.bloodmagic.common.item.BloodMagicItems;

import java.util.function.Consumer;

import static com.magicbee.ctnhmana.registry.CMItems.*;
import static io.github.lounode.extrabotany.common.item.ExtraBotanyItems.*;
import static wayoftime.bloodmagic.common.item.BloodMagicItems.*;

@SuppressWarnings("removal")
public class TerraPlateRecipes {

    public static void init(Consumer<FinishedRecipe> provider) {
        // 凝聚板按独立输入项匹配，同类材料逐件列出。
        var casing = CMBlocks.LIVING_ROCK_CASING.asItem();
        var relay = CMBlocks.ELEMENT_RELAY.asItem();
        var inputBus = GTMachines.ITEM_IMPORT_BUS[GTValues.LV].getItem();
        TerraPlateRecipeBuilder.builder("runic_loom")
                .input(MAGIC_CORE.get(), casing, BotaniaItems.runeMana, BotaniaItems.runeMana)
                .input(CustomTags.HV_CIRCUITS)
                .output(CMMultiblockMachines.RUNIC_LOOM.asStack())
                .mana(100_000)
                .allowReactor(false)
                .save(provider);

        TerraPlateRecipeBuilder.builder("element_energy_hatch")
                .input(casing, MAGIC_CORE.get(), relay, relay, relay, relay, relay)
                .output(CMMachines.ELEMENT_ENERGY_HATCH.asStack())
                .mana(50_000)
                .allowReactor(false)
                .save(provider);

        TerraPlateRecipeBuilder.builder("spirit_catalyst_hatch")
                .input(casing, MAGIC_CORE.get(), inputBus, inputBus, inputBus, inputBus)
                .output(CMMachines.SPIRIT_CATALYST_HATCH.asStack())
                .mana(50_000)
                .allowReactor(false)
                .save(provider);

        TerraPlateRecipeBuilder.builder("ascending_mana_spirit")
                .input(WEAK_MANA_SPIRIT.get(), WEAK_MANA_SPIRIT.get(),
                        WEAK_MANA_SPIRIT.get(), WEAK_MANA_SPIRIT.get(), BotaniaItems.terrasteelNugget)
                .output(ASCENDING_MANA_SPIRIT.asStack())
                .mana(10_000)
                .allowReactor(true)
                .save(provider);

        // 凝聚板逐件匹配，反应器由同一组输入合并成堆叠。
        var alfNugget = ChemicalHelper.get(TagPrefix.nugget, CMMaterials.AlfSteel).getItem();
        TerraPlateRecipeBuilder.builder("giga_mana_spirit")
                .input(ASCENDING_MANA_SPIRIT.get(), ASCENDING_MANA_SPIRIT.get(),
                        ASCENDING_MANA_SPIRIT.get(), ASCENDING_MANA_SPIRIT.get(), alfNugget, alfNugget)
                .output(GIGA_MANA_SPIRIT.asStack())
                .mana(100_000)
                .allowReactor(true)
                .save(provider);

        TerraPlateRecipeBuilder.builder("rainbow_mana_spirit")
                .input(GIGA_MANA_SPIRIT.get(), GIGA_MANA_SPIRIT.get(), GIGA_MANA_SPIRIT.get(), GIGA_MANA_SPIRIT.get(),
                        orichalcosNugget, orichalcosNugget, orichalcosNugget)
                .output(RAINBOW_MANA_SPIRIT.asStack())
                .mana(1_000_000)
                .allowReactor(true)
                .save(provider);

        TerraPlateRecipeBuilder.builder("alfsteel_ingot")
                .input(BotaniaItems.terrasteel, BotaniaItems.dragonstone, BotaniaItems.elementium,
                        BotaniaBlocks.elfGlass.asItem(), RAINBOW_MANA_SPIRIT.get(), BotaniaItems.elfQuartz.asItem())
                .output(ChemicalHelper.get(TagPrefix.ingot, CMMaterials.AlfSteel))
                .mana(1_000_000)
                .allowReactor(false)
                .save(provider);

        // 泰拉凝聚板按独立的输入项匹配，同种支架也要列出两次。
        TerraPlateRecipeBuilder.builder("element_ritual_altar")
                .input(CMBlocks.RUNE_STAND.asItem(), CMBlocks.RUNE_STAND.asItem(),
                        ORICHALCOS_SPIRIT.get(), BotaniaItems.lifeEssence)
                .output(Botania.ELEMENT_RITUAL_ALTAR.asStack())
                .mana(1_000_000)
                .allowReactor(false)
                .save(provider);

        TerraPlateRecipeBuilder.builder("terrasteel123")// 泰拉钢
                .input(new ItemStack(BotaniaItems.manaDiamond, 1))
                .input(new ItemStack(BotaniaItems.manaPearl, 1))
                .input(new ItemStack(BotaniaItems.manaSteel, 1))
                .input(new ItemStack(BotaniaItems.runeMana, 1))
                .output(new ItemStack(BotaniaItems.terrasteel, 1))
                .mana(500000)
                .save(provider);
        TerraPlateRecipeBuilder.builder("life_essence_bucket")// 生命精华桶
                .input(new ItemStack(BotaniaItems.runeFire, 1))
                .input(ForgeRegistries.ITEMS.getValue(new ResourceLocation("biomesoplenty:eyebulb")))
                .input(ForgeRegistries.ITEMS.getValue(new ResourceLocation("biomesoplenty:blood_bucket")))
                .output(new ItemStack(LIFE_ESSENCE_BUCKET.get(), 1))
                .mana(50000)
                .save(provider);
        TerraPlateRecipeBuilder.builder("the_universe")// 宇宙之忆
                .input(new ItemStack(theEnd, 1))
                .input(new ItemStack(theChaos, 1))
                .input(new ItemStack(theOrigin, 1))
                .input(new ItemStack(TWIST_RUNE, 1))
                .input(new ItemStack(STARLIGHT_RUNE, 1))
                .input(new ItemStack(PROLIFERATION_RUNE, 1))
                .input(new ItemStack(HORIZEN_RUNE, 1))
                .output(new ItemStack(theUniverse, 1))
                .mana(4000000)
                .save(provider);
        TerraPlateRecipeBuilder.builder("aerialite")// 风之石
                .input(new ItemStack(Items.PHANTOM_MEMBRANE, 1))
                .input(new ItemStack(BotaniaItems.enderAirBottle, 1))
                .input(new ItemStack(BotaniaItems.dragonstone, 1))
                .output(new ItemStack(aerialite, 1))
                .mana(4000000)
                .save(provider);
        TerraPlateRecipeBuilder.builder("rhein_hammer")// 莱茵之锤
                .input(new ItemStack(photoniumHammer, 1))
                .input(new ItemStack(shadowiumHammer, 1))
                .input(new ItemStack(elementiumHammer, 1))
                .input(new ItemStack(terrasteelHammer, 1))
                .input(new ItemStack(gaiaHammer, 1))
                .input(new ItemStack(aerialiteHammer, 1))
                .input(new ItemStack(orichalcosHammer, 1))
                .input(new ItemStack(dasRheingold, 1))
                .input(new ItemStack(manasteelHammer, 1))
                .input(new ItemStack(theUniverse, 1))
                .output(new ItemStack(rheinHammer, 1))
                .allowReactor(false)
                .mana(4000000)
                .save(provider);
        TerraPlateRecipeBuilder.builder("koishi_pain")// 古明地眼
                .input(BotaniaItems.runeLust)
                .input(HELHEIM_RUNE.get(), BotaniaItems.redString, BotaniaItems.thirdEye,
                        BotaniaFlowerBlocks.rosaArcana.asItem(), BloodMagicItems.LIFE_ESSENCE_BUCKET.get())
                .input(ChemicalHelper.get(TagPrefix.dustTiny, GTMaterials.Stone, 1))
                .input(CustomTags.KNIVES)
                .output(new ItemStack(CMItems.KOISHI_EYE, 1))
                .mana(5145140)
                .circuitMeta(10)
                .save(provider);
        TerraPlateRecipeBuilder.builder("saber_alf")
                .input(BotaniaItems.dreamwoodWand)
                .input(CustomTags.HV_CIRCUITS)
                .input(MAGIC_CORE.asStack())
                .output(SABER_WAND.asStack())
                .mana(1000000)
                .allowReactor(false)
                .save(provider);
        TerraPlateRecipeBuilder.builder("star_cake")
                .output(CMMachines.STAR_FLOWER_CAKE.asStack())
                .input(Blocks.CAKE.asItem())
                .input(BotaniaItems.flightTiara)
                .input(BotaniaItems.runeGluttony)
                .input(BotaniaFlowerBlocks.gourmaryllis.asItem())
                .input(AllItems.BAR_OF_CHOCOLATE.asStack())
                .mana(90000)
                .allowReactor(false)
                .save(provider);
        TerraPlateRecipeBuilder.builder("mixin_will_steel")
                .input(photonium)
                .input(shadowium)
                .input(BloodMagicItems.RAW_CRYSTAL.get())
                .input(BloodMagicItems.CORROSIVE_CRYSTAL.get())
                .input(BloodMagicItems.DESTRUCTIVE_CRYSTAL.get())
                .input(BloodMagicItems.VENGEFUL_CRYSTAL.get())
                .input(BloodMagicItems.STEADFAST_CRYSTAL.get())
                .output(ChemicalHelper.get(TagPrefix.ingot, CMMaterials.PRIMOVOLITHEST))
                .mana(77778)
                .save(provider);
        // CMRecipeTypes.MANA_REACTOR_RECIPES.recipeBuilder("oriculos_reactor")
        // .inputItems(photonium)
        // .inputItems(shadowium)
        // .inputItems(ChemicalHelper.get(TagPrefix.ingot, CMMaterials.AlfSteel))
        // .inputItems(BotaniaItems.manaSteel)
        // .inputItems(BotaniaItems.terrasteel)
        // .inputItems(BotaniaItems.gaiaIngot)
        // .inputItems(BotaniaItems.elementium)
        // .notConsumable(TERRA_CATALYST)
        // .outputItems(orichalcos)
        // .EUt(GTValues.VA[GTValues.EV])
        // .duration(400)
        // .save(provider);
        TerraPlateRecipeBuilder.builder("mana_rune")
                .input(BotaniaBlocks.livingrock.asItem())
                .input(BotaniaItems.manaDiamond.asItem())
                .input(ChemicalHelper.get(TagPrefix.dust, CMMaterials.Elementium))
                .output(BotaniaItems.runeMana.asItem().getDefaultInstance())
                .circuitMeta(3)
                .mana(10000)
                .save(provider);
        CMRecipeTypes.MANA_FORGE_RECIPES.recipeBuilder("break_oriculos")
                .inputItems(orichalcos)
                .outputItems(UNIMBUED_SPIRIT.get(), 4)
                .EUt(128)
                .duration(4000)
                .save(provider);
        TerraPlateRecipeBuilder.builder("build_orichalcos")
                .input(ORICHALCOS_SPIRIT.asItem())
                .input(BotaniaItems.manaSteel.asItem())
                .input(ChemicalHelper.get(TagPrefix.dust, CMMaterials.Fused_Mana))
                .output(orichalcos.asItem().getDefaultInstance())
                .mana(100000)
                .circuitMeta(17)
                .save(provider);
        TerraPlateRecipeBuilder.builder("the_orgin")
                .input(ChemicalHelper.get(TagPrefix.ingot, CMMaterials.ManaSteel))
                .input(ChemicalHelper.get(TagPrefix.ingot, CMMaterials.AlfSteel))
                .input(ChemicalHelper.get(TagPrefix.ingot, CMMaterials.Elementium))
                .input(BotaniaItems.gaiaIngot)
                .input(photonium)
                .input(aerialite)
                .input(BotaniaItems.runeMana)
                .input(BotaniaFlowerBlocks.pureDaisy.asItem())
                .input(BotaniaBlocks.livingrock.asItem())
                .output(theOrigin.asItem().getDefaultInstance())
                .mana(123456)
                .save(provider);
    }
}
