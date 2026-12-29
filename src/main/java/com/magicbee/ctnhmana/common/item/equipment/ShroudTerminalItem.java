package com.magicbee.ctnhmana.common.item.equipment;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.machine.MetaMachine;

import com.lowdragmc.lowdraglib.gui.factory.HeldItemUIFactory;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.client.InstrumentDiffusionPreview;
import com.magicbee.ctnhmana.common.gui.ShroudSurveyWidget;
import com.magicbee.ctnhmana.common.multiblock.SacredInstrumentMachine;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;

/** 灵能光环指示终端只读当前维度的灵能数据，不在物品上保存地图。 */
public class ShroudTerminalItem extends Item implements HeldItemUIFactory.IHeldItemUIHolder {

    @CN("右键查看周围 %s×%s 区块的灵能光环")
    @EN("Right-click to survey a %s×%s chunk area for psionic auras")
    public static Lang surveyHint;

    @CN("潜行右击器具圣械主控，显示或隐藏光环扩散区域")
    @EN("Sneak-right-click the Sacred Instrument controller to toggle its aura footprint")
    public static Lang diffusionHint;

    public ShroudTerminalItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        var player = context.getPlayer();
        var level = context.getLevel();
        var pos = context.getClickedPos();
        if (player == null || !player.isShiftKeyDown() ||
                !(MetaMachine.getMachine(level, pos) instanceof SacredInstrumentMachine)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) InstrumentDiffusionPreview.toggle(pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer server) HeldItemUIFactory.INSTANCE.openUI(server, hand);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public ModularUI createUI(Player player, HeldItemUIFactory.HeldItemHolder holder) {
        return new ModularUI(332, 200, holder, player)
                .background(GuiTextures.BACKGROUND)
                .widget(new ShroudSurveyWidget());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        int side = ShroudSurveyWidget.SIDE;
        lines.add(surveyHint.translate(side, side).withStyle(ChatFormatting.AQUA));
        lines.add(diffusionHint.translate().withStyle(ChatFormatting.GOLD));
    }
}
