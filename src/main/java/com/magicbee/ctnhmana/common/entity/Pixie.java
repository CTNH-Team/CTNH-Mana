package com.magicbee.ctnhmana.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.level.Level;

import com.magicbee.ctnhmana.common.blockentity.PixieHomeBlockEntity;
import com.magicbee.ctnhmana.common.event.DestructionSeason;
import org.joml.Vector3f;

/** 拾取、送回物品、音符盒记忆和跳舞均沿用悦灵的行为。 */
public class Pixie extends Allay {

    private static final DustParticleOptions PINK = new DustParticleOptions(new Vector3f(1F, 0.36F, 0.69F), 0.48F);
    private BlockPos home;
    private String homeDimension;
    private long nextRest;
    private int returning;

    public Pixie(EntityType<? extends Pixie> type, Level level) {
        super(type, level);
    }

    public void bindHome(ServerLevel level, BlockPos pos) {
        home = pos.immutable();
        homeDimension = level.dimension().location().toString();
        nextRest = level.getGameTime() + 1200 + random.nextInt(1200);
    }

    public void leaveHome() {
        home = null;
        returning = 0;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (home == null || tickCount % 10 != 0 || !(level() instanceof ServerLevel server) ||
                !server.dimension().location().toString().equals(homeDimension)) return;
        if (server.hasChunkAt(home) &&
                (!(server.getBlockEntity(home) instanceof PixieHomeBlockEntity nest) || !nest.owns(this))) {
            leaveHome();
            return;
        }
        boolean shelter = DestructionSeason.isActive(server);
        // 平时不打断玩家交给悦灵的运输任务。没有任务时，在树屋附近活动、定期回家休息。
        if (isLeashed() || isPassenger() || isVehicle() || (!shelter && !getMainHandItem().isEmpty())) {
            returning = 0;
            return;
        }
        boolean rest = shelter || server.getGameTime() >= nextRest;
        if (!rest && home.closerToCenterThan(position(), 12)) {
            returning = 0;
            return;
        }
        if (rest && home.closerToCenterThan(position(), 2) && server.hasChunkAt(home) &&
                server.getBlockEntity(home) instanceof PixieHomeBlockEntity nest) {
            nest.enter(this);
            return;
        }
        var target = home.below();
        getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(target, 1.2F, 1));
        if (returning++ % 4 == 0) getNavigation().moveTo(target.getX() + 0.5, target.getY() + 0.2,
                target.getZ() + 0.5, 1.2);
        // 树冠挡住飞行路径时，毁灭季允许直接避入已加载的家，不强制加载远处区块。
        if (shelter && returning >= 20 && server.hasChunkAt(home) &&
                server.getBlockEntity(home) instanceof PixieHomeBlockEntity nest) nest.enter(this);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home == null) return;
        tag.put("PixieHome", NbtUtils.writeBlockPos(home));
        tag.putString("HomeDimension", homeDimension);
        tag.putLong("NextRest", nextRest);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = tag.contains("PixieHome") ? NbtUtils.readBlockPos(tag.getCompound("PixieHome")) : null;
        homeDimension = tag.getString("HomeDimension");
        nextRest = tag.getLong("NextRest");
    }

    @Override
    public void tick() {
        super.tick();
        // 粒子仅在客户端生成，避免为每一个光点发送网络包。
        if (level().isClientSide && isAlive() && !isInvisible() && random.nextInt(isDancing() ? 2 : 4) == 0) {
            level().addParticle(PINK, getRandomX(1.4), getRandomY(), getRandomZ(1.4), 0, 0.018, 0);
        }
    }
}
