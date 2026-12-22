package com.magicbee.ctnhmana.common.blockentity;

import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import com.magicbee.ctnhmana.common.machine.QuantumEndpoint;
import com.magicbee.ctnhmana.common.machine.SubspaceTunnelMachine;
import org.jetbrains.annotations.Nullable;

/** AE2 从方块实体查找线缆连接点，实际节点由 GT 机器管理。 */
public class SubspaceTunnelBlockEntity extends MetaMachineBlockEntity implements IInWorldGridNodeHost, QuantumEndpoint {

    public static final int CHANNELS = 16;

    public SubspaceTunnelBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public @Nullable IGridNode getGridNode(Direction dir) {
        return ((SubspaceTunnelMachine) getMetaMachine()).gridNode();
    }

    @Override
    public void onChunkUnloaded() {
        ((SubspaceTunnelMachine) getMetaMachine()).disconnect();
        super.onChunkUnloaded();
    }
}
