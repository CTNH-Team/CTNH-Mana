package com.magicbee.ctnhmana.common.machine;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import appeng.api.features.Locatables;
import appeng.api.networking.IGridNode;
import appeng.blockentity.qnb.QuantumBridgeBlockEntity;
import appeng.me.cluster.implementations.QuantumCluster;
import org.jetbrains.annotations.Nullable;

/** 隧道和偏移挖掘者共享一个量子桥端点，均不能作为另一台设备的对端。 */
public interface QuantumEndpoint {

    @Nullable
    default IGridNode findBridge(ServerLevel level, ItemStack stack) {
        if (!QuantumBridgeBlockEntity.isValidEntangledSingularity(stack)) return null;
        long frequency = stack.getTag().getLong(QuantumBridgeBlockEntity.TAG_FREQUENCY);
        if (frequency == 0) return null;
        var bridges = Locatables.quantumNetworkBridges();
        var a = bridges.get(level, -frequency);
        var b = bridges.get(level, frequency);
        if (a != null && b != null) return null;
        if (!((a != null ? a : b) instanceof QuantumCluster cluster) || cluster.isDestroyed()) return null;
        var node = cluster.getActionableNode();
        if (node == null) return null;
        for (var edge : node.getConnections()) {
            var owner = edge.getOtherSide(node).getOwner();
            if (owner instanceof QuantumEndpoint && owner != this) return null;
        }
        return node;
    }
}
