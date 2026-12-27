package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.magicbee.ctnhmana.common.item.equipment.SkyDestroyerItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Block.class)
public abstract class SkyDestroyerExhaustionMixin {

    // 仅修改采掘方块产生的消耗，不影响跑跳、战斗或自然回血。
    @WrapOperation(method = "playerDestroy",
                   at = @At(value = "INVOKE",
                            target = "Lnet/minecraft/world/entity/player/Player;causeFoodExhaustion(F)V"))
    private void ctnhmana$miningExhaustion(Player player, float amount, Operation<Void> original) {
        var stack = player.getMainHandItem();
        if (stack.getItem() instanceof SkyDestroyerItem) {
            var rank = SkyDestroyerItem.rank(stack);
            if (rank == SkyDestroyerItem.Rank.Ω) return;
            if (rank == SkyDestroyerItem.Rank.S) amount *= 0.5F;
        }
        original.call(player, amount);
    }
}
