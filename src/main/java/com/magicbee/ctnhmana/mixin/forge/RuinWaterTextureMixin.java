package com.magicbee.ctnhmana.mixin.forge;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.client.ForgeHooksClient;

import com.magicbee.ctnhmana.client.render.RuinWater;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ForgeHooksClient.class, remap = false)
public abstract class RuinWaterTextureMixin {

    @Inject(method = "getFluidSprites", at = @At("RETURN"))
    private static void ctnhmana$water(BlockAndTintGetter level, BlockPos pos, FluidState state,
                                       CallbackInfoReturnable<TextureAtlasSprite[]> cir) {
        RuinWater.apply(state, cir.getReturnValue());
    }
}
