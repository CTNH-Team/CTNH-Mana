package com.magicbee.ctnhmana.common.multiblock.loom;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;

import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;

import net.minecraft.nbt.CompoundTag;

import com.magicbee.ctnhmana.common.blockentity.ElementReceiver;
import com.magicbee.ctnhmana.common.blockentity.ElementRelayBlockEntity;
import com.magicbee.ctnhmana.common.item.rune.RuneElementType;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** 按锻刻者的火、水、风、地、罪顺序保存。每种元素独享一个中继节点的容量。 */
public final class ElementEnergyHatch extends MultiblockPartMachine implements ElementReceiver {

    @Persisted
    private int[] balances = new int[LoomItems.ELEMENTS.length];

    // 兼容原单元素仓存档，旧 channel 也是 LoomItems 的下标，不能用枚举 ordinal。
    @Persisted
    private int stored;
    @Persisted
    private int channel;

    public ElementEnergyHatch(IMachineBlockEntity holder) {
        super(holder);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (getLevel() == null || getLevel().isClientSide || stored <= 0) return;
        if (channel >= 0 && channel < balances.length) {
            balances[channel] = Math.min(stored, ElementRelayBlockEntity.CAPACITY);
            stored = 0;
            markDirty();
        }
    }

    @Override
    public int receive(RuneElementType type, int amount) {
        if (type == null || amount <= 0 || getLevel() == null || getLevel().isClientSide) return 0;
        for (int i = 0; i < balances.length; i++) {
            if (LoomItems.ELEMENTS[i] != type) continue;
            int moved = Math.min(ElementRelayBlockEntity.CAPACITY - balances[i], amount);
            if (moved <= 0) return 0;
            balances[i] += moved;
            markDirty();
            return moved;
        }
        return 0;
    }

    void collect(long[] amounts) {
        for (int i = 0; i < balances.length; i++) amounts[i] += balances[i];
    }

    void drain(long[] remaining) {
        boolean changed = false;
        for (int i = 0; i < balances.length; i++) {
            int amount = (int) Math.min(remaining[i], balances[i]);
            if (amount <= 0) continue;
            remaining[i] -= amount;
            balances[i] -= amount;
            changed = true;
        }
        if (changed) markDirty();
    }

    @Override
    protected void writeMachineJadeData(CompoundTag data, BlockAccessor accessor) {
        super.writeMachineJadeData(data, accessor);
        data.putIntArray("ElementBalances", balances.clone());
    }

    @Override
    protected void appendMachineJadeTooltip(CompoundTag data, ITooltip tooltip, BlockAccessor accessor,
                                            IPluginConfig config) {
        super.appendMachineJadeTooltip(data, tooltip, accessor, config);
        int[] values = data.getIntArray("ElementBalances");
        if (values.length != LoomItems.ELEMENTS.length) return;
        for (int i = 0; i < values.length; i++) {
            tooltip.add(ElementRelayBlockEntity.status(LoomItems.ELEMENTS[i], values[i]));
        }
    }

    @Override
    public Widget createUIWidget() {
        var group = new WidgetGroup(0, 0, 236, 76);
        group.setBackground(GuiTextures.DISPLAY);
        group.addWidget(new ComponentPanelWidget(6, 6, lines -> {
            for (int i = 0; i < balances.length; i++) {
                lines.add(ElementRelayBlockEntity.status(LoomItems.ELEMENTS[i], balances[i]));
            }
        }).setMaxWidthLimit(224));
        return group;
    }
}
