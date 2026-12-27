package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.magicbee.ctnhmana.common.blocks.ManaHiveBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DispenserBlock.class)
public abstract class ManaHoneyDispenserMixin {

    // 只接管玻璃瓶面对满魔力蜂巢的情况，其余分支交还当前注册的发射器行为。
    @WrapOperation(method = "dispenseFrom",
                   at = @At(value = "INVOKE",
                            target = "Lnet/minecraft/core/dispenser/DispenseItemBehavior;dispense(Lnet/minecraft/core/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack ctnhmana$collect(DispenseItemBehavior behavior, BlockSource source, ItemStack stack,
                                       Operation<ItemStack> original) {
        if (stack.is(Items.GLASS_BOTTLE)) {
            var pos = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
            var level = source.getLevel();
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof ManaHiveBlock hive && state.getValue(BeehiveBlock.HONEY_LEVEL) == 5) {
                hive.releaseBeesAndResetHoneyLevel(level, state, pos, null,
                        BeehiveBlockEntity.BeeReleaseStatus.BEE_RELEASED);
                level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
                return ManaHiveBlock.BOTTLE_OUTPUT.dispense(source, stack);
            }
        }
        return original.call(behavior, source, stack);
    }
}
