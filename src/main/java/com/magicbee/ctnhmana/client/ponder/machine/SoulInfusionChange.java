package com.magicbee.ctnhmana.client.ponder.machine;

import com.gregtechceu.gtceu.api.machine.MetaMachine;

import net.minecraft.core.BlockPos;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.multiblock.EternalWosMachine;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.machine.MachineEdit;

public final class SoulInfusionChange implements MachineEdit {

    private boolean previous;

    @Override
    public void apply(MetaMachine machine, BlockPos machinePos) {
        if (machine instanceof EternalWosMachine well) {
            previous = well.soul_infusion_mode;
            well.soul_infusion_mode = true;
        } else {
            CTNHMana.LOGGER.error("Expected an Eternal Well of Suffering at {}", machinePos);
        }
    }

    @Override
    public void revert(MetaMachine machine, BlockPos machinePos) {
        if (machine instanceof EternalWosMachine well) {
            well.soul_infusion_mode = previous;
        }
    }
}
