package com.magicbee.ctnhmana.common.item.equipment;

import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import com.magicbee.ctnhmana.common.aura.AuraType;
import com.magicbee.ctnhmana.common.aura.PsionicAuraManager;

/** 法术只报告是否实际生效，扣费和冷却由法杖统一处理。 */
final class ArcaneEffects {

    private ArcaneEffects() {}

    static boolean expandDomain(ServerPlayer player, boolean second) {
        var manager = PsionicAuraManager.get(player.serverLevel());
        var center = player.blockPosition();
        boolean changed = false;
        for (var pos : BlockPos.betweenClosed(center.offset(-3, 0, -3), center.offset(3, 0, 3))) {
            int strength = manager.strengthAt(pos);
            // I 级补至 2000，II 级在现有强度上额外注入 3000。
            if (strength < (second ? 2000 : 1000)) {
                changed |= manager.inject(pos, AuraType.INSTRUMENT_OF_DESIRE, second ? 3000 : 2000 - strength);
            }
        }
        return changed;
    }

    static boolean resonate(ServerPlayer player) {
        var level = player.serverLevel();
        var center = player.blockPosition();
        boolean changed = false;
        for (var pos : BlockPos.betweenClosed(center.offset(-2, -2, -2), center.offset(2, 2, 2))) {
            if (!level.hasChunkAt(pos) || !(level.getBlockEntity(pos) instanceof IMachineBlockEntity holder) ||
                    !(holder.getMetaMachine() instanceof IRecipeLogicMachine machine))
                continue;
            var logic = machine.getRecipeLogic();
            int remaining = logic.getDuration() - logic.getProgress();
            if (!logic.isWorking() || logic.getLastRecipe() == null || remaining <= 0) continue;
            // 本轮封顶，产出和后续搜方交给机器自己的结算逻辑。
            logic.setProgress(logic.getProgress() + Math.min(remaining, 100 * 20));
            changed = true;
        }
        return changed;
    }

    static boolean miningStorm(ServerPlayer player, int saturationLevel) {
        boolean haste = player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 30 * 20, 9));
        boolean saturation = player
                .addEffect(new MobEffectInstance(MobEffects.SATURATION, 30 * 20, saturationLevel - 1));
        return haste || saturation;
    }

    static boolean chargeBatteries(ServerPlayer player) {
        long budget = 8192L * 1000;
        long remaining = budget;
        for (var stack : player.getInventory().items) {
            if (stack.isEmpty()) continue;
            var battery = GTCapabilityHelper.getElectricItem(stack);
            if (battery == null || !battery.canProvideChargeExternally()) continue;
            remaining -= battery.charge(remaining, battery.getTier(), true, false);
            if (remaining <= 0) break;
        }
        if (remaining == budget) return false;
        player.getInventory().setChanged();
        return true;
    }
}
