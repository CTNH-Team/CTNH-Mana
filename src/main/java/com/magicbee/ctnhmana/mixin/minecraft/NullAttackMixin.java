package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import com.magicbee.ctnhmana.event.NullDisguise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin({ LivingEntity.class, Player.class })
public abstract class NullAttackMixin {

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private DamageSource ctnhmana$convertAttack(DamageSource source) {
        return NullDisguise.convert(source, (LivingEntity) (Object) this);
    }
}
