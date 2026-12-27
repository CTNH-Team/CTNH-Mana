package com.magicbee.ctnhmana.common.gui;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.misc.ProspectorMode;
import com.gregtechceu.gtceu.api.gui.widget.ProspectingMapWidget;

import com.lowdragmc.lowdraglib.gui.factory.UIFactory;
import com.lowdragmc.lowdraglib.gui.modular.IUIHolder;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.item.equipment.PrescientEyeItem;

/** 佩戴饰品时没有可绑定的交互手。只同步视野类型，地图中心和调查数据由服务端控件决定。 */
public final class EyeSurveyFactory extends UIFactory<EyeSurveyFactory.Mode> {

    public static final EyeSurveyFactory INSTANCE = new EyeSurveyFactory();

    public enum Mode {
        ORE,
        AURA,
        FLUID
    }

    private EyeSurveyFactory() {
        super(CTNHMana.id("eye_survey"));
    }

    @Override
    protected ModularUI createUITemplate(Mode mode, Player player) {
        return new Survey(mode, player).createUI(player);
    }

    @Override
    protected Mode readHolderFromSyncData(FriendlyByteBuf buffer) {
        return buffer.readEnum(Mode.class);
    }

    @Override
    protected void writeHolderToSyncData(FriendlyByteBuf buffer, Mode mode) {
        buffer.writeEnum(mode);
    }

    private record Survey(Mode mode, Player wearer) implements IUIHolder {

        @Override
        public ModularUI createUI(Player player) {
            var ui = new ModularUI(332, 200, this, player).background(GuiTextures.BACKGROUND);
            if (mode == Mode.AURA) return ui.widget(new ShroudSurveyWidget());
            // GT 的半径参数包含中心区块，4 对应与光环终端相同的 7×7 区块。
            return ui.widget(new ProspectingMapWidget(4, 4, 324, 192, 4,
                    mode == Mode.ORE ? ProspectorMode.ORE : ProspectorMode.FLUID, 1));
        }

        @Override
        public boolean isInvalid() {
            return wearer instanceof ServerPlayer server && !PrescientEyeItem.canSurvey(server);
        }

        @Override
        public boolean isRemote() {
            return wearer.level().isClientSide;
        }

        @Override
        public void markAsDirty() {}
    }
}
