package com.magicbee.ctnhmana.common.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

import com.magicbee.ctnhmana.common.world.WorldTreeCollapse;
import com.magicbee.ctnhmana.registry.CMBlocks;

/** 与末影水晶一样，树心可以被直接攻击，不参与生物的自然消失或和平模式清理。 */
public final class WorldTreeHeart extends Entity {

    public WorldTreeHeart(EntityType<? extends WorldTreeHeart> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    public boolean isPickable() {
        return isAlive();
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (amount <= 0 || isInvulnerableTo(source)) return false;
        if (!level().isClientSide) kill();
        return true;
    }

    @Override
    public void kill() {
        if (isRemoved() || !(level() instanceof ServerLevel level)) return;
        super.kill();
        spawnAtLocation(CMBlocks.WORLD_TREE_HEART.get());
        level.playSound(null, blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 3, 0.5F);
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.8, getZ(), 90, 0.5, 0.5, 0.5, 0.35);
        WorldTreeCollapse.shatter(level, getUUID());
    }

    // 位置、UUID 由 Entity 持久化，树心本身没有额外同步状态。
    @Override
    protected void defineSynchedData() {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
