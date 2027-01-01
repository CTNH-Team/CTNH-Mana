package com.magicbee.ctnhmana.common.blockentity.flower;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import com.magicbee.ctnhmana.common.blockentity.FlowerBoxBlockEntity;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import it.unimi.dsi.fastutil.floats.FloatOpenHashSet;
import vazkii.botania.api.block_entity.GeneratingFlowerBlockEntity;
import vazkii.botania.api.block_entity.RadiusDescriptor;

public final class ClockworkDandelionBlockEntity extends GeneratingFlowerBlockEntity {

    private static final int RADIUS = 3;

    public ClockworkDandelionBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public int getMaxMana() {
        return 10_000;
    }

    @Override
    public int getColor() {
        return 0xFFC45B;
    }

    @Override
    public RadiusDescriptor getRadius() {
        return RadiusDescriptor.Rectangle.square(getBlockPos(), RADIUS);
    }

    @Override
    public boolean isOvergrowthAffected() {
        return false;
    }

    @Override
    public void tickFlower() {
        super.tickFlower();
        if (!(level instanceof ServerLevel server) || ticksExisted % 20 != 0 || getMana() >= getMaxMana()) return;

        BlockPos center = getBlockPos();
        var speeds = new FloatOpenHashSet();
        int neighbors = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -RADIUS, -RADIUS),
                center.offset(RADIUS, RADIUS, RADIUS))) {
            if (pos.equals(center) || !server.hasChunkAt(pos)) continue;
            var block = server.getBlockState(pos).getBlock();
            if (block == CMBlocks.CLOCKWORK_DANDELION.get() ||
                    (block == CMBlocks.FLOWER_BOX.get() &&
                            server.getBlockEntity(pos) instanceof FlowerBoxBlockEntity box &&
                            box.flower().is(CMBlocks.CLOCKWORK_DANDELION.asItem()))) {
                neighbors++;
                continue;
            }
            if (!ICogWheel.isDedicatedCogWheel(block) && !(block instanceof EncasedCogwheelBlock)) continue;
            if (server.getBlockEntity(pos) instanceof KineticBlockEntity cog) {
                float speed = Math.abs(cog.getSpeed());
                if (speed > 0 && Float.isFinite(speed)) speeds.add(speed);
            }
        }

        int length = longestChain(speeds);
        if (length < 2) return;

        // 每秒独立结算，逐朵折半后舍去小数。scalb 不会像整数移位那样在 32 朵时回绕。
        int produced = (int) Math.scalb(20.0 * (length - 1), -neighbors);
        if (produced > 0) {
            addMana(produced);
            sync();
        }
    }

    private static int longestChain(FloatOpenHashSet speeds) {
        int longest = 0;
        for (float start : speeds) {
            // 只从没有前一档的转速开始，重复齿轮与无关转速不影响长度。
            if (speeds.contains(start / 2)) continue;
            int length = 1;
            for (float next = start * 2; speeds.contains(next); next *= 2) length++;
            longest = Math.max(longest, length);
        }
        return longest;
    }
}
