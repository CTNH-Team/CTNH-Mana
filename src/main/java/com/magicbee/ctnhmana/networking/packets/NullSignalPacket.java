package com.magicbee.ctnhmana.networking.packets;

import com.lowdragmc.lowdraglib.networking.IHandlerContext;
import com.lowdragmc.lowdraglib.networking.IPacket;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.magicbee.ctnhmana.client.render.NullField;
import com.magicbee.ctnhmana.event.NullDisguise;

import java.util.Map;

public class NullSignalPacket implements IPacket {

    private int entityId = -1;
    private Map<BlockPos, Long> eyes;

    public NullSignalPacket() {}

    public NullSignalPacket(int entityId) {
        this.entityId = entityId;
    }

    public NullSignalPacket(Map<BlockPos, Long> eyes) {
        this.eyes = eyes;
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        if (entityId == -1) buffer.writeMap(eyes, FriendlyByteBuf::writeBlockPos, FriendlyByteBuf::writeLong);
    }

    @Override
    public void decode(FriendlyByteBuf buffer) {
        entityId = buffer.readVarInt();
        if (entityId == -1) eyes = buffer.readMap(FriendlyByteBuf::readBlockPos, FriendlyByteBuf::readLong);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void execute(IHandlerContext handler) {
        var mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.level == null) return;
            if (entityId == -1) NullField.update(eyes);
            else {
                var entity = mc.level.getEntity(entityId);
                if (entity != null) entity.addTag(NullDisguise.MASK);
            }
        });
    }
}
