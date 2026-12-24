package com.magicbee.ctnhmana.mixin.embeddium;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;

import com.magicbee.ctnhmana.client.render.RuinWater;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.embeddedt.embeddium.render.fluid.EmbeddiumFluidSpriteCache", remap = false)
public abstract class RuinWaterSpriteCacheMixin {

    @Inject(method = "getSprites", at = @At("RETURN"))
    private void ctnhmana$water(BlockAndTintGetter level, BlockPos pos, FluidState state,
                                       CallbackInfoReturnable<TextureAtlasSprite[]> cir) {
        RuinWater.apply(state, cir.getReturnValue());
    }
}
