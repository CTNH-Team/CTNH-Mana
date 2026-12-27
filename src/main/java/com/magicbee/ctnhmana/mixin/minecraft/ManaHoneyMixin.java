package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.state.BlockState;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.magicbee.ctnhmana.common.blocks.ManaHiveBlock;
import com.magicbee.ctnhmana.common.event.DestructionSeason;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BeehiveBlock.class)
public abstract class ManaHoneyMixin {

    // 同时覆盖手持单瓶、放入背包和满背包掉落三个分支，保留营火和惊蜂判定。
    @ModifyExpressionValue(method = "use",
                           at = @At(value = "FIELD",
                                    target = "Lnet/minecraft/world/item/Items;HONEY_BOTTLE:Lnet/minecraft/world/item/Item;"))
    private Item ctnhmana$bottle(Item original, BlockState state, Level level) {
        if (!((Object) this instanceof ManaHiveBlock)) return original;
        return ManaHiveBlock.bottledHoney(level instanceof ServerLevel server ?
                DestructionSeason.isActive(server) : state.getValue(ManaHiveBlock.RUINED));
    }
}
