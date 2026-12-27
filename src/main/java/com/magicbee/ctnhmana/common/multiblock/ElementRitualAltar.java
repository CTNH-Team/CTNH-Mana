package com.magicbee.ctnhmana.common.multiblock;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.machine.feature.IMachineLife;
import com.gregtechceu.gtceu.api.machine.multiblock.WorkableMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.machine.trait.WorkLogic;
import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;
import com.gregtechceu.gtceu.common.machine.owner.MachineOwner;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.gui.widget.ProgressWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.common.blockentity.ElementRelayBlockEntity;
import com.magicbee.ctnhmana.common.flowerbox.FlowerElements;
import com.magicbee.ctnhmana.common.item.rune.RuneElementType;
import com.magicbee.ctnhmana.data.recipe.ElementRitualRecipes;
import com.magicbee.ctnhmana.data.recipe.ElementRitualRecipes.Ritual;
import com.magicbee.ctnhmana.registry.CMBlocks;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;
import vazkii.botania.common.item.WandOfTheForestItem;

import java.util.ArrayList;
import java.util.List;

public class ElementRitualAltar extends WorkableMultiblockMachine implements IFancyUIMachine, IMachineLife {

    @CN("结构不完整，需要四角的元素能量中继节点与仪式台上部")
    @EN("Incomplete structure. Check the four corner relays and ritual crown.")
    public static Lang incomplete;
    @CN("请放入对应仪式的核心材料")
    @EN("Insert a matching ritual core.")
    public static Lang noCore;
    @CN("仪式运行中或已停机")
    @EN("Ritual active or disabled.")
    public static Lang busy;
    @CN("输出槽空间不足或成品不同，请先取出产物")
    @EN("Output full or incompatible. Collect the result first.")
    public static Lang outputBlocked;
    @CN("缺少 %s × %s")
    @EN("Missing %s × %s")
    public static Lang shortage;
    @CN("仪式需献祭 1 名流浪商人，请将其带至仪式台周围 3 格内")
    @EN("Sacrifice required: bring a wandering trader within 3 blocks of the altar.")
    public static Lang traderRequired;
    @CN("任意种子")
    @EN("Any seed")
    public static Lang seeds;
    @CN("中继节点正在为另一场仪式供能")
    @EN("A relay is powering another ritual.")
    public static Lang shared;
    @CN("放入核心，用森林法杖右键启动")
    @EN("Insert core and use a Wand of the Forest.")
    public static Lang ready;
    @CN("§c仪式中拆除台体或中继将引爆核心！")
    @EN("§cRemoving the altar or a relay during a ritual detonates the core!")
    public static Lang danger;
    @CN("剩余 %s 秒")
    @EN("%s s remaining")
    public static Lang remaining;
    @CN("元素需求  %s  %s / %s")
    @EN("Required  %s  %s / %s")
    public static Lang requirement;
    @CN("束流吸收中")
    @EN("Absorbing offerings")
    public static Lang absorbing;
    @CN("请取出仪式产物")
    @EN("Collect the ritual result.")
    public static Lang collect;

    public static final int ABSORB = 40;
    public static final List<BlockPos> CORNERS = List.of(new BlockPos(-1, 0, -1), new BlockPos(1, 0, -1),
            new BlockPos(-1, 0, 1), new BlockPos(1, 0, 1));

    @Persisted
    private final NotifiableItemStackHandler input = attachTrait(new NotifiableItemStackHandler(
            this, 1, IO.NONE, IO.IN, slots -> new CustomItemStackHandler(slots) {

                @Override
                public int getSlotLimit(int slot) {
                    return 1;
                }
            }));
    @Persisted
    private final NotifiableItemStackHandler output = attachTrait(
            new NotifiableItemStackHandler(this, 1, IO.NONE, IO.OUT));
    @Persisted
    @DescSynced
    private String activeId = "";
    @Persisted
    @DescSynced
    private int elapsed;
    @Persisted
    @DescSynced
    private long[] origins = new long[0];
    @DescSynced
    private ItemStack display = ItemStack.EMPTY;
    @DescSynced
    private boolean showingOutput;

    public ElementRitualAltar(IMachineBlockEntity holder) {
        super(holder);
        input.addChangedListener(this::refreshDisplay);
        output.addChangedListener(this::refreshDisplay);
    }

    public boolean running() {
        return !activeId.isEmpty();
    }

    public ItemStack display() {
        return display;
    }

    public long[] origins() {
        return origins;
    }

    @Nullable
    public RitualMatch findMatch() {
        if (running() || showingOutput || display.isEmpty()) return null;
        var nodes = relays();
        return RitualMatch.find(getLevel(), getPos(), display, r -> fitsOutput(r) && r.cost().entrySet().stream()
                .allMatch(entry -> available(nodes, entry.getKey()) >= entry.getValue()));
    }

    private boolean fitsOutput(Ritual ritual) {
        return output.insertItemInternal(0, ritual.result().copy(), true).isEmpty();
    }

    private long nextPreview;
    private Ritual previewRecipe;

    @Nullable
    public Ritual recipe() {
        if (running()) {
            for (var r : ElementRitualRecipes.ALL) if (activeId.equals(r.id())) return r;
            return null;
        }
        // GUI 闲置时最多每半秒更新一次。法杖启动时始终重新匹配，不使用预览缓存。
        if (getLevel().getGameTime() >= nextPreview) {
            var match = findMatch();
            previewRecipe = match == null ? null : match.recipe();
            nextPreview = getLevel().getGameTime() + 10;
        }
        return previewRecipe;
    }

    private void refreshDisplay() {
        nextPreview = 0;
        if (isRemote()) return;
        var current = running() ? recipe() : null;
        // 未取走的成品不能遮住下一次仪式的核心，也不能参与核心匹配。
        showingOutput = current == null && input.isEmpty() && !output.isEmpty();
        display = (current != null ? current.core() :
                showingOutput ? output.getStackInSlot(0) : input.getStackInSlot(0)).copy();
    }

    @Override
    public void onLoad() {
        super.onLoad();
        refreshDisplay();
    }

    @Override
    public void onMachinePlaced(@Nullable LivingEntity player, ItemStack stack) {
        var level = getLevel();
        var top = getPos().above();
        if (!level.getBlockState(top).isAir() ||
                !level.setBlockAndUpdate(top, CMBlocks.RITUAL_CROWN.getDefaultState())) {
            level.destroyBlock(getPos(), !(player instanceof Player p) || !p.isCreative());
        }
    }

    @Override
    public void onMachineRemoved() {
        var level = getLevel();
        if (level.isClientSide) return;
        if (level.getBlockState(getPos().above()).is(CMBlocks.RITUAL_CROWN.get()))
            level.removeBlock(getPos().above(), false);
        clearInventory(input.storage);
        clearInventory(output.storage);
        detonate();
    }

    // 仅真实拆除触发。GT 重新匹配、旋转、区块卸载同样可能令结构失效，不能据此引爆。
    public void detonate() {
        if (!running() || isRemote()) return;
        activeId = "";
        elapsed = 0;
        origins = new long[0];
        markDirty();
        var pos = getPos();
        var level = getLevel();
        if (level.getBlockState(pos).is(getDefinition().getBlock())) level.removeBlock(pos, false);
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8.0F,
                Level.ExplosionInteraction.BLOCK);
    }

    public List<ElementRelayBlockEntity> relays() {
        List<ElementRelayBlockEntity> nodes = new ArrayList<>(4);
        for (var corner : CORNERS) {
            var pos = getPos().offset(corner);
            if (getLevel().hasChunkAt(pos) && getLevel().getBlockEntity(pos) instanceof ElementRelayBlockEntity relay)
                nodes.add(relay);
        }
        return nodes;
    }

    @Override
    public InteractionResult onTraitUse(BlockState state, Level level, BlockPos pos, Player player,
                                        InteractionHand hand, BlockHitResult hit) {
        if (!player.isShiftKeyDown() && MachineOwner.canOpenOwnerMachine(player, this)) {
            var held = player.getItemInHand(hand);
            if (held.getItem() instanceof WandOfTheForestItem) {
                if (!level.isClientSide) start(player);
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!level.isClientSide && held.isEmpty() && !output.isEmpty()) {
                player.getInventory().placeItemBackInInventory(output.storage.extractItem(0, 64, false));
                return InteractionResult.CONSUME;
            }
        }
        return super.onTraitUse(state, level, pos, player, hand, hit);
    }

    /** 功能花仅代替法杖触发，不绕过结构、材料、输出和共享节点检查。 */
    public void tryStartFromRose() {
        if (!isRemote() && !running() && isWorkingEnabled() && isFormed() && !input.isEmpty()) start(null);
    }

    private void start(@Nullable Player player) {
        var nodes = relays();
        if (!isFormed() || nodes.size() != 4 ||
                !getLevel().getBlockState(getPos().above()).is(CMBlocks.RITUAL_CROWN.get())) {
            if (player != null) player.displayClientMessage(incomplete.translate(), true);
            return;
        }
        if (running() || !isWorkingEnabled()) {
            if (player != null) player.displayClientMessage(busy.translate(), true);
            return;
        }
        refreshDisplay();
        var match = findMatch();
        if (match == null) {
            if (player != null) player.displayClientMessage(noCore.translate(), true);
            return;
        }
        var r = match.recipe();
        if (!fitsOutput(r)) {
            if (player != null) player.displayClientMessage(outputBlocked.translate(), true);
            return;
        }
        for (var node : nodes) {
            for (var corner : CORNERS) {
                var other = node.getBlockPos().subtract(corner);
                if (getLevel().hasChunkAt(other) &&
                        MetaMachine.getMachine(getLevel(), other) instanceof ElementRitualAltar altar &&
                        altar.running()) {
                    if (player != null) player.displayClientMessage(shared.translate(), true);
                    return;
                }
            }
        }

        // 预检与提交在同一次服务端交互内完成。任何缺口都不会扣料。
        boolean enough = match.missing().isEmpty();
        if (!enough) {
            if (player == null) return;
            match.missing().forEach((ingredient, count) -> {
                var choices = ingredient.getItems();
                player.sendSystemMessage(shortage.translate(choices.length == 1 ? choices[0].getHoverName() :
                        seeds.translate(), count));
            });
        }
        for (var entry : r.cost().entrySet()) {
            int available = available(nodes, entry.getKey());
            if (available < entry.getValue()) {
                if (player == null) return;
                player.sendSystemMessage(
                        shortage.translate(FlowerElements.name(entry.getKey()), entry.getValue() - available));
                enough = false;
            }
        }
        if (!enough) return;
        // 沿用旧仪式的流浪商人献祭范围，所有库存和输出检查通过后才消耗实体。
        if (r.trader()) {
            var center = Vec3.atBottomCenterOf(getPos());
            var traders = getLevel().getEntitiesOfClass(WanderingTrader.class, new AABB(center, center).inflate(3),
                    WanderingTrader::isAlive);
            if (traders.isEmpty()) {
                if (player != null) player.displayClientMessage(traderRequired.translate(), true);
                return;
            }
            var trader = traders.get(0);
            trader.stopRiding();
            trader.ejectPassengers();
            trader.discard();
        }
        activeId = r.id();
        elapsed = 0;
        origins = match.sources().keySet().stream().mapToLong(stand -> stand.getBlockPos().asLong()).toArray();
        input.storage.extractItem(0, r.core().getCount(), false);
        match.sources().forEach((stand, count) -> stand.extract(count, false));
        refreshDisplay();
        setStatus(WorkLogic.Status.WORKING);
        workLogic.updateTickSubscription();
        markDirty();
        if (player != null) player.displayClientMessage(danger.translate(), true);
    }

    private static int available(List<ElementRelayBlockEntity> nodes, RuneElementType type) {
        int sum = 0;
        for (var relay : nodes) if (relay.element() == type) sum += relay.stored();
        return sum;
    }

    @Override
    public boolean keepSubscribing() {
        return running();
    }

    @Override
    public int getProgress() {
        return elapsed;
    }

    @Override
    public int getMaxProgress() {
        var r = running() ? recipe() : null;
        return r == null ? 0 : ABSORB + r.ticks();
    }

    // 使用累计值的差，保证不能整除时最后一刻也恰好扣完整笔元素。
    private static int charge(long total, int t, int duration) {
        return (int) (total * (t + 1) / duration - total * t / duration);
    }

    @Override
    public void serverRunningTick() {
        if (!running() || !isFormed()) return;
        var r = recipe();
        if (r == null) return;
        var nodes = relays();
        if (nodes.size() != 4) return;
        int tick = elapsed - ABSORB;
        // 在最后一次扣费前复核，避免旧存档或外部修改造成成品被覆盖。
        if (tick == r.ticks() - 1 && !fitsOutput(r)) {
            setWaiting(outputBlocked.translate());
            return;
        }
        if (tick >= 0) {
            for (var entry : r.cost().entrySet()) {
                int lack = charge(entry.getValue(), tick, r.ticks()) - available(nodes, entry.getKey());
                if (lack > 0) {
                    setWaiting(shortage.translate(FlowerElements.name(entry.getKey()), lack));
                    return;
                }
            }
            for (var entry : r.cost().entrySet()) {
                int due = charge(entry.getValue(), tick, r.ticks());
                for (var relay : nodes) {
                    if (due == 0) break;
                    due -= relay.extract(entry.getKey(), due, false);
                }
            }
        }
        if (!workLogic.isWorking()) setStatus(WorkLogic.Status.WORKING);
        if (++elapsed >= ABSORB + r.ticks()) {
            activeId = "";
            origins = new long[0];
            elapsed = 0;
            output.insertItemInternal(0, r.result().copy(), false);
            refreshDisplay();
            setStatus(WorkLogic.Status.IDLE);
        }
        markDirty();
    }

    @Override
    public ModularUI createUI(Player player) {
        return new ModularUI(230, 258, this, player).widget(new FancyMachineUIWidget(this, 230, 258));
    }

    @Override
    public Widget createUIWidget() {
        var group = new WidgetGroup(0, 0, 216, 156);
        var panel = new WidgetGroup(4, 2, 208, 122);
        panel.setBackground(GuiTextures.DISPLAY);
        panel.addWidget(new ComponentPanelWidget(4, 4, lines -> {
            lines.add(isFormed() ? danger.translate() : incomplete.translate());
            var nodes = relays();
            var r = recipe();
            if (r == null) {
                for (var node : nodes) lines.add(ElementRelayBlockEntity.status(node.element(), node.stored()));
            } else {
                lines.add(r.result().getHoverName());
                if (r.trader() && !running()) lines.add(traderRequired.translate());
                for (var entry : r.cost().entrySet()) {
                    long total = entry.getValue();
                    long due = total - total * Math.max(0, elapsed - ABSORB) / r.ticks();
                    lines.add(requirement.translate(FlowerElements.name(entry.getKey()),
                            available(nodes, entry.getKey()), due));
                }
            }
            if (!running() && r != null && !fitsOutput(r)) lines.add(outputBlocked.translate());
            else if (!running()) lines.add(showingOutput ? collect.translate() : ready.translate());
            else if (elapsed < ABSORB) lines.add(absorbing.translate());
            else lines.add(remaining.translate((getMaxProgress() - elapsed + 19) / 20));
        }).setMaxWidthLimit(200));
        group.addWidget(panel);
        group.addWidget(new SlotWidget(input.storage, 0, 68, 131, true, true).setBackground(GuiTextures.SLOT));
        group.addWidget(new SlotWidget(output.storage, 0, 130, 131, true, false).setBackground(GuiTextures.SLOT));
        group.addWidget(new ProgressWidget(() -> (double) elapsed / Math.max(1, getMaxProgress()),
                96, 132, 24, 16, GuiTextures.PROGRESS_BAR_ARROW));
        return group;
    }
}
