package com.magicbee.ctnhmana.mixin.create;

import net.minecraft.core.BlockPos;

import com.simibubi.create.content.kinetics.deployer.DeployerFakePlayer;
import org.apache.commons.lang3.tuple.Pair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = DeployerFakePlayer.class, remap = false)
public interface DeployerFakePlayerAccessor {

    @Accessor("blockBreakingProgress")
    Pair<BlockPos, Float> ctnhmana$getProgress();

    @Accessor("blockBreakingProgress")
    void ctnhmana$setProgress(Pair<BlockPos, Float> progress);
}
