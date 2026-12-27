package com.magicbee.ctnhmana.event;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;

@Mod.EventBusSubscriber(modid = CTNHMana.MODID)
public final class CressonCurse {

    private static final String KEY = "ctnhmana:CressonCurse";
    private static final String SHOT = "ctnhmana:CursedShot";

    private CressonCurse() {}

    public static float penalty(ItemStack weapon, long now) {
        if (!weapon.hasTag() || !weapon.getTag().contains(KEY)) return 0;
        CompoundTag curse = weapon.getTag().getCompound(KEY);
        return now < curse.getLong("Until") ? curse.getFloat("Percent") : 0;
    }

    /** 用实际损血量决定强度。换槽时诅咒跟随物品，强化时保留第一次命中的截止时间。 */
    public static void apply(ServerPlayer player, float damage) {
        apply(player, Math.min(100F, damage * 2F), 300);
    }

    public static void apply(LivingEntity holder, float next, int duration) {
        ItemStack weapon = holder.getMainHandItem();
        if (weapon.isEmpty() || next <= 0) return;
        long now = holder.level().getGameTime();
        float previous = penalty(weapon, now);
        if (next <= previous) return;
        CompoundTag curse = weapon.getOrCreateTagElement(KEY);
        if (previous == 0) curse.putLong("Until", now + duration);
        curse.putFloat("Percent", next);
    }

    @SubscribeEvent
    public static void clean(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) ||
                player.tickCount % 20 != 0)
            return;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (stack.getTagElement(KEY) != null && penalty(stack, player.level().getGameTime()) == 0) {
                stack.removeTagKey(KEY);
            }
        }
    }

    @SubscribeEvent
    public static void onLaunch(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || event.loadedFromDisk() ||
                !(event.getEntity() instanceof Projectile projectile) ||
                !(projectile.getOwner() instanceof LivingEntity player))
            return;
        float amount = penalty(player.getMainHandItem(), player.level().getGameTime());
        if (amount > 0) projectile.getPersistentData().putFloat(SHOT, amount);
    }

    public static float adjust(DamageSource source, float damage) {
        if (!(source.getEntity() instanceof LivingEntity player)) return damage;
        // 发射后切换主手不改变已经离手的箭矢。
        float percent;
        if (source.getDirectEntity() instanceof Projectile projectile) {
            percent = projectile.getPersistentData().getFloat(SHOT);
        } else if (source.getDirectEntity() == player) {
            percent = penalty(player.getMainHandItem(), player.level().getGameTime());
        } else return damage;
        return damage * (1 - percent / 100F);
    }
}
