package com.magicbee.ctnhmana.event;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingConversionEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.entity.NullBody;
import com.magicbee.ctnhmana.mixin.minecraft.NullBeeAccessor;
import com.magicbee.ctnhmana.networking.packets.NullSignalPacket;
import com.magicbee.ctnhmana.registry.CMDamageTypes;
import com.magicbee.ctnhmana.registry.CMEntities;
import com.magicbee.ctnhmana.registry.CMMobEffects;

import java.util.List;

import static com.lowdragmc.lowdraglib.networking.LDLNetworking.NETWORK;

@Mod.EventBusSubscriber(modid = CTNHMana.MODID)
public final class NullDisguise {

    public static final List<EntityType<? extends Mob>> HOSTS = List.of(EntityType.ZOMBIE, EntityType.SKELETON,
            EntityType.BLAZE, EntityType.SHULKER, EntityType.PHANTOM, EntityType.BEE);
    public static final String MASK = "ctnhmana.null_mask";
    private static final String SHOT = "ctnhmana.null_shot";
    private static final String REVEAL = "ctnhmana:reveal";

    public static boolean masked(Entity entity) {
        return entity instanceof Mob && entity.getTags().contains(MASK);
    }

    public static boolean attack(DamageSource source) {
        return masked(source.getEntity()) || masked(source.getDirectEntity()) ||
                source.getDirectEntity() instanceof Projectile shot && shot.getTags().contains(SHOT);
    }

    public static DamageSource convert(DamageSource source, LivingEntity victim) {
        if (!attack(source) || source.is(CMDamageTypes.IS_SHROUD)) return source;
        return CMDamageTypes.shroud(victim.level(), source.getDirectEntity(), source.getEntity());
    }

    public static void transform(NullBody body, ServerLevel level) {
        var host = HOSTS.get(body.getRandom().nextInt(HOSTS.size())).create(level);
        if (host == null) return;
        host.moveTo(body.getX(), body.getY(), body.getZ(), body.getYRot(), body.getXRot());
        host.addTag(MASK);
        host.getAttribute(Attributes.MAX_HEALTH).setBaseValue(80);
        host.setHealth(80);
        host.setCanPickUpLoot(false);
        if (body.isPersistenceRequired()) host.setPersistenceRequired();
        if (body.hasCustomName()) host.setCustomName(body.getCustomName());
        // 不调用随机生成组逻辑，避免刷出额外骑乘者。骷髅装备弓后会自动切换远程 AI。
        if (host instanceof Skeleton) host.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        host.addEffect(new MobEffectInstance((host.getRandom().nextBoolean() ?
                CMMobEffects.PHYSICAL_ANTAGONISM.get() : CMMobEffects.MAGICAL_ANTAGONISM.get()), -1, 0, false, false));
        host.setTarget(level.getNearestPlayer(host.getX(), host.getY(), host.getZ(), 32, true));
        if (level.addFreshEntity(host)) body.discard();
    }

    public static float limitDamage(LivingEntity target, DamageSource source, float amount) {
        if (!masked(target) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        if (target.getPersistentData().contains(REVEAL)) return 0;
        if (amount > 0 && target.getHealth() - amount <= 40) {
            target.getPersistentData().putInt(REVEAL, 16);
            return Math.max(0, target.getHealth() - 40);
        }
        return amount;
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level) ||
                !masked(mob) || !mob.isAlive())
            return;
        mob.clearFire();
        mob.setAirSupply(mob.getMaxAirSupply());
        var data = mob.getPersistentData();
        if (data.contains(REVEAL) || mob.getHealth() <= 40) {
            mob.setNoAi(true);
            level.sendParticles(ParticleTypes.END_ROD, mob.getX(), mob.getY(0.5), mob.getZ(), 5,
                    0.35, 0.6, 0.35, 0.01);
            int left = data.getInt(REVEAL) - 1;
            data.putInt(REVEAL, left);
            if (left > 0) return;
            var body = CMEntities.NULL_BODY.get().create(level);
            if (body == null) return;
            body.moveTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), mob.getXRot());
            body.expose();
            if (mob.isPersistenceRequired()) body.setPersistenceRequired();
            if (mob.hasCustomName()) body.setCustomName(mob.getCustomName());
            if (level.addFreshEntity(body)) mob.discard();
            return;
        }
        if (mob instanceof Bee bee) {
            ((NullBeeAccessor) bee).ctnhmana$resetSting(false);
            bee.setStayOutOfHiveCountdown(200);
            if (bee.getTarget() != null) {
                bee.setPersistentAngerTarget(bee.getTarget().getUUID());
                bee.setRemainingPersistentAngerTime(200);
            }
        }
        if (mob.getTarget() == null && mob.tickCount % 20 == 0) {
            mob.setTarget(level.getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 32, true));
        }
    }

    @SubscribeEvent
    public static void projectile(EntityJoinLevelEvent event) {
        // 即使射手在命中前已经破相，箭、火球与潜影弹仍属于虚境阵营。
        if (!event.getLevel().isClientSide && event.getEntity() instanceof Projectile shot && masked(shot.getOwner())) {
            shot.addTag(SHOT);
        }
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (masked(event.getTarget()) && event.getEntity() instanceof ServerPlayer player) {
            NETWORK.sendToPlayer(new NullSignalPacket(event.getTarget().getId()), player);
        }
    }

    @SubscribeEvent
    public static void conversion(LivingConversionEvent.Pre event) {
        if (masked(event.getEntity())) event.setCanceled(true);
    }
}
