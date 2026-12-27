package com.magicbee.ctnhmana.networking.packets;

import com.gregtechceu.gtceu.api.item.IComponentItem;
import com.gregtechceu.gtceu.common.item.ProspectorScannerBehavior;

import com.lowdragmc.lowdraglib.networking.IHandlerContext;
import com.lowdragmc.lowdraglib.networking.IPacket;
import com.lowdragmc.lowdraglib.networking.LDLNetworking;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.client.EyeVision;
import com.magicbee.ctnhmana.common.gui.EyeSurveyFactory;
import com.magicbee.ctnhmana.common.item.equipment.PrescientEyeItem;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

public final class EyeSurveyPacket implements IPacket {

    @CN("需要器具共鸣 III 才能开启视野")
    @EN("Instrument Resonance III is required for this vision")
    public static Lang locked;
    @CN("请先收起主手探矿仪，避免地图消耗其电量")
    @EN("Put away your prospector to avoid draining its battery")
    public static Lang putAway;

    // 不传客户端坐标。空模式用于请求透视，地图模式交给各自的服务端控件。
    private EyeSurveyFactory.Mode mode;

    public EyeSurveyPacket() {}

    public EyeSurveyPacket(EyeSurveyFactory.Mode mode) {
        this.mode = mode;
    }

    @Override
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(mode != null);
        if (mode != null) buffer.writeEnum(mode);
    }

    @Override
    public void decode(FriendlyByteBuf buffer) {
        mode = buffer.readBoolean() ? buffer.readEnum(EyeSurveyFactory.Mode.class) : null;
    }

    @Override
    public void execute(IHandlerContext handler) {
        var player = handler.getPlayer();
        if (player == null) return;
        boolean allowed = PrescientEyeItem.canSurvey(player);
        if (mode == null) LDLNetworking.NETWORK.sendToPlayer(new Permission(allowed), player);
        if (!allowed) {
            player.displayClientMessage(locked.translate(), true);
            return;
        }
        if (mode != null && player.containerMenu == player.inventoryMenu) {
            // GT 地图每 tick 会尝试向主手探矿仪扣电，即使界面是由饰品打开的。
            if (mode != EyeSurveyFactory.Mode.AURA && !player.isCreative() &&
                    player.getMainHandItem().getItem() instanceof IComponentItem tool &&
                    tool.getComponents().stream().anyMatch(ProspectorScannerBehavior.class::isInstance)) {
                player.displayClientMessage(putAway.translate(), true);
                return;
            }
            EyeSurveyFactory.INSTANCE.openUI(mode, player);
        }
    }

    /** 透视持续期间定期复核，避免降级后仍保留视野或把权限写进可转让的饰品。 */
    public static final class Permission implements IPacket {

        private boolean allowed;

        public Permission() {}

        private Permission(boolean allowed) {
            this.allowed = allowed;
        }

        @Override
        public void encode(FriendlyByteBuf buffer) {
            buffer.writeBoolean(allowed);
        }

        @Override
        public void decode(FriendlyByteBuf buffer) {
            allowed = buffer.readBoolean();
        }

        @Override
        @OnlyIn(Dist.CLIENT)
        public void execute(IHandlerContext handler) {
            EyeVision.authorize(allowed);
        }
    }
}
