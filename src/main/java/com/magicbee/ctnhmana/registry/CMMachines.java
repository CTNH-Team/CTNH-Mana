package com.magicbee.ctnhmana.registry;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.data.RotationState;
import com.gregtechceu.gtceu.api.item.MetaMachineItem;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.SimpleTieredMachine;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifier;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.data.models.GTMachineModels;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.gregtechceu.gtceu.utils.GTUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.client.render.StarCakeMachineBERProvider;
import com.magicbee.ctnhmana.common.DigitalWosMachine;
import com.magicbee.ctnhmana.common.blockentity.SubspaceTunnelBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.machine.FlowerCakeBlockEntity;
import com.magicbee.ctnhmana.common.blocks.SubspaceTunnelBlock;
import com.magicbee.ctnhmana.common.item.FlowerCakeItem;
import com.magicbee.ctnhmana.common.machine.FlowerCakeBlock;
import com.magicbee.ctnhmana.common.machine.FlowerCakeMachine;
import com.magicbee.ctnhmana.common.machine.GemSublimatorMachine;
import com.magicbee.ctnhmana.common.machine.SubspaceTunnelMachine;
import com.magicbee.ctnhmana.common.machine.miner.DisplacementMiner;
import com.magicbee.ctnhmana.common.multiblock.loom.ElementEnergyHatch;
import com.magicbee.ctnhmana.common.multiblock.loom.SpiritCatalystHatch;
import com.magicbee.ctnhmana.common.parts.AbundanceHatch;
import com.magicbee.ctnhmana.common.parts.CMPartsAbility;
import com.magicbee.ctnhmana.common.parts.CentralControlBus;
import com.magicbee.ctnhmana.common.parts.ExtendedCentralControlBus;
import com.magicbee.ctnhmana.common.parts.ManaHatch;
import com.magicbee.ctnhmana.common.parts.ManaHatches.BloodManaHatch;
import com.magicbee.ctnhmana.common.parts.ManaHatches.CreativeManaHatch;
import com.magicbee.ctnhmana.common.parts.ManaHatches.SparkManaHatch;
import com.magicbee.ctnhmana.common.parts.RedstoneSignalBroadcastHatch;
import com.magicbee.ctnhmana.utils.CTNHManaUtils;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;
import tech.vixhentx.mcmod.ctnhlib.registrate.builders.CTNHMachineBuilder;

import java.util.Locale;
import java.util.function.BiFunction;

import static com.gregtechceu.gtceu.api.GTValues.*;
import static com.gregtechceu.gtceu.api.machine.property.GTMachineModelProperties.IS_FORMED;
import static com.gregtechceu.gtceu.common.data.GTMachines.CREATIVE_TOOLTIPS;
import static com.magicbee.ctnhmana.CTNHMana.REGISTRATE;
import static com.magicbee.ctnhmana.common.DigitalWosMachine.digitalWosTooltip;
import static com.magicbee.ctnhmana.common.machine.GemSublimatorMachine.gemSublimatorCtrlHintTooltip;
import static com.magicbee.ctnhmana.common.machine.GemSublimatorMachine.gemSublimatorCtrlTooltip;
import static com.magicbee.ctnhmana.common.machine.GemSublimatorMachine.gemSublimatorTooltip;
import static com.magicbee.ctnhmana.data.lang.ChineseLangHandler.*;

public class CMMachines {

    static {
        REGISTRATE.creativeModeTab(() -> CMCreativeModeTabs.MACHINE);
    }

    public static void init() {}

    @CN("§7我也不知道要写什么，先写着再说吧")
    @EN("§7I have no idea what to write here, so this will do for now.")
    public static Lang displacementIntro;
    @CN("§7工作时消耗 §f%s EU/t§7，每秒挖掘 §f%s §7个矿石")
    @EN("§7Uses §f%s EU/t§7 while working, mining §f%s§7 ores per second")
    public static Lang displacementSpeed;
    @CN("§b工作范围：§f7×20×7 §7· 双倍掉落，无精准采集")
    @EN("§bWorking area: §f7×20×7 §7· Double drops, no Silk Touch")
    public static Lang displacementMining;
    @CN("§d魔力消耗：§f16 §7点/秒，每次偏移额外消耗 §f1,000 §7点")
    @EN("§dMana cost: §f16 §7per second, plus §f1,000 §7per displacement")
    public static Lang displacementCost;
    @CN("§7插入已绑定的超链接卡，自动连接 ME 无线访问点并从网络抽取 EU")
    @EN("§7Insert a linked Hyperlink Card to connect to an ME Wireless Access Point and draw EU.")
    public static Lang displacementLink;
    @CN("§7开启自动偏移后，联网时若该区域没有矿石，机器会自动随机偏移")
    @EN("§7Enable auto shift to randomly relocate when connected and the area runs out of ores.")
    public static Lang displacementShift;
    @CN("§d§o你抓不到我！")
    @EN("§d§oYou can't catch me!")
    public static Lang displacementTaunt;

    public static final MachineDefinition SUBSPACE_TUNNEL = REGISTRATE.machine(
            "subspace_tunnel", "亚空间应用隧道", MachineDefinition::new,
            SubspaceTunnelMachine::new, SubspaceTunnelBlock::new, MetaMachineItem::new,
            SubspaceTunnelBlockEntity::new)
            .langValue("Subspace ME Tunnel")
            .rotationState(RotationState.NONE)
            .hasBER(false)
            .blockProp(p -> p.strength(2.0F).lightLevel(state -> 9).pushReaction(PushReaction.BLOCK))
            // 方块状态使用手写的两种插槽模型，物品沿用空槽外观。
            .blockModel((ctx, provider) -> {})
            .itemBuilder(item -> item.model((ctx, provider) -> provider.withExistingParent(ctx.getName(),
                    CTNHMana.id("block/subspace_tunnel"))))
            .tooltipBuilder((stack, lines) -> lines.add(SubspaceTunnelBlock.summonInfo.translate()))
            .register();

    public static final MachineDefinition DISPLACEMENT_MINER = REGISTRATE
            .manamachine("displacement_miner", DisplacementMiner::new)
            .cnLangValue("非实相性偏移挖掘者")
            .langValue("Non-Real Displacement Miner")
            .tier(LuV)
            .rotationState(RotationState.NON_Y_AXIS)
            .recipeType(CMRecipeTypes.DISPLACEMENT_MINING)
            .tooltipBuilder((stack, lines) -> {
                lines.add(displacementIntro.translate());
                lines.add(Component.translatable("gtceu.universal.tooltip.voltage_in",
                        FormattingUtil.formatNumbers(V[LuV]), VNF[LuV]));
                lines.add(Component.translatable("gtceu.universal.tooltip.amperage_in", DisplacementMiner.AMPS));
                lines.add(displacementSpeed.translate(FormattingUtil.formatNumbers(DisplacementMiner.EUT),
                        DisplacementMiner.ORES_PER_SECOND));
                lines.add(displacementMining.translate());
                lines.add(displacementCost.translate());
                lines.add(displacementLink.translate());
                lines.add(displacementShift.translate());
                lines.add(displacementTaunt.translate());
            })
            .workableTieredHullModel(CTNHMana.id("block/machine/displacement_miner"))
            .register();

    @CN({
            "§b制作组物品§r",
            "§b我永恒的灵魂，注视着你的心。纵使黑夜孤寂，白昼如焚。",
            "需要输入900000魔力来激活，食用后获得半个小时的创造飞行",
            "可连续食用！"
    })
    @EN({
            "§bDeveloper Item§r",
            "§bMy eternal soul gazes upon your heart. Though the night is lonely, the day burns like fire.",
            "Requires 900,000 mana to activate. Grants 30 minutes of creative flight upon consumption.",
            "Can be consumed repeatedly!"
    })
    public static Lang[] flowercakelang;

    public static final MachineDefinition STAR_FLOWER_CAKE = REGISTRATE.machine(
            "flower_cake",
            "献给月亮的花束",
            MachineDefinition::new,
            be -> new FlowerCakeMachine(be),
            (block, properties) -> new FlowerCakeBlock(block, properties) {

                @Override
                public float getShadeBrightness(BlockState blockState, BlockGetter blockGetter, BlockPos blockPos) {
                    return 1.0f;
                }

                @Override
                public int getLightBlock(BlockState state, BlockGetter world, BlockPos pos) {
                    return 0;
                }

                @Override
                public VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
                    return Shapes.empty();
                }

                @Override
                public RenderShape getRenderShape(BlockState state) {
                    return RenderShape.ENTITYBLOCK_ANIMATED;
                }
            },
            (b, p) -> new FlowerCakeItem(b, p),
            (beType, pos, state) -> new FlowerCakeBlockEntity(beType, pos, state))
            .recipeModifier(RecipeModifier.NO_MODIFIER)
            .recipeType(GTRecipeTypes.DUMMY_RECIPES)
            .tooltips(CTNHManaUtils.addMachineTooltips(flowercakelang))
            .hasBER(false)
            .rotationState(RotationState.NON_Y_AXIS)
            .onBlockEntityRegister(beType -> {
                if (FMLEnvironment.dist == Dist.CLIENT) {
                    StarCakeMachineBERProvider.registerRenderer(beType, "star_cake_model");
                }
            })
            .simpleModel(GTCEu.id("block/machine/template/part/hatch_machine"))
            .register();
    public static final MachineDefinition MANA_HATCH = REGISTRATE
            .manamachine("manahatch",
                    holder -> new ManaHatch(holder, 10000, 10000, 100000, 6400))
            .cnLangValue("原型·魔力凝聚仓")
            .rotationState(RotationState.ALL)
            .modelProperty(IS_FORMED, false)
            .tooltips(manahatchtooltip_1.translate())
            .tooltips(
                    manahatchtootip_base[0].translate(),
                    manahatchtootip_base[1].translate(),
                    manahatchtootip_base[2].translate(),
                    manahatchtootip_base[3].translate(),
                    manahatchtootip_base[4].translate(10000),
                    manahatchtootip_base[5].translate(100000),
                    manahatchtootip_base[6].translate(8000))
            .tooltips(manahatchctrltooltip_1.translate())
            .tooltipBuilder((stack, tooltip) -> {
                if (GTUtil.isCtrlDown()) {
                    tooltip.add(Component.empty());
                    tooltip.add(manaHatchDataLang[0].translate());
                    tooltip.add(manaHatchDataLang[7].translate("凝聚魔力能量"));
                    tooltip.add(manaHatchDataLang[2].translate("20"));
                    tooltip.add(manaHatchDataLang[3].translate("每tick至多0.1%"));
                    tooltip.add(manaHatchDataLang[4].translate("100"));
                    tooltip.add(manaHatchDataLang[7].translate("液态LP转化"));
                    tooltip.add(manaHatchDataLang[7].translate("液态LP转化效率"));
                }
            })
            .abilities(CMPartsAbility.MANAHATCH)
            .overlayTieredHullModel("manahatch")
            .tier(HV)
            .register();
    public static final MachineDefinition ADVANCED_MANA_HATCH = REGISTRATE
            .manamachine("elf_manahatch",
                    holder -> new SparkManaHatch(holder, 40000, 100000, 500000, 32000, 7500))
            .cnLangValue("精灵·魔力凝聚仓")
            .modelProperty(IS_FORMED, false)
            .rotationState(RotationState.ALL)
            .tooltips(manahatchtooltip_1.translate())
            .tooltips(
                    sparkmanahatchtootip_base[0].translate(),
                    sparkmanahatchtootip_base[1].translate(),
                    sparkmanahatchtootip_base[2].translate(),
                    sparkmanahatchtootip_base[3].translate(),
                    sparkmanahatchtootip_base[4].translate(7500),
                    sparkmanahatchtootip_base[5].translate(40000),
                    sparkmanahatchtootip_base[6].translate(500000),
                    sparkmanahatchtootip_base[7].translate(32000))
            .tooltips(manahatchctrltooltip_1.translate())
            .tooltipBuilder((stack, tooltip) -> {
                if (GTUtil.isCtrlDown()) {
                    tooltip.add(Component.empty());
                    tooltip.add(manaHatchDataLang[0].translate());
                    tooltip.add(manaHatchDataLang[7].translate("凝聚魔力能量"));
                    tooltip.add(manaHatchDataLang[2].translate("20"));
                    tooltip.add(manaHatchDataLang[3].translate("每tick至多1%"));
                    tooltip.add(manaHatchDataLang[7].translate("网路LP转化"));
                    tooltip.add(manaHatchDataLang[7].translate("液态LP转化"));
                    tooltip.add(manaHatchDataLang[7].translate("液态LP转化效率"));
                }
            })
            .abilities(CMPartsAbility.MANAHATCH)
            .overlayTieredHullModel(CTNHMana.id("block/machine/part/manahatch"))
            .tier(EV)
            .register();
    public static final MachineDefinition GIGA_MANA_HATCH = REGISTRATE
            .manamachine("giga_manahatch",
                    holder -> new SparkManaHatch(holder, 160000, 100000, 5000000, 128000, 20000))
            .cnLangValue("盖亚·魔力凝聚仓")
            .modelProperty(IS_FORMED, false)
            .rotationState(RotationState.ALL)
            .tooltips(manahatchtooltip_1.translate())
            .tooltips(
                    sparkmanahatchtootip_base[0].translate(),
                    sparkmanahatchtootip_base[1].translate(),
                    sparkmanahatchtootip_base[2].translate(),
                    sparkmanahatchtootip_base[3].translate(),
                    sparkmanahatchtootip_base[4].translate(20000),
                    sparkmanahatchtootip_base[5].translate(160000),
                    sparkmanahatchtootip_base[6].translate(5000000),
                    sparkmanahatchtootip_base[7].translate(128000))
            .tooltips(manahatchctrltooltip_1.translate())
            .tooltipBuilder((stack, tooltip) -> {
                if (GTUtil.isCtrlDown()) {
                    tooltip.add(Component.empty());
                    tooltip.add(manaHatchDataLang[0].translate());
                    tooltip.add(manaHatchDataLang[1].translate("1"));
                    tooltip.add(manaHatchDataLang[2].translate("20"));
                    tooltip.add(manaHatchDataLang[3].translate("每tick至多1%"));
                    tooltip.add(manaHatchDataLang[7].translate("网路LP转化"));
                    tooltip.add(manaHatchDataLang[7].translate("液态LP转化"));
                    tooltip.add(manaHatchDataLang[7].translate("液态LP转化效率"));
                }
            })
            .abilities(CMPartsAbility.MANAHATCH)
            .overlayTieredHullModel(CTNHMana.id("block/machine/part/manahatch"))
            .tier(LuV)
            .register();
    @CN("植物魔法mana转化为魔力能量时，具有双倍转化率(10mana转化1魔力能量)")
    @EN("When converting Botania mana to Mana Energy, conversion is doubled (10 Botania mana → 1 Mana Energy).")
    public static Lang SkyhatchLang;
    public static final MachineDefinition SKY_MANA_HATCH = REGISTRATE
            .manamachine("sky_manahatch",
                    holder -> new SparkManaHatch(holder, 1280000, 100000, 100000000, 1280000, 40000))
            .cnLangValue("天域·魔力凝聚仓")
            .modelProperty(IS_FORMED, false)
            .rotationState(RotationState.ALL)
            .tooltips(manahatchtooltip_1.translate())
            .tooltips(
                    sparkmanahatchtootip_base[0].translate(),
                    sparkmanahatchtootip_base[1].translate(),
                    sparkmanahatchtootip_base[2].translate(),
                    sparkmanahatchtootip_base[3].translate(),
                    sparkmanahatchtootip_base[4].translate(40000),
                    sparkmanahatchtootip_base[5].translate(1280000),
                    sparkmanahatchtootip_base[6].translate(100000000),
                    sparkmanahatchtootip_base[7].translate(1280000),
                    SkyhatchLang.translate())
            .tooltips(manahatchctrltooltip_1.translate())
            .tooltipBuilder((stack, tooltip) -> {
                if (GTUtil.isCtrlDown()) {
                    tooltip.add(Component.empty());
                    tooltip.add(manaHatchDataLang[0].translate());
                    tooltip.add(manaHatchDataLang[1].translate("1"));
                    tooltip.add(manaHatchDataLang[2].translate("10"));
                    tooltip.add(manaHatchDataLang[3].translate("每tick至多1%"));
                    tooltip.add(manaHatchDataLang[7].translate("网路LP转化"));
                    tooltip.add(manaHatchDataLang[7].translate("液态LP转化"));
                    tooltip.add(manaHatchDataLang[7].translate("液态LP转化效率"));
                }
            })
            .abilities(CMPartsAbility.MANAHATCH)
            .overlayTieredHullModel(CTNHMana.id("block/machine/part/manahatch"))
            .tier(UHV)
            .register();

    public static final MachineDefinition INDUSTRY_MANA_HATCH = REGISTRATE
            .manamachine("industry_manahatch",
                    holder -> new ManaHatch(holder, 320000, 10000, 200000, Integer.MAX_VALUE - 1))
            .cnLangValue("规模化工级·魔力凝聚仓")
            .modelProperty(IS_FORMED, false)
            .rotationState(RotationState.ALL)
            .tooltips(manahatchtooltip_1.translate())
            .tooltips(
                    manahatchtootip_base[0].translate(),
                    manahatchtootip_base[1].translate(),
                    manahatchtootip_base[2].translate(),
                    manahatchtootip_base[3].translate(),
                    manahatchtootip_base[4].translate(320000),
                    manahatchtootip_base[5].translate(100000),
                    manahatchtootip_base[6].translate(Integer.MAX_VALUE - 1))
            .tooltips(manahatchctrltooltip_1.translate())
            .tooltipBuilder((stack, tooltip) -> {
                if (GTUtil.isCtrlDown()) {
                    tooltip.add(Component.empty());
                    tooltip.add(manaHatchDataLang[0].translate());
                    tooltip.add(manaHatchDataLang[1].translate("1"));
                    tooltip.add(manaHatchDataLang[2].translate("20"));
                    tooltip.add(manaHatchDataLang[3].translate("每tick至多0.1%"));
                    tooltip.add(manaHatchDataLang[4].translate("100"));
                    tooltip.add(manaHatchDataLang[7].translate("液态LP转化"));
                    tooltip.add(manaHatchDataLang[7].translate("液态LP转化效率"));
                }
            })
            .abilities(CMPartsAbility.MANAHATCH)
            .overlayTieredHullModel(CTNHMana.id("block/machine/part/manahatch"))
            .tier(UHV)
            .register();
    public static final MachineDefinition BM_HATCH = REGISTRATE
            .manamachine("bloodmanahatch",
                    holder -> new BloodManaHatch(holder, 66666, 6666666, 100, 666666, 666, 0.01))
            .cnLangValue("血染魔力凝聚仓")
            .modelProperty(IS_FORMED, false)
            .rotationState(RotationState.ALL)
            .tooltips(bloodmanahatchtooltip_1.translate())
            .tooltips(
                    bloodmanahatchtootip_base[0].translate(),
                    bloodmanahatchtootip_base[1].translate(),
                    bloodmanahatchtootip_base[2].translate(),
                    bloodmanahatchtootip_base[3].translate(),
                    bloodmanahatchtootip_base[4].translate(),
                    bloodmanahatchtootip_base[5].translate(666),
                    bloodmanahatchtootip_base[6].translate(66666),
                    bloodmanahatchtootip_base[7].translate(66666))
            .tooltips(manahatchctrltooltip_1.translate())
            .tooltipBuilder((stack, tooltip) -> {
                if (GTUtil.isCtrlDown()) {
                    tooltip.add(Component.empty());
                    tooltip.add(manaHatchDataLang[0].translate());
                    tooltip.add(manaHatchDataLang[1].translate("1"));
                    tooltip.add(manaHatchDataLang[7].translate("植物魔法魔力转化"));
                    tooltip.add(manaHatchDataLang[7].translate("戒指魔力转移效率"));
                    tooltip.add(manaHatchDataLang[4].translate("100"));
                    tooltip.add(manaHatchDataLang[5].translate("100"));
                    tooltip.add(manaHatchDataLang[6].translate("1%"));
                }
            })
            .abilities(CMPartsAbility.MANAHATCH)
            .overlayTieredHullModel(CTNHMana.id("block/machine/part/bloodmanahatch"))
            .tier(UHV)
            .register();
    public static final MachineDefinition BM_HATCH_T2 = REGISTRATE
            .manamachine("soulmanahatch",
                    holder -> new BloodManaHatch(holder, 444444, 66666666, 100, 6666666, 6666, 0.1))
            .cnLangValue("铸魂魔力凝聚仓")
            .modelProperty(IS_FORMED, false)
            .rotationState(RotationState.ALL)
            .tooltips(bloodmanahatchtooltip_1.translate())
            .tooltips(
                    bloodmanahatchtootip_base[0].translate(),
                    bloodmanahatchtootip_base[1].translate(),
                    bloodmanahatchtootip_base[2].translate(),
                    bloodmanahatchtootip_base[3].translate(),
                    bloodmanahatchtootip_base[4].translate(),
                    bloodmanahatchtootip_base[5].translate(6666),
                    bloodmanahatchtootip_base[6].translate(444444),
                    bloodmanahatchtootip_base[7].translate(666666))
            .tooltips(manahatchctrltooltip_1.translate())
            .tooltipBuilder((stack, tooltip) -> {
                if (GTUtil.isCtrlDown()) {
                    tooltip.add(Component.empty());
                    tooltip.add(manaHatchDataLang[0].translate());
                    tooltip.add(manaHatchDataLang[1].translate("1"));
                    tooltip.add(manaHatchDataLang[7].translate("植物魔法魔力转化"));
                    tooltip.add(manaHatchDataLang[7].translate("戒指魔力转移效率"));
                    tooltip.add(manaHatchDataLang[4].translate("100"));
                    tooltip.add(manaHatchDataLang[5].translate("100"));
                    tooltip.add(manaHatchDataLang[6].translate("10%"));
                }
            })
            .abilities(CMPartsAbility.MANAHATCH)
            .overlayTieredHullModel(CTNHMana.id("block/machine/part/bloodmanahatch"))
            .tier(ZPM)
            .register();
    public static final MachineDefinition CREATIVE_MANA_HATCH = REGISTRATE
            .manamachine("creative_manahatch", CreativeManaHatch::new)
            .cnLangValue("创造模式魔力凝聚仓")
            .langValue("Creative Mana Hatch")
            .modelProperty(IS_FORMED, false)
            .rotationState(RotationState.ALL)
            .abilities(CMPartsAbility.MANAHATCH)
            .overlayTieredHullModel(CTNHMana.id("block/machine/part/manahatch"))
            .tooltipBuilder(CREATIVE_TOOLTIPS)
            .tier(MAX)
            .register();

    public static final MachineDefinition[] DIGITAL_WELL_OF_SUFFER = registerTieredMachines(
            "digital_well_of_suffer",
            (holder, tier) -> new DigitalWosMachine(holder, tier, (tiers) -> tiers * 32000),
            (tier, builder) -> builder
                    .langValue("%s Digital Well of Suffer".formatted(VNF[tier]))
                    .recipeType(CMRecipeTypes.DIGITAL_WELL_OF_SUFFER)
                    .editableUI(SimpleTieredMachine.EDITABLE_UI_CREATOR.apply(GTCEu.id("digital_well_of_suffer"),
                            CMRecipeTypes.DIGITAL_WELL_OF_SUFFER))
                    .rotationState(RotationState.NON_Y_AXIS)
                    .recipeModifier(DigitalWosMachine::recipeModifier)
                    .workableTieredHullModel(CTNHMana.id("block/machine/digital_well_of_suffer"))
                    .tooltips(CTNHManaUtils.addMachineTooltips((digitalWosTooltip)))
                    .register(),
            GTValues.tiersBetween(LV, UV));
    /**
     * 宝石刻格机 ULV–UV（注册 id 仍为 gem_sublimator）。
     * recipeType 仅供 EMI 分类；实际加工由 {@link GemSublimatorMachine} 自定义 tick 驱动。
     * 外观暂复用高压釜 hull 模型。
     */
    public static final MachineDefinition[] GEM_SUBLIMATOR = registerTieredMachines(
            "gem_sublimator",
            GemSublimatorMachine::new,
            (tier, builder) -> builder
                    .langValue("%s Gem Engraver".formatted(VNF[tier]))
                    .cnLangValue("%s宝石刻格机".formatted(VNF[tier]))
                    // 具体示例 + Tag 通用两条分类都挂上，查机器/查任意宝石都能在 EMI 看到
                    .recipeType(CMRecipeTypes.GEM_SUBLIMATOR_RECIPES)
                    .recipeType(CMRecipeTypes.GEM_SUBLIMATOR_GENERIC_RECIPES)
                    .editableUI(GemSublimatorMachine.EDITABLE_UI_CREATOR.apply(GTCEu.id("gem_sublimator"), tier))
                    .rotationState(RotationState.NON_Y_AXIS)
                    .workableTieredHullModel(GTCEu.id("block/machines/autoclave"))
                    .tooltips(CTNHManaUtils.addMachineTooltips(gemSublimatorTooltip))
                    .tooltipBuilder((stack, tooltip) -> {
                        // 按本档电压写入「最高品质」与「通电增速」
                        tooltip.add(GemSublimatorMachine.maxQualityTooltipLine(tier));
                        tooltip.add(GemSublimatorMachine.poweredGainTooltipLine(tier));
                        tooltip.add(gemSublimatorCtrlHintTooltip.translate());
                        if (GTUtil.isCtrlDown()) {
                            tooltip.add(Component.empty());
                            for (Lang line : gemSublimatorCtrlTooltip) {
                                tooltip.add(line.translate());
                            }
                        }
                    })
                    .register(),
            GTValues.tiersBetween(ULV, UV));
    public static final MachineDefinition BROADCAST_HATCH = REGISTRATE
            .machine("redstone_signal_broadcast_hatch", RedstoneSignalBroadcastHatch::new)
            .cnLangValue("红石信号广播仓")
            .tier(EV)
            .modelProperty(IS_FORMED, false)
            .rotationState(RotationState.ALL)
            .abilities(CMPartsAbility.SIGNALHATCH)
            .tooltips(RedstoneSignalBroadcastHatch.broadcasthatchLang[1].translate(),
                    RedstoneSignalBroadcastHatch.broadcasthatchLang[2].translate())
            .overlayTieredHullModel(CTNHMana.id("block/machine/part/bloodmanahatch"))
            .register();
    public static final MachineDefinition CENTRALCONTROL_BUS = REGISTRATE
            .machine("centralcontrol_bus", holder -> new CentralControlBus(holder, 4))
            .cnLangValue("中央存储控制总线")
            .tier(EV)
            .modelProperty(IS_FORMED, false)
            .rotationState(RotationState.ALL)
            .abilities(CMPartsAbility.SIGNALHATCH)
            .tooltips(CTNHManaUtils.addMachineTooltips(centralControlBusLang))
            .overlayTieredHullModel(CTNHMana.id("block/machine/part/bloodmanahatch"))
            .register();
    public static final MachineDefinition ELEMENT_ENERGY_HATCH = REGISTRATE
            .machine("element_energy_hatch", ElementEnergyHatch::new)
            .cnLangValue("元素能量中介仓")
            .tier(LV)
            .modelProperty(IS_FORMED, false)
            .rotationState(RotationState.ALL)
            .abilities(CMPartsAbility.ELEMENT_ENERGY)
            .model(GTMachineModels.createOverlayCasingMachineModel(CTNHMana.id("block/casings/living_rock_casing"),
                    CTNHMana.id("block/machine/part/element_energy_hatch")))
            .register();

    public static final MachineDefinition ABUNDANCE_HATCH = REGISTRATE
            .machine("abundance_hatch", AbundanceHatch::new)
            .cnLangValue("丰饶献祭仓")
            .tier(LV)
            .modelProperty(IS_FORMED, false)
            .rotationState(RotationState.ALL)
            .abilities(CMPartsAbility.ABUNDANCE)
            .model(GTMachineModels.createOverlayCasingMachineModel(CTNHMana.id("block/casings/zenith_casing"),
                    CTNHMana.id("block/machine/part/abundance_hatch")))
            .register();

    public static final MachineDefinition SPIRIT_CATALYST_HATCH = REGISTRATE
            .machine("spirit_catalyst_hatch", SpiritCatalystHatch::new)
            .cnLangValue("精魄催化仓")
            .tier(LV)
            .modelProperty(IS_FORMED, false)
            .rotationState(RotationState.ALL)
            .abilities(CMPartsAbility.SPIRIT_CATALYST)
            .model(GTMachineModels.createOverlayCasingMachineModel(CTNHMana.id("block/casings/living_rock_casing"),
                    CTNHMana.id("block/machine/part/spirit_catalyst_hatch")))
            .register();

    public static final MachineDefinition EXTENDED_CENTRALCONTROL_BUS = REGISTRATE
            .machine("extended_centralcontrol_bus", holder -> new ExtendedCentralControlBus(holder, IV))
            .cnLangValue("拓展中央存储控制总线")
            .tier(IV)
            .modelProperty(IS_FORMED, false)
            .rotationState(RotationState.ALL)
            .abilities(CMPartsAbility.ExtendedCentralControlBus)
            .tooltips(CTNHManaUtils.addMachineTooltips(ExtendedCentralControlBus.extendedCentralControlBusLang))
            .overlayTieredHullModel(CTNHMana.id("block/machine/part/bloodmanahatch"))
            .register();

    public static MachineDefinition[] registerTieredMachines(String name,
                                                             BiFunction<IMachineBlockEntity, Integer, MetaMachine> factory,
                                                             BiFunction<Integer, CTNHMachineBuilder<MachineDefinition>, MachineDefinition> builder,
                                                             int... tiers) {
        MachineDefinition[] definitions = new MachineDefinition[GTValues.TIER_COUNT];
        for (int tier : tiers) {
            var register = REGISTRATE
                    .machine(GTValues.VN[tier].toLowerCase(Locale.ROOT) + "_" + name,
                            holder -> factory.apply(holder, tier))
                    .tier(tier);
            definitions[tier] = builder.apply(tier, register);
        }
        return definitions;
    }
}
