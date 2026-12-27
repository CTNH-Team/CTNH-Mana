package com.magicbee.ctnhmana.common.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import com.magicbee.ctnhmana.common.blockentity.PixieHomeBlockEntity;
import com.magicbee.ctnhmana.common.blocks.IridescentClusterBlock;
import com.magicbee.ctnhmana.common.event.DestructionSeason;
import com.magicbee.ctnhmana.registry.CMBlocks;
import org.joml.Vector3f;

/** 拾取、送回物品、音符盒记忆和跳舞均沿用悦灵的行为。 */
public class Pixie extends Allay {

    private static final DustParticleOptions PINK = new DustParticleOptions(new Vector3f(1F, 0.36F, 0.69F), 0.48F);
    private BlockPos home;
    private String homeDimension;
    private long nextRest;
    private int returning;
    private BlockPos crystalTarget;
    private long nextSearch;
    private boolean carryingCrystal;

    public Pixie(EntityType<? extends Pixie> type, Level level) {
        super(type, level);
    }

    public void bindHome(ServerLevel level, BlockPos pos) {
        home = pos.immutable();
        homeDimension = level.dimension().location().toString();
        nextRest = level.getGameTime() + 1200 + random.nextInt(1200);
    }

    public void leaveHome() {
        crystalTarget = null;
        if (carryingCrystal) spawnAtLocation(CMBlocks.IRIDESCENT_CLUSTER.get());
        carryingCrystal = false;
        home = null;
        returning = 0;
    }

    // 到家时才交付，途中仓满则将晶簇放在家门口。强制避难入屋也走同一条路径。
    public void deliverCrystal(PixieHomeBlockEntity nest) {
        if (!carryingCrystal || !nest.owns(this)) return;
        if (!nest.storeCrystal()) {
            var pos = nest.getBlockPos();
            net.minecraft.world.level.block.Block.popResource(level(), pos.above(),
                    CMBlocks.IRIDESCENT_CLUSTER.asStack());
        }
        carryingCrystal = false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (home == null || tickCount % 10 != 0 || !(level() instanceof ServerLevel server) ||
                !server.dimension().location().toString().equals(homeDimension))
            return;
        boolean loaded = server.hasChunkAt(home);
        var nest = loaded && server.getBlockEntity(home) instanceof PixieHomeBlockEntity house ?
                house : null;
        if (loaded && (nest == null || !nest.owns(this))) {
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
        if (nest != null && nest.isDesertHome()) {
            if (carryingCrystal && home.closerToCenterThan(position(), 2.5)) deliverCrystal(nest);
            if (!rest && !carryingCrystal && harvest(server, nest)) return;
        }
        if (!rest && !carryingCrystal && home.closerToCenterThan(position(), 12)) {
            returning = 0;
            return;
        }
        if (rest && home.closerToCenterThan(position(), 2) && nest != null) {
            nest.enter(this);
            return;
        }
        var target = nest != null && nest.isDesertHome() ? home.above() : home.below();
        getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(target, 1.2F, 1));
        if (returning++ % 4 == 0) getNavigation().moveTo(target.getX() + 0.5, target.getY() + 0.2,
                target.getZ() + 0.5, 1.2);
        // 树冠挡住飞行路径时，毁灭季允许直接避入已加载的家，不强制加载远处区块。
        if (shelter && returning >= 20 && nest != null) nest.enter(this);
    }

    // 间隔 20～40 秒只查屋旁地表，飞到晶簇旁再复查成熟度，返回家中后才计入库存。
    private boolean harvest(ServerLevel level, PixieHomeBlockEntity nest) {
        if (!nest.hasSpace()) return false;
        long now = level.getGameTime();
        if (now >= nextSearch) {
            nextSearch = now + 400 + random.nextInt(401);
            crystalTarget = null;
            for (var p : BlockPos.spiralAround(home, 9, Direction.EAST, Direction.SOUTH)) {
                if (!level.hasChunkAt(p)) continue;
                var surface = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, p).below();
                if (mature(level, surface)) {
                    crystalTarget = surface;
                    break;
                }
            }
        }
        if (crystalTarget == null || !level.hasChunkAt(crystalTarget) || !mature(level, crystalTarget)) return false;
        if (crystalTarget.closerToCenterThan(position(), 1.8)) {
            carryingCrystal = level.setBlockAndUpdate(crystalTarget,
                    CMBlocks.IRIDESCENT_CLUSTER.get().defaultBlockState());
            crystalTarget = null;
            return false;
        }
        var target = crystalTarget.above();
        getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(target, 1.1F, 1));
        getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.1);
        return true;
    }

    private static boolean mature(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.is(CMBlocks.IRIDESCENT_CLUSTER.get()) && state.getValue(IridescentClusterBlock.AGE) == 2;
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (carryingCrystal) spawnAtLocation(CMBlocks.IRIDESCENT_CLUSTER.get());
        carryingCrystal = false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home == null) return;
        tag.put("PixieHome", NbtUtils.writeBlockPos(home));
        tag.putString("HomeDimension", homeDimension);
        tag.putLong("NextRest", nextRest);
        tag.putBoolean("CarryingCrystal", carryingCrystal);
        tag.putLong("NextCrystalSearch", nextSearch);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = tag.contains("PixieHome") ? NbtUtils.readBlockPos(tag.getCompound("PixieHome")) : null;
        homeDimension = tag.getString("HomeDimension");
        nextRest = tag.getLong("NextRest");
        carryingCrystal = tag.getBoolean("CarryingCrystal");
        nextSearch = tag.getLong("NextCrystalSearch");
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
