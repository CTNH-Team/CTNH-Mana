package com.magicbee.ctnhmana.common.gui;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.gregtechceu.gtceu.api.misc.EnergyContainerList;
import com.gregtechceu.gtceu.utils.FormattingUtil;
import com.gregtechceu.gtceu.utils.GTUtil;

import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.util.ClickData;
import com.lowdragmc.lowdraglib.gui.widget.*;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.common.event.zenith.ZenithGlitchText;
import com.magicbee.ctnhmana.common.multiblock.BaseManaMultiBlockMachine;
import com.magicbee.ctnhmana.registry.CMGuiTextures;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;

import static com.magicbee.ctnhmana.common.multiblock.BaseManaMultiBlockMachine.BaseManaMachineLang;

public class ManaStatusGui implements IFancyUIProvider {

    private static final double STATUS_UI_SCALE = 1.2;

    private static int sc(int v) {
        return (int) Math.round(v * STATUS_UI_SCALE);
    }

    protected BaseManaMultiBlockMachine machine;

    @CN("查看机器详细数据")
    @EN("View detailed machine data")
    public static Lang ManaStatusGuiTooltips;
    @CN("机器状态数据")
    @EN("Machine status data")
    public static Lang ManaStatusProviderTooltips;
    @CN("错误")
    @EN("Error")
    public static Lang ManaStatusGuiError;

    public ManaStatusGui(BaseManaMultiBlockMachine machine) {
        this.machine = machine;
    }

    @Override
    public Widget createMainPage(FancyMachineUIWidget fancyMachineUIWidget) {
        int m = sc(4);
        int gw = sc(190), gh = sc(125);
        WidgetGroup group = new WidgetGroup(0, 0, gw, gh);
        DraggableScrollableWidgetGroup dggroup = new DraggableScrollableWidgetGroup(m, m, sc(182), sc(125));
        dggroup.addWidget(new DraggableScrollableWidgetGroup(m, m, sc(182), sc(117)));
        dggroup.setBackground(new IGuiTexture[] { GuiTextures.DISPLAY });
        dggroup.addWidget(new ComponentPanelWidget(m, sc(5), this::addDisplayText)
                .textSupplier(this.machine.getLevel().isClientSide ? null : this::addDisplayText)
                .setMaxWidthLimit(sc(200))
                .clickHandler(this::handleDisplayClick));
        group.addWidget(dggroup);
        return group;
    }

    public void handleDisplayClick(String componentData, ClickData clickData) {}

    public void addDisplayText(List<Component> textList) {
        if (this.machine == null || !this.machine.isFormed() || this.machine.hatch == null) {
            textList.add(Component.translatable("gtceu.multiblock.invalid_structure")
                    .withStyle(ChatFormatting.RED));
            ZenithGlitchText.scrambleIfInvading(this.machine != null ? this.machine.getLevel() : null, textList);
            return;
        }
        textList.add(textList.size(), ManaStatusProviderTooltips.translate());
        textList.add(addEnergyUsageLine(machine.getEnergyContainer()));
        textList.add(addEnergyTierLine(machine.getTier()));
        textList.add(textList.size(), BaseManaMachineLang[0].translate((int) machine.hatch.getMana()));
        if (machine.hasZenithEnvironment())
            textList.add(textList.size(), BaseManaMachineLang[8].translate());
        if (!machine.isActive()) {
            textList.add(textList.size(), BaseManaMachineLang[1].translate(machine.consumption));
            textList.add(textList.size(), BaseManaMachineLang[2].translate(machine.getUpdateName()));
            textList.add(textList.size(),
                    BaseManaMachineLang[3].translate(machine.metric.parallel + machine.globalmetric.parallel));
            textList.add(textList.size(),
                    BaseManaMachineLang[4].translate((machine.metric.speed + machine.globalmetric.speed) *
                            machine.getAuraSpeedMultiplier()));
            textList.add(textList.size(),
                    BaseManaMachineLang[5].translate(machine.metric.eut + machine.globalmetric.eut));
            textList.add(textList.size(),
                    BaseManaMachineLang[6].translate(machine.metric.input + machine.globalmetric.input));
            textList.add(textList.size(),
                    BaseManaMachineLang[7].translate(machine.metric.output + machine.globalmetric.output));
        } else {
            textList.add(textList.size(), BaseManaMachineLang[1].translate(machine.consumption));
            textList.add(textList.size(), BaseManaMachineLang[2].translate(machine.getUpdateName()));
            textList.add(textList.size(), BaseManaMachineLang[3].translate(machine.recipemetric.parallel));
            textList.add(textList.size(), BaseManaMachineLang[4].translate(machine.recipemetric.speed));
            textList.add(textList.size(), BaseManaMachineLang[5].translate(machine.recipemetric.eut));
            textList.add(textList.size(), BaseManaMachineLang[6].translate(machine.recipemetric.input));
            textList.add(textList.size(), BaseManaMachineLang[7].translate(machine.recipemetric.output));
        }
        ZenithGlitchText.scrambleIfInvading(this.machine.getLevel(), textList);
    }

    @Override
    public IGuiTexture getTabIcon() {
        return CMGuiTextures.MACHINE_STATUS_ICON;
    }

    @Override
    public Component getTitle() {
        return ManaStatusGuiTooltips.translate();
    }

    public Component addEnergyUsageLine(EnergyContainerList energyContainer) {
        if (energyContainer != null && energyContainer.getEnergyCapacity() > 0) {
            long maxVoltage = energyContainer.getHighestVoltage();

            String energyFormatted = FormattingUtil.formatNumbers(maxVoltage);
            // wrap in text component to keep it from being formatted
            byte voltageTier = GTUtil.getFloorTierByVoltage(maxVoltage);
            Component voltageName = Component.literal(
                    GTValues.VNF[voltageTier]);

            MutableComponent bodyText = Component.translatable("gtceu.multiblock.max_energy_per_tick",
                    energyFormatted, voltageName).withStyle(ChatFormatting.GRAY);
            Component hoverText = Component.translatable("gtceu.multiblock.max_energy_per_tick_hover")
                    .withStyle(ChatFormatting.GRAY);
            return (bodyText.withStyle(
                    style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hoverText))));
        } else return ManaStatusGuiError.translate();
    }

    public Component addEnergyTierLine(int tier) {
        if (tier < GTValues.ULV || tier > GTValues.MAX)
            return ManaStatusGuiError.translate();

        Component voltageName = Component.literal(GTValues.VNF[tier]);
        MutableComponent bodyText = Component.translatable(
                "gtceu.multiblock.max_recipe_tier",
                voltageName).withStyle(ChatFormatting.GRAY);
        Component hoverText = Component.translatable("gtceu.multiblock.max_recipe_tier_hover")
                .withStyle(ChatFormatting.GRAY);
        return (bodyText
                .withStyle(style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hoverText))));
    }
}
