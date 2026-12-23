package com.magicbee.ctnhmana.mixin.create;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

import com.magicbee.ctnhmana.common.kinetics.SeerHandBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.BeltInventory;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = BeltInventory.class, remap = false)
public abstract class SeerBeltMixin {

    @Redirect(method = "getBeltProcessingAtSegment",
              at = @At(value = "INVOKE",
                       target = "Lcom/simibubi/create/foundation/blockEntity/behaviour/BlockEntityBehaviour;get(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lcom/simibubi/create/foundation/blockEntity/behaviour/BehaviourType;)Lcom/simibubi/create/foundation/blockEntity/behaviour/BlockEntityBehaviour;"))
    private BlockEntityBehaviour ctnhmana$findHand(BlockGetter world, BlockPos above, BehaviourType<?> type) {
        return SeerHandBlockEntity.findProcessor(world, above, type);
    }
}
