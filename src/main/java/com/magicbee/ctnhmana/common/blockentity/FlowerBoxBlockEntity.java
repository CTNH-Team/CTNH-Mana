package com.magicbee.ctnhmana.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.hollingsworth.arsnouveau.api.client.ITooltipProvider;
import com.magicbee.ctnhmana.common.blockentity.flower.AnattaLotusBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.flower.TulpenmanieBlockEntity;
import com.magicbee.ctnhmana.common.flowerbox.FlowerElements;
import com.magicbee.ctnhmana.common.item.rune.RuneElementType;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;
import vazkii.botania.api.BotaniaAPI;
import vazkii.botania.api.block.Bound;
import vazkii.botania.api.block.WandBindable;
import vazkii.botania.api.block_entity.GeneratingFlowerBlockEntity;
import vazkii.botania.api.block_entity.SpecialFlowerBlockEntity;
import vazkii.botania.common.block.block_entity.BotaniaBlockEntity;
import vazkii.botania.common.block.flower.generating.HydroangeasBlockEntity;

import java.util.List;

import static vazkii.botania.common.block.flower.generating.FluidGeneratorBlockEntity.TAG_COOLDOWN;
import static vazkii.botania.common.block.flower.generating.HydroangeasBlockEntity.TAG_PASSIVE_DECAY_TICKS;

public class FlowerBoxBlockEntity extends BotaniaBlockEntity implements ITooltipProvider, WandBindable {

    public static final int CAPACITY = 1_000_000;
    private static final int LINK_RANGE = 8;
    private static final String SAVED_FLOWER = "ctnhmana:boxed_flower";
    private static final ThreadLocal<FlowerBoxBlockEntity> ACTIVE = new ThreadLocal<>();

    @CN("先清空当前元素才能切换。取出花后，潜行空手右键可清空。")
    @EN("Drain the current element first. Remove the flower, then sneak-use the empty box to discard its contents.")
    public static Lang locked;

    @CN("等待浴火重生")
    @EN("Waiting for rebirth")
    public static Lang dormant;

    @CN("元素能量中继节点  [%s, %s, %s]")
    @EN("Elemental energy relay  [%s, %s, %s]")
    public static Lang connected;

    @CN("已解除中继绑定")
    @EN("Relay unlinked")
    public static Lang disconnected;

    @CN("请选择距花格箱 8 格以内的元素能量中继节点")
    @EN("Select an elemental energy relay within 8 blocks of the flower box.")
    public static Lang invalidRelay;

    @CN("中继节点已满或储存了其他元素")
    @EN("Relay full or storing a different element")
    public static Lang blockedRelay;

    private ItemStack flower = ItemStack.EMPTY;
    private RuneElementType element;
    private int stored;
    private int recovery;
    private BlockPos relayPos;
    private boolean dirtyStorage;
    private long lastProduction = -1;
    private boolean expired;
    private ItemStack remains = ItemStack.EMPTY;
    private BlockEntity plant;
    private CompoundTag pending;

    public FlowerBoxBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private boolean inRange(BlockPos pos) {
        return !worldPosition.equals(pos) && worldPosition.distSqr(pos) <= LINK_RANGE * LINK_RANGE;
    }

    @Override
    public boolean canSelect(Player player, ItemStack wand, BlockPos pos, Direction side) {
        return player.mayUseItemAt(pos, side, wand);
    }

    @Override
    public boolean bindTo(Player player, ItemStack wand, BlockPos pos, Direction side) {
        if (level == null || !inRange(pos) || !level.hasChunkAt(pos) ||
                !(level.getBlockEntity(pos) instanceof ElementRelayBlockEntity)) {
            if (level != null && !level.isClientSide) player.displayClientMessage(invalidRelay.translate(), true);
            return false;
        }
        if (!level.isClientSide) {
            relayPos = pos.equals(relayPos) ? null : pos.immutable();
            player.displayClientMessage(relayPos == null ? disconnected.translate() :
                    connected.translate(pos.getX(), pos.getY(), pos.getZ()), true);
            update();
        }
        return true;
    }

    @Override
    @Nullable
    public BlockPos getBinding() {
        return relayPos;
    }

    private void transferToRelay() {
        // 不加载目标区块。区块卸载时保留绑定，确认节点被拆除后才清理。
        if (relayPos == null || !level.hasChunkAt(relayPos)) return;
        if (!(level.getBlockEntity(relayPos) instanceof ElementRelayBlockEntity relay)) {
            relayPos = null;
            dirtyStorage = true;
        } else if (stored > 0) {
            int moved = relay.receive(element, stored);
            stored -= moved;
            if (moved > 0) dirtyStorage = true;
        }
    }

    /** 仅在内部花的同步调用栈中有效。普通种植的花不会从位置反查或绑定相邻花格箱。 */
    public static FlowerBoxBlockEntity host(BlockEntity flower) {
        var box = ACTIVE.get();
        return box != null && box.plant == flower ? box : null;
    }

    public static FlowerBoxBlockEntity tickingAt(Level level, BlockPos pos) {
        var box = ACTIVE.get();
        return box != null && box.level == level && box.worldPosition.equals(pos) ? box : null;
    }

    public ItemStack flower() {
        return flower;
    }

    public RuneElementType element() {
        return element;
    }

    public int stored() {
        return stored;
    }

    public boolean recovering() {
        return recovery > 0;
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, 0.25, 0);
    }

    /** 仪式只能按相同元素取用，没有外部 Mana 或元素输入接口。 */
    public int extract(RuneElementType type, int amount, boolean simulate) {
        if (type != element || amount <= 0 || level == null || level.isClientSide) return 0;
        int taken = Math.min(amount, stored);
        if (!simulate && taken > 0) {
            stored -= taken;
            update();
        }
        return taken;
    }

    public void insert(Player player, ItemStack held, List<RuneElementType> choices) {
        if (!flower.isEmpty() || choices.isEmpty()) return;
        if (stored > 0 && !choices.contains(element)) {
            player.displayClientMessage(locked.translate(), true);
            return;
        }
        flower = held.copyWithCount(1);
        var saved = flower.getTagElement(SAVED_FLOWER);
        if (saved != null) {
            pending = saved.getCompound("State").copy();
            recovery = saved.getInt("Recovery");
            flower.removeTagKey(SAVED_FLOWER);
        }
        if (!createPlant(player)) {
            flower = ItemStack.EMPTY;
            pending = null;
            recovery = 0;
            return;
        }
        if (element == null || !choices.contains(element)) element = choices.get(0);
        held.shrink(1);
        update();
        player.displayClientMessage(FlowerElements.name(element), true);
    }

    public void cycle(Player player) {
        if (stored != 0) {
            player.displayClientMessage(locked.translate(), true);
            return;
        }
        // 空箱可预选，避免被动花插入后立刻产出，来不及选择第二种元素。
        var choices = flower.isEmpty() ? List.of(RuneElementType.values()) : FlowerElements.of(flower);
        if (choices.isEmpty()) return;
        int previous = element == null ? -1 : choices.indexOf(element);
        element = choices.get((previous + 1) % choices.size());
        player.displayClientMessage(FlowerElements.name(element), true);
        update();
    }

    public ItemStack removeFlower() {
        if (flower.isEmpty()) return ItemStack.EMPTY;
        var result = flower;
        // 取出时保留燃料、年龄、冷却和重生计时，避免反复插拔重置生命周期。
        if (plant != null || pending != null) {
            var saved = result.getOrCreateTagElement(SAVED_FLOWER);
            var state = plant == null ? pending : savePlant();
            saved.put("State", state);
            saved.putInt("Recovery", recovery);
            // 植物魔法的耐久条与普通种植只读取 BlockEntityTag，不读取花格箱的私有存档。
            if (state.contains(TAG_PASSIVE_DECAY_TICKS)) {
                var itemData = result.getOrCreateTagElement("BlockEntityTag");
                itemData.putInt(TAG_PASSIVE_DECAY_TICKS, state.getInt(TAG_PASSIVE_DECAY_TICKS));
                if (state.contains(TAG_COOLDOWN)) itemData.putInt(TAG_COOLDOWN, state.getInt(TAG_COOLDOWN));
            }
        }
        clearPlant();
        flower = ItemStack.EMPTY;
        pending = null;
        recovery = 0;
        update();
        return result;
    }

    private boolean createPlant(@Nullable Player placer) {
        if (!(flower.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof EntityBlock block)) {
            return false;
        }
        var state = item.getBlock().defaultBlockState();
        var candidate = block.newBlockEntity(worldPosition, state);
        if (!(candidate instanceof GeneratingFlowerBlockEntity)) {
            if (candidate != null) candidate.setRemoved();
            return false;
        }
        plant = candidate;
        plant.setLevel(level);
        // 放置回调和设置绑定也可能触发 sync，必须与 tick 使用同样的隔离范围。
        var previous = ACTIVE.get();
        ACTIVE.set(this);
        try {
            initializePlant(placer, state);
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
        return true;
    }

    private void initializePlant(@Nullable Player placer, BlockState state) {
        // 原花 tick 已经负责衰老。只在装入时接续寿命，避免重复扣减或通过插拔刷新寿命。
        var itemData = flower.getTagElement("BlockEntityTag");
        if (plant instanceof GeneratingFlowerBlockEntity && itemData != null &&
                itemData.contains(TAG_PASSIVE_DECAY_TICKS)) {
            var data = pending == null ? plant.saveWithoutMetadata() : pending;
            int age = Math.max(data.getInt(TAG_PASSIVE_DECAY_TICKS), itemData.getInt(TAG_PASSIVE_DECAY_TICKS));
            // 部分附属在超过寿命的下一 tick 才枯萎，不能把超限计数截回寿命上限。
            data.putInt(TAG_PASSIVE_DECAY_TICKS, Mth.clamp(age, 0, Integer.MAX_VALUE - 1));
            if (pending == null && plant instanceof HydroangeasBlockEntity && itemData.contains(TAG_COOLDOWN)) {
                data.putInt(TAG_COOLDOWN, itemData.getInt(TAG_COOLDOWN));
            }
            if (pending == null) plant.load(data);
        }
        if (pending != null) {
            plant.load(pending);
            if (plant instanceof AnattaLotusBlockEntity lotus) lotus.restoreBoxCycle(pending.getBoolean("BoxRebirth"));
            pending = null;
        } else if (plant instanceof GeneratingFlowerBlockEntity generating && placer != null) {
            generating.setPlacedBy(level, worldPosition, state, placer, flower);
        }
        if (plant instanceof GeneratingFlowerBlockEntity generating) {
            // Botania 的未绑定哨兵会跳过首次自动寻找发射器。
            generating.setBindingPos(Bound.UNBOUND_POS);
        }
    }

    public void wither(ItemStack replacement) {
        expired = true;
        remains = replacement;
    }

    public void awaitRebirth(int ticks) {
        recovery = ticks;
        update();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FlowerBoxBlockEntity box) {
        if (!(level instanceof ServerLevel server)) return;
        // 即使已取出花朵，箱内剩余库存仍然可以转出。
        if (level.getGameTime() % 5 == 0) {
            box.transferToRelay();
            if (box.dirtyStorage) box.update();
        }
        if (box.flower.isEmpty() || box.element == null) return;
        if (box.plant == null && (box.pending == null || !box.createPlant(null))) return;
        if (box.recovery > 0) {
            box.setChanged();
            if (--box.recovery > 0) return;
            box.clearPlant();
            if (!box.createPlant(null)) return;
            if (box.plant instanceof AnattaLotusBlockEntity lotus) lotus.burnAround(server, pos, 3);
            box.update();
        }
        box.tickPlant(server);
    }

    private void tickPlant(ServerLevel server) {
        // 花实体不加入世界的 BE 列表。只有花格箱驱动它，原花的环境扫描仍针对真实世界。
        var previous = ACTIVE.get();
        ACTIVE.set(this);
        try {
            if (plant instanceof GeneratingFlowerBlockEntity generating) {
                SpecialFlowerBlockEntity.commonTick(server, worldPosition, plant.getBlockState(), generating);
                int produced = generating instanceof TulpenmanieBlockEntity tulip ?
                        tulip.generatedMana() : generating.getMana();
                int moved = absorb(produced);
                if (moved > 0) generating.addMana(-moved);
            }
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
        if (expired) {
            clearPlant();
            flower = remains;
            remains = ItemStack.EMPTY;
            expired = false;
            update();
        }
        setChanged();
    }

    private int absorb(int available) {
        if (stored >= CAPACITY) return 0;
        int moved = Math.min(CAPACITY - stored, Math.max(0, available));
        stored += moved;
        if (moved > 0) {
            lastProduction = level.getGameTime();
            dirtyStorage = true;
        }
        return moved;
    }

    private void clearPlant() {
        if (plant != null) plant.setRemoved();
        plant = null;
    }

    private CompoundTag savePlant() {
        var tag = plant.saveWithoutMetadata();
        if (plant instanceof AnattaLotusBlockEntity lotus) tag.putBoolean("BoxRebirth", lotus.rebirth);
        return tag;
    }

    @Override
    public void setRemoved() {
        if (plant != null) pending = savePlant();
        clearPlant();
        super.setRemoved();
    }

    private void update() {
        setChanged();
        dirtyStorage = false;
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        long before = lastProduction;
        super.onDataPacket(net, packet);
        // 中继可能在同步前已取走全部产出，按生产时刻而非净库存变化触发工作粒子。
        if (level == null || !level.isClientSide || lastProduction == before || element == null ||
                flower.isEmpty() || recovering()) return;
        int color = FlowerElements.color(element);
        float red = (color >> 16 & 255) / 255F;
        float green = (color >> 8 & 255) / 255F;
        float blue = (color & 255) / 255F;
        // 在花冠两侧生成植物魔法原生星芒，粒子数量不随单次产量膨胀。
        double angle = level.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < 2; i++, angle += Math.PI) {
            double radius = 0.16 + level.random.nextDouble() * 0.14;
            BotaniaAPI.instance().sparkleFX(level,
                    worldPosition.getX() + 0.5 + Math.cos(angle) * radius,
                    worldPosition.getY() + 0.58 + level.random.nextDouble() * 0.42,
                    worldPosition.getZ() + 0.5 + Math.sin(angle) * radius,
                    red, green, blue, 0.45F + level.random.nextFloat() * 0.35F, 5);
        }
    }

    // 客户端只需要显示数据。真实花朵的完整状态只在存盘时序列化。
    @Override
    public void writePacketNBT(CompoundTag tag) {
        tag.put("Flower", flower.save(new CompoundTag()));
        if (element != null) tag.putString("Element", element.getSerializedName());
        tag.putInt("Stored", stored);
        tag.putInt("Recovery", recovery);
        if (relayPos != null) tag.putLong("Relay", relayPos.asLong());
        tag.putLong("LastProduction", lastProduction);
    }

    @Override
    public void readPacketNBT(CompoundTag tag) {
        flower = ItemStack.of(tag.getCompound("Flower"));
        element = null;
        for (var type : RuneElementType.values()) {
            if (type.getSerializedName().equals(tag.getString("Element"))) element = type;
        }
        // 旧存档多出的库存只出不进，避免降低容量时丢失已产出的元素。
        stored = element == null ? 0 : Mth.clamp(tag.getInt("Stored"), 0, 10_000_000);
        recovery = Math.max(0, tag.getInt("Recovery"));
        relayPos = tag.contains("Relay") ? BlockPos.of(tag.getLong("Relay")) : null;
        if (relayPos != null && !inRange(relayPos)) relayPos = null;
        lastProduction = tag.contains("LastProduction") ? tag.getLong("LastProduction") : -1;
        dirtyStorage = false;
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (plant != null) tag.put("Plant", savePlant());
        else if (pending != null) tag.put("Plant", pending.copy());
    }

    @Override
    public void load(CompoundTag tag) {
        clearPlant();
        super.load(tag);
        pending = tag.contains("Plant") ? tag.getCompound("Plant").copy() : null;
    }

    @Override
    public void getTooltip(List<Component> tooltip) {
        if (!flower.isEmpty()) tooltip.add(flower.getHoverName());
        if (element != null) tooltip.add(FlowerElements.name(element).append("  " + stored + " / " + CAPACITY));
        if (recovering()) tooltip.add(dormant.translate());
        var choices = FlowerElements.of(flower);
        if (choices.size() > 1) tooltip.add(FlowerElements.choices(choices));
        if (relayPos != null) {
            tooltip.add(connected.translate(relayPos.getX(), relayPos.getY(), relayPos.getZ()));
            if (level != null && level.hasChunkAt(relayPos) &&
                    level.getBlockEntity(relayPos) instanceof ElementRelayBlockEntity relay &&
                    (relay.stored() == ElementRelayBlockEntity.CAPACITY ||
                            (relay.element() != null && element != null && relay.element() != element))) {
                tooltip.add(blockedRelay.translate());
            }
        }
    }
}
