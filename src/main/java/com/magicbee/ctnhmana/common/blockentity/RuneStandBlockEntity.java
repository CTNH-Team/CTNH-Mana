package com.magicbee.ctnhmana.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import com.hollingsworth.arsnouveau.api.client.ITooltipProvider;
import org.jetbrains.annotations.Nullable;
import vazkii.botania.common.block.block_entity.BotaniaBlockEntity;

import java.util.List;

public class RuneStandBlockEntity extends BotaniaBlockEntity implements ITooltipProvider {

    public static final int CAPACITY = 64;

    // 手动存取与自动化共用这个槽位，数量变化时才同步展示数据。
    private final ItemStackHandler inventory = new ItemStackHandler(1) {

        @Override
        public int getSlotLimit(int slot) {
            return CAPACITY;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    };
    private LazyOptional<IItemHandler> items = LazyOptional.of(() -> inventory);

    public RuneStandBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ItemStack rune() {
        return inventory.getStackInSlot(0);
    }

    public boolean accepts(ItemStack stack) {
        return inventory.isItemValid(0, stack);
    }

    public int insert(ItemStack stack) {
        var remainder = inventory.insertItem(0, stack.copy(), false);
        return stack.getCount() - remainder.getCount();
    }

    public ItemStack take() {
        return extract(CAPACITY, false);
    }

    public ItemStack extract(int amount, boolean simulate) {
        return inventory.extractItem(0, amount, simulate);
    }

    @Override
    public void getTooltip(List<Component> tooltip) {
        var stack = rune();
        if (!stack.isEmpty()) tooltip.add(stack.getHoverName());
        tooltip.add(Component.literal(stack.getCount() + " / " + CAPACITY));
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, 1, 0);
    }

    @Override
    public void writePacketNBT(CompoundTag tag) {
        tag.put("Inventory", inventory.serializeNBT());
    }

    @Override
    public void readPacketNBT(CompoundTag tag) {
        if (tag.contains("Inventory")) inventory.deserializeNBT(tag.getCompound("Inventory"));
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        return cap == ForgeCapabilities.ITEM_HANDLER ? items.cast() : super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        items.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        items = LazyOptional.of(() -> inventory);
    }
}
