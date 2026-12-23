package com.magicbee.ctnhmana.common.kinetics;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RangedWrapper;

import appeng.api.storage.MEStorage;
import appeng.capabilities.Capabilities;
import appeng.me.storage.ExternalStorageFacade;
import com.magicbee.ctnhmana.mixin.create.DeployerFakePlayerAccessor;
import com.magicbee.ctnhmana.mixin.minecraft.ItemEntityAccessor;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import static com.simibubi.create.content.kinetics.base.DirectionalKineticBlock.FACING;

public class SeerHandBlockEntity extends DeployerBlockEntity {

    // 传送带按加工点向上查找机械手。仅登记向下且偏移过的机械手，不扫描附近方块。
    private static final Map<Level, Map<BlockPos, LinkedHashSet<BlockPos>>> BELT_TARGETS = new WeakHashMap<>();
    private BlockPos registeredTarget;
    private BlockPos localOffset = BlockPos.ZERO;
    private BlockState lastState;
    private boolean full;
    private int usedSlots;
    private int storedCount;
    private boolean storageChanged = true;
    private final ItemStackHandler storage = new ItemStackHandler(64) {

        @Override
        protected void onContentsChanged(int slot) {
            storageChanged = true;
            setChanged();
        }
    };
    // 内仓只保留一份标准 Forge 库存，AE 直接使用存储总线自带的物品适配器。
    private LazyOptional<MEStorage> meStorage = LazyOptional.of(() -> ExternalStorageFacade.of(storage));
    private LazyOptional<IItemHandler> input = LazyOptional.of(this::armInput);

    private IItemHandler armInput() {
        return new RangedWrapper(storage, 0, storage.getSlots()) {

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }

            @Override
            public void setStackInSlot(int slot, ItemStack stack) {}
        };
    }

    ItemStack deposit(ItemStack stack) {
        return ItemHandlerHelper.insertItemStacked(storage, stack.copy(), false);
    }

    Component contentsText() {
        if (storageChanged && level instanceof ServerLevel) updateFull();
        return SeerHandBlock.seerContents.translate(usedSlots, storedCount);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip, sneaking);
        tooltip.add(contentsText().copy().withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    public SeerHandBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public BlockPos defaultTarget() {
        return worldPosition.relative(getBlockState().getValue(FACING), 2);
    }

    public BlockPos target() {
        return defaultTarget().offset(offset());
    }

    // 以朝向为局部 Z 轴，旋转机械手时目标随之旋转。
    private Direction side() {
        var facing = getBlockState().getValue(FACING);
        return facing.getAxis().isVertical() ? Direction.EAST : facing.getCounterClockWise();
    }

    public BlockPos offset() {
        var facing = getBlockState().getValue(FACING);
        var right = side();
        var up = right.getNormal().cross(facing.getNormal());
        return BlockPos.ZERO.relative(right, localOffset.getX()).offset(up.multiply(localOffset.getY()))
                .relative(facing, localOffset.getZ());
    }

    public boolean setTarget(BlockPos pos) {
        var delta = pos.subtract(defaultTarget());
        if (pos.equals(worldPosition) || !withinCube(delta) ||
                level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos))
            return false;
        var facing = getBlockState().getValue(FACING).getNormal();
        var right = side().getNormal();
        var up = right.cross(facing);
        localOffset = new BlockPos(dot(delta, right), dot(delta, up), dot(delta, facing));
        updateTarget();
        notifyUpdate();
        return true;
    }

    private static boolean withinCube(BlockPos delta) {
        return Math.abs(delta.getX()) <= 2 && Math.abs(delta.getY()) <= 2 && Math.abs(delta.getZ()) <= 2;
    }

    private static int dot(BlockPos a, Vec3i b) {
        return a.getX() * b.getX() + a.getY() * b.getY() + a.getZ() * b.getZ();
    }

    private void updateTarget() {
        lastState = getBlockState();
        if (!(level instanceof ServerLevel)) return;
        unregisterTarget();
        if (player != null) {
            // 换目标时不能把旧方块的破坏进度转移到新方块。
            var access = (DeployerFakePlayerAccessor) player;
            var progress = access.ctnhmana$getProgress();
            if (progress != null) {
                level.destroyBlockProgress(player.getId(), progress.getKey(), -1);
                access.ctnhmana$setProgress(null);
            }
        }
        if (lastState.getValue(FACING) == Direction.DOWN && !localOffset.equals(BlockPos.ZERO)) {
            registeredTarget = target();
            BELT_TARGETS.computeIfAbsent(level, ignored -> new HashMap<>())
                    .computeIfAbsent(registeredTarget, ignored -> new LinkedHashSet<>()).add(worldPosition);
        }
    }

    private void unregisterTarget() {
        if (registeredTarget == null) return;
        var targets = BELT_TARGETS.get(level);
        if (targets != null) {
            var hands = targets.get(registeredTarget);
            if (hands != null && hands.remove(worldPosition) && hands.isEmpty()) targets.remove(registeredTarget);
        }
        registeredTarget = null;
    }

    /** 传送带与置物台优先交给原位置的处理器，其次只选一台已加载的远视者之手。 */
    public static BlockEntityBehaviour findProcessor(BlockGetter world, BlockPos above, BehaviourType<?> type) {
        var original = BlockEntityBehaviour.get(world, above, type);
        if (type != BeltProcessingBehaviour.TYPE || !(world instanceof ServerLevel level)) return original;
        var target = above.below(2);
        if (original != null && (!(original.blockEntity instanceof SeerHandBlockEntity local) ||
                local.target().equals(target)))
            return original;
        var targets = BELT_TARGETS.get(level);
        if (targets == null) return null;
        var hands = targets.get(target);
        if (hands == null) return null;
        for (var pos : hands) {
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof SeerHandBlockEntity hand &&
                    target.equals(hand.target()))
                return hand.processingBehaviour;
        }
        return null;
    }

    @Override
    protected Vec3 getMovementVector() {
        // 父类只识别原版机械手的注册对象。
        return Vec3.atLowerCornerOf(getBlockState().getValue(FACING).getNormal());
    }

    @Override
    public boolean startFistBump(Direction facing) {
        return localOffset.equals(BlockPos.ZERO) && super.startFistBump(facing);
    }

    @Override
    protected void activate() {
        if (level instanceof ServerLevel server && !localOffset.equals(BlockPos.ZERO)) {
            var pos = Vec3.atCenterOf(target()).subtract(getMovementVector().scale(0.5));
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.x, pos.y, pos.z, 8, 0.2, 0.2, 0.2, 0.03);
        }
        var before = player.getMainHandItem().copy();
        super.activate();
        // Create 会把挖掘和攻击掉落直接塞给模拟玩家。手里只保留当前工具，其余归入臂壳。
        if (player == null) return;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            if (i == inventory.selected && stack.is(before.getItem())) {
                // 若拾取物与手中工具堆叠，只把新增部分送回臂壳。
                if (stack.getCount() <= before.getCount()) continue;
                var extra = deposit(stack.split(stack.getCount() - before.getCount()));
                if (!extra.isEmpty()) overflowItems.add(extra);
                continue;
            }
            var left = deposit(stack);
            if (!left.isEmpty()) overflowItems.add(left);
            inventory.setItem(i, ItemStack.EMPTY);
        }
        heldItem = player.getMainHandItem();
        setChanged();
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).inflate(5);
    }

    @Override
    public void tick() {
        if (lastState != getBlockState()) updateTarget();
        if (level instanceof ServerLevel && player != null && getSpeed() != 0 && !redstoneLocked) {
            if (!overflowItems.isEmpty() && (!full || storageChanged)) {
                overflowItems.replaceAll(this::deposit);
                overflowItems.removeIf(ItemStack::isEmpty);
                setChanged();
            }
            if ((level.getGameTime() + worldPosition.asLong()) % 5 == 0 && (!full || storageChanged)) collect();
            if (timer <= 0 && player.getMainHandItem().isEmpty() && !filtering.getFilter().isEmpty()) restock();
        }
        super.tick();
        if (level instanceof ServerLevel && storageChanged) updateFull();
    }

    private void collect() {
        for (var entity : level.getEntitiesOfClass(ItemEntity.class, new AABB(worldPosition).inflate(1))) {
            if (!entity.isAlive() || entity.hasPickUpDelay() ||
                    ((ItemEntityAccessor) entity).ctnhmana$getPickupTarget() != null)
                continue;
            var stack = entity.getItem();
            var left = deposit(stack);
            if (left.isEmpty()) entity.discard();
            else if (left.getCount() != stack.getCount()) entity.setItem(left);
        }
    }

    private void restock() {
        for (int i = 0; i < storage.getSlots(); i++) {
            var stack = storage.getStackInSlot(i);
            if (stack.isEmpty() || !filtering.test(stack)) continue;
            // 每次只取一件供当前动作使用，仓储本身不暴露给漏斗和管道。
            player.setItemInHand(InteractionHand.MAIN_HAND, storage.extractItem(i, 1, false));
            heldItem = player.getMainHandItem();
            sendData();
            return;
        }
    }

    private void updateFull() {
        storageChanged = false;
        boolean nowFull = true;
        int used = 0;
        int count = 0;
        for (int i = 0; i < storage.getSlots(); i++) {
            var stack = storage.getStackInSlot(i);
            if (!stack.isEmpty()) used++;
            count += stack.getCount();
            if (stack.isEmpty() || stack.getCount() < Math.min(stack.getMaxStackSize(), storage.getSlotLimit(i))) {
                nowFull = false;
            }
        }
        if (full == nowFull && usedSlots == used && storedCount == count) return;
        usedSlots = used;
        storedCount = count;
        full = nowFull;
        sendData();
    }

    public boolean isFull() {
        return full;
    }

    void dropStorage() {
        for (int i = 0; i < storage.getSlots(); i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    storage.extractItem(i, Integer.MAX_VALUE, false));
        }
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (side != getBlockState().getValue(FACING)) {
            if (cap == Capabilities.STORAGE) return meStorage.cast();
            if (cap == ForgeCapabilities.ITEM_HANDLER) return input.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        meStorage.invalidate();
        input.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        meStorage = LazyOptional.of(() -> ExternalStorageFacade.of(storage));
        input = LazyOptional.of(this::armInput);
    }

    @Override
    public void invalidate() {
        unregisterTarget();
        super.invalidate();
    }

    @Override
    public void write(CompoundTag tag, boolean clientPacket) {
        super.write(tag, clientPacket);
        tag.put("SeerOffset", NbtUtils.writeBlockPos(localOffset));
        if (clientPacket) {
            tag.putBoolean("SeerFull", full);
            tag.putInt("SeerUsed", usedSlots);
            tag.putInt("SeerCount", storedCount);
        } else tag.put("SeerStorage", storage.serializeNBT());
    }

    @Override
    protected void read(CompoundTag tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        var offset = NbtUtils.readBlockPos(tag.getCompound("SeerOffset"));
        localOffset = withinCube(offset) ? offset : BlockPos.ZERO;
        lastState = null;
        if (clientPacket) {
            full = tag.getBoolean("SeerFull");
            usedSlots = tag.getInt("SeerUsed");
            storedCount = tag.getInt("SeerCount");
        } else if (tag.contains("SeerStorage")) {
            storage.deserializeNBT(tag.getCompound("SeerStorage"));
            storageChanged = true;
        }
    }
}
