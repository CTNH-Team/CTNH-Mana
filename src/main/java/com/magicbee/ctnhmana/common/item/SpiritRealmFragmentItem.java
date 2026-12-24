package com.magicbee.ctnhmana.common.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.mixin.minecraft.ItemEntityAccessor;
import com.magicbee.ctnhmana.registry.CMItems;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;

public class SpiritRealmFragmentItem extends Item {

    public static final int TARGET = 10_000;
    private static final String PROGRESS = "InstrumentAttunement";

    @CN("来自那遥远未知之境的一个残片")
    @EN("A fragment from that distant, unknown realm")
    public static Lang originText;
    @CN("器具调谐度：%s / %s")
    @EN("Instrument attunement: %s / %s")
    public static Lang progressText;
    @CN("置于器具光环中，或放入光环内的宝石刻格机进行调谐")
    @EN("Drop in an Instrument aura or place in a Gem Sublimator within the aura to attune")
    public static Lang hint;
    @CN("宣扬着繁荣与渴望的力量")
    @EN("Proclaims the power of prosperity and desire")
    public static Lang flavor;

    public SpiritRealmFragmentItem(Properties properties) {
        super(properties);
    }

    public static int progress(ItemStack stack) {
        return stack.hasTag() ? Math.max(0, Math.min(TARGET, stack.getTag().getInt(PROGRESS))) : 0;
    }

    /** 整叠碎片各自获得相同的调谐度，拾取、分堆和换机器均由物品携带进度。 */
    public static ItemStack advance(ItemStack stack, int loss) {
        var result = stack.copy();
        result.getOrCreateTag().putInt(PROGRESS, Math.min(TARGET, progress(stack) + Math.min(TARGET, loss)));
        return result;
    }

    public static ItemStack convert(ItemStack stack) {
        var result = new ItemStack(CMItems.INSTRUMENT_FRAGMENT.get(), stack.getCount());
        if (stack.hasTag()) {
            result.setTag(stack.getTag().copy());
            result.removeTagKey(PROGRESS);
        }
        return result;
    }

    public static void attuneDrop(ItemEntity entity, int loss) {
        var stack = advance(entity.getItem(), loss);
        entity.setItem(progress(stack) >= TARGET ? convert(stack) : stack);
        // 原版 Age 存为 short，长时间调谐不能不断延长寿命上限。保留特殊的负年龄标记。
        if (entity.getAge() > 0) ((ItemEntityAccessor) entity).ctnhmana$setAge(0);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        if (stack.is(CMItems.INSTRUMENT_FRAGMENT.get())) {
            lines.add(flavor.translate().withStyle(ChatFormatting.GOLD));
        } else {
            lines.add(originText.translate().withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
            lines.add(progressText.translate(progress(stack), TARGET).withStyle(ChatFormatting.LIGHT_PURPLE));
            lines.add(hint.translate().withStyle(ChatFormatting.GRAY));
        }
    }
}
