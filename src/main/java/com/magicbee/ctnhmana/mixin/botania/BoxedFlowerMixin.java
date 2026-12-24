package com.magicbee.ctnhmana.mixin.botania;

import com.magicbee.ctnhmana.common.blockentity.FlowerBoxBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import vazkii.botania.api.block_entity.SpecialFlowerBlockEntity;

@Mixin(value = SpecialFlowerBlockEntity.class, remap = false)
public abstract class BoxedFlowerMixin {

    // 内部花与花格箱共享坐标，不能将花的 NBT 作为该坐标的方块实体同步包发给客户端。
    @Inject(method = "sync", at = @At("HEAD"), cancellable = true)
    private void ctnhmana$boxSync(CallbackInfo ci) {
        if (FlowerBoxBlockEntity.host((SpecialFlowerBlockEntity) (Object) this) != null) ci.cancel();
    }
}
