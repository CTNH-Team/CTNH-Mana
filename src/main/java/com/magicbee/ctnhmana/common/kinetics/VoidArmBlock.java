package com.magicbee.ctnhmana.common.kinetics;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntityType;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.registry.CMKinetics;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlock;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;

public class VoidArmBlock extends ArmBlock {

    public static final int RANGE = 32;
    public static final double IMPACT = 0.5;

    @CN("作用半径 %s 格")
    @EN("Range of %s blocks")
    public static Lang voidArmHint;

    public VoidArmBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntityType<? extends ArmBlockEntity> getBlockEntityType() {
        return CMKinetics.VOID_ARM_ENTITY.get();
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(voidArmHint.translate(RANGE));
    }
}
