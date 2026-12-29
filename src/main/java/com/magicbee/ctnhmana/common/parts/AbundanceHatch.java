package com.magicbee.ctnhmana.common.parts;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.TickableSubscription;
import com.gregtechceu.gtceu.api.machine.feature.IMachineModifyDrops;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;

import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.Tags;

import com.magicbee.ctnhmana.common.aura.AuraTier;
import com.magicbee.ctnhmana.common.aura.PsionicAuraManager;
import com.magicbee.ctnhmana.common.item.equipment.ArcaneWandItem;
import com.magicbee.ctnhmana.common.multiblock.SacredInstrumentMachine;
import com.magicbee.ctnhmana.common.multiblock.ZenithMatrixMachine;
import com.magicbee.ctnhmana.data.ManaData;
import com.magicbee.ctnhmana.registry.CMItems;

import java.util.List;

public final class AbundanceHatch extends MultiblockPartMachine implements IMachineModifyDrops {

    static final int BATCH = 64;
    private TickableSubscription pendingCharge;
    final NotifiableItemStackHandler inventory;
    @Persisted
    int remainder;

    public AbundanceHatch(IMachineBlockEntity holder) {
        super(holder);
        // 仓室不参与控制器搜方。自动化只能投锭，法杖由玩家单独存取。
        inventory = attachPersistentTrait("abundance", new NotifiableItemStackHandler(this, 1, IO.NONE, IO.IN,
                OfferingSlot::new));
        wand.setOnContentsChanged(this::onChanged);
    }

    @Persisted
    final CustomItemStackHandler wand = new CustomItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(CMItems.ARCANE_WAND.get());
        }
    };

    private final class OfferingSlot extends CustomItemStackHandler {

        OfferingSlot(int size) {
            super(size);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(Tags.Items.INGOTS) && (isRemote() || accept(stack, true) > 0);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0 || !getStackInSlot(0).isEmpty()) return stack;
            return unaccepted(stack, simulate);
        }

        private ItemStack unaccepted(ItemStack stack, boolean simulate) {
            int used = accept(stack, simulate);
            if (used == 0) return stack;
            return used == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - used);
        }

        // GT 手动槽位直接调用 setStackInSlot。超额部分留在可取回的槽中，不能吞掉整叠。
        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            if (stack.isEmpty() || isRemote()) {
                super.setStackInSlot(slot, stack);
                return;
            }
            super.setStackInSlot(slot, unaccepted(stack, false));
        }
    }

    boolean matrix() {
        return getControllers().stream().anyMatch(c -> c instanceof ZenithMatrixMachine && c.isFormed());
    }

    int rate(ServerLevel level) {
        var aura = PsionicAuraManager.get(level).influenceAt(getPos());
        if (aura == null) return 0;
        return switch (AuraTier.values()[aura.level()]) {
            case I -> 1;
            case II -> 2;
            case III -> 5;
            case OMEGA -> 10;
            default -> 0;
        };
    }

    @Override
    public void onLoad() {
        super.onLoad();
        // 旧存档可能已付 64～99 锭。等到具备充能条件再兑现整组，余下的锭照常累计。
        if (!isRemote() && remainder >= BATCH) pendingCharge = subscribeServerTick(this::settleLegacyCharge);
    }

    private void settleLegacyCharge() {
        if (remainder >= BATCH) {
            if (!isFormed() || !(getLevel() instanceof ServerLevel level)) return;
            var staff = wand.getStackInSlot(0).copy();
            ArcaneWandItem.applyUpgrades(staff, ManaData.getOrCreate(level));
            if (staff.isEmpty() || ArcaneWandItem.energy(staff) >= ArcaneWandItem.capacity(staff)) return;
            int rate = rate(level);
            if (rate == 0) return;
            charge(staff, rate, remainder);
        }
        pendingCharge.unsubscribe();
        pendingCharge = null;
    }

    private int accept(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !stack.is(Tags.Items.INGOTS) || !(getLevel() instanceof ServerLevel level) ||
                !isFormed()) return 0;
        boolean matrix = matrix();
        if (!matrix && getControllers().stream().noneMatch(c -> c instanceof SacredInstrumentMachine && c.isFormed()))
            return 0;

        var data = ManaData.getOrCreate(level);
        var project = data.abundance;
        boolean offering = matrix && !project.complete();
        if (offering && (!project.started() || data.getShroudContactLevel() != 2)) return 0;

        var staff = wand.getStackInSlot(0).copy();
        ArcaneWandItem.applyUpgrades(staff, data);
        int rate = staff.isEmpty() ? 0 : rate(level);
        int missing = rate == 0 ? 0 : ArcaneWandItem.capacity(staff) - ArcaneWandItem.energy(staff);
        int chargeLimit = missing <= 0 ? 0 : Math.max(0, ((missing + rate - 1) / rate) * BATCH - remainder);
        // 本次按插入前的模式结算。最后一笔超出任务限额的锭不能转入纯充能模式。
        int accepted = offering ? project.offer(stack.getItem(), stack.getCount(), simulate) :
                Math.min(chargeLimit, stack.getCount());
        if (!simulate && accepted > 0 && chargeLimit > 0) {
            charge(staff, rate, remainder + Math.min(accepted, chargeLimit));
        }
        return accepted;
    }

    private void charge(ItemStack staff, int rate, int paid) {
        remainder = paid % BATCH;
        if (paid >= BATCH) {
            var charged = staff.copy();
            ArcaneWandItem.recharge(charged, paid / BATCH * rate);
            wand.setStackInSlot(0, charged);
        }
        markDirty();
    }

    @Override
    public void onDrops(List<ItemStack> drops) {
        clearInventory(inventory.storage);
        clearInventory(wand);
    }

    @Override
    public Widget createUIWidget() {
        return new AbundancePanel(this);
    }
}
