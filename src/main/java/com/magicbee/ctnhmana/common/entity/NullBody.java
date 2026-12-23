package com.magicbee.ctnhmana.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.event.NullDisguise;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class NullBody extends Monster {

    private static final EntityDataAccessor<BlockPos> CENTER = SynchedEntityData.defineId(NullBody.class,
            EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Long> END = SynchedEntityData.defineId(NullBody.class,
            EntityDataSerializers.LONG);
    public static final int CAST_TICKS = 100;

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CENTER, BlockPos.ZERO);
        entityData.define(END, 0L);
    }

    public BlockPos center() {
        return entityData.get(CENTER);
    }

    public long castEnd() {
        return entityData.get(END);
    }

    private void beginCast(int remaining) {
        casting = remaining;
        entityData.set(CENTER, target);
        entityData.set(END, level().getGameTime() + remaining);
    }

    private boolean exposed;
    private BlockPos target;
    private int searchDelay;
    private int casting;
    private boolean fleeing;
    private int nextRoute;
    private final HashMap<BlockPos, Integer> unreachable = new HashMap<>();

    public NullBody(EntityType<? extends NullBody> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 80)
                .add(Attributes.ARMOR, 10).add(Attributes.MOVEMENT_SPEED, 0.42)
                .add(Attributes.FOLLOW_RANGE, 32).add(Attributes.ATTACK_DAMAGE, 0);
    }

    public void expose() {
        exposed = true;
        setHealth(getMaxHealth());
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    protected void customServerAiStep() {
        var level = (ServerLevel) level();
        if (!exposed) {
            NullDisguise.transform(this, level);
            return;
        }
        if (casting == 0 && --searchDelay <= 0) {
            searchDelay = 40;
            var previous = target;
            target = select(level);
            if (!fleeing && previous != null && !previous.equals(target)) getNavigation().stop();
        }
        Vec3 aim = target == null ? null : Vec3.atCenterOf(target);
        var player = level.getNearestPlayer(getX(), getY(), getZ(), 24, true);
        if (casting == 0 && aim != null && distanceToSqr(aim) <= 36) {
            if (!fleeing) getNavigation().stop();
            beginCast(CAST_TICKS);
        }
        moveOnGround(player);
        if (aim != null) getLookControl().setLookAt(aim.x, aim.y, aim.z);
        if (casting > 0) {
            Vec3 spark = getEyePosition().lerp(aim, 1 - (casting % 20) / 20.0);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, spark.x, spark.y, spark.z, 4, 0.1, 0.1, 0.1, 0.01);
            if (--casting == 0) {
                entityData.set(END, 0L);
                boolean success = NullInterference.cast(level, target);
                target = null;
                searchDelay = 0;
                if (success) {
                    exposed = false;
                    NullDisguise.transform(this, level);
                }
            }
        }
    }

    // 只为原版地面导航提供目的地。重力、台阶、跳跃与方块碰撞均由原版处理。
    private void moveOnGround(Player player) {
        var navigation = getNavigation();
        boolean escape = player != null && (distanceToSqr(player) < 64 || target == null || casting > 0);
        if (escape != fleeing) {
            navigation.stop();
            fleeing = escape;
            nextRoute = 0;
        }
        if (tickCount < nextRoute || !onGround() && !isInWater()) return;
        if (escape) {
            nextRoute = tickCount + 10;
            Vec3 away = LandRandomPos.getPosAway(this, 12, 4, player.position());
            if (away != null && player.distanceToSqr(away) > distanceToSqr(player)) {
                navigation.moveTo(away.x, away.y, away.z, 1);
            }
        } else if (casting == 0 && target != null && navigation.isDone()) {
            // 机器本身通常是实心方块，只需走到能够施法的附近。暂时跳过无法接近的设备。
            nextRoute = tickCount + 10;
            var path = navigation.createPath(target, 4);
            if (path != null && path.getEndNode() != null &&
                    target.distToCenterSqr(Vec3.atBottomCenterOf(path.getEndNode().asBlockPos())) <= 36 &&
                    navigation.moveTo(path, 1))
                return;
            unreachable.put(target, tickCount + 100);
            target = null;
            searchDelay = 10;
        }
    }

    private BlockPos select(ServerLevel level) {
        unreachable.values().removeIf(expiry -> expiry <= tickCount);
        var candidates = NullInterference.scan(level, blockPosition(), 32);
        if (candidates.isEmpty()) return null;
        var casters = level.getEntitiesOfClass(NullBody.class, getBoundingBox().inflate(80),
                other -> other != this && other.casting > 0);
        var players = level.players().stream().filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator()).toList();
        // 按 8 格立方体分桶，密集工厂内统计到十台邻机即可停止。
        var cells = new HashMap<BlockPos, List<BlockPos>>();
        for (var candidate : candidates) {
            cells.computeIfAbsent(cell(candidate.pos()), key -> new ArrayList<>()).add(candidate.pos());
        }
        double best = Double.NEGATIVE_INFINITY;
        BlockPos choice = null;
        for (var candidate : candidates) {
            var pos = candidate.pos();
            if (unreachable.containsKey(pos)) continue;
            double score = candidate.reward() + density(cells, pos) - 2 * Math.sqrt(pos.distToCenterSqr(position()));
            if (NullInterference.active(level, pos)) score -= 80;
            for (var other : casters) {
                if (other.target.distSqr(pos) <= 64) {
                    score -= 50;
                    break;
                }
            }
            double nearest = Double.POSITIVE_INFINITY;
            for (Player player : players) nearest = Math.min(nearest, pos.distToCenterSqr(player.position()));
            score -= 1000 / Math.max(1, nearest);
            if (score > best) {
                best = score;
                choice = pos;
            }
        }
        return choice;
    }

    private static BlockPos cell(BlockPos pos) {
        return new BlockPos(pos.getX() >> 3, pos.getY() >> 3, pos.getZ() >> 3);
    }

    private static int density(HashMap<BlockPos, List<BlockPos>> cells, BlockPos pos) {
        int score = 0;
        BlockPos center = cell(pos);
        for (var key : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            var neighbors = cells.get(key);
            if (neighbors == null) continue;
            for (var neighbor : neighbors) {
                if (!neighbor.equals(pos) && pos.distSqr(neighbor) <= 64) score += 5;
                if (score >= 50) return 50;
            }
        }
        return score;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Exposed", exposed);
        if (casting > 0) {
            tag.putLong("OverwriteTarget", target.asLong());
            tag.putInt("Casting", casting);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // 旧存档中的飞行本体曾保存 NoGravity。
        setNoGravity(false);
        exposed = tag.getBoolean("Exposed");
        if (tag.contains("OverwriteTarget")) {
            target = BlockPos.of(tag.getLong("OverwriteTarget"));
            beginCast(tag.getInt("Casting"));
        }
    }
}
