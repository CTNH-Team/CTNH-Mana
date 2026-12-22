package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.world.entity.animal.Bee;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Bee.class)
public interface NullBeeAccessor {

    @Invoker("setHasStung")
    void ctnhmana$resetSting(boolean value);
}
