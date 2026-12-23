package com.magicbee.ctnhmana.common.item.equipment;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.ArrayList;
import java.util.List;

public final class DeepCompression {

    private static final int BASE = 10;
    private static final int COOLDOWN = 60 * 20;

    @CN("右键容器，将全部物品装入一颗压缩球。每满 64 件额外消耗 10 点，总消耗最多 5000 点")
    @EN("Use on a container to pack all items into one Compression Orb. Each full 64 items costs 10 extra, capped at 5,000 total")
    public static Lang info;
    @CN("基础消耗 %s 虚境能量 · 冷却 %s 秒")
    @EN("Base cost %s energy · %s s cooldown")
    public static Lang costText;
    @CN("请对可完整取出的非空容器使用，容器内不能有压缩球")
    @EN("Use on a nonempty container with fully extractable contents and no Compression Orbs")
    public static Lang invalidText;

    private DeepCompression() {}

    private record Slot(int index, ItemStack stack) {}

    static ArcaneSkill.Spell preview() {
        return new ArcaneSkill.Spell(BASE, COOLDOWN, player -> false, () -> info.translate());
    }

    private static boolean accessible(ServerPlayer player, BlockPos pos) {
        var level = player.serverLevel();
        if (!level.hasChunkAt(pos) || !level.mayInteract(player, pos)) return false;
        return !(level.getBlockEntity(pos) instanceof BaseContainerBlockEntity container) ||
                (container.stillValid(player) && container.canOpen(player));
    }

    /** 只模拟取物。法杖核对动态费用与余额后才调用返回的施法动作。 */
    @Nullable
    static ArcaneSkill.Spell prepare(ServerPlayer player, @Nullable UseOnContext context) {
        if (context == null || player.isSpectator()) return null;
        var level = player.serverLevel();
        var pos = context.getClickedPos();
        if (!accessible(player, pos)) return null;
        var device = level.getBlockEntity(pos);
        if (device == null) return null;
        var state = device.getBlockState();
        // Forge 将双箱的两个方块合为一个物品接口，需要同时检查两侧的锁与权限。
        if (state.getBlock() instanceof ChestBlock chest) {
            if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE &&
                    !accessible(player, pos.relative(ChestBlock.getConnectedDirection(state))))
                return null;
            if (ChestBlock.getContainer(chest, state, level, pos, false) == null) return null;
        }
        var handler = device.getCapability(ForgeCapabilities.ITEM_HANDLER, context.getClickedFace()).orElse(null);
        if (handler == null) return null;
        List<Slot> slots = new ArrayList<>();
        List<ItemStack> contents = new ArrayList<>();
        long count = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            var stack = handler.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof CompressionOrbItem) return null;
            var sample = handler.extractItem(i, stack.getCount(), true);
            if (sample.isEmpty() || !ItemStack.isSameItemSameTags(stack, sample)) return null;
            slots.add(new Slot(i, stack.copy()));
            count += stack.getCount();
            merge(contents, stack);
        }
        if (count == 0) return null;
        var orb = CompressionOrbItem.pack(contents);
        // 避免把超出原版网络 NBT 读取限制的物品放入背包。
        if (orb.getOrCreateTag().sizeInBytes() >= 2_000_000) return null;
        int cost = (int) Math.min(5000, BASE + count / 64 * 10);
        return new ArcaneSkill.Spell(cost, COOLDOWN, caster -> {
            if (device.isRemoved() || level.getBlockEntity(pos) != device) return false;
            return extract(caster, handler, slots, orb);
        }, () -> info.translate());
    }

    private static void merge(List<ItemStack> contents, ItemStack stack) {
        for (var stored : contents) {
            if (ItemStack.isSameItemSameTags(stored, stack) &&
                    stored.getCount() <= Integer.MAX_VALUE - stack.getCount()) {
                stored.grow(stack.getCount());
                return;
            }
        }
        contents.add(stack.copy());
    }

    private static boolean extract(ServerPlayer player, IItemHandler handler, List<Slot> slots, ItemStack orb) {
        List<Slot> taken = new ArrayList<>();
        for (var slot : slots) {
            int left = slot.stack.getCount();
            // 大容量槽可能单次只允许提取一组。每次复核余量，避免对联动槽重复取物。
            while (left > 0) {
                var current = handler.getStackInSlot(slot.index);
                if (current.getCount() != left || !ItemStack.isSameItemSameTags(current, slot.stack)) {
                    return restore(player, handler, taken);
                }
                var removed = handler.extractItem(slot.index, left, false);
                if (removed.isEmpty()) return restore(player, handler, taken);
                taken.add(new Slot(slot.index, removed));
                if (removed.getCount() > left || !ItemStack.isSameItemSameTags(removed, slot.stack)) {
                    return restore(player, handler, taken);
                }
                left -= removed.getCount();
            }
            if (!handler.getStackInSlot(slot.index).isEmpty()) return restore(player, handler, taken);
        }
        player.getInventory().placeItemBackInInventory(orb);
        return true;
    }

    /** 第三方容器模拟与实际结果可能不同，失败时退回已经取出的实物。 */
    private static boolean restore(ServerPlayer player, IItemHandler handler, List<Slot> taken) {
        for (int i = taken.size() - 1; i >= 0; i--) {
            var slot = taken.get(i);
            var remainder = handler.insertItem(slot.index, slot.stack, false);
            while (!remainder.isEmpty()) {
                player.getInventory().placeItemBackInInventory(remainder.split(remainder.getMaxStackSize()));
            }
        }
        return false;
    }
}
