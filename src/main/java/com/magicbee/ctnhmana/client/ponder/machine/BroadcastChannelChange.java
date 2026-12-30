package com.magicbee.ctnhmana.client.ponder.machine;

import com.gregtechceu.gtceu.api.machine.MetaMachine;

import net.minecraft.core.BlockPos;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.parts.RedstoneSignalBroadcastHatch;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.machine.MachineEdit;

public final class BroadcastChannelChange implements MachineEdit {

    private final int channel;
    private int previous;
    private boolean applied;

    public BroadcastChannelChange(int channel) {
        this.channel = channel;
    }

    @Override
    public void apply(MetaMachine machine, BlockPos machinePos) {
        if (!(machine instanceof RedstoneSignalBroadcastHatch hatch)) {
            CTNHMana.LOGGER.error("No redstone broadcast hatch at {} in the Ponder scene", machinePos);
            return;
        }
        previous = hatch.channel;
        hatch.channel = channel;
        applied = true;
    }

    @Override
    public void revert(MetaMachine machine, BlockPos machinePos) {
        if (applied && machine instanceof RedstoneSignalBroadcastHatch hatch) {
            hatch.channel = previous;
        }
        applied = false;
    }
}
