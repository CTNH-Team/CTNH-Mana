package com.magicbee.ctnhmana.common.blockentity.flower;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import com.magicbee.ctnhmana.common.multiblock.ElementRitualAltar;
import vazkii.botania.api.block_entity.FunctionalFlowerBlockEntity;
import vazkii.botania.api.block_entity.RadiusDescriptor;

import java.util.ArrayList;

public final class ConcertoRoseBlockEntity extends FunctionalFlowerBlockEntity {

    private static final int RANGE = 5;

    public ConcertoRoseBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tickFlower() {
        super.tickFlower();
        if (!(getLevel() instanceof ServerLevel level) || ticksExisted % 100 != 0) return;
        var center = getEffectivePos();
        var bounds = new AABB(center).inflate(RANGE);
        var altars = new ArrayList<ElementRitualAltar>();
        // 仅查询已加载区块。先结束方块实体遍历，再启动仪式，避免扣料更新干扰遍历。
        for (int x = (center.getX() - RANGE) >> 4; x <= (center.getX() + RANGE) >> 4; x++) {
            for (int z = (center.getZ() - RANGE) >> 4; z <= (center.getZ() + RANGE) >> 4; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values()) {
                    if (entity.isRemoved() || !(entity instanceof IMachineBlockEntity machine)) continue;
                    if (machine.getMetaMachine() instanceof ElementRitualAltar altar &&
                            bounds.contains(entity.getBlockPos().getCenter()))
                        altars.add(altar);
                }
            }
        }
        for (var altar : altars) altar.tryStartFromRose();
    }

    // 玫瑰只触发仪式，能量由仪式台自行结算。保留非零分母供植物魔法的粒子和 HUD 使用。
    @Override
    public void drawManaFromPool() {}

    @Override
    public int getMaxMana() {
        return 1;
    }

    @Override
    public int getColor() {
        return 0xEE4666;
    }

    @Override
    public RadiusDescriptor getRadius() {
        return RadiusDescriptor.Rectangle.square(getEffectivePos(), RANGE);
    }
}
