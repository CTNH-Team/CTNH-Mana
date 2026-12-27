package com.magicbee.ctnhmana.common.multiblock.loom;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.IMachineModifyDrops;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;

import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class SpiritCatalystHatch extends MultiblockPartMachine implements IMachineModifyDrops {

    private final NotifiableItemStackHandler inventory;

    int capacity() {
        return inventory.getSlots() * inventory.storage.getSlotLimit(0);
    }

    public SpiritCatalystHatch(IMachineBlockEntity holder) {
        super(holder);
        // 允许漏斗、管道和 AE 读写，但不把催化物混入 GT 的普通配方输入。
        inventory = attachPersistentTrait("catalysts", new NotifiableItemStackHandler(this, 25, IO.NONE, IO.BOTH)
                .setFilter(stack -> LoomItems.index(stack.getItem()) >= 0));
        // 不能沿用 GT 输入总线按物品去重的默认行为，自动化也要能在多格中堆同一种精魄。
        inventory.setAllowSame(true);
    }

    void collect(int[] counts) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            var stack = inventory.storage.getStackInSlot(slot);
            int index = LoomItems.index(stack.getItem());
            if (index >= 0) counts[index] += stack.getCount();
        }
    }

    void consume(int[] remaining) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            int index = LoomItems.index(inventory.storage.getStackInSlot(slot).getItem());
            if (index < 0 || remaining[index] == 0) continue;
            remaining[index] -= inventory.storage.extractItem(slot, remaining[index], false).getCount();
        }
    }

    @Override
    public void onDrops(List<ItemStack> drops) {
        clearInventory(inventory.storage);
    }

    @Override
    public Widget createUIWidget() {
        var group = new WidgetGroup(0, 0, 98, 98);
        for (int i = 0; i < 25; i++) {
            group.addWidget(new SlotWidget(inventory.storage, i, 4 + i % 5 * 18, 4 + i / 5 * 18, true, true)
                    .setBackgroundTexture(GuiTextures.SLOT));
        }
        return group;
    }
}
