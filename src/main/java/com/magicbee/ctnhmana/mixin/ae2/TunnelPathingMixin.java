package com.magicbee.ctnhmana.mixin.ae2;

import appeng.me.Grid;
import appeng.me.service.PathingService;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.magicbee.ctnhmana.common.blockentity.SubspaceTunnelBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PathingService.class, remap = false)
public abstract class TunnelPathingMixin {

    @Shadow
    @Final
    private Grid grid;

    // 无控制器的网络单独计算频道上限。只在重算路径时检查，不写入网络的永久频道设置。
    @ModifyExpressionValue(method = "calculateAdHocChannels",
                           at = @At(value = "INVOKE",
                                    target = "Lappeng/api/networking/pathing/ChannelMode;getAdHocNetworkChannels()I"))
    private int ctnhmana$tunnelChannels(int original) {
        if (original >= SubspaceTunnelBlockEntity.CHANNELS ||
                grid.getMachines(SubspaceTunnelBlockEntity.class).isEmpty())
            return original;
        return SubspaceTunnelBlockEntity.CHANNELS;
    }
}
