package com.magicbee.ctnhmana.common.machine.miner;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

import appeng.api.config.Actionable;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import com.magicbee.ctnhmana.common.machine.HyperlinkConnection;
import com.magicbee.ctnhmana.registry.CMMaterials;

/** 矿机作为无线访问点的独立终端，不把相邻的本地线缆并入远程网络。 */
final class MinerLink extends HyperlinkConnection {

    static final int EXCHANGE_TICKS = 5;

    private final DisplacementMiner machine;

    MinerLink(DisplacementMiner machine) {
        super(machine);
        this.machine = machine;
    }

    void connect(ServerLevel level) {
        connect(level, machine.singularity.getStackInSlot(0));
    }

    void exchange() {
        if (!online()) return;
        var network = inventory();
        var power = machine.energyContainer;
        long room = power.getEnergyCapacity() - power.getEnergyStored();
        // 每次只从 CTNH-Energy 的 EU 存储中补充一个交换周期的用电量。
        if (room > 0) {
            long received = transferEu(Math.min(room, DisplacementMiner.EUT * EXCHANGE_TICKS), false);
            if (received > 0) power.addEnergy(received);
        }
        var fluid = CMMaterials.Mana.getFluid(1000);
        int space = machine.tank.fill(fluid, FluidAction.SIMULATE);
        if (space > 0) {
            long received = network.extract(AEFluidKey.of(fluid), space, Actionable.MODULATE, source);
            if (received > 0) machine.tank.fill(CMMaterials.Mana.getFluid((int) received), FluidAction.EXECUTE);
        }
        var slots = machine.output.storage;
        for (int i = 0; i < slots.getSlots(); i++) {
            ItemStack stack = slots.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            int accepted = (int) network.insert(AEItemKey.of(stack), stack.getCount(), Actionable.MODULATE, source);
            if (accepted > 0) slots.extractItem(i, accepted, false);
        }
    }
}
