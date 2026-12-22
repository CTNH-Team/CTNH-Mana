package com.magicbee.ctnhmana.common.kinetics;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntityType;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.registry.CMKinetics;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;

public class ArcaneCogwheelBlock extends CogWheelBlock {

    public static final int RPM = 256;
    public static final int CAPACITY = 256;

    @CN("固定转速 %s RPM")
    @EN("Fixed speed of %s RPM")
    public static Lang arcaneCogwheelHint;

    @CN("用虚境的力量予以自旋之力")
    @EN("The Shroud grants this cogwheel the power to spin on its own.")
    public static Lang arcaneCogwheelLore;

    public ArcaneCogwheelBlock(Properties properties) {
        super(false, properties);
    }

    @Override
    public BlockEntityType<? extends KineticBlockEntity> getBlockEntityType() {
        return CMKinetics.ARCANE_COGWHEEL_ENTITY.get();
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(arcaneCogwheelHint.translate(RPM));
        lines.add(arcaneCogwheelLore.translate().withStyle(ChatFormatting.GOLD));
    }
}
