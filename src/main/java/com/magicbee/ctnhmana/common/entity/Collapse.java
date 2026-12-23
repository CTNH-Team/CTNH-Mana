package com.magicbee.ctnhmana.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.common.entity.projectile.VoidBullet;
import com.magicbee.ctnhmana.registry.CMEntities;

public class Collapse extends Monster {

    private enum State {
        SEARCH,
        ROAM,
        APPROACH,
        HOVER,
        SHOOT,
        SHIFT
    }

    private static final int SHOT_INTERVAL = 60;
    private static final int SHIFT_INTERVAL = 200;
    private static final int MAX_SHIFT_GROWTH = 6;
    private static final int RANGE = 32;
    private static final int SHOT_RANGE = 24;
    // 只同步动作起点，客户端按世界时间插值。正数表示开火，负数表示偏移，0 表示待机。
    private static final EntityDataAccessor<Long> ACTION = SynchedEntityData.defineId(Collapse.class,
            EntityDataSerializers.LONG);

    private State state = State.SEARCH;
    private Vec3 destination = Vec3.ZERO;
    private Vec3 waypoint;
    private Vec3 aim;
    private int orbitDirection;
    private int step;
    private int shotDelay;
    private int shiftDelay;
    private int shiftGrowth;
    private int stallAt;

    public Collapse(EntityType<? extends Collapse> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 61)
                .add(Attributes.ARMOR, 0)
                .add(Attributes.MOVEMENT_SPEED, 0.46)
                .add(Attributes.FOLLOW_RANGE, RANGE);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, 0L);
    }

    public long action() {
        return entityData.get(ACTION);
    }

    public float actionAge(float partialTick) {
        return action() == 0 ? -1 : Math.max(0, level().getGameTime() + 1 - Math.abs(action())) + partialTick;
    }

    private void enter(State next) {
        state = next;
        step = 0;
        setDeltaMovement(Vec3.ZERO);
        long now = level().getGameTime() + 1;
        entityData.set(ACTION, next == State.SHIFT ? -now : next == State.SHOOT ? now : 0L);
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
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
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        // 原版也可能把短距离偏移编码成相对移动包。仅在技能期间跳过跨越数格的插值。
        if (action() < 0 && distanceToSqr(x, y, z) > 16) {
            steps = 1;
        }
        super.lerpTo(x, y, z, yaw, pitch, steps, teleport);
    }

    @Override
    public void travel(Vec3 input) {
        // 只让服务端推动本体，客户端沿用原版网络插值，不做寻路、重力和地面摩擦。
        if (level().isClientSide || isNoAi() || !isAlive()) return;
        move(MoverType.SELF, getDeltaMovement());
        // 原版 LookControl 在 AI 后复位俯仰角。这里恢复眼睛的朝向，蓄力时不再跟踪目标。
        if (state == State.SHOOT) face(aim);
        else if (getTarget() != null) face(getTarget().getBoundingBox().getCenter());
        else if (state == State.ROAM) face(waypoint == null ? destination : waypoint);
    }

    @Override
    protected void customServerAiStep() {
        if (shotDelay > 0) shotDelay--;
        if (shiftDelay > 0) shiftDelay--;
        step++;
        if (state == State.SHIFT) {
            shift();
            return;
        }

        LivingEntity target = getTarget();
        if (target != null && (!validTarget(target) || distanceToSqr(target) > RANGE * RANGE)) {
            setTarget(null);
            target = null;
        }
        if (target == null && state != State.ROAM) enter(State.SEARCH);
        switch (state) {
            case SEARCH -> search();
            case ROAM, APPROACH -> fly();
            case HOVER -> {
                if (distanceToSqr(target) > SHOT_RANGE * SHOT_RANGE) {
                    enter(State.SEARCH);
                } else if (shotDelay == 0) {
                    aim = target.getBoundingBox().getCenter();
                    orbitDirection = random.nextBoolean() ? 1 : -1;
                    enter(State.SHOOT);
                    orbitAim();
                } else {
                    setDeltaMovement(0, wobble(), 0);
                }
            }
            case SHOOT -> shoot();
            default -> {}
        }
    }

    private boolean validTarget(Entity entity) {
        return entity instanceof Player player && player.level() == level() && player.isAlive() &&
                !player.isCreative() && !player.isSpectator() && canAttack(player);
    }

    private void search() {
        // 直接按距离选玩家，不做视线检测。只有抵达航点或丢失目标才重新索敌。
        Player target = level().getNearestPlayer(getX(), getY(), getZ(), RANGE, this::validTarget);
        setTarget(target);
        double angle = random.nextDouble() * Math.PI * 2;
        if (target == null) {
            destination = offset(position(), angle, 4 + random.nextDouble() * 14, random.nextInt(9) - 4);
            enter(State.ROAM);
        } else {
            destination = offset(target.position(), angle, 4 + random.nextDouble() * 6, 5 + random.nextInt(4));
            enter(State.APPROACH);
        }

        // 每段只掷一次：60% 直飞，25% 绕经侧方折点，15% 短暂停滞后突进。
        int roll = random.nextInt(100);
        waypoint = null;
        stallAt = -1;
        if (roll >= 60 && roll < 85) {
            Vec3 delta = destination.subtract(position());
            Vec3 side = new Vec3(-delta.z, 0, delta.x).normalize();
            waypoint = position().add(delta.scale(0.5)).add(side.scale((random.nextBoolean() ? 1 : -1) *
                    (6 + random.nextDouble() * 6)));
        } else if (roll >= 85) {
            stallAt = 4 + random.nextInt(5);
        }
    }

    private Vec3 offset(Vec3 base, double angle, double radius, double height) {
        return new Vec3(base.x + Math.cos(angle) * radius,
                Mth.clamp(base.y + height, level().getMinBuildHeight(), level().getMaxBuildHeight() - getBbHeight()),
                base.z + Math.sin(angle) * radius);
    }

    private double wobble() {
        return 0.016 * Math.sin((tickCount + getId()) * 0.21) + 0.009 * Math.cos(tickCount * 0.37);
    }

    private void fly() {
        Vec3 to = waypoint != null ? waypoint : destination;
        Vec3 delta = to.subtract(position());
        if (delta.lengthSqr() < 0.09 || step > 200) {
            setDeltaMovement(Vec3.ZERO);
            if (waypoint != null && step <= 200) waypoint = null;
            else enter(state == State.ROAM ? State.SEARCH : State.HOVER);
            return;
        }
        double speed = getAttributeValue(Attributes.MOVEMENT_SPEED);
        if (stallAt > 0) {
            if (step <= stallAt) {
                setDeltaMovement(Vec3.ZERO);
                return;
            }
            if (step <= stallAt + 5) speed *= 2.5;
        }
        Vec3 velocity = delta.normalize().scale(Math.min(speed, delta.length()));
        setDeltaMovement(velocity.add(0, wobble(), 0));
    }

    private void face(Vec3 point) {
        Vec3 d = point.subtract(getBoundingBox().getCenter());
        setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        setYHeadRot(getYRot());
        setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
    }

    /** 一轮攻击只选一次绕行方向。按弧长换算转角，保证远近不同的射点都能保持飞行速度。 */
    private void orbitAim() {
        Vec3 radial = new Vec3(getX() - aim.x, 0, getZ() - aim.z);
        double radius = radial.length();
        double speed = getAttributeValue(Attributes.MOVEMENT_SPEED);
        // 射点恰好在正下方时先向侧面飞出，避免围绕极小半径打转。
        if (radius < 1) {
            Vec3 outward = radius < 1.0E-4 ? new Vec3(orbitDirection, 0, 0) : radial.normalize();
            setDeltaMovement(outward.scale(speed).add(0, wobble(), 0));
            return;
        }
        float angle = (float) (orbitDirection * speed / radius);
        setDeltaMovement(radial.yRot(angle).subtract(radial).add(0, wobble(), 0));
    }

    private void shoot() {
        if (step >= 14) {
            enter(State.SEARCH);
            return;
        }
        orbitAim();
        if (step == 9) {
            VoidBullet bullet = CMEntities.VOID_BULLET.get().create(level());
            if (bullet != null) {
                bullet.launch(this, aim, getTarget());
                level().addFreshEntity(bullet);
                playSound(SoundEvents.SHULKER_SHOOT, 0.8F, 1.45F);
                // 下一轮蓄力占 9 刻，两次实际发射至少间隔 60 刻。
                shotDelay = SHOT_INTERVAL - 9;
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (state == State.SHIFT && step >= 7 && step <= 9 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        float before = getHealth() + getAbsorptionAmount();
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide && isAlive() && !isNoAi() && shiftDelay == 0 &&
                getHealth() + getAbsorptionAmount() < before) {
            shiftDelay = SHIFT_INTERVAL;
            setTarget(null);
            waypoint = null;
            aim = null;
            enter(State.SHIFT);
        }
        return hit;
    }

    private void shift() {
        setDeltaMovement(Vec3.ZERO);
        if (step == 8 && level() instanceof ServerLevel server) {
            // 首次为 6～12 格。每次成功后内外半径分别增加 1、2 格，最终为 12～24 格。
            double inner = 6 + shiftGrowth;
            double outer = 12 + 2 * shiftGrowth;
            // 在水平圆环内按面积均匀采样，不参考攻击者位置和视线，不加载新区块。
            for (int i = 0; i < 16; i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double radius = Math.sqrt(Mth.lerp(random.nextDouble(), inner * inner, outer * outer));
                Vec3 pos = position().add(radius * Math.cos(angle), 0, radius * Math.sin(angle));
                if (!server.hasChunkAt(BlockPos.containing(pos)) ||
                        !server.getWorldBorder().isWithinBounds(BlockPos.containing(pos)))
                    continue;
                particles(server);
                teleportTo(pos.x, pos.y, pos.z);
                shiftGrowth = Math.min(MAX_SHIFT_GROWTH, shiftGrowth + 1);
                particles(server);
                playSound(SoundEvents.ENDERMAN_TELEPORT, 0.7F, 1.4F);
                break;
            }
        }
        if (step >= 16) {
            shotDelay = 20 + random.nextInt(41);
            enter(State.SEARCH);
        }
    }

    private void particles(ServerLevel server) {
        server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(0.5), getZ(), 24, 0.45, 0.3, 0.45, 0.15);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ShiftDelay", shiftDelay);
        tag.putInt("ShiftGrowth", shiftGrowth);
        tag.putInt("ShotDelay", shotDelay);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        shiftDelay = tag.getInt("ShiftDelay");
        shiftGrowth = Mth.clamp(tag.getInt("ShiftGrowth"), 0, MAX_SHIFT_GROWTH);
        shotDelay = tag.getInt("ShotDelay");
    }
}
