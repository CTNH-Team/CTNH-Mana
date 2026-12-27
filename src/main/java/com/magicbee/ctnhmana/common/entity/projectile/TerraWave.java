package com.magicbee.ctnhmana.common.entity.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.registry.CMDamageTypes;
import com.magicbee.ctnhmana.registry.CMEntities;
import org.jetbrains.annotations.Nullable;

public class TerraWave extends Projectile {

    private static final double SPEED = 1.6;
    private static final double RADIUS = 3;
    private static final EntityDataAccessor<Boolean> BURST = SynchedEntityData.defineId(TerraWave.class,
            EntityDataSerializers.BOOLEAN);
    private int burstTicks;
    private float damage;
    @Nullable
    private LivingEntity target;

    public TerraWave(EntityType<? extends TerraWave> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(BURST, false);
    }

    public boolean isBurst() {
        return entityData.get(BURST);
    }

    public int burstTicks() {
        return burstTicks;
    }

    public static void fire(ServerPlayer player, @Nullable LivingEntity direct) {
        var server = player.serverLevel();
        var wave = new TerraWave(CMEntities.TERRA_WAVE.get(), server);
        wave.setOwner(player);
        // 发射时记录面板攻击力，飞行途中切换武器不会改变伤害。
        wave.damage = (float) player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        wave.setPos(player.getEyePosition().add(0, -0.15, 0));
        wave.setDeltaMovement(player.getLookAngle().scale(SPEED));
        if (direct != null && wave.canDamage(direct)) wave.target = direct;
        server.addFreshEntity(wave);
        server.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1, 0.8F);
    }

    private boolean canDamage(LivingEntity entity) {
        if (!(getOwner() instanceof Player owner) || entity == owner || !entity.isAlive() ||
                entity.isSpectator() || owner.isAlliedTo(entity))
            return false;
        if (entity instanceof Player player) return !player.isCreative() && owner.canHarmPlayer(player);
        return !(entity instanceof OwnableEntity pet && pet.getOwner() == owner);
    }

    private void steer(ServerLevel server) {
        if (target != null && (target.level() != server || !canDamage(target))) target = null;
        Vec3 forward = getDeltaMovement().normalize();
        // 挥空只在前方寻找敌对生物，优先锁定最接近准星的可见目标。
        if (target == null && tickCount % 4 == 1) {
            double best = 0.65;
            for (var mob : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(16),
                    e -> e instanceof Enemy && canDamage(e))) {
                Vec3 center = mob.getBoundingBox().getCenter();
                double score = center.subtract(position()).normalize().dot(forward);
                if (score > best && server.clip(new ClipContext(position(), center, ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
                    target = mob;
                    best = score;
                }
            }
        }
        if (target == null) return;
        Vec3 aim = target.getBoundingBox().getCenter().subtract(position());
        double turn = aim.lengthSqr() < 9 ? 1 : 0.32;
        setDeltaMovement(forward.lerp(aim.normalize(), turn).normalize().scale(SPEED));
        hasImpulse = true;
    }

    @Override
    public void tick() {
        super.tick();
        // 命中后实体仅承载爆炸动画，17 帧共 1080 ms，不再追踪或检测碰撞。
        if (isBurst()) {
            if (++burstTicks >= 22 && !level().isClientSide) discard();
            return;
        }
        if (level() instanceof ServerLevel server) {
            if (tickCount > 40 || getOwner() == null ||
                    !server.hasChunkAt(BlockPos.containing(position().add(getDeltaMovement())))) {
                discard();
                return;
            }
            steer(server);
            var hit = ProjectileUtil.getHitResultOnMoveVector(this,
                    e -> e instanceof LivingEntity living && canDamage(living) && canHitEntity(e));
            if (hit.getType() != HitResult.Type.MISS) {
                burst(server, hit.getLocation());
                return;
            }
        } else {
            level().addParticle(ParticleTypes.GLOW, getX(), getY(), getZ(), 0, 0, 0);
        }
        setPos(position().add(getDeltaMovement()));
    }

    private void burst(ServerLevel server, Vec3 point) {
        setPos(point);
        setDeltaMovement(Vec3.ZERO);
        hasImpulse = true;
        entityData.set(BURST, true);
        var type = server.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(CMDamageTypes.TERRA_WAVE);
        var source = new DamageSource(type, this, getOwner());
        // 只结算一次球形范围伤害，不调用会破坏方块的世界爆炸。
        var area = AABB.ofSize(point, RADIUS * 2, RADIUS * 2, RADIUS * 2);
        for (var victim : server.getEntitiesOfClass(LivingEntity.class, area, this::canDamage)) {
            if (victim.getBoundingBox().distanceToSqr(point) <= RADIUS * RADIUS) victim.hurt(source, damage);
        }
        server.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.7F, 1.45F);
    }
}
