package com.magicbee.ctnhmana.client;

import com.lowdragmc.lowdraglib.networking.LDLNetworking;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.item.equipment.ArcaneSkill;
import com.magicbee.ctnhmana.common.item.equipment.ArcaneWandItem;
import com.magicbee.ctnhmana.event.CMKeyBindings;
import com.magicbee.ctnhmana.networking.packets.ArcaneWandPacket;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;
import java.util.UUID;

/** 预览只保留在客户端。松开选择键时才向服务端提交一次技能切换。 */
@Mod.EventBusSubscriber(modid = CTNHMana.MODID, value = Dist.CLIENT)
public final class ArcaneWandInput {

    @Key("ctnhmana.arcane_wand.release")
    @CN("滚轮切换 · 松开选择")
    @EN("Scroll to cycle · Release to select")
    public static Lang releaseText;

    private static UUID previewWand;
    private static List<ArcaneSkill> options = List.of();
    private static int index;

    private static void cancel() {
        previewWand = null;
        options = List.of();
    }

    private static boolean holdingWand(Minecraft mc) {
        return mc.player != null && mc.player.isAlive() && !mc.player.isSpectator() && mc.screen == null &&
                mc.isWindowActive() && mc.player.getMainHandItem().getItem() instanceof ArcaneWandItem;
    }

    /** 滚轮事件可能早于下一次客户端 tick，两个入口均可建立预览。 */
    private static boolean begin(ItemStack stack) {
        UUID id = ArcaneWandItem.id(stack);
        if (id == null || !ArcaneWandItem.ownedBy(stack, Minecraft.getInstance().player)) return false;
        if (id.equals(previewWand)) return true;
        options = ArcaneWandItem.activeSkills(stack);
        if (options.isEmpty()) return false;
        previewWand = id;
        index = Math.max(0, options.indexOf(ArcaneWandItem.selected(stack)));
        return true;
    }

    private static void commitSelection(Minecraft mc) {
        if (previewWand == null) return;
        if (holdingWand(mc) && previewWand.equals(ArcaneWandItem.id(mc.player.getMainHandItem()))) {
            LDLNetworking.NETWORK.sendToServer(new ArcaneWandPacket(previewWand, options.get(index).id));
        }
        cancel();
    }

    // 同一 tick 松开选择键并右击时，先提交技能，再让原版发送使用物品包。
    @SubscribeEvent
    public static void beforeUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isUseItem() && !CMKeyBindings.SELECT_ARCANE_SKILL.isDown()) {
            commitSelection(Minecraft.getInstance());
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        // 即使手里拿的是其他物品，也要清空旧按键，避免换到法杖时误开面板。
        boolean configure = false;
        while (CMKeyBindings.CONFIGURE_ARCANE_WAND.consumeClick()) configure = true;
        if (!holdingWand(mc)) {
            cancel();
            return;
        }
        if (configure) {
            cancel();
            LDLNetworking.NETWORK.sendToServer(new ArcaneWandPacket());
            return;
        }
        var stack = mc.player.getMainHandItem();
        if (CMKeyBindings.SELECT_ARCANE_SKILL.isDown()) {
            if (!begin(stack)) cancel();
        } else {
            commitSelection(mc);
        }
    }

    @SubscribeEvent
    public static void scroll(InputEvent.MouseScrollingEvent event) {
        var mc = Minecraft.getInstance();
        if (!holdingWand(mc) || !CMKeyBindings.SELECT_ARCANE_SKILL.isDown() ||
                !begin(mc.player.getMainHandItem()) || event.getScrollDelta() == 0)
            return;
        // 仅在选技能时拦截快捷栏滚动，首尾循环。
        event.setCanceled(true);
        index = Math.floorMod(index + (event.getScrollDelta() > 0 ? -1 : 1), options.size());
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (previewWand == null || !holdingWand(mc) || mc.options.hideGui) return;
        var graphics = event.getGuiGraphics();
        int x = mc.getWindow().getGuiScaledWidth() / 2;
        int y = mc.getWindow().getGuiScaledHeight() / 2 + 18;
        int width = 82;
        var stack = mc.player.getMainHandItem();
        for (var skill : options) width = Math.max(width, mc.font.width(skill.label(stack)) + 16);
        int left = x - width * options.size() / 2;
        for (int i = 0; i < options.size(); i++) {
            int start = left + i * width;
            graphics.fill(start, y, start + width - 2, y + 20, i == index ? 0xEF553469 : 0xD0131025);
            if (i == index) graphics.fill(start, y + 19, start + width - 2, y + 21, 0xFFFFD484);
            graphics.drawCenteredString(mc.font, options.get(i).label(stack), start + width / 2, y + 6,
                    i == index ? 0xFFFFD484 : 0xFFCDC3DD);
        }
        graphics.drawCenteredString(mc.font, releaseText.translate(), x, y + 26, 0xFFE1CAFF);
    }
}
