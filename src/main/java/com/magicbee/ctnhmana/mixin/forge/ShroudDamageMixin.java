package com.magicbee.ctnhmana.mixin.forge;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.ForgeHooks;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.magicbee.ctnhmana.common.entity.Collapser;
import com.magicbee.ctnhmana.common.entity.Cresson;
import com.magicbee.ctnhmana.common.entity.Kingdom;
import com.magicbee.ctnhmana.common.entity.ManaBee;
import com.magicbee.ctnhmana.event.CressonCurse;
import com.magicbee.ctnhmana.event.NullDisguise;
import com.magicbee.ctnhmana.event.RealityDissociationEventHandler;
import com.magicbee.ctnhmana.event.ShroudEntityEvents;
import com.magicbee.ctnhmana.registry.CMDamageTypes;
import com.magicbee.ctnhmana.registry.CMMobEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ForgeHooks.class, remap = false)
public abstract class ShroudDamageMixin {

    // 只修正未取消事件的数值，保留明确取消、增伤及事件副作用。每次调用独立，兼容嵌套伤害。
    @ModifyExpressionValue(method = "onLivingHurt",
                           at = @At(value = "INVOKE",
                                    target = "Lnet/minecraftforge/event/entity/living/LivingHurtEvent;getAmount()F"))
    private static float ctnhmana$beforeArmor(float result, LivingEntity target, DamageSource source, float incoming) {
        float damage = source.is(CMDamageTypes.IS_SHROUD) ? Math.max(result, incoming) : result;
        if (Kingdom.empowered(source.getEntity())) damage *= 1.5F;
        if (Kingdom.empowered(target) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            damage *= 0.75F;
        }
        return CressonCurse.adjust(source, damage);
    }

    // 这里的 incoming 已扣除护甲和吸收生命值，不能再按最初的攻击面板补回。
    @ModifyExpressionValue(method = "onLivingDamage",
                           at = @At(value = "INVOKE",
                                    target = "Lnet/minecraftforge/event/entity/living/LivingDamageEvent;getAmount()F"))
    private static float ctnhmana$afterAbsorption(float result, LivingEntity target, DamageSource source,
                                                  float incoming) {
        float damage = source.is(CMDamageTypes.IS_SHROUD) ? Math.max(result, incoming) : result;
        // 虚境伤害会还原普通事件减伤，坍缩在还原之后单独结算。
        if (source.is(CMDamageTypes.IS_SHROUD) && target.hasEffect(CMMobEffects.COLLAPSE.get())) damage *= 0.9F;
        if (target instanceof Collapser collapser) damage = collapser.limitDamage(source, damage);
        damage = NullDisguise.limitDamage(target, source, damage);
        // 在减伤和吸收结算后限制单次扣血，诅咒按实际损失的生命值计算。
        if (target instanceof Cresson) damage = Math.min(damage, Cresson.MAX_DAMAGE_PER_HIT);
        // 仅在最终伤害为正时给每个受伤目标叠一层，近战、突刺和子弹共用此入口。
        if (damage > 0 && ShroudEntityEvents.isShroudAttack(source)) {
            int bonus = source.getEntity() instanceof Cresson boss && boss.enraged() ? 1 : 0;
            RealityDissociationEventHandler.applyDissociation(target, bonus);
            if (source.getEntity() instanceof ManaBee bee && bee.ruined()) {
                CressonCurse.apply(target, 50F, 200);
            }
        }
        return damage;
    }
}
