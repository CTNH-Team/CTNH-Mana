package com.magicbee.ctnhmana.common.machine;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.UITemplate;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.machine.feature.IInteractedMachine;
import com.gregtechceu.gtceu.api.machine.feature.IMachineLife;
import com.gregtechceu.gtceu.api.machine.feature.IUIMachine;
import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.common.world.ForgeChunkManager;

import appeng.api.config.Actionable;
import appeng.api.features.IPlayerRegistry;
import appeng.api.networking.GridFlags;
import appeng.api.networking.GridHelper;
import appeng.api.networking.IGridConnection;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IManagedGridNode;
import com.magicbee.ctnhmana.common.item.equipment.HyperlinkCardItem;
import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.blockentity.SubspaceTunnelBlockEntity;
import com.magicbee.ctnhmana.common.blocks.SubspaceTunnelBlock;
import com.magicbee.ctnhmana.common.entity.NullInterference;
import com.magicbee.ctnhmana.data.HyperlinkDestinations;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.EnumSet;

public class SubspaceTunnelMachine extends MetaMachine implements IMachineLife, IUIMachine, IInteractedMachine,
        HyperlinkDestinations.Destination {

    private static final int POWER = 1000;

    @CN("剩余 %s 秒")
    @EN("%s s remaining")
    public static Lang remaining;
    @CN("1000 AE/t · 16 频道")
    @EN("1,000 AE/t · 16 channels")
    public static Lang supply;
    @CN("已绑定的超链接卡")
    @EN("Linked Hyperlink Card")
    public static Lang singularity;
    @CN("等待超链接卡")
    @EN("Insert a Hyperlink Card")
    public static Lang emptySlot;
    @CN("未连接")
    @EN("Offline")
    public static Lang disconnected;
    @CN("访问点已连接")
    @EN("Access point linked")
    public static Lang linked;

    @Persisted
    private long expires;
    private boolean ticketRequested;
    @Persisted
    private final CustomItemStackHandler slot = new CustomItemStackHandler() {

        @Override
        public int getSlotLimit(int index) {
            return 1;
        }
    };
    private IManagedGridNode managed;
    private IGridConnection bridge;

    public SubspaceTunnelMachine(IMachineBlockEntity holder) {
        super(holder);
        slot.setFilter(HyperlinkCardItem::isBound);
        slot.setOnContentsChanged(() -> {
            HyperlinkDestinations.update(this);
            markDirty();
            reconnect();
        });
    }

    public void summon(ServerPlayer player, int duration) {
        setOwnerUUID(player.getUUID());
        expires = player.serverLevel().getGameTime() + duration;
        forceChunk(player.serverLevel(), true);
        markDirty();
    }

    private void forceChunk(ServerLevel level, boolean enable) {
        var pos = getPos();
        ForgeChunkManager.forceChunk(level, CTNHMana.MODID, pos, pos.getX() >> 4, pos.getZ() >> 4, enable, true);
        ticketRequested = enable;
    }

    @Override
    public void loadCustomPersistedData(CompoundTag tag) {
        super.loadCustomPersistedData(tag);
        // 兼容旧的同名普通方块，保留奇点和原本的绝对失效时间。
        if (tag.hasUUID("Summoner")) {
            setOwnerUUID(tag.getUUID("Summoner"));
            expires = tag.getLong("Expires");
            if (tag.contains("Singularity")) slot.deserializeNBT(tag.getCompound("Singularity"));
        }
    }

    @Override
    public boolean shouldOpenUI(Player player, InteractionHand hand, BlockHitResult hit) {
        return !player.isSpectator() && player.getUUID().equals(getOwnerUUID());
    }

    @Override
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos, Player player,
                                   InteractionHand hand, BlockHitResult hit) {
        var held = player.getItemInHand(hand);
        if (hit.getDirection() != Direction.UP || !shouldOpenUI(player, hand, hit) ||
                (!held.isEmpty() && !slot.isItemValid(0, held)))
            return InteractionResult.PASS;
        if (!world.isClientSide) {
            if (held.isEmpty()) player.setItemInHand(hand, slot.extractItem(0, 1, false));
            else if (slot.insertItem(0, held.copyWithCount(1), false).isEmpty()) held.shrink(1);
        }
        return InteractionResult.sidedSuccess(world.isClientSide);
    }

    @Override
    public ModularUI createUI(Player player) {
        var display = new WidgetGroup(7, 19, 132, 54);
        display.setBackground(GuiTextures.DISPLAY);
        display.addWidget(new ComponentPanelWidget(5, 5, lines -> {
            lines.add((slot.getStackInSlot(0).isEmpty() ? emptySlot : bridge == null ? disconnected : linked)
                    .translate());
            lines.add(remaining.translate(Math.max(0, expires - getLevel().getGameTime() + 19) / 20));
            lines.add(supply.translate());
        }).setMaxWidthLimit(122));
        return new ModularUI(176, 166, this, player)
                .background(GuiTextures.BACKGROUND)
                .widget(new LabelWidget(7, 6, getBlockState().getBlock().getDescriptionId()))
                .widget(display)
                .widget(new SlotWidget(slot, 0, 146, 37, true, true)
                        .setBackground(GuiTextures.SLOT).setHoverTooltips(singularity.translate()))
                .widget(UITemplate.bindPlayerInventory(player.getInventory(), GuiTextures.SLOT, 7, 82, true));
    }

    public @Nullable IGridNode gridNode() {
        return managed == null ? null : managed.getNode();
    }

    @Override
    public boolean hasLinkedCard() {
        return getLevel() instanceof ServerLevel level && level.getGameTime() < expires &&
                getOwnerUUID() != null && HyperlinkCardItem.isBound(slot.getStackInSlot(0));
    }

    @Override
    public void onLoad() {
        super.onLoad();
        HyperlinkDestinations.update(this);
        if (getLevel() instanceof ServerLevel) subscribeServerTick(this::tickTunnel);
    }

    private void tickTunnel() {
        if (!(getLevel() instanceof ServerLevel server)) return;
        var owner = getOwnerUUID();
        var worldPosition = getPos();
        var state = getBlockState();
        boolean occupied = !slot.getStackInSlot(0).isEmpty();
        if (state.getValue(SubspaceTunnelBlock.OCCUPIED) != occupied) {
            server.setBlock(worldPosition, state.setValue(SubspaceTunnelBlock.OCCUPIED, occupied),
                    Block.UPDATE_CLIENTS);
        }
        long now = server.getGameTime();
        if (now >= expires || owner == null) {
            server.sendParticles(ParticleTypes.PORTAL, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                    worldPosition.getZ() + 0.5, 52, 0.45, 0.45, 0.45, 0.2);
            server.removeBlock(worldPosition, false);
            return;
        }
        // 旧存档首次运行时补票，避免在区块反序列化期间再次同步请求该区块。
        if (!ticketRequested) forceChunk(server, true);
        // 在首次服务端 tick 创建节点，避免区块尚未加载完成就触发邻接检查。
        if (managed == null) {
            managed = GridHelper
                    .createManagedNode((SubspaceTunnelBlockEntity) getHolder(), (tunnel, node) -> markDirty())
                    .setInWorldNode(true).setExposedOnSides(EnumSet.allOf(Direction.class))
                    .setFlags(GridFlags.DENSE_CAPACITY).setIdlePowerUsage(0)
                    .setVisualRepresentation(getBlockState().getBlock());
            managed.setOwningPlayerId(IPlayerRegistry.getMapping(server).getPlayerId(owner));
            managed.create(server, worldPosition);
            reconnect();
        } else if (now % 10 == 0) {
            reconnect();
        }
        managed.ifPresent(grid -> {
            grid.getEnergyService().injectPower(POWER, Actionable.MODULATE);
        });
    }

    /** 本地线缆始终由世界节点管理。取出卡片时只拆除本机创建的远程连接。 */
    private void reconnect() {
        if (!(getLevel() instanceof ServerLevel server) || managed == null || !managed.isReady()) return;
        var node = managed.getNode();
        var remote = NullInterference.active(server, getPos()) ? null :
                HyperlinkCardItem.resolve(server, slot.getStackInSlot(0));
        if (bridge != null) {
            if (node.getConnections().contains(bridge)) {
                if (bridge.getOtherSide(node) == remote) return;
                bridge.destroy();
            }
            bridge = null;
        }
        if (remote == null || !remote.isActive()) return;
        for (var connection : node.getConnections()) {
            if (connection.getOtherSide(node) == remote) return;
        }
        bridge = GridHelper.createConnection(node, remote);
    }

    public void disconnect() {
        if (managed != null) managed.destroy();
        managed = null;
        bridge = null;
    }

    /** 到期与拆除共用归还逻辑。卸载只断网，卡片仍留在存档中。 */
    @Override
    public void onMachineRemoved() {
        if (!(getLevel() instanceof ServerLevel server)) return;
        HyperlinkDestinations.remove(this);
        forceChunk(server, false);
        var owner = getOwnerUUID();
        disconnect();
        var stack = slot.extractItem(0, 1, false);
        if (stack.isEmpty()) return;
        var player = owner == null ? null : server.getServer().getPlayerList().getPlayer(owner);
        if (player != null && player.isAlive()) player.getInventory().placeItemBackInInventory(stack);
        else Block.popResource(server, getPos(), stack);
    }

    @Override
    public void onUnload() {
        disconnect();
        super.onUnload();
    }
}
