package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.magicbee.ctnhmana.common.blocks.ManaHiveBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityType.class)
public abstract class ManaHiveTypeMixin {

    // 原版蜂巢 BE 的类型固定，必须同时允许新巢的状态，否则重新加载区块时会丢失蜂群。
    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
    private void ctnhmana$acceptManaHive(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == BlockEntityType.BEEHIVE && state.getBlock() instanceof ManaHiveBlock) {
            cir.setReturnValue(true);
        }
    }
}
