package com.magicbee.ctnhmana.common.item.equipment;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.registry.CMItems;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.ArrayList;
import java.util.List;

public class CompressionOrbItem extends Item {

    private static final String CONTENTS = "Contents";

    @CN("右键或存入 AE 网络以解开压缩球")
    @EN("Right-click or insert into an ME network to unpack")
    public static Lang unpackHint;
    @CN("蕴藏 %s 种物品，共 %s 件")
    @EN("Contains %s item types, %s items in total")
    public static Lang contentsHint;

    public CompressionOrbItem(Properties properties) {
        super(properties);
    }

    /** 内存中允许同类物品超过一组，写入 NBT 时分开保存样本和数量，避免 Count 字节溢出。 */
    public static ItemStack pack(List<ItemStack> drops) {
        var orb = CMItems.COMPRESSION_ORB.asStack();
        var entries = new ListTag();
        for (var drop : drops) {
            var entry = drop.copyWithCount(1).save(new CompoundTag());
            entry.putInt("Amount", drop.getCount());
            entries.add(entry);
        }
        orb.getOrCreateTag().put(CONTENTS, entries);
        return orb;
    }

    public static List<ItemStack> contents(ItemStack orb) {
        var drops = new ArrayList<ItemStack>();
        if (orb.getTag() == null) return drops;
        var entries = orb.getTag().getList(CONTENTS, Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.getCompound(i);
            var drop = ItemStack.of(entry);
            // 不允许部分解包或递归解包。
            if (drop.isEmpty() || drop.getItem() instanceof CompressionOrbItem || entry.getInt("Amount") <= 0) {
                return List.of();
            }
            drop.setCount(entry.getInt("Amount"));
            drops.add(drop);
        }
        return drops;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var orb = player.getItemInHand(hand);
        var drops = contents(orb);
        if (drops.isEmpty()) return InteractionResultHolder.pass(orb);
        if (player instanceof ServerPlayer server) {
            orb.shrink(1);
            for (var drop : drops) {
                while (!drop.isEmpty()) {
                    server.getInventory().placeItemBackInInventory(drop.split(drop.getMaxStackSize()));
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        var drops = contents(stack);
        long total = drops.stream().mapToLong(ItemStack::getCount).sum();
        lines.add(contentsHint.translate(drops.size(), total).withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(unpackHint.translate().withStyle(ChatFormatting.GRAY));
    }
}
