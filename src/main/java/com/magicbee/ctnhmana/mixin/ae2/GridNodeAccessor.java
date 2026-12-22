package com.magicbee.ctnhmana.mixin.ae2;

import appeng.me.GridNode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = GridNode.class, remap = false)
public interface GridNodeAccessor {

    @Invoker("updateState")
    void ctnhmana$refreshConnections();
}
