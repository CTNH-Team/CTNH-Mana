package com.magicbee.ctnhmana.mixin.create;

import net.minecraft.nbt.ListTag;

import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ArmBlockEntity.class, remap = false)
public interface ArmBlockEntityAccessor {

    @Accessor("interactionPointTag")
    ListTag ctnhmana$getInteractionPointTag();
}
