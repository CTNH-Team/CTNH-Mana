package com.magicbee.ctnhmana.common.entity.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.event.ShroudEntityEvents;
import com.magicbee.ctnhmana.registry.CMDamageTypes;
import org.jetbrains.annotations.Nullable;

public class VoidBullet extends Projectile {

    private static final double SPEED = 1.8;
    private static final double TURN = Math.toRadians(4);
    private static final double TURN_COS = Math.cos(TURN);
    private static final double TURN_SIN = Math.sin(TURN);
    private static final int GUIDANCE_TICKS = 6;
    private static final double FUSE_RADIUS = 0.75;
    private static final double SPLASH_RADIUS = 2;
    @Nullable
    private LivingEntity target;

    public VoidBullet(EntityType<? extends VoidBullet> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {}

    public void launch(LivingEntity shooter, Vec3 aim, @Nullable LivingEntity target) {
        setOwner(shooter);
        this.target = target;
        Vec3 origin = shooter.getBoundingBox().getCenter();
        setPos(origin);
        setDeltaMovement(aim.subtract(origin).normalize().scale(SPEED));
    }

    // 只在前段修正航向。脱离制导后仍保留目标供近炸判定，横移可以避开弹道。
    private void steer() {
        if (target == null) return;
        if (!target.isAlive() || target.isRemoved() || target.level() != level() || target.isSpectator() ||
                target instanceof Player player && player.isCreative()) {
            target = null;
            return;
        }
        if (tickCount > GUIDANCE_TICKS) return;
        Vec3 delta = target.getBoundingBox().getCenter().subtract(position());
        if (delta.lengthSqr() <= 5 * 5) return;
        Vec3 desired = delta.normalize();
        Vec3 forward = getDeltaMovement().normalize();
        double dot = forward.dot(desired);
        if (dot <= 0) return;
        if (dot >= TURN_COS) {
            setDeltaMovement(desired.scale(SPEED));
        } else {
            Vec3 side = desired.subtract(forward.scale(dot)).normalize();
            if (side.lengthSqr() > 0) {
                setDeltaMovement(forward.scale(TURN_COS).add(side.scale(TURN_SIN)).scale(SPEED));
            }
        }
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        // 穿过友军，不让它们截弹，也不对它们结算溅射。
        return !ShroudEntityEvents.isShroud(entity) && super.canHitEntity(entity);
    }

    private void detonate(ServerLevel server, Vec3 point, @Nullable Entity direct) {
        Entity owner = getOwner();
        var source = CMDamageTypes.shroud(server, this, owner);
        int damage = 8 + random.nextInt(5);
        setPos(point);
        if (direct != null) direct.hurt(source, damage);
        // 按命中点到碰撞箱的最短距离判断球形溅射，直击者和射手不再参与。
        double diameter = SPLASH_RADIUS * 2;
        var area = AABB.ofSize(point, diameter, diameter, diameter);
        for (var victim : server.getEntitiesOfClass(LivingEntity.class, area)) {
            if (victim == direct || victim == owner || !canHitEntity(victim)) continue;
            if (victim.getBoundingBox().distanceToSqr(point) <= SPLASH_RADIUS * SPLASH_RADIUS) {
                victim.hurt(source, damage * 0.5F);
            }
        }
        server.sendParticles(ParticleTypes.REVERSE_PORTAL, point.x, point.y, point.z, 20, 0.55, 0.55, 0.55, 0.12);
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) steer();
        Vec3 velocity = getDeltaMovement();
        Vec3 end = position().add(velocity);
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), 0, 0, 0);
        } else if (level() instanceof ServerLevel server) {
            if (tickCount > 40 || !level().hasChunkAt(BlockPos.containing(end))) {
                discard();
                return;
            }
            // 对整段路径做实体相交检测，不做方块射线，避免高速穿过玩家或被墙截断。
            var owner = getOwner();
            var hit = ProjectileUtil.getEntityHitResult(level(), this, position(), end,
                    getBoundingBox().expandTowards(velocity).inflate(1),
                    e -> e instanceof LivingEntity && e != owner && canHitEntity(e));
            if (hit != null) {
                detonate(server, hit.getLocation(), hit.getEntity());
                return;
            }
            // 只有本段已掠过锁定目标时才近炸，避免进入溅射半径就提前引爆，抢掉直击。
            if (target != null && target.getBoundingBox().getCenter().subtract(end).dot(velocity) <= 0) {
                Vec3 delta = target.getBoundingBox().getCenter().subtract(position());
                double t = Math.max(0, delta.dot(velocity) / (SPEED * SPEED));
                Vec3 nearest = position().add(velocity.scale(Math.min(1, t)));
                if (target.getBoundingBox().distanceToSqr(nearest) <= FUSE_RADIUS * FUSE_RADIUS) {
                    detonate(server, nearest, null);
                    return;
                }
            }
        }
        setPos(end);
    }
}
