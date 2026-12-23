package com.magicbee.ctnhmana.common.machine.miner;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.cover.filter.ItemFilter;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.LargeStackSlotWidget;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.gui.widget.TankWidget;
import com.gregtechceu.gtceu.api.gui.widget.ToggleButtonWidget;
import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.WorkableTieredMachine;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.machine.trait.AutoOutputTrait;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableEnergyContainer;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.machine.trait.WorkLogic;
import com.gregtechceu.gtceu.api.recipe.handler.RecipeHandlerGroup;
import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;
import com.gregtechceu.gtceu.api.transfer.item.LargeStackItemHandler;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMaterialItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.machine.multiblock.part.ItemBusPartMachine;

import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;

import net.minecraft.core.BlockPos;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.world.ForgeChunkManager;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

import appeng.blockentity.qnb.QuantumBridgeBlockEntity;
import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.registry.CMMaterials;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;
import tech.vixhentx.mcmod.ctnhlib.utils.MachineUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public class DisplacementMiner extends WorkableTieredMachine implements IFancyUIMachine {

    public static final int AMPS = 4;
    public static final long EUT = AMPS * GTValues.V[GTValues.LuV];
    public static final int ORES_PER_SECOND = 7;
    private static final int MANA_CAPACITY = 16000;
    private static final int SHIFT_COST = 1000;

    @CN("偏移暂停")
    @EN("Shift paused")
    public static Lang shiftOff;
    @CN("自动偏移")
    @EN("Auto shift")
    public static Lang shiftOn;
    @CN("重扫")
    @EN("Scan")
    public static Lang rescan;
    @CN("魔力 %s / %s")
    @EN("Mana %s / %s")
    public static Lang manaDisplay;
    @CN("待采 %s · 偏移 %s 次")
    @EN("%s ores · %s shifts")
    public static Lang shiftStats;
    @CN("ME 已连接")
    @EN("ME online")
    public static Lang onlineText;
    @CN("ME 未连接")
    @EN("ME offline")
    public static Lang offlineText;
    @CN("采矿中")
    @EN("Mining")
    public static Lang mining;
    @CN("等待供能")
    @EN("Needs power")
    public static Lang needPower;
    @CN("输出已满")
    @EN("Output full")
    public static Lang blocked;
    @CN("矿区枯竭")
    @EN("Depleted")
    public static Lang depleted;
    @CN("偏移充能中")
    @EN("Charging shift")
    public static Lang charging;
    @CN("正在寻找落点")
    @EN("Finding site")
    public static Lang searching;
    @CN("量子缠绕奇点")
    @EN("Quantum Entangled Singularity")
    public static Lang singularityHint;

    @Persisted
    final NotifiableItemStackHandler output = attachTrait(new NotifiableItemStackHandler(this, 27, IO.OUT, IO.OUT,
            slots -> new LargeStackItemHandler(slots, ItemBusPartMachine.getSlotMultiplier(GTValues.LuV))));
    @Persisted
    final NotifiableFluidTank tank = attachTrait(new NotifiableFluidTank(this, 1, 16000, IO.NONE, IO.IN)
            .setFilter(stack -> stack.isFluidEqual(CMMaterials.Mana.getFluid(1))));
    @Persisted
    final CustomItemStackHandler singularity = singleSlot();
    @Persisted
    private final CustomItemStackHandler battery = singleSlot();
    @Persisted
    private final CustomItemStackHandler filter = new CustomItemStackHandler();
    @Persisted
    private int mana;
    @Persisted
    private int manaFraction;
    @Persisted
    private int miningProgress;
    @Persisted
    private boolean autoShift;
    @Persisted
    int shifts;
    @Persisted
    long spiralOrigin;
    @Persisted
    int spiralIndex;
    @Persisted
    int spiralRotation;

    private final MinerLink link = new MinerLink(this);
    private final RecipeHandlerGroup outputs = new RecipeHandlerGroup();
    private final ArrayDeque<BlockPos> ores = new ArrayDeque<>();
    private ItemStack pickaxe;
    private boolean scanned;
    private boolean forced;
    private int delay;
    private Lang state;

    public DisplacementMiner(IMachineBlockEntity holder) {
        super(holder, GTValues.LuV);
        outputs.addHandlers(List.of(output));
        var autoOutput = AutoOutputTrait.ofItems(this, output);
        // ME 优先接收产物，未使用网络时可在 GT 面板自行打开相邻自动输出。
        autoOutput.setAutoOutputItems(false);
        attachPersistentTrait("auto_output", autoOutput);
        singularity.setFilter(QuantumBridgeBlockEntity::isValidEntangledSingularity);
        battery.setFilter(stack -> GTCapabilityHelper.getElectricItem(stack) != null);
        filter.setFilter(stack -> stack.is(GTItems.ITEM_FILTER.asItem()) || stack.is(GTItems.TAG_FILTER.asItem()));
        filter.setOnContentsChanged(this::resetScan);
        singularity.setOnContentsChanged(() -> {
            link.disconnect();
            markDirty();
        });
        battery.setOnContentsChanged(this::markDirty);
    }

    private static CustomItemStackHandler singleSlot() {
        return new CustomItemStackHandler() {

            @Override
            public int getSlotLimit(int slot) {
                return 1;
            }
        };
    }

    @Override
    protected NotifiableEnergyContainer createEnergyContainer(Object... args) {
        return NotifiableEnergyContainer.receiverContainer(this, EUT * 1200, GTValues.V[GTValues.LuV], AMPS);
    }

    @Override
    public boolean keepSubscribing() {
        return true;
    }

    private void resetScan() {
        ores.clear();
        scanned = false;
        delay = 0;
        markDirty();
    }

    @Override
    public void serverRunningTick() {
        if (!(getLevel() instanceof ServerLevel level) || getHolder().self().isRemoved()) return;
        force(level, autoShift || !scanned || !ores.isEmpty());
        long tick = getOffsetTimer();
        if (tick % 20 == 0) link.connect(level);
        if (tick % MinerLink.EXCHANGE_TICKS == 0) link.exchange();
        if (!battery.getStackInSlot(0).isEmpty()) {
            energyContainer.dischargeOrRechargeEnergyContainers(battery, 0, false);
        }
        // 与魔力凝聚仓默认倍率一致：1 mB 凝聚态魔力转为 1 点魔力能量。
        if (mana < MANA_CAPACITY && !tank.isEmpty()) {
            mana += tank.drainInternal(Math.min(160, MANA_CAPACITY - mana), FluidAction.EXECUTE).getAmount();
        }
        if (!scanned) scan(level);
        if (ores.isEmpty()) {
            handleEmpty(level);
            return;
        }
        if (energyContainer.getEnergyStored() < EUT || mana * 20 < manaFraction + 16) {
            waitFor(needPower);
            return;
        }
        // 以二十分之一为单位累计进度，连续运转 20 tick 恰好挖掘 7 次并扣除 16 点魔力。
        if (miningProgress + ORES_PER_SECOND >= 20 && !mine(level)) {
            waitFor(blocked);
            return;
        }
        miningProgress = (miningProgress + ORES_PER_SECOND) % 20;
        manaFraction += 16;
        mana -= manaFraction / 20;
        manaFraction %= 20;
        energyContainer.removeEnergy(EUT);
        state = mining;
        workLogic.setStatus(WorkLogic.Status.WORKING);
    }

    private void scan(ServerLevel level) {
        scanned = true;
        ores.clear();
        pickaxe = GTMaterialItems.TOOL_ITEMS.get(GTMaterials.Neutronium, GTToolType.PICKAXE).get().get();
        pickaxe.enchant(Enchantments.BLOCK_FORTUNE, 1);
        var marker = filter.getStackInSlot(0);
        var matcher = marker.isEmpty() ? null : ItemFilter.loadFilter(marker);
        var center = getPos();
        for (var pos : BlockPos.betweenClosed(center.offset(-3, -3, -3), center.offset(3, 3, 3))) {
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) continue;
            var block = level.getBlockState(pos);
            if (!block.is(Tags.Blocks.ORES) || block.hasBlockEntity() || block.getDestroySpeed(level, pos) < 0)
                continue;
            if (matcher != null && !matcher.test(block.getBlock().asItem().getDefaultInstance()) &&
                    drops(level, pos).stream()
                            .noneMatch(stack -> stack.is(Tags.Items.RAW_MATERIALS) && matcher.test(stack))) {
                continue;
            }
            ores.add(pos.immutable());
        }
    }

    private List<ItemStack> drops(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getDrops(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atLowerCornerOf(pos))
                .withParameter(LootContextParams.TOOL, pickaxe));
    }

    private boolean mine(ServerLevel level) {
        var pos = ores.getFirst();
        var block = level.getBlockState(pos);
        if (!block.is(Tags.Blocks.ORES) || block.hasBlockEntity() || block.getDestroySpeed(level, pos) < 0 ||
                !MinerDisplacement.mayBreak(this, level, pos)) {
            ores.removeFirst();
            return true;
        }
        var items = drops(level, pos).stream().filter(stack -> !stack.isEmpty())
                .map(stack -> stack.copyWithCount(stack.getCount() * 2)).toArray(ItemStack[]::new);
        if (items.length > 0 && !MachineUtils.canOutputItems(outputs, items)) return false;
        if (level.getBlockState(pos) == block && level.setBlockAndUpdate(pos, Blocks.COBBLESTONE.defaultBlockState())) {
            if (items.length > 0) MachineUtils.outputItems(outputs, items);
        }
        ores.removeFirst();
        return true;
    }

    private void waitFor(Lang reason) {
        if (state != reason || !workLogic.isWaiting()) workLogic.setWaiting(reason.translate());
        state = reason;
    }

    private boolean hasPendingOutput() {
        for (int slot = 0; slot < output.storage.getSlots(); slot++) {
            if (!output.storage.getStackInSlot(slot).isEmpty()) return true;
        }
        return false;
    }

    private void handleEmpty(ServerLevel level) {
        if (!autoShift || !link.online()) {
            delay = 0;
            waitFor(autoShift ? offlineText : depleted);
            return;
        }
        if (hasPendingOutput()) {
            delay = 0;
            waitFor(blocked);
            return;
        }
        if (mana < SHIFT_COST || energyContainer.getEnergyStored() < EUT) {
            delay = 0;
            waitFor(charging);
            return;
        }
        waitFor(searching);
        if (++delay < 40) return;
        delay = 0;
        // GT 正在迭代机器的订阅列表，移除机器会清空列表，必须等本轮迭代结束。
        level.getServer().tell(new TickTask(0, () -> {
            if (isInValid() || !isWorkingEnabled() || !autoShift || !scanned || !ores.isEmpty() ||
                    mana < SHIFT_COST || energyContainer.getEnergyStored() < EUT ||
                    MetaMachine.getMachine(level, getPos()) != this)
                return;
            link.connect(level);
            if (!link.online()) return;
            if (hasPendingOutput()) return;
            var destination = MinerDisplacement.next(this, level);
            markDirty();
            if (destination == null) return;
            MinerDisplacement.move(this, level, destination);
        }));
    }

    /** 只有新落点提交成功后才扣除魔力，失败回滚使用的快照始终保留完整余额。 */
    void arrived(ServerLevel level) {
        mana -= SHIFT_COST;
        shifts++;
        resetScan();
        force(level, true);
    }

    void force(ServerLevel level, boolean enable) {
        if (forced == enable) return;
        var pos = getPos();
        ForgeChunkManager.forceChunk(level, CTNHMana.MODID, pos, pos.getX() >> 4, pos.getZ() >> 4, enable, true);
        forced = enable;
    }

    public static void registerChunkValidation() {
        ForgeChunkManager.setForcedChunkLoadingCallback(CTNHMana.MODID, (level, helper) -> {
            for (var pos : new ArrayList<>(helper.getBlockTickets().keySet())) {
                if (!(MetaMachine.getMachine(level, pos) instanceof DisplacementMiner machine) ||
                        !machine.isWorkingEnabled())
                    helper.removeAllTickets(pos);
            }
        });
    }

    @Override
    public void notifyWorkingEnabledChanged(boolean oldValue, boolean newValue) {
        super.notifyWorkingEnabledChanged(oldValue, newValue);
        if (!newValue && getLevel() instanceof ServerLevel level) force(level, false);
    }

    @Override
    public void onUnload() {
        link.disconnect();
        super.onUnload();
    }

    @Override
    public void onMachineRemoved() {
        if (getLevel() instanceof ServerLevel level) force(level, false);
        clearInventory(output.storage);
        clearInventory(singularity);
        clearInventory(filter);
        clearInventory(battery);
    }

    @Override
    public Widget createUIWidget() {
        var group = new WidgetGroup(0, 0, 176, 146);
        var display = new WidgetGroup(7, 4, 108, 78);
        display.setBackground(GuiTextures.DISPLAY);
        display.addWidget(new ComponentPanelWidget(4, 4, lines -> {
            lines.add((link.online() ? onlineText : offlineText).translate());
            lines.add(manaDisplay.translate(mana, MANA_CAPACITY));
            lines.add(shiftStats.translate(ores.size(), shifts));
            lines.add((state == null ? searching : state).translate());
        }).setMaxWidthLimit(100));
        group.addWidget(display);
        group.addWidget(new SlotWidget(singularity, 0, 119, 6, true, true)
                .setBackground(GuiTextures.SLOT).setHoverTooltips(singularityHint.translate()));
        var filterSlot = new SlotWidget(filter, 0, 139, 6, true, true);
        filterSlot.setChangeListener(this::resetScan);
        group.addWidget(filterSlot.setBackground(GuiTextures.SLOT, GuiTextures.FILTER_SLOT_OVERLAY));
        group.addWidget(new SlotWidget(battery, 0, 119, 26, true, true)
                .setBackground(GuiTextures.SLOT, GuiTextures.CHARGER_OVERLAY));
        group.addWidget(new TankWidget(tank, 139, 26, false, true).setBackground(GuiTextures.SLOT));
        var toggle = new ToggleButtonWidget(118, 46, 52, 16, () -> autoShift, enabled -> {
            if (isRemote()) return;
            autoShift = enabled;
            delay = 0;
            markDirty();
        });
        toggle.setTexture(new TextTexture(shiftOff.translate().getString()).setColor(0xFFAAAAAA),
                new TextTexture(shiftOn.translate().getString()).setColor(0xFFCD96FF));
        group.addWidget(toggle);
        group.addWidget(new ButtonWidget(118, 64, 52, 16, new TextTexture(rescan.translate().getString()),
                click -> {
                    if (!click.isRemote) resetScan();
                }));
        for (int i = 0; i < 27; i++) {
            group.addWidget(new LargeStackSlotWidget(output.storage, i, 7 + i % 9 * 18, 86 + i / 9 * 18, true, false)
                    .setBackground(GuiTextures.SLOT));
        }
        return group;
    }
}
