package com.magicbee.ctnhmana.common.kinetics;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.magicbee.ctnhmana.mixin.create.ArmBlockEntityAccessor;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;

public class VoidArmBlockEntity extends ArmBlockEntity {

    public VoidArmBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected boolean isAreaActuallyLoaded(BlockPos center, int range) {
        // Create 的选点包与存档都以机械臂为原点。反序列化前只等实际选中的区块加载。
        ListTag points = ((ArmBlockEntityAccessor) this).ctnhmana$getInteractionPointTag();
        boolean loaded = true;
        for (int i = points.size() - 1; i >= 0; i--) {
            BlockPos offset = NbtUtils.readBlockPos(points.getCompound(i).getCompound("Pos"));
            if (offset.distSqr(BlockPos.ZERO) > VoidArmBlock.RANGE * VoidArmBlock.RANGE) {
                points.remove(i);
                continue;
            }
            if (!super.isAreaActuallyLoaded(center.offset(offset), 0)) loaded = false;
        }
        return loaded;
    }
}
