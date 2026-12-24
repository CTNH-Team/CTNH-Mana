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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.event.ShroudEntityEvents;
import com.magicbee.ctnhmana.registry.CMDamageTypes;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** 平时沿用僵尸寻路与近战。突刺从锁定起只沿一条水平直线移动。 */
public class Collapser extends Zombie {

    public static final int WINDUP = 5;
    public static final int RECOVERY = 10;
    public static final double SPEED = 3;
    private static final int COOLDOWN = 200;
    private static final int MAX_DISTANCE = 24;
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(Collapser.class,
            EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(Collapser.class,
            EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(Collapser.class,
            EntityDataSerializers.FLOAT);

    private final Set<UUID> struck = new HashSet<>();
    private Vec3 origin;
    private Vec3 direction;
    private Vec3 lastSafe;
    private double travelled;
    private long readyAt;
    private long retaliationAt;
    private boolean usedLastStand;
    private boolean retaliating;
    private UUID attacker;

    public record Echo(Vec3 position, int tick, float yaw) {}

    private final ArrayDeque<Echo> echoes = new ArrayDeque<>();
    private Vec3 trailPoint;

    public Iterable<Echo> echoes() {
        return echoes;
    }

    public Collapser(EntityType<? extends Collapser> type, Level level) {
        super(type, level);
        // 同一批入侵的坍缩者错开首轮突刺，读档时沿用已保存的就绪时间。
        if (!level.isClientSide) readyAt = level.getGameTime() + (1 + random.nextInt(10)) * 20L;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 63)
                .add(Attributes.ARMOR, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.46)
                .add(Attributes.ATTACK_DAMAGE, 6);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(START, -1L);
        entityData.define(YAW, 0F);
        entityData.define(LENGTH, 0F);
    }

    @Override
    protected boolean convertsInWater() {
        return false;
    }

    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public void setBaby(boolean baby) {
        super.setBaby(false);
    }

    public float dashAge(float partialTick) {
        long start = entityData.get(START);
        return start < 0 ? -1 : Math.max(0, level().getGameTime() - start) + partialTick;
    }

    public float dashYaw() {
        return entityData.get(YAW);
    }

    public float dashLength() {
        return entityData.get(LENGTH);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        super.lerpTo(x, y, z, yaw, pitch, actionActive() ? 1 : steps, teleport);
    }

    private boolean actionActive() {
        return entityData.get(START) >= 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        while (!echoes.isEmpty() && tickCount - echoes.peekFirst().tick() >= 6) echoes.removeFirst();
        if (!actionActive() || dashAge(0) >= WINDUP + Math.ceil(dashLength() / SPEED) + 1) {
            trailPoint = null;
            return;
        }
        // 按实际位置每两格采一个残影，避免服务端刷新率变化影响疏密。
        if (trailPoint == null || trailPoint.distanceToSqr(position()) > MAX_DISTANCE * MAX_DISTANCE) {
            trailPoint = position();
        }
        Vec3 delta = position().subtract(trailPoint);
        Vec3 stride = delta.normalize().scale(2);
        int count = (int) (delta.length() / 2);
        for (int i = 0; i < count; i++) {
            echoes.addLast(new Echo(trailPoint, tickCount, dashYaw()));
            trailPoint = trailPoint.add(stride);
        }
    }

    /** 在护甲和吸收生命值之后检查最终扣血量，致死一击同样能触发。 */
    public float limitDamage(DamageSource source, float amount) {
        if (amount <= 0 || level().isClientSide || !isAlive() || isNoAi() ||
                source.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
            return amount;
        long now = level().getGameTime();
        float floor = getMaxHealth() * 0.25F;
        if (!usedLastStand && getHealth() >= floor && getHealth() - amount < floor) {
            usedLastStand = true;
            retaliationAt = now + 20;
            if (source.getEntity() instanceof Player player && canAttack(player)) {
                attacker = player.getUUID();
                setTarget(player);
            }
            playSound(SoundEvents.ENDERMAN_SCREAM, 0.7F, 1.6F);
        }
        return now < retaliationAt ? Math.min(amount, Math.max(0, getHealth() - floor)) : amount;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        long now = level().getGameTime();
        if (retaliationAt > 0 && !retaliating && now >= retaliationAt - WINDUP) {
            // 残血反击跳过普通起手限制，最后五刻仍有预警。找不到玩家时沿朝向突刺。
            if (origin != null) finish();
            Player player = attacker == null ? null : level().getPlayerByUUID(attacker);
            if (!hostilePlayer(player)) {
                player = level().getNearestPlayer(getX(), getY(), getZ(), -1, this::hostilePlayer);
            }
            Vec3 delta = player == null ? Vec3.ZERO : player.position().subtract(position()).multiply(1, 0, 1);
            if (begin(delta, true)) {
                retaliating = true;
                entityData.set(START, retaliationAt - WINDUP);
            }
        } else if (origin == null && retaliationAt == 0 && now >= readyAt) {
            LivingEntity target = getTarget();
            if (target != null && eligible(target) &&
                    !begin(target.position().subtract(position()).multiply(1, 0, 1), false)) {
                readyAt = now + 10;
            }
        }
        if (retaliationAt > 0 && now >= retaliationAt) retaliationAt = 0;
        if (origin == null) return;
        getNavigation().stop();
        if (travelled < dashLength()) setDeltaMovement(Vec3.ZERO);
        setYRot(dashYaw());
        setYHeadRot(dashYaw());
        setYBodyRot(dashYaw());
        float age = dashAge(0);
        if (age >= WINDUP && travelled < dashLength()) advance();
        if (age >= WINDUP + Math.ceil(dashLength() / SPEED) - 1 + RECOVERY) finish();
    }

    private boolean hostilePlayer(Entity entity) {
        return entity instanceof Player player && player.isAlive() && !player.isSpectator() && !player.isCreative() &&
                player.level() == level() && canAttack(player);
    }

    private boolean eligible(Entity entity) {
        if (!hostilePlayer(entity) || Math.abs(entity.getY() - getY()) > 2) return false;
        double distance = position().subtract(entity.position()).horizontalDistance();
        return distance > 3 && distance < MAX_DISTANCE;
    }

    private boolean begin(Vec3 delta, boolean forced) {
        double distance = delta.length();
        Vec3 axis = distance < 1.0E-4 ? Vec3.directionFromRotation(0, getYRot()) : delta.normalize();
        // 普通突刺必须越过目标。残血反击允许目标在射程外，优先保留指向攻击者的方向。
        double preferred = Math.min(MAX_DISTANCE, Math.max(12, distance + 4));
        if (lockPath(axis, preferred, forced ? 0 : distance)) return true;
        if (!forced) return false;
        // 仅在正前方完全封死时，按与原方向的夹角从小到大尝试其他安全落点。
        for (int i = 1; i <= 4; i++) {
            float angle = (float) (i * Math.PI / 4);
            if (lockPath(axis.yRot(angle), preferred, 0)) return true;
            if (i < 4 && lockPath(axis.yRot(-angle), preferred, 0)) return true;
        }
        return false;
    }

    private boolean lockPath(Vec3 axis, double preferred, double minimum) {
        for (int i = 0; i <= 48; i++) {
            double length = preferred + (i % 2 == 0 ? -1 : 1) * ((i + 1) / 2) * 0.5;
            if (length < 12 || length > MAX_DISTANCE || length <= minimum ||
                    !fits(position().add(axis.scale(length))))
                continue;
            origin = lastSafe = position();
            direction = axis;
            travelled = 0;
            struck.clear();
            entityData.set(YAW, (float) Math.toDegrees(Math.atan2(-axis.x, axis.z)));
            entityData.set(LENGTH, (float) length);
            entityData.set(START, level().getGameTime());
            readyAt = level().getGameTime() + COOLDOWN;
            playSound(SoundEvents.BEACON_ACTIVATE, 0.65F, 1.85F);
            return true;
        }
        return false;
    }

    private boolean fits(Vec3 point) {
        AABB box = getBoundingBox().move(point.subtract(position()));
        return box.minY >= level().getMinBuildHeight() && box.maxY <= level().getMaxBuildHeight() &&
                level().hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ),
                        BlockPos.containing(box.maxX, box.maxY, box.maxZ)) &&
                level().getWorldBorder().isWithinBounds(BlockPos.containing(box.minX, box.minY, box.minZ)) &&
                level().getWorldBorder().isWithinBounds(BlockPos.containing(box.maxX, box.maxY, box.maxZ)) &&
                level().noCollision(this, box);
    }

    private void advance() {
        Vec3 end = origin.add(direction.scale(dashLength()));
        double next = Math.min(dashLength(), travelled + SPEED);
        Vec3 point = origin.add(direction.scale(next));
        // 蓄力及飞行中地形可能变化。遇到堵塞回到最近一次可容纳全身的位置。
        if (!fits(end) || !level().hasChunkAt(BlockPos.containing(point))) {
            finish();
            return;
        }
        if (travelled == 0) playSound(SoundEvents.ENDERMAN_TELEPORT, 0.8F, 1.6F);
        Vec3 from = position();
        Vec3 movement = point.subtract(from);
        AABB swept = getBoundingBox().expandTowards(movement).inflate(0.01);
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, swept)) {
            if (victim == this || victim.isAlliedTo(this) || ShroudEntityEvents.isShroud(victim) ||
                    !canAttack(victim) || struck.contains(victim.getUUID()))
                continue;
            // 用目标碰撞箱扩展自身半宽，再对脚点轨迹求交，排除对角线包围盒的两个空角。
            double half = getBbWidth() / 2;
            AABB box = victim.getBoundingBox().inflate(half, 0, half).expandTowards(0, -getBbHeight(), 0);
            Vec3 contact = box.contains(from) ? from : box.clip(from, point).orElse(null);
            if (contact == null) continue;
            struck.add(victim.getUUID());
            double distance = origin.distanceTo(contact);
            float damage = (float) (10 + Math.min(10, distance * 0.5));
            if (victim.hurt(CMDamageTypes.shroud(level(), this, this), damage)) {
                victim.knockback(0.5 + Math.min(2.5, distance * 0.125), -direction.x, -direction.z);
            }
        }
        // 直接设置脚点，穿过方块时也不改高度。恢复阶段重新交给原版重力。
        setPos(point);
        fallDistance = 0;
        travelled = next;
        if (fits(point)) lastSafe = point;
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY(0.7), getZ(), 5, 0.18, 0.4, 0.18, 0.04);
        }
    }

    private void finish() {
        if (!fits(position())) {
            if (fits(lastSafe)) setPos(lastSafe);
            else if (fits(origin)) setPos(origin);
        }
        origin = null;
        retaliating = false;
        struck.clear();
        entityData.set(START, -1L);
    }

    @Override
    public void travel(Vec3 input) {
        if (origin == null) super.travel(input);
        else if (travelled >= dashLength()) super.travel(Vec3.ZERO);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return origin == null && super.doHurtTarget(target);
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (origin == null || travelled >= dashLength()) super.knockback(strength, x, z);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("DashReady", readyAt);
        tag.putBoolean("LastStandUsed", usedLastStand);
        tag.putLong("RetaliationAt", retaliationAt);
        if (attacker != null && retaliationAt > 0) tag.putUUID("DashAttacker", attacker);
        if (origin != null && travelled < dashLength()) {
            tag.putDouble("DashSafeX", lastSafe.x);
            tag.putDouble("DashSafeY", lastSafe.y);
            tag.putDouble("DashSafeZ", lastSafe.z);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("DashReady")) readyAt = tag.getLong("DashReady");
        usedLastStand = tag.getBoolean("LastStandUsed");
        retaliationAt = tag.getLong("RetaliationAt");
        attacker = tag.hasUUID("DashAttacker") ? tag.getUUID("DashAttacker") : null;
        if (tag.contains("DashSafeX")) {
            setPos(tag.getDouble("DashSafeX"), tag.getDouble("DashSafeY"), tag.getDouble("DashSafeZ"));
        }
    }
}
