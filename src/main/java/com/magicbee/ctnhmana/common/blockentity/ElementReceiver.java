package com.magicbee.ctnhmana.common.blockentity;

import com.gregtechceu.gtceu.api.machine.MetaMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import com.magicbee.ctnhmana.common.item.rune.RuneElementType;
import org.jetbrains.annotations.Nullable;

/** 中继节点和 GT 中介仓共享收能协议。调用者只扣除实际被接收的数量。 */
public interface ElementReceiver {

    int receive(RuneElementType type, int amount);

    @Nullable
    static ElementReceiver at(Level level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) return null;
        if (level.getBlockEntity(pos) instanceof ElementReceiver receiver) return receiver;
        return MetaMachine.getMachine(level, pos) instanceof ElementReceiver receiver ? receiver : null;
    }
}
