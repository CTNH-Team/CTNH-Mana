package com.magicbee.ctnhmana.common.item.equipment;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import com.magicbee.ctnhmana.data.ManaData;
import com.magicbee.ctnhmana.registry.CMItems;
import vazkii.botania.common.handler.EquipmentHandler;
import vazkii.botania.common.item.equipment.bauble.ThirdEyeItem;

/** 继承原眼的目标筛选、魔力消耗及胸前模型。额外视野的使用资格由服务端判定。 */
public final class PrescientEyeItem extends ThirdEyeItem {

    public PrescientEyeItem(Properties properties) {
        super(properties);
    }

    public static boolean worn(Player player) {
        return !EquipmentHandler.findOrEmpty(CMItems.PRESCIENT_EYE.get(), player).isEmpty();
    }

    public static boolean canSurvey(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && worn(player) &&
                ManaData.getOrCreate(player.serverLevel()).getShroudContactLevel() >= 3;
    }

    @Override
    public void onWornTick(ItemStack stack, LivingEntity living) {
        super.onWornTick(stack, living);
        if (!(living instanceof ServerPlayer player)) return;
        // 在原版夜视进入最后 200 tick 的闪烁阶段之前续期，保留药水提供的更长夜视。
        var current = player.getEffect(MobEffects.NIGHT_VISION);
        if (current == null || (current.getAmplifier() == 0 && !current.isInfiniteDuration() &&
                current.getDuration() <= 220)) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
        }
    }

    @Override
    public void onUnequipped(ItemStack stack, LivingEntity living) {
        super.onUnequipped(stack, living);
        if (!(living instanceof ServerPlayer player)) return;
        var effect = player.getEffect(MobEffects.NIGHT_VISION);
        // 只清理饰品续期的短时隐藏夜视，保留普通药水、长效和永久夜视。
        if (effect != null && effect.getAmplifier() == 0 && effect.isAmbient() && !effect.isVisible() &&
                !effect.showIcon() && !effect.isInfiniteDuration() && effect.getDuration() <= 260) {
            player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }
}
