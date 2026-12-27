package com.magicbee.ctnhmana.networking.packets;

import com.lowdragmc.lowdraglib.networking.IHandlerContext;
import com.lowdragmc.lowdraglib.networking.IPacket;
import com.lowdragmc.lowdraglib.networking.LDLNetworking;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.entity.projectile.TerraWave;
import com.magicbee.ctnhmana.registry.CMItems;

/** 挥空没有原版攻击包。客户端只报告左键，方向、冷却和目标均由服务端判定。 */
@Mod.EventBusSubscriber(modid = CTNHMana.MODID)
public class TerraSwingPacket implements IPacket {

    @SubscribeEvent
    public static void onMiss(PlayerInteractEvent.LeftClickEmpty event) {
        if (event.getEntity().getMainHandItem().is(CMItems.TERRA_BROADSWORD.get())) {
            LDLNetworking.NETWORK.sendToServer(new TerraSwingPacket());
        }
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {}

    @Override
    public void decode(FriendlyByteBuf buffer) {}

    @Override
    public void execute(IHandlerContext handler) {
        var player = handler.getPlayer();
        if (player == null || !player.isAlive() || player.isSpectator() ||
                !player.getMainHandItem().is(CMItems.TERRA_BROADSWORD.get()))
            return;
        if (player.getAttackStrengthScale(0.5F) >= 1) TerraWave.fire(player, null);
        player.resetAttackStrengthTicker();
    }
}
