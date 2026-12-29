package com.magicbee.ctnhmana.common.item.equipment;

import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import appeng.api.features.IGridLinkableHandler;
import appeng.api.implementations.blockentities.IWirelessAccessPoint;
import appeng.api.networking.IGridNode;
import appeng.util.Platform;
import com.ctnhlang.CN;
import com.ctnhlang.EN;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;

/** 由 AE2 无线访问点的绑定槽写入维度与坐标。卡片只保存位置，不持有网络节点。 */
public final class HyperlinkCardItem extends Item implements IGridLinkableHandler {

    private static final String ACCESS_POINT = "accessPoint";

    @CN("放入 ME 无线访问点的绑定槽，可绑定或更换目标")
    @EN("Insert into an ME Wireless Access Point to link or change the target")
    public static Lang bindHint;
    @CN("用于亚空间应用隧道和非实相性偏移挖掘者，支持跨维度连接")
    @EN("Cross-dimensional link for the Subspace ME Tunnel and Displacement Miner")
    public static Lang usage;
    @CN("未绑定")
    @EN("Unlinked")
    public static Lang unbound;
    @CN("访问点  %s  [%s, %s, %s]")
    @EN("Access point  %s  [%s, %s, %s]")
    public static Lang target;

    public HyperlinkCardItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public boolean canLink(ItemStack stack) {
        return stack.is(this);
    }

    @Override
    public void link(ItemStack stack, GlobalPos pos) {
        GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, pos).result()
                .ifPresent(tag -> stack.getOrCreateTag().put(ACCESS_POINT, tag));
    }

    @Override
    public void unlink(ItemStack stack) {
        stack.removeTagKey(ACCESS_POINT);
    }

    @Nullable
    private static GlobalPos position(ItemStack stack) {
        if (!(stack.getItem() instanceof HyperlinkCardItem) || !stack.hasTag()) return null;
        var tag = stack.getTag().get(ACCESS_POINT);
        return tag == null ? null : GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag).result().orElse(null);
    }

    public static boolean isBound(ItemStack stack) {
        return position(stack) != null;
    }

    @Nullable
    public static IGridNode resolve(ServerLevel level, ItemStack stack) {
        var pos = position(stack);
        if (pos == null) return null;
        var remote = level.getServer().getLevel(pos.dimension());
        if (remote == null || !remote.hasChunkAt(pos.pos()) ||
                !(Platform.getTickingBlockEntity(remote, pos.pos()) instanceof IWirelessAccessPoint accessPoint))
            return null;
        var node = accessPoint.getActionableNode();
        // 连接本身会让网络重新引导。引导期间保留连接，避免反复拆线导致网络一直无法启动。
        return node != null && (!node.hasGridBooted() || accessPoint.isActive()) ? node : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        var pos = position(stack);
        lines.add(pos == null ? unbound.translate().withStyle(ChatFormatting.GRAY) :
                target.translate(pos.dimension().location(), pos.pos().getX(), pos.pos().getY(), pos.pos().getZ())
                        .withStyle(ChatFormatting.GREEN));
        lines.add(bindHint.translate().withStyle(ChatFormatting.AQUA));
        lines.add(usage.translate().withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
