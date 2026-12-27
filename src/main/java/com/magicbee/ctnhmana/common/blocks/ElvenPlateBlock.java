package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.common.blockentity.ElvenPlateBlockEntity;
import com.magicbee.ctnhmana.registry.CMBlockEntities;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;
import vazkii.botania.common.block.mana.TerrestrialAgglomerationPlateBlock;

import java.util.List;

/** 保留泰拉凝聚板的碰撞形状、含水状态和右键投料行为。 */
public class ElvenPlateBlock extends TerrestrialAgglomerationPlateBlock {

    @CN("沿用泰拉凝聚板的基座和配方，可预存 5,000,000 Mana")
    @EN("Uses the terrestrial agglomeration plate's base and recipes. Stores 5,000,000 Mana.")
    public static Lang capacityTip;

    @CN("优先消耗储备魔力，合成完成后返还 20% 至板内")
    @EN("Uses stored Mana first and returns 20% of the cost to the plate after crafting.")
    public static Lang refundTip;

    public ElvenPlateBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(capacityTip.translate());
        lines.add(refundTip.translate());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CMBlockEntities.ELVEN_PLATE.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        return level.isClientSide ? null :
                createTickerHelper(type, CMBlockEntities.ELVEN_PLATE.get(), ElvenPlateBlockEntity::serverTick);
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ElvenPlateBlockEntity plate ? plate.signal() : 0;
    }
}
