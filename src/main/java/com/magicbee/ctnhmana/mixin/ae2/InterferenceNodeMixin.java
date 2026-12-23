package com.magicbee.ctnhmana.mixin.ae2;

import net.minecraft.core.Direction;

import appeng.me.InWorldGridNode;
import com.magicbee.ctnhmana.common.entity.NullInterference;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = InWorldGridNode.class, remap = false)
public abstract class InterferenceNodeMixin {

    // 双向隔离。邻居不能发现此节点，节点自身也只能清理旧连接。
    @Inject(method = "isExposedOnSide", at = @At("HEAD"), cancellable = true)
    private void ctnhmana$hide(Direction side, CallbackInfoReturnable<Boolean> cir) {
        if (NullInterference.blocked((InWorldGridNode) (Object) this)) cir.setReturnValue(false);
    }

    @Inject(method = "findInWorldConnections",
            at = @At(value = "INVOKE",
                     target = "Lappeng/me/InWorldGridNode;cleanupConnections()V",
                     shift = At.Shift.AFTER),
            cancellable = true)
    private void ctnhmana$isolate(CallbackInfo ci) {
        if (NullInterference.blocked((InWorldGridNode) (Object) this)) ci.cancel();
    }
}
