package com.magicbee.ctnhmana.mixin.botania;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.magicbee.ctnhmana.client.render.DreamTreeModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vazkii.botania.common.block.decor.BotaniaMushroomBlock;

@Mixin(BotaniaMushroomBlock.class)
public abstract class MushroomSparkleMixin {

    // 只改变蘑菇取出的粒子颜色，不动植物魔法共用的染料色表和生成频率。
    @ModifyExpressionValue(method = "animateTick",
                           at = @At(value = "INVOKE",
                                    remap = false,
                                    target = "Lvazkii/botania/common/item/material/MysticalPetalItem;getPetalLikeColor(Lnet/minecraft/world/item/DyeColor;)I"))
    private int ctnhmana$desaturateSparkles(int color) {
        return DreamTreeModel.inSeason() ? 0xBDBDBD : color;
    }
}
