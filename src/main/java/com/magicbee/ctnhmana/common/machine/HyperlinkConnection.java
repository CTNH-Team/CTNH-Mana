package com.magicbee.ctnhmana.common.machine;

import com.gregtechceu.gtceu.api.machine.MetaMachine;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import appeng.api.config.Actionable;
import appeng.api.features.IPlayerRegistry;
import appeng.api.networking.GridFlags;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.storage.MEStorage;
import com.magicbee.ctnhmana.common.item.equipment.HyperlinkCardItem;
import org.jetbrains.annotations.Nullable;
import tech.luckyblock.mcmod.ctnhenergy.common.me.key.EUKey;

/** 机器作为无线访问点的独立终端，不把相邻的本地线缆并入远程网络。 */
public class HyperlinkConnection implements IActionHost {

    private final MetaMachine machine;
    protected final IActionSource source = IActionSource.ofMachine(this);
    private IManagedGridNode managed;
    private IGridNode bridge;

    public HyperlinkConnection(MetaMachine machine) {
        this.machine = machine;
    }

    @Override
    public @Nullable IGridNode getActionableNode() {
        return managed == null ? null : managed.getNode();
    }

    public void disconnect() {
        if (managed != null) managed.destroy();
        managed = null;
        bridge = null;
    }

    public void connect(ServerLevel level, ItemStack card) {
        var target = HyperlinkCardItem.resolve(level, card);
        if (target != null && bridge == target && managed != null && managed.getNode().getConnections().stream()
                .anyMatch(edge -> edge.getOtherSide(managed.getNode()) == bridge))
            return;
        disconnect();
        if (target == null || !target.isActive()) return;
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

    public boolean online() {
        return managed != null && managed.isOnline() && bridge != null && bridge.isActive();
    }

    protected MEStorage inventory() {
        return managed.getNode().getGrid().getStorageService().getInventory();
    }

    public long transferEu(long amount, boolean toNetwork) {
        if (!online() || amount <= 0) return 0;
        return toNetwork ? inventory().insert(EUKey.EU, amount, Actionable.MODULATE, source) :
                inventory().extract(EUKey.EU, amount, Actionable.MODULATE, source);
    }
}
