package com.magicbee.ctnhmana.common.entity.projectile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.common.entity.Cresson;
import com.magicbee.ctnhmana.common.entity.Kingdom;
import com.magicbee.ctnhmana.registry.CMDamageTypes;
import com.magicbee.ctnhmana.registry.CMEntities;

public class CressonMissile extends Projectile {

    private static final double TURN = Math.toRadians(2.5);
    private ServerPlayer target;

    public CressonMissile(EntityType<? extends CressonMissile> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    @Override
    protected void defineSynchedData() {}

    public static void launch(ServerLevel level, Cresson owner, ServerPlayer target) {
        var missile = new CressonMissile(CMEntities.CRESSON_MISSILE.get(), level);
        missile.setOwner(owner);
        missile.target = target;
        var center = owner.getBoundingBox().getCenter();
        Vec3 aim = target.getBoundingBox().getCenter().subtract(center).normalize();
        missile.setPos(center.add(aim.scale(owner.getBbWidth() / 2 + 0.15)));
        missile.setDeltaMovement(aim.scale(0.12));
        level.addFreshEntity(missile);
        owner.playSound(SoundEvents.BLAZE_SHOOT, 1, 0.65F);
    }

    private static boolean valid(Player player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    private void steer() {
        Vec3 forward = getDeltaMovement().normalize();
        // 限制每 tick 的转角而非横向速度，越快的导弹转弯半径越大。
        if (target != null && valid(target) && target.level() == level()) {
            Vec3 aim = target.getBoundingBox().getCenter().subtract(position()).normalize();
            double dot = forward.dot(aim);
            if (dot > Math.cos(TURN)) forward = aim;
            else if (dot > -0.95) {
                Vec3 side = aim.subtract(forward.scale(dot)).normalize();
                forward = forward.scale(Math.cos(TURN)).add(side.scale(Math.sin(TURN)));
            }
        }
        setDeltaMovement(forward.scale(Math.min(2.8, 0.12 + 0.00045 * tickCount * tickCount)));
        hasImpulse = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            steer();
            if (tickCount >= 160 || !(getOwner() instanceof Cresson owner) || !owner.isAlive() ||
                    !server.hasChunkAt(BlockPos.containing(position().add(getDeltaMovement())))) {
                discard();
                return;
            }
            var hit = ProjectileUtil.getHitResultOnMoveVector(this, e -> e instanceof Player p && valid(p));
            if (hit.getType() != HitResult.Type.MISS) {
                setPos(hit.getLocation());
                BlockPos center = blockPosition();
                if (hit instanceof EntityHitResult direct) {
                    var victim = direct.getEntity();
                    center = victim.blockPosition();
                    victim.hurt(CMDamageTypes.shroud(server, this, owner), 16);
                } else if (hit instanceof BlockHitResult block) {
                    center = block.getBlockPos().relative(block.getDirection());
                }
                Kingdom.leave(server, center, 1);
                server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(), getZ(), 42, 0.6, 0.45, 0.6, 0.08);
                playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 1, 0.6F);
                discard();
                return;
            }
        } else {
            // 沿实际飞行方向补齐高速阶段的紫色尾迹。
            Vec3 motion = getDeltaMovement();
            int steps = Math.max(1, (int) Math.ceil(motion.length() * 3));
            for (int i = 0; i < steps; i++) {
                Vec3 point = position().add(motion.scale((double) i / steps));
                level().addParticle(ParticleTypes.WITCH, point.x, point.y, point.z, 0, 0, 0);
            }
        }
        setPos(position().add(getDeltaMovement()));
    }
}
