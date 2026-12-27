package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.allay.Allay;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.magicbee.ctnhmana.common.entity.Pixie;
import com.magicbee.ctnhmana.registry.CMEntities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Allay.class)
public abstract class PixieDuplicationMixin {

    // 原版在复制时写死了 EntityType.ALLAY。只替换小精灵的复制结果，交互和冷却仍由原版处理。
    @ModifyExpressionValue(method = "duplicateAllay",
                           at = @At(value = "FIELD",
                                    target = "Lnet/minecraft/world/entity/EntityType;ALLAY:Lnet/minecraft/world/entity/EntityType;"))
    private EntityType<? extends Allay> ctnhmana$duplicatePixie(EntityType<? extends Allay> original) {
        return (Object) this instanceof Pixie ? CMEntities.PIXIE.get() : original;
    }
}
