package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.magicbee.ctnhmana.registry.CMDamageTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class ShroudArmorMixin {

    /** 原版先结算护甲、韧性及耐久，再返还被挡伤害的一半。直接减半护甲值会改变非线性公式。 */
    @ModifyReturnValue(method = "getDamageAfterArmorAbsorb", at = @At("RETURN"))
    private float ctnhmana$halveArmorReduction(float afterArmor, DamageSource source, float incoming) {
        if (!source.is(CMDamageTypes.IS_SHROUD) || afterArmor >= incoming) return afterArmor;
        return afterArmor + (incoming - afterArmor) * 0.5F;
    }
}
