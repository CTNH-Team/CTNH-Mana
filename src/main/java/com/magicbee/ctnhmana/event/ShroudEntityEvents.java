package com.magicbee.ctnhmana.event;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.entity.ManaBee;
import com.magicbee.ctnhmana.registry.CMDamageTypes;

@Mod.EventBusSubscriber(modid = CTNHMana.MODID)
public final class ShroudEntityEvents {

    public static final TagKey<EntityType<?>> SHROUD_ENTITY = TagKey.create(Registries.ENTITY_TYPE,
            CTNHMana.id("shroud_entity"));

    private ShroudEntityEvents() {}

    public static boolean isShroud(Entity entity) {
        if (entity instanceof ManaBee bee && bee.ruined()) return true;
        return entity != null && (entity.getType().is(SHROUD_ENTITY) || NullDisguise.masked(entity));
    }

    /** 间接攻击按射手判断，玩家使用虚境伤害不会获得虚境生物的攻击效果。 */
    public static boolean isShroudAttack(DamageSource source) {
        Entity attacker = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
        return isShroud(attacker) || NullDisguise.attack(source);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        var target = event.getNewTarget();
        if (isShroud(target) && isShroud(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent event) {
        if (!isShroud(event.getEntity())) return;
        var source = event.getSource();
        // 在受击、击退和反击逻辑之前拦截友伤。
        if (isShroudAttack(source)) {
            event.setCanceled(true);
            return;
        }
        if (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypes.DROWN) || source.is(DamageTypes.IN_WALL)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (isShroud(event.getEntity()) && !event.getSource().is(CMDamageTypes.IS_SHROUD) &&
                !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setAmount(event.getAmount() * 0.5F);
        }
    }
}
