package com.magicbee.ctnhmana.common.machine.miner;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

import appeng.api.config.Actionable;
import appeng.api.features.IPlayerRegistry;
import appeng.api.networking.GridFlags;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import com.magicbee.ctnhmana.common.machine.QuantumEndpoint;
import com.magicbee.ctnhmana.registry.CMMaterials;
import org.jetbrains.annotations.Nullable;
import tech.luckyblock.mcmod.ctnhenergy.common.me.key.EUKey;

/** 机器只作为量子桥的一个终端，不把相邻的本地线缆并入远程网络。 */
final class MinerLink implements IActionHost, QuantumEndpoint {

    static final int EXCHANGE_TICKS = 5;

    private final DisplacementMiner machine;
    private final IActionSource source = IActionSource.ofMachine(this);
    private IManagedGridNode managed;
    private IGridNode bridge;

    MinerLink(DisplacementMiner machine) {
        this.machine = machine;
    }

    @Override
    public @Nullable IGridNode getActionableNode() {
        return managed == null ? null : managed.getNode();
    }

    void disconnect() {
        if (managed != null) managed.destroy();
        managed = null;
        bridge = null;
    }

    void connect(ServerLevel level) {
        var target = findBridge(level, machine.singularity.getStackInSlot(0));
        if (target != null && bridge == target && managed != null && managed.getNode().getConnections().stream()
                .anyMatch(edge -> edge.getOtherSide(managed.getNode()) == bridge))
            return;
        disconnect();
        if (target == null) return;
        managed = GridHelper.createManagedNode(this, (link, node) -> link.machine.markDirty())
                .setInWorldNode(false).setFlags(GridFlags.REQUIRE_CHANNEL)
                .setVisualRepresentation(machine.getBlockState().getBlock()).setIdlePowerUsage(2);
        if (machine.getOwnerUUID() != null) {
            managed.setOwningPlayerId(IPlayerRegistry.getMapping(level).getPlayerId(machine.getOwnerUUID()));
        }
        managed.create(level, machine.getPos());
        bridge = target;
        GridHelper.createConnection(managed.getNode(), target);
    }

    boolean online() {
        return managed != null && managed.isOnline() && bridge != null && bridge.isActive();
    }

    void exchange() {
        if (!online()) return;
        var network = managed.getNode().getGrid().getStorageService().getInventory();
        var power = machine.energyContainer;
        long room = power.getEnergyCapacity() - power.getEnergyStored();
        // 每次只从 CTNH-Energy 的 EU 存储中补充一个交换周期的用电量。
        if (room > 0) {
            long received = network.extract(EUKey.EU, Math.min(room, DisplacementMiner.EUT * EXCHANGE_TICKS),
                    Actionable.MODULATE, source);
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
