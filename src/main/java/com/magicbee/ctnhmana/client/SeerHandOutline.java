package com.magicbee.ctnhmana.client;

import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.item.equipment.SaberWandItem;
import com.magicbee.ctnhmana.common.kinetics.SeerHandBlockEntity;

@Mod.EventBusSubscriber(modid = CTNHMana.MODID, value = Dist.CLIENT)
public final class SeerHandOutline {

    private static final Object AREA = new Object();
    private static final Object TARGET = new Object();

    @SubscribeEvent
    public static void preview(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        for (var slot : InteractionHand.values()) {
            var wand = mc.player.getItemInHand(slot);
            if (!(wand.getItem() instanceof SaberWandItem)) continue;
            var pos = SaberWandItem.seerSource(wand, mc.level).orElse(null);
            if (pos == null || !(mc.level.getBlockEntity(pos) instanceof SeerHandBlockEntity hand)) continue;
            Outliner.getInstance().showAABB(AREA, new AABB(hand.defaultTarget()).inflate(2))
                    .colored(0xAD62FF).lineWidth(1 / 24f);
            Outliner.getInstance().showAABB(TARGET, new AABB(hand.target()))
                    .colored(0xFFCB66).lineWidth(1 / 20f);
            return;
        }
    }
}
