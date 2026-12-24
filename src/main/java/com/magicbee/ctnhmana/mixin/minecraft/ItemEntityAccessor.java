package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.world.entity.item.ItemEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.UUID;

@Mixin(ItemEntity.class)
public interface ItemEntityAccessor {

    @Accessor("target")
    UUID ctnhmana$getPickupTarget();

    @Accessor("age")
    void ctnhmana$setAge(int age);
}
