package com.magicbee.ctnhmana.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.magicbee.ctnhmana.common.entity.Pixie;
import com.magicbee.ctnhmana.common.event.DestructionSeason;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.CMEntities;

import java.util.UUID;

public final class PixieHomeBlockEntity extends BlockEntity {

    private boolean newNest;
    private UUID resident;
    private CompoundTag inside;
    private long leaveAfter;
    private int crystals;

    public boolean isDesertHome() {
        return getBlockState().is(CMBlocks.SAND_PIXIE_HOME.get());
    }

    public boolean hasSpace() {
        return isDesertHome() && crystals < 64;
    }

    public boolean storeCrystal() {
        if (!hasSpace()) return false;
        crystals++;
        setChanged();
        return true;
    }

    public ItemStack takeCrystals() {
        if (crystals == 0) return ItemStack.EMPTY;
        var stack = CMBlocks.IRIDESCENT_CLUSTER.asStack(crystals);
        crystals = 0;
        setChanged();
        return stack;
    }

    public PixieHomeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // 只在世界生成时调用。首次出门推迟到服务端区块开始运行，避免生成线程直接创建生物。
    public void seed() {
        newNest = true;
        setChanged();
    }

    public boolean owns(Pixie pixie) {
        return pixie.getUUID().equals(resident);
    }

    public void enter(Pixie pixie) {
        if (!owns(pixie) || inside != null || !pixie.isAlive() || pixie.isPassenger() ||
                pixie.isVehicle() || pixie.isLeashed())
            return;
        if (isDesertHome()) pixie.deliverCrystal(this);
        // 保留 UUID、手持物、背包和悦灵记忆。屋内没有继续运行的实体。
        inside = pixie.saveWithoutId(new CompoundTag());
        leaveAfter = pixie.level().getGameTime() + 160;
        setChanged();
        pixie.discard();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PixieHomeBlockEntity home) {
        if ((!home.newNest && home.inside == null) || (level.getGameTime() + pos.asLong()) % 20 != 0) return;
        if (level instanceof ServerLevel server && level.getGameTime() >= home.leaveAfter &&
                !DestructionSeason.isActive(server))
            home.release(server, false);
    }

    public void evacuate(ServerLevel level) {
        if (inside != null) release(level, true);
        else if (resident != null && level.getEntity(resident) instanceof Pixie pixie) pixie.leaveHome();
    }

    private void release(ServerLevel level, boolean broken) {
        BlockPos exit = worldPosition;
        for (var side : Direction.values()) {
            var next = worldPosition.relative(side);
            if (level.hasChunkAt(next) && level.isEmptyBlock(next)) {
                exit = next;
                break;
            }
        }
        if (!broken && exit.equals(worldPosition)) return;
        Pixie pixie = CMEntities.PIXIE.get().create(level);
        if (pixie == null) return;
        if (inside != null) pixie.load(inside);
        if (broken) pixie.leaveHome();
        else pixie.bindHome(level, worldPosition);
        pixie.moveTo(exit.getX() + 0.5, exit.getY() + 0.15, exit.getZ() + 0.5, 0, 0);
        pixie.setDeltaMovement(0, 0, 0);
        if (!level.addFreshEntity(pixie)) return;
        resident = pixie.getUUID();
        newNest = false;
        inside = null;
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("NewNest", newNest);
        tag.putInt("Crystals", crystals);
        if (resident != null) tag.putUUID("Resident", resident);
        if (inside != null) tag.put("Inside", inside.copy());
        tag.putLong("LeaveAfter", leaveAfter);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        newNest = tag.getBoolean("NewNest");
        crystals = Math.max(0, Math.min(64, tag.getInt("Crystals")));
        resident = tag.hasUUID("Resident") ? tag.getUUID("Resident") : null;
        inside = tag.contains("Inside") ? tag.getCompound("Inside") : null;
        leaveAfter = tag.getLong("LeaveAfter");
    }
}
