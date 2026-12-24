package com.magicbee.ctnhmana.common.item.equipment;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.magicbee.ctnhmana.common.entity.projectile.TerraWave;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

public class TerraBroadswordItem extends SwordItem {

    @CN("攻击完全冷却后，挥剑发射追踪剑气，命中时造成相当于面板攻击力 100% 的范围伤害")
    @EN("Fully charged swings launch a homing wave that deals 100% of your attack damage in an area")
    public static Lang waveTip;

    @CN("满蓄力近战命中时，击退 +2，恢复 1～2 点生命")
    @EN("Fully charged melee hits gain +2 knockback and restore 1–2 health")
    public static Lang meleeTip;

    private static final AttributeModifier REACH = new AttributeModifier(
            UUID.fromString("ff861d8f-ccbd-432b-b98f-06f49710093d"), "Terra broadsword reach", 2,
            AttributeModifier.Operation.ADDITION);

    private record Strike(int tick, int target) {}

    private final Map<ServerPlayer, Strike> strikes = new WeakHashMap<>();

    public TerraBroadswordItem(Properties properties) {
        // 玩家基础伤害 1 + 下界合金 4 + 剑 16，基础攻速 4 - 3。
        super(Tiers.NETHERITE, 16, -3F, properties.rarity(Rarity.EPIC));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        var modifiers = super.getAttributeModifiers(slot, stack);
        if (slot != EquipmentSlot.MAINHAND) return modifiers;
        return ImmutableMultimap.<Attribute, AttributeModifier>builder().putAll(modifiers)
                .put(ForgeMod.ENTITY_REACH.get(), REACH).build();
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity target) {
        // 原版在结算伤害前重置攻击计时，先记录本次主目标，避免横扫重复回血。
        if (player instanceof ServerPlayer server) {
            strikes.remove(server);
            if (player.getAttackStrengthScale(0.5F) >= 1 && target.isAttackable()) {
                strikes.put(server, new Strike(player.tickCount, target.getId()));
                TerraWave.fire(server, target instanceof LivingEntity living ? living : null);
            }
        }
        return false;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer player) {
            Strike strike = strikes.remove(player);
            if (strike != null && strike.tick == player.tickCount && strike.target == target.getId()) {
                player.heal(1 + player.getRandom().nextInt(2));
                // 原版每级击退对应 0.5 的水平冲量。
                target.knockback(1, player.getX() - target.getX(), player.getZ() - target.getZ());
            }
        }
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(waveTip.translate());
        lines.add(meleeTip.translate());
    }
}
