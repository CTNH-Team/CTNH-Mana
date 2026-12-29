package com.magicbee.ctnhmana.common.item.equipment;

import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;

import com.magicbee.ctnhmana.common.aura.AuraType;
import com.magicbee.ctnhmana.common.aura.PsionicAuraManager;
import com.magicbee.ctnhmana.event.ShroudEntityEvents;
import com.magicbee.ctnhmana.registry.CMDamageTypes;

/** 法术只报告是否实际生效，扣费和冷却由法杖统一处理。 */
final class ArcaneEffects {

    private ArcaneEffects() {}

    static boolean fadedAlchemy(ServerPlayer player) {
        var level = player.serverLevel();
        var chunk = player.chunkPosition();
        var area = new AABB(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                chunk.getMaxBlockX() + 1, level.getMaxBuildHeight(), chunk.getMaxBlockZ() + 1);
        var source = CMDamageTypes.shroud(level, player, player);
        Material[] metals = { GTMaterials.Platinum, GTMaterials.Palladium, GTMaterials.Rhodium,
                GTMaterials.Iridium, GTMaterials.Osmium, GTMaterials.Ruthenium };
        boolean hit = false;
        // 碰撞箱可能伸入相邻区块，归属以实体坐标为准。保留原版 PvP、免伤和复活判定。
        for (var target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != player && !(e instanceof ArmorStand) && !e.isSpectator() && e.chunkPosition().equals(chunk))) {
            if (!target.isAlive()) continue;
            boolean shroud = ShroudEntityEvents.isShroud(target);
            int count = Math.max(1, (int) (target.getMaxHealth() / 20));
            if (!target.hurt(source, 50)) continue;
            hit = true;
            if (shroud || !target.isDeadOrDying()) continue;

            // 每锭独立抽取，按金属合并掉落，避免高生命值目标一次产生大量物品实体。
            int[] amounts = new int[metals.length];
            for (int i = 0; i < count; i++) amounts[level.random.nextInt(metals.length)]++;
            for (int i = 0; i < metals.length; i++) {
                while (amounts[i] > 0) {
                    int size = Math.min(64, amounts[i]);
                    var stack = ChemicalHelper.get(TagPrefix.ingot, metals[i], size);
                    var drop = new ItemEntity(level, target.getX(), target.getY(), target.getZ(), stack);
                    drop.setDefaultPickUpDelay();
                    level.addFreshEntity(drop);
                    amounts[i] -= size;
                }
            }
        }
        return hit;
    }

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
