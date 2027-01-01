package com.magicbee.ctnhmana.mixin.gtceu;

import com.gregtechceu.gtceu.api.data.worldgen.bedrockfluid.BedrockFluidVeinSavedData;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.common.machine.trait.FluidDrillLogic;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.material.Fluid;

import com.magicbee.ctnhmana.common.world.Alfheim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(value = FluidDrillLogic.class,
       targets = "io.github.cpearl0.ctnhcore.common.machine.multiblock.electric.INFFluidDrillLogic",
       remap = false)
public abstract class FluidDrillLogicMixin {

    @Shadow
    private Fluid veinFluid;

    // 两种钻机都会复用上轮的流体。新一轮开始前重查，当前正在运行的配方照常结算。
    @Inject(method = "getFluidDrillRecipe", at = @At("HEAD"))
    private void ctnhmana$refreshSpring(CallbackInfoReturnable<GTRecipe> cir) {
        var machine = ((RecipeLogic) (Object) this).getMachine();
        if (machine.getLevel() instanceof ServerLevel level && level.dimension() == Alfheim.LEVEL) {
            var pos = machine.getPos();
            veinFluid = BedrockFluidVeinSavedData.getOrCreate(level).getFluidInChunk(pos.getX() >> 4, pos.getZ() >> 4);
        }
    }
}
