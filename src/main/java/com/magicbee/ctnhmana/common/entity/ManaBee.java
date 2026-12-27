package com.magicbee.ctnhmana.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.common.event.DestructionSeason;
import com.magicbee.ctnhmana.event.ShroudEntityEvents;
import com.magicbee.ctnhmana.registry.CMDamageTypes;
import com.magicbee.ctnhmana.registry.CMEntities;

import java.util.List;

public final class ManaBee extends Bee {

    private static final EntityDataAccessor<Boolean> RUINED = SynchedEntityData.defineId(ManaBee.class,
            EntityDataSerializers.BOOLEAN);
    private static final int RANGE = 16;
    private static final int BLINK_COOLDOWN = 120;
    private static final TargetingConditions PREY = TargetingConditions.forCombat().range(RANGE)
            .selector(target -> !(target instanceof ArmorStand) && !(target instanceof ManaBee) &&
                    !ShroudEntityEvents.isShroud(target));

    private List<WrappedGoal> normalGoals;
    private List<WrappedGoal> normalTargets;
    private int nextBlink;
    private int aimTicks;
    private int nextSting;
    private int dashTicks;
    private Vec3 dash = Vec3.ZERO;

    public ManaBee(EntityType<? extends Bee> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(RUINED, false);
    }

    public boolean ruined() {
        return entityData.get(RUINED);
    }

    @Override
    public Bee getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return CMEntities.MANA_BEE.get().create(level);
    }

    // 在原版选择目标之前切季。保留原 Goal 实例，避免重建时丢失蜜蜂内部对采蜜等目标的引用。
    @Override
    public void tick() {
        if (level() instanceof ServerLevel server) {
            boolean active = DestructionSeason.isActive(server);
            if (active != ruined()) changeSeason(active);
        }
        super.tick();
    }

    private static List<WrappedGoal> suspend(GoalSelector selector) {
        var saved = List.copyOf(selector.getAvailableGoals());
        for (var entry : saved) selector.removeGoal(entry.getGoal());
        return saved;
    }

    private void changeSeason(boolean active) {
        entityData.set(RUINED, active);
        if (active) {
            normalGoals = suspend(goalSelector);
            normalTargets = suspend(targetSelector);
            nextBlink = tickCount + 15;
        } else {
            for (var goal : normalGoals) goalSelector.addGoal(goal.getPriority(), goal.getGoal());
            for (var goal : normalTargets) targetSelector.addGoal(goal.getPriority(), goal.getGoal());
            normalGoals = normalTargets = null;
        }
        stopBeingAngry();
        setTarget(null);
        setLastHurtByMob(null);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        setNoGravity(active);
        aimTicks = 0;
        dashTicks = 0;
    }

    @Override
    protected void customServerAiStep() {
        if (!ruined()) {
            super.customServerAiStep();
            return;
        }
        var server = (ServerLevel) level();
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || !PREY.test(this, target)) {
            aimTicks = 0;
            dashTicks = 0;
            if (target != null) {
                setTarget(null);
                getNavigation().stop();
            }
            if (tickCount % 10 == 0) {
                setTarget(server.getNearestEntity(LivingEntity.class, PREY, this, getX(), getY(), getZ(),
                        getBoundingBox().inflate(RANGE)));
            }
            return;
        }
        getLookControl().setLookAt(target, 90, 90);
        if (dashTicks > 0) {
            // 飞行方向在闪现时锁定，目标可以侧移躲开，冲锋不穿墙。
            setDeltaMovement(dash);
            var start = getBoundingBox().getCenter();
            if (target.getBoundingBox().inflate(0.4).clip(start, start.add(dash)).isPresent() ||
                    getBoundingBox().inflate(0.2).intersects(target.getBoundingBox())) {
                doHurtTarget(target);
                dashTicks = 1;
            }
            if (--dashTicks == 0 || horizontalCollision || verticalCollision) {
                dashTicks = 0;
                setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        if (tickCount >= nextBlink && tickCount >= nextSting) {
            // 瞄准期间短暂停住，闪现前给目标一个可见的预警。
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
            if (aimTicks++ < 6) {
                server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(0.5), getZ(),
                        3, 0.24, 0.18, 0.24, 0.02);
                return;
            }
            aimTicks = 0;
            nextBlink = tickCount + (blink(server, target) ? BLINK_COOLDOWN : 20);
            return;
        }
        if (distanceToSqr(target) < 2.25) doHurtTarget(target);
        else if (tickCount % 5 == 0) getNavigation().moveTo(target, 1.4);
    }

    private boolean blink(ServerLevel level, LivingEntity target) {
        Vec3 aim = target.getBoundingBox().getCenter();
        for (int i = 0; i < 8; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            Vec3 dest = aim.add(Math.cos(angle) * 4, random.nextDouble() * 1.5, Math.sin(angle) * 4);
            var box = getBoundingBox().move(dest.subtract(position()));
            if (!level.hasChunkAt(BlockPos.containing(dest)) || !level.getWorldBorder().isWithinBounds(box) ||
                    !level.noCollision(this, box) || level.containsAnyLiquid(box))
                continue;
            Vec3 start = box.getCenter();
            var ray = new ClipContext(start, aim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this);
            if (level.clip(ray).getType() != HitResult.Type.MISS) continue;
            getNavigation().stop();
            level.sendParticles(ParticleTypes.PORTAL, getX(), getY(), getZ(), 16, 0.2, 0.2, 0.2, 0.3);
            teleportTo(dest.x, dest.y, dest.z);
            playSound(SoundEvents.ENDERMAN_TELEPORT, 0.6F, 1.5F);
            dash = aim.subtract(start).normalize().scale(1.15);
            dashTicks = 5;
            setDeltaMovement(Vec3.ZERO);
            return true;
        }
        return false;
    }

    @Override
    public boolean doHurtTarget(Entity entity) {
        if (!ruined()) return super.doHurtTarget(entity);
        if (!(entity instanceof LivingEntity target) || tickCount < nextSting ||
                ShroudEntityEvents.isShroud(target))
            return false;
        nextSting = tickCount + 20;
        boolean hit = target.hurt(CMDamageTypes.shroud(level(), this, this),
                (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
        if (hit) playSound(SoundEvents.BEE_STING, 1, 0.8F);
        return hit;
    }
}
