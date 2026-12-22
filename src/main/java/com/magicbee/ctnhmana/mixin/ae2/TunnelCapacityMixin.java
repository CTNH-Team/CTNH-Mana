package com.magicbee.ctnhmana.mixin.ae2;

import appeng.me.GridNode;
import com.magicbee.ctnhmana.common.blockentity.SubspaceTunnelBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GridNode.class, remap = false)
public abstract class TunnelCapacityMixin {

    // 有控制器时，路径搜索在此节点按 16 个频道计算瓶颈，不改变其他线缆的容量。
    @Inject(method = "getMaxChannels", at = @At("HEAD"), cancellable = true)
    private void ctnhmana$tunnelCapacity(CallbackInfoReturnable<Integer> cir) {
        if (((GridNode) (Object) this).getOwner() instanceof SubspaceTunnelBlockEntity) {
            cir.setReturnValue(SubspaceTunnelBlockEntity.CHANNELS);
        }
    }
}
