package com.magicbee.ctnhmana.networking.packets;

import com.lowdragmc.lowdraglib.networking.IHandlerContext;
import com.lowdragmc.lowdraglib.networking.IPacket;

import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.magicbee.ctnhmana.client.render.DestructionTransition;

public class DreamSeasonPacket implements IPacket {

    private ResourceLocation dimension;
    private boolean active;
    private boolean animate;

    public DreamSeasonPacket() {}

    public DreamSeasonPacket(ResourceLocation dimension, boolean active, boolean animate) {
        this.dimension = dimension;
        this.active = active;
        this.animate = animate;
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(dimension);
        buffer.writeBoolean(active);
        buffer.writeBoolean(animate);
    }

    @Override
    public void decode(FriendlyByteBuf buffer) {
        dimension = buffer.readResourceLocation();
        active = buffer.readBoolean();
        animate = buffer.readBoolean();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void execute(IHandlerContext handler) {
        Minecraft.getInstance().execute(() -> DestructionTransition.sync(dimension, active, animate));
    }
}
