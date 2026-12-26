package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.Bee;

import com.magicbee.ctnhmana.common.blocks.ManaHiveBlock;
import com.magicbee.ctnhmana.common.entity.ManaBee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Bee.class)
public abstract class ManaBeeHomeMixin {

    // 共享原版蜂巢 POI 搜索，只在最后筛选入住者，分开普通蜂蜜和魔蜜。
    @Inject(method = "doesHiveHaveSpace", at = @At("HEAD"), cancellable = true)
    private void ctnhmana$matchHome(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        Bee bee = (Bee) (Object) this;
        if ((bee instanceof ManaBee) != (bee.level().getBlockState(pos).getBlock() instanceof ManaHiveBlock)) {
            cir.setReturnValue(false);
        }
    }
}
