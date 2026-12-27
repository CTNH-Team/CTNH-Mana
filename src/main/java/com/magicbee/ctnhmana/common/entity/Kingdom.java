package com.magicbee.ctnhmana.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.event.ShroudEntityEvents;
import com.magicbee.ctnhmana.registry.CMEntities;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = CTNHMana.MODID)
public class Kingdom extends Entity {

    public static final int RADIUS = 7;
    private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(Kingdom.class,
            EntityDataSerializers.INT);
    private static final AttributeModifier SPEED = new AttributeModifier(
            UUID.fromString("fa65f796-f153-435d-a52a-d332d60868ba"), "Kingdom", 0.2,
            AttributeModifier.Operation.MULTIPLY_TOTAL);
    private static final Map<LivingEntity, Long> EMPOWERED = new WeakHashMap<>();
    private long until;

    public Kingdom(EntityType<? extends Kingdom> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(SIZE, RADIUS);
    }

    public int radius() {
        return entityData.get(SIZE);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(radius() + 1, 0.5, radius() + 1);
    }

    // 当前国度由首领自己维持，只有旧址和导弹落点需要独立存储过期时间。
    public static void leave(ServerLevel level, BlockPos pos, int radius) {
        var area = new Kingdom(CMEntities.KINGDOM.get(), level);
        area.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        area.entityData.set(SIZE, radius);
        area.until = level.getGameTime() + 300;
        if (level.addFreshEntity(area)) pulse(level, pos, radius, area.until, true);
    }

    static boolean covers(BlockPos center, int radius, BlockPos pos) {
        int x = Math.abs(center.getX() - pos.getX());
        int z = Math.abs(center.getZ() - pos.getZ());
        return radius == 1 ? x <= 1 && z <= 1 : x * x + z * z <= radius * radius;
    }

    static void pulse(ServerLevel level, BlockPos center, int radius, long until, boolean devices) {
        long now = level.getGameTime();
        if (devices) NullInterference.kingdom(level, center, radius, Math.min(until, now + 21));
        var box = new AABB(center.getX() - radius, level.getMinBuildHeight(), center.getZ() - radius,
                center.getX() + radius + 1, level.getMaxBuildHeight(), center.getZ() + radius + 1);
        for (var mob : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (!mob.isAlive() || mob instanceof Cresson || mob.isSpectator() ||
                    !covers(center, radius, mob.blockPosition()))
                continue;
            if (ShroudEntityEvents.isShroud(mob)) {
                EMPOWERED.merge(mob, Math.min(until, now + 6), Math::max);
                var speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null && !speed.hasModifier(SPEED)) speed.addTransientModifier(SPEED);
            } else if (!(mob instanceof Player player && player.isCreative())) {
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 10, 3, false, false));
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 1, false, false));
                mob.addEffect(new MobEffectInstance(MobEffects.HUNGER, 10, 1, false, false));
            }
        }
    }

    public static boolean empowered(Entity entity) {
        return entity instanceof LivingEntity living && !entity.level().isClientSide &&
                EMPOWERED.getOrDefault(living, 0L) > entity.level().getGameTime();
    }

    @SubscribeEvent
    public static void expire(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        EMPOWERED.entrySet().removeIf(entry -> {
            var mob = entry.getKey();
            if (!mob.isRemoved() && mob.level().getGameTime() < entry.getValue()) return false;
            var speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) speed.removeModifier(SPEED);
            return true;
        });
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (server.getGameTime() >= until) discard();
        else if (tickCount % 5 == 0) pulse(server, blockPosition(), radius(), until, tickCount % 20 == 0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putLong("Until", until);
        tag.putInt("Radius", radius());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        until = tag.getLong("Until");
        entityData.set(SIZE, tag.getInt("Radius") == 1 ? 1 : RADIUS);
    }
}
