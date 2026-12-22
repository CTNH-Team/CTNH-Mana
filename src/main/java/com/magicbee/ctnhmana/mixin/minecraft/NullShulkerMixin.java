package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.world.entity.monster.Shulker;

import com.magicbee.ctnhmana.event.NullDisguise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Shulker.class)
public abstract class NullShulkerMixin {

    @Inject(method = "hitByShulkerBullet", at = @At("HEAD"), cancellable = true)
    private void ctnhmana$preventReplication(CallbackInfo ci) {
        if (NullDisguise.masked((Shulker) (Object) this)) ci.cancel();
    }
}
