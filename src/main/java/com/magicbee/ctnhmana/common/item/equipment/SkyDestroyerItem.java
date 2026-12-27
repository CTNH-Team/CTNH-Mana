package com.magicbee.ctnhmana.common.item.equipment;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.event.SkyDestroyerMining;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;

public class SkyDestroyerItem extends PickaxeItem {

    private static final String ENERGY = "SkyEnergy";
    private static final String AREA = "SkyArea";
    private static final int BASE_DURABILITY = 16_384;
    private static final int REPAIR_COST = 10;

    public enum Rank {

        D(0, 0, 0, ChatFormatting.GRAY),
        C(10_000, 1, 25, ChatFormatting.GREEN),
        B(1_000_000, 2, 50, ChatFormatting.AQUA),
        A(10_000_000, 3, 100, ChatFormatting.LIGHT_PURPLE),
        S(100_000_000, 4, 222, ChatFormatting.GOLD),
        Ω(Integer.MAX_VALUE, 10, 1000, ChatFormatting.DARK_PURPLE);

        private static final Rank[] RANKS = values();
        final int threshold;
        public final int radius;
        final int speedBonusPercent;
        final ChatFormatting color;

        Rank(int threshold, int radius, int speedBonusPercent, ChatFormatting color) {
            this.threshold = threshold;
            this.radius = radius;
            this.speedBonusPercent = speedBonusPercent;
            this.color = color;
        }
    }

    @CN("宏伟的恐怖神作——我们将挖掘一切")
    @EN("A magnificent, terrifying masterpiece — we shall mine everything")
    public static Lang lore;
    @CN("等级 %s · 群挖范围 %s×%s")
    @EN("Rank %s · Area %s×%s")
    public static Lang rankTip;
    @CN("挖掘速度 +%s%%")
    @EN("Mining speed +%s%%")
    public static Lang speedTip;
    @CN("累计魔力能量：%s / %s")
    @EN("Accumulated Mana Energy: %s / %s")
    public static Lang progress;
    @CN("放入魔力凝聚仓，优先修复耐久，随后吸收魔力能量升级")
    @EN("Place in a Mana Hatch to repair first, then absorb Mana Energy to rank up")
    public static Lang charging;
    @CN("单挖 · 右键切换群挖")
    @EN("Single block · Right-click for area mining")
    public static Lang single;
    @CN("群挖 · 右键切换单挖")
    @EN("Area mining · Right-click for single block")
    public static Lang area;
    @CN("挖掘消耗的饱食度减半")
    @EN("Mining causes half exhaustion")
    public static Lang halfHunger;
    @CN("挖掘不消耗饱食度")
    @EN("Mining causes no exhaustion")
    public static Lang noHunger;
    @CN("耐久耗尽，请放入魔力凝聚仓修复")
    @EN("Depleted — repair in a Mana Hatch")
    public static Lang depleted;

    public SkyDestroyerItem(Properties properties) {
        super(Tiers.NETHERITE, 1, -2.8F, properties.durability(BASE_DURABILITY).rarity(Rarity.EPIC));
    }

    @Override
    public int getMaxDamage(ItemStack stack) {
        return BASE_DURABILITY << rank(stack).ordinal();
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        // 直接按等级判定，旧存档中的 Ω 级工具也立即生效。
        return rank(stack) != Rank.Ω;
    }

    private static int energy(ItemStack stack) {
        return stack.hasTag() ? Math.max(0, stack.getTag().getInt(ENERGY)) : 0;
    }

    public static Rank rank(ItemStack stack) {
        int stored = energy(stack);
        for (int i = Rank.RANKS.length - 1; i > 0; i--) {
            if (stored >= Rank.RANKS[i].threshold) return Rank.RANKS[i];
        }
        return Rank.D;
    }

    public static boolean isArea(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(AREA);
    }

    public static boolean exhausted(ItemStack stack) {
        return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage();
    }

    /** 只修改凝聚仓提供的副本，返回实际扣费。修复费与满级进度之和可能超过 int。 */
    public static long charge(ItemStack stack, long budget) {
        if (rank(stack) == Rank.Ω) return 0;
        long repair = Math.min(stack.getDamageValue(), budget / REPAIR_COST);
        if (repair > 0) stack.setDamageValue(stack.getDamageValue() - (int) repair);
        long spent = repair * REPAIR_COST;
        if (stack.isDamaged()) return spent;

        int stored = energy(stack);
        long gain = Math.min(Integer.MAX_VALUE - (long) stored, budget - spent);
        if (gain > 0) stack.getOrCreateTag().putInt(ENERGY, (int) (stored + gain));
        return spent + gain;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            boolean enabled = !isArea(stack);
            stack.getOrCreateTag().putBoolean(AREA, enabled);
            player.displayClientMessage((enabled ? area : single).translate(), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, Player player) {
        if (exhausted(stack)) {
            if (!player.level().isClientSide) player.displayClientMessage(depleted.translate(), true);
            return true;
        }
        if (player instanceof ServerPlayer server && isArea(stack)) {
            SkyDestroyerMining.start(server, stack, pos, rank(stack).radius);
        }
        return false;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (exhausted(stack)) return 0;
        float base = super.getDestroySpeed(stack, state);
        return base * (1 + rank(stack).speedBonusPercent / 100F);
    }

    // 使用原版耐久附魔判定，但在耐久归零后保留镐和永久等级。
    private static void wear(ItemStack stack, LivingEntity entity, int amount) {
        if (entity.level().isClientSide || !stack.isDamageableItem() ||
                entity instanceof Player player && player.isCreative())
            return;
        int remaining = stack.getMaxDamage() - stack.getDamageValue();
        if (remaining > 0) stack.hurt(Math.min(amount, remaining), entity.getRandom(),
                entity instanceof ServerPlayer server ? server : null);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        if (state.getDestroySpeed(level, pos) != 0) wear(stack, miner, 1);
        return true;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        wear(stack, attacker, 2);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        Rank rank = rank(stack);
        int width = rank.radius * 2 + 1;
        lines.add(lore.translate().withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        lines.add(rankTip.translate(rank.name(), width, width).withStyle(rank.color));
        if (rank.speedBonusPercent > 0) {
            lines.add(speedTip.translate(rank.speedBonusPercent).withStyle(rank.color));
        }
        int next = rank == Rank.Ω ? Integer.MAX_VALUE : Rank.RANKS[rank.ordinal() + 1].threshold;
        lines.add(progress.translate(energy(stack), next).withStyle(ChatFormatting.AQUA));
        lines.add((isArea(stack) ? area : single).translate());
        if (rank == Rank.S) lines.add(halfHunger.translate().withStyle(ChatFormatting.GOLD));
        if (rank == Rank.Ω) {
            lines.add(noHunger.translate().withStyle(ChatFormatting.GREEN));
            lines.add(Component.translatable("item.unbreakable").withStyle(ChatFormatting.BLUE));
        } else {
            lines.add(charging.translate().withStyle(ChatFormatting.GRAY));
        }
        if (exhausted(stack)) lines.add(depleted.translate().withStyle(ChatFormatting.RED));
    }
}
