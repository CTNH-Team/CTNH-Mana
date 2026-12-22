package com.magicbee.ctnhmana.networking.packets;

import com.lowdragmc.lowdraglib.networking.IHandlerContext;
import com.lowdragmc.lowdraglib.networking.IPacket;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.magicbee.ctnhmana.client.render.DisplacementEcho;

public class DisplacementPacket implements IPacket {

    private BlockPos origin;
    private Direction facing;

    public DisplacementPacket() {}

    public DisplacementPacket(BlockPos origin, Direction facing) {
        this.origin = origin;
        this.facing = facing;
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(origin);
        buffer.writeEnum(facing);
    }

    @Override
    public void decode(FriendlyByteBuf buffer) {
        origin = buffer.readBlockPos();
        facing = buffer.readEnum(Direction.class);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void execute(IHandlerContext handler) {
        DisplacementEcho.add(origin, facing);
    }
}
