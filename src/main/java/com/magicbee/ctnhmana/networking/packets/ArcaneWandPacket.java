package com.magicbee.ctnhmana.networking.packets;

import com.lowdragmc.lowdraglib.networking.IHandlerContext;
import com.lowdragmc.lowdraglib.networking.IPacket;

import net.minecraft.network.FriendlyByteBuf;

import com.magicbee.ctnhmana.common.item.equipment.ArcaneWandItem;

import java.util.UUID;

/** 无参数时请求打开面板；松开切换键时只传法杖标识和技能 ID。 */
public class ArcaneWandPacket implements IPacket {

    private UUID wand;
    private String skill;

    public ArcaneWandPacket() {}

    public ArcaneWandPacket(UUID wand, String skill) {
        this.wand = wand;
        this.skill = skill;
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(wand != null);
        if (wand != null) {
            buffer.writeUUID(wand);
            buffer.writeUtf(skill, 64);
        }
    }

    @Override
    public void decode(FriendlyByteBuf buffer) {
        if (buffer.readBoolean()) {
            wand = buffer.readUUID();
            skill = buffer.readUtf(64);
        }
    }

    @Override
    public void execute(IHandlerContext handler) {
        var player = handler.getPlayer();
        if (player == null || !player.isAlive() || player.isSpectator() ||
                !(player.getMainHandItem().getItem() instanceof ArcaneWandItem item))
            return;
        if (wand == null) item.openConfiguration(player);
        else ArcaneWandItem.select(player, wand, skill);
    }
}
