package com.magicbee.ctnhmana.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.common.entity.projectile.CressonMissile;
import com.magicbee.ctnhmana.common.event.zenith.ZenithInvaders;
import com.magicbee.ctnhmana.event.CressonCurse;
import com.magicbee.ctnhmana.event.ShroudEntityEvents;
import com.magicbee.ctnhmana.registry.CMEntities;

public class Cresson extends Monster {

    public static final float MAX_DAMAGE_PER_HIT = 100F;
    public static final float SIZE = 6.4F;
    private static final int SHIFT_INTERVAL = 16;
    private static final EntityDataAccessor<Long> SHIFT_START = SynchedEntityData.defineId(Cresson.class,
            EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> FLASH = SynchedEntityData.defineId(Cresson.class,
            EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> ENRAGED = SynchedEntityData.defineId(Cresson.class,
            EntityDataSerializers.BOOLEAN);
    private static final int WINDUP = 9;
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.PROGRESS);
    private int shot = 80;
    private int shift = 320;
    private int jumpsLeft;
    private int summon = 600;
    private int invasion = 1200;
    private int peacefulTicks;
    private int kingdomTicks;
    private int windup;
    private boolean calling;

    public Cresson(EntityType<? extends Cresson> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 777)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 80)
                .add(Attributes.MOVEMENT_SPEED, 0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(FLASH, -100L);
        entityData.define(SHIFT_START, -100L);
        entityData.define(ENRAGED, false);
    }

    public float flashAge(float partial) {
        return level().getGameTime() - entityData.get(FLASH) + partial;
    }

    public float shiftAge(float partial) {
        return level().getGameTime() - entityData.get(SHIFT_START) + partial;
    }

    public boolean enraged() {
        return entityData.get(ENRAGED);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void knockback(double strength, double x, double z) {}

    @Override
    public void travel(Vec3 input) {
        setDeltaMovement(Vec3.ZERO);
        if (!level().isClientSide && getTarget() != null) {
            var delta = getTarget().getEyePosition().subtract(getBoundingBox().getCenter());
            setYRot((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
            setXRot((float) -Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance())));
            yBodyRot = yHeadRot = getYRot();
        }
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(Kingdom.RADIUS, 2, Kingdom.RADIUS);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        super.lerpTo(x, y, z, yaw, pitch, 1, teleport);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        float before = getHealth();
        boolean hit = super.hurt(source, amount);
        float lost = before - getHealth();
        if (level() instanceof ServerLevel server && lost > 0) {
            peacefulTicks = 0;
            if (source.getEntity() instanceof ServerPlayer attacker) CressonCurse.apply(attacker, lost);
            // 转阶段只触发一次，回血跨过半血线不退回一阶段。
            if (isAlive() && !enraged() && getHealth() <= getMaxHealth() / 2) {
                entityData.set(ENRAGED, true);
                shift = Math.min(shift, 120);
                shot = Math.min(shot, 40);
                particles(server);
                playSound(SoundEvents.WARDEN_ROAR, 1, 0.75F);
            }
        }
        return hit;
    }

    @Override
    protected void customServerAiStep() {
        ServerLevel server = (ServerLevel) level();
        // 首次 AI 更新立即展开，之后每 5 tick 更新生物，每秒刷新设备。
        if (kingdomTicks % 5 == 0) {
            Kingdom.pulse(server, blockPosition(), Kingdom.RADIUS, Long.MAX_VALUE, kingdomTicks == 0);
        }
        kingdomTicks = (kingdomTicks + 1) % 20;
        if (getHealth() < getMaxHealth() && ++peacefulTicks >= 100) {
            heal(7);
            peacefulTicks = 80;
        }
        bar.setName(getDisplayName());
        bar.setColor(enraged() ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);
        bar.setProgress(getHealth() / getMaxHealth());
        if (!(getTarget() instanceof ServerPlayer current) || !eligible(current)) {
            setTarget(server.getNearestPlayer(getX(), getY(), getZ(), 80,
                    e -> e instanceof ServerPlayer player && eligible(player)));
            windup = 0;
        }
        if (!(getTarget() instanceof ServerPlayer player)) {
            jumpsLeft = 0;
            // 重新索敌后完整播放收缩动作，避免从暂停的倒计时直接跳走。
            shift = Math.max(9, shift);
            return;
        }
        if (shot > 0) shot--;
        tickShift(server, player);
        if (summon > 0) summon--;
        if (invasion > 0) invasion--;
        if (windup > 0) {
            if (--windup == 0) {
                if (calling) summonGuard(server, player);
                else CressonMissile.launch(server, this, player);
            }
            return;
        }
        if (invasion == 0) {
            invasion = ZenithInvaders.summonWave(server, player, this) ? 1200 : 20;
        }
        // 让发射帧避开本体消失的三帧，连跳期间仍可攻击。
        if ((summon == 0 || shot == 0) && (shift < WINDUP - 1 || shift > WINDUP + 1)) {
            calling = summon == 0;
            if (calling) summon = 600;
            else shot = enraged() ? 40 : 80;
            windup = WINDUP;
            entityData.set(FLASH, server.getGameTime());
            playSound(SoundEvents.BEACON_POWER_SELECT, 0.8F, calling ? 0.65F : 1.4F);
        }
    }

    private void tickShift(ServerLevel server, ServerPlayer player) {
        // 在落点切换前 8 tick 开始收缩。二阶段每轮三跳，轮次间隔从第一跳计算。
        if (--shift == 8) entityData.set(SHIFT_START, server.getGameTime());
        if (shift > 0) return;
        if (!relocate(server, player)) {
            shift = 20;
            return;
        }
        if (!enraged()) {
            shift = 320;
            return;
        }
        if (jumpsLeft == 0) jumpsLeft = 3;
        jumpsLeft--;
        shift = jumpsLeft > 0 ? SHIFT_INTERVAL : 120 - 2 * SHIFT_INTERVAL;
    }

    private boolean eligible(ServerPlayer player) {
        return player.level() == level() && player.isAlive() && !player.isCreative() && !player.isSpectator() &&
                distanceToSqr(player) <= 80 * 80 && canAttack(player);
    }

    private void particles(ServerLevel level) {
        var center = getBoundingBox().getCenter();
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z, 100, 1.6, 1.6, 1.6, 0.08);
    }

    private boolean relocate(ServerLevel level, ServerPlayer player) {
        // 只选择已加载且可容纳本体的高处，允许隔墙索敌，不在实体内部落脚。
        for (int i = 0; i < 24; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = 14 + random.nextDouble() * 10;
            var goal = player.position().add(Math.cos(angle) * distance, 6 + random.nextInt(7),
                    Math.sin(angle) * distance);
            var box = getBoundingBox().move(goal.subtract(position()));
            var min = BlockPos.containing(box.minX, box.minY, box.minZ);
            var max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
            if (distanceToSqr(goal) < 64 || level.isOutsideBuildHeight(min) || level.isOutsideBuildHeight(max) ||
                    !level.getWorldBorder().isWithinBounds(min) || !level.getWorldBorder().isWithinBounds(max) ||
                    !level.hasChunksAt(min, max) || !level.noCollision(box))
                continue;
            particles(level);
            Kingdom.leave(level, blockPosition(), Kingdom.RADIUS);
            teleportTo(goal.x, goal.y, goal.z);
            particles(level);
            Kingdom.pulse(level, blockPosition(), Kingdom.RADIUS, Long.MAX_VALUE, true);
            kingdomTicks = 1;
            playSound(SoundEvents.ENDERMAN_TELEPORT, 1, 0.55F);
            return true;
        }
        return false;
    }

    public int remainingGuards() {
        return Math.max(0, 8 - level().getEntitiesOfClass(Collapse.class, getBoundingBox().inflate(96),
                Collapse::isAlive).size());
    }

    private void summonGuard(ServerLevel level, ServerPlayer player) {
        int count = Math.min(remainingGuards(), 2 + random.nextInt(3));
        for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2 / count;
            Vec3 p = position().add(4 * Math.cos(angle), random.nextDouble() * 2, 4 * Math.sin(angle));
            if (!level.hasChunkAt(BlockPos.containing(p))) continue;
            var guard = CMEntities.COLLAPSE.get().create(level);
            if (guard == null) continue;
            guard.setPos(p);
            guard.setTarget(player);
            level.addFreshEntity(guard);
        }
        for (var zombie : level.getEntitiesOfClass(Zombie.class, getBoundingBox().inflate(16),
                z -> z.getType() == EntityType.ZOMBIE && z.isAlive() && !ShroudEntityEvents.isShroud(z))) {
            var converted = zombie.convertTo(CMEntities.COLLAPSER.get(), true);
            if (converted != null) converted.setTarget(player);
        }
        particles(level);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Enraged", enraged());
        tag.putInt("JumpsLeft", jumpsLeft);
        tag.putIntArray("Timers", new int[] { shot, shift, summon, invasion, peacefulTicks });
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ENRAGED, tag.getBoolean("Enraged") || getHealth() <= getMaxHealth() / 2);
        jumpsLeft = tag.getInt("JumpsLeft");
        int[] timers = tag.getIntArray("Timers");
        if (timers.length == 5) {
            shot = timers[0];
            shift = Math.max(9, timers[1]);
            summon = timers[2];
            invasion = timers[3];
            peacefulTicks = timers[4];
        }
    }
}
