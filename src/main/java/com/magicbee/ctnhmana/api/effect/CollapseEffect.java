package com.magicbee.ctnhmana.api.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import com.magicbee.ctnhmana.CTNHMana;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

/** 坍缩的虚境减伤在 ShroudDamageMixin 中结算，这里只处理间歇性的空间偏移。 */
@Mod.EventBusSubscriber(modid = CTNHMana.MODID)
public final class CollapseEffect extends MobEffect {

    private static final String ELAPSED = "ctnhmana:collapse_elapsed";
    private static final int INTERVAL = 4 * 20;

    @Key("effect.ctnhmana.collapse")
    @CN("坍缩")
    @EN("Collapse")
    public static Lang collapseName;

    public CollapseEffect() {
        super(MobEffectCategory.NEUTRAL, 0xA45BDA);
    }

    // 从首次获得效果起计时，刷新持续时间不重置。5 秒的果实也要到第 4 秒才判定。
    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added event) {
        if (event.getEffectInstance().getEffect() instanceof CollapseEffect && event.getOldEffectInstance() == null &&
                !event.getEntity().level().isClientSide) {
            event.getEntity().getPersistentData().remove(ELAPSED);
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        var data = entity.getPersistentData();
        int elapsed = data.getInt(ELAPSED) + 1;
        if (elapsed < INTERVAL) {
            data.putInt(ELAPSED, elapsed);
            return;
        }
        data.remove(ELAPSED);
        if (entity.isPassenger() || entity.isVehicle() || entity.isSleeping() ||
                entity.getRandom().nextInt(100) >= 77) {
            return;
        }
        BlockPos origin = entity.blockPosition();
        var random = entity.getRandom();
        // 每次只判定一次概率。寻找半径 2～6 格内的安全地面，找不到就跳过本次。
        for (int attempt = 0; attempt < 16; attempt++) {
            int dx = random.nextInt(13) - 6, dz = random.nextInt(13) - 6;
            int distance = dx * dx + dz * dz;
            if (distance < 4 || distance > 36) continue;
            var column = origin.offset(dx, 0, dz);
            if (!level.hasChunksAt(column.offset(-2, -4, -2), column.offset(2, 5, 2))) continue;
            for (int dy = 3; dy >= -3; dy--) {
                var feet = column.above(dy);
                var ground = feet.below();
                if (!level.isInWorldBounds(ground) || !level.getWorldBorder().isWithinBounds(feet) ||
                        !level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP) ||
                        !level.isEmptyBlock(feet) || !level.isEmptyBlock(feet.above()) ||
                        WalkNodeEvaluator.getBlockPathTypeStatic(level, feet.mutable()) != BlockPathTypes.WALKABLE) {
                    continue;
                }
                if (entity.randomTeleport(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, true)) {
                    entity.resetFallDistance();
                    level.playSound(null, origin, SoundEvents.CHORUS_FRUIT_TELEPORT, entity.getSoundSource(), 0.7F, 1F);
                    return;
                }
            }
        }
    }
}
