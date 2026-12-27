package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import com.magicbee.ctnhmana.common.blockentity.FlowerBoxBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class FlowerDecayMixin {

    // 水绣球与额外植物学被动花先销毁自己，再尝试放置枯枝。只保护当前花本身所在的坐标。
    @Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void ctnhmana$flowerDecay(BlockPos pos, boolean drops, Entity actor, int depth,
                                      CallbackInfoReturnable<Boolean> cir) {
        if (drops || actor != null) return;
        var box = FlowerBoxBlockEntity.tickingAt((Level) (Object) this, pos);
        if (box != null) {
            box.wither(Blocks.DEAD_BUSH.asItem().getDefaultInstance());
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "setBlockAndUpdate", at = @At("HEAD"), cancellable = true)
    private void ctnhmana$skipDeadBush(BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (state.is(Blocks.DEAD_BUSH) && FlowerBoxBlockEntity.tickingAt((Level) (Object) this, pos) != null) {
            cir.setReturnValue(true);
        }
    }
}
