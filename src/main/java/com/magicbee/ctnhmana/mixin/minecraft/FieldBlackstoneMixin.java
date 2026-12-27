package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import com.magicbee.ctnhmana.client.render.FieldBlackstoneEffect;
import com.magicbee.ctnhmana.common.world.Alfheim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class FieldBlackstoneMixin {

    @Inject(method = "setBlocksDirty", at = @At("HEAD"))
    private void ctnhmana$trackBlackstone(BlockPos pos, BlockState old, BlockState state, CallbackInfo ci) {
        if (old.getBlock() == state.getBlock() || !((ClientLevel) (Object) this).dimension().equals(Alfheim.LEVEL))
            return;
        if (FieldBlackstoneEffect.isStone(old) != FieldBlackstoneEffect.isStone(state)) {
            FieldBlackstoneEffect.changed(pos, state);
        }
    }
}
