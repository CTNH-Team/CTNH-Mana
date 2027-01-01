package com.magicbee.ctnhmana.mixin.gtceu;

import com.gregtechceu.gtceu.api.data.worldgen.bedrockfluid.BedrockFluidVeinSavedData;
import com.gregtechceu.gtceu.api.data.worldgen.bedrockfluid.FluidVeinWorldEntry;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

import com.magicbee.ctnhmana.common.world.Alfheim;
import com.magicbee.ctnhmana.common.world.AlfheimFluidVeins;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = BedrockFluidVeinSavedData.class, remap = false)
public abstract class BedrockFluidVeinMixin {

    @Shadow
    @Final
    private ServerLevel serverLevel;

    // 旧存档中探明过的空区块也会被 GT 保存。让它们下次查询时按新权重生成，保留所有具名矿脉。
    @Inject(method = "<init>(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/nbt/CompoundTag;)V",
            at = @At("RETURN"))
    private void ctnhmana$refreshEmptyChunks(ServerLevel level, CompoundTag tag, CallbackInfo ci) {
        if (level.dimension() != Alfheim.LEVEL) return;
        var data = (BedrockFluidVeinSavedData) (Object) this;
        data.veinFluids.values().removeIf(entry -> entry.getVeinId() == null);
    }

    @Inject(method = "getFluidVeinWorldEntry", at = @At("RETURN"), cancellable = true)
    private void ctnhmana$seasonalSpring(int chunkX, int chunkZ, CallbackInfoReturnable<FluidVeinWorldEntry> cir) {
        if (serverLevel.dimension() != Alfheim.LEVEL) return;
        var entry = cir.getReturnValue();
        var seasonal = AlfheimFluidVeins.seasonalEntry(serverLevel, entry);
        if (seasonal == entry) return;
        // 探矿、钻井与消耗次数必须使用同一个存档条目。
        var data = (BedrockFluidVeinSavedData) (Object) this;
        data.veinFluids.put(new ChunkPos(chunkX, chunkZ), seasonal);
        data.setDirty();
        cir.setReturnValue(seasonal);
    }
}
