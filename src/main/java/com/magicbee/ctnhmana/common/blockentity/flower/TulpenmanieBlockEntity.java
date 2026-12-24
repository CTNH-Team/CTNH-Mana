package com.magicbee.ctnhmana.common.blockentity.flower;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.magicbee.ctnhmana.common.blockentity.FlowerBoxBlockEntity;
import com.magicbee.ctnhmana.registry.CMBlocks;
import org.jetbrains.annotations.Nullable;
import vazkii.botania.api.block_entity.GeneratingFlowerBlockEntity;
import vazkii.botania.api.block_entity.RadiusDescriptor;
import vazkii.botania.common.block.block_entity.mana.ManaPoolBlockEntity;

public class TulpenmanieBlockEntity extends GeneratingFlowerBlockEntity {

    public TulpenmanieBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int burstMana = 670000;
    private int principal;

    @Override
    public void writeToPacketNBT(CompoundTag tag) {
        super.writeToPacketNBT(tag);
        tag.putInt("BurstMana", burstMana);
        tag.putInt("BoxPrincipal", principal);
    }

    @Override
    public void readFromPacketNBT(CompoundTag tag) {
        super.readFromPacketNBT(tag);
        burstMana = tag.getInt("BurstMana");
        principal = tag.getInt("BoxPrincipal");
    }

    /** 花格箱只能提取增殖收益，邻池输入始终留在花内。 */
    public int generatedMana() {
        return Math.max(0, getMana() - principal);
    }

    public int getRange() {
        return 5;
    }

    @Override
    public int getMaxMana() {
        return 999999;
    }

    @Override
    public int getColor() {
        return 0XFFD700;
    }

    @Override
    public void tickFlower() {
        super.tickFlower();
        var box = FlowerBoxBlockEntity.host(this);
        if (burstMana <= 0) {
            if (box != null) {
                box.wither(CMBlocks.Tulpenmanie.asStack());
                return;
            }
            if (this.level.isClientSide()) {

            } else {
                level.removeBlockEntity(this.getBlockPos()); // 从世界中移除旧BlockEntity
                this.setRemoved(); // 终止BlockEntity的所有逻辑
                level.setBlock(this.getBlockPos(), CMBlocks.Tulpenmanie.getDefaultState(), 3);
            }

        }
        if (this.level.isClientSide()) return;

        Direction[] horizontalDirections = {
                Direction.SOUTH,  // 前（南）
                Direction.NORTH,  // 后（北）
                Direction.WEST,   // 左（西）
                Direction.EAST    // 右（东）
        };
        for (Direction dir : horizontalDirections) {
            BlockPos adjacentPos = this.getBlockPos().relative(dir);
            if (!level.isInWorldBounds(adjacentPos)) {
                continue;
            }
            if (level.getBlockEntity(adjacentPos) instanceof ManaPoolBlockEntity me && me.getCurrentMana() >= 100) {
                // 至少为下一次增殖预留空间，否则本金填满花后将永远无法产出收益。
                int space = getMaxMana() - getMana() - getMaxMana() / 1000 * 2;
                int amount = box == null ? 500 : Math.min(500, Math.min(me.getCurrentMana(), space));
                if (amount <= 0) continue;
                me.receiveMana(-amount);
                this.addMana(amount);
                if (box != null) principal += amount;
                this.burstMana -= 50;
            }
        }
        this.addMana(this.getMana() / 1000 * 2);
        this.burstMana -= this.getMana() / 1000;
    }

    @Override
    public @Nullable RadiusDescriptor getRadius() {
        return RadiusDescriptor.Rectangle.square(getEffectivePos(), getRange());
    }
}
