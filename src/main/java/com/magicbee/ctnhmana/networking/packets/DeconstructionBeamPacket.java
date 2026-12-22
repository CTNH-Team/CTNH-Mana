package com.magicbee.ctnhmana.networking.packets;

import com.lowdragmc.lowdraglib.networking.IHandlerContext;
import com.lowdragmc.lowdraglib.networking.IPacket;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import org.joml.Vector3f;

/** 只同步两个端点，避免长距离光束逐粒子发送网络包。 */
public class DeconstructionBeamPacket implements IPacket {

    private Vec3 start;
    private Vec3 end;

    public DeconstructionBeamPacket() {}

    public DeconstructionBeamPacket(Vec3 start, Vec3 end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeDouble(start.x).writeDouble(start.y).writeDouble(start.z);
        buffer.writeDouble(end.x).writeDouble(end.y).writeDouble(end.z);
    }

    @Override
    public void decode(FriendlyByteBuf buffer) {
        start = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
        end = new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void execute(IHandlerContext handler) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var beam = new DustParticleOptions(new Vector3f(0.78f, 0.32f, 1f), 1.15f);
        int steps = (int) Math.ceil(start.distanceTo(end) * 3);
        for (int i = 1; i <= steps; i++) {
            var pos = start.lerp(end, (double) i / steps);
            level.addParticle(beam, true, pos.x, pos.y, pos.z, 0, 0, 0);
        }
        level.addParticle(ParticleTypes.FLASH, true, end.x, end.y, end.z, 0, 0, 0);
    }
}
