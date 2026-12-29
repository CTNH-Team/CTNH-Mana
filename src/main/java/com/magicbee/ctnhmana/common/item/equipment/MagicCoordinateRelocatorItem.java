package com.magicbee.ctnhmana.common.item.equipment;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.common.world.Alfheim;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;

public final class MagicCoordinateRelocatorItem extends Item {

    private static final String TARGET = "TargetDimension";

    @CN("已定位位置")
    @EN("Location acquired")
    public static Lang located;

    public MagicCoordinateRelocatorItem(Properties properties) {
        super(properties);
    }

    /** 精灵门只标记亚尔夫海姆维度，不指定落点或传送玩家。 */
    public ItemStack locatedStack() {
        var stack = new ItemStack(this);
        stack.getOrCreateTag().putString(TARGET, Alfheim.LEVEL.location().toString());
        return stack;
    }

    public static boolean isLocated(ItemStack stack) {
        return stack.getItem() instanceof MagicCoordinateRelocatorItem && stack.hasTag() &&
                Alfheim.LEVEL.location().toString().equals(stack.getTag().getString(TARGET));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        if (isLocated(stack)) lines.add(located.translate());
    }
}
