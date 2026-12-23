package com.magicbee.ctnhmana.common.aura;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.magicbee.ctnhmana.common.item.equipment.ArcaneWandItem;

/** 每位共鸣之主对应一个类型。存档编号从 1 开始，0 留给空列，不能随枚举顺序改变。 */
public enum AuraType {

    INSTRUMENT_OF_DESIRE(1) {

        @Override
        public void onHurt(LivingHurtEvent event, int level) {
            if (level > 0 && event.getEntity() instanceof ServerPlayer player) {
                float reduction = ArcaneWandItem.preacherReduction(player);
                if (reduction > 0) event.setAmount(event.getAmount() * (1.0F - reduction * level));
            }
        }

        @Override
        public int hasteLevel(int level) {
            return level >= AuraTier.III.ordinal() ? 5 : level;
        }

        @Override
        public int machineSpeedPercent(int level, boolean awakened) {
            if (level >= AuraTier.II.ordinal()) return 10;
            return awakened && level == AuraTier.I.ordinal() ? 5 : 0;
        }

        @Override
        public void onEnter(LivingEntity entity, int level) {
            refreshHaste(entity, level);
        }

        @Override
        public void onTick(LivingEntity entity, int level) {
            if (entity.tickCount % 10 == 0) refreshHaste(entity, level);
        }

        /** 用短效急迫自然过期，离开时不移除法杖、信标等其他来源的急迫。 */
        private void refreshHaste(LivingEntity entity, int level) {
            if (level < 1 || !(entity instanceof Player player)) return;
            int amplifier = hasteLevel(level) - 1;
            var existing = player.getEffect(MobEffects.DIG_SPEED);
            // 升阶立即覆盖较弱的急迫，同级只在即将过期时续期。
            if (existing != null && (existing.getAmplifier() > amplifier ||
                    (existing.getAmplifier() == amplifier &&
                            (existing.isInfiniteDuration() || existing.getDuration() > 10))))
                return;
            player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 20, amplifier, true, false, true));
        }
    };

    final byte id;
    private final Influence[] influences = new Influence[AuraTier.values().length];

    AuraType(int id) {
        this.id = (byte) id;
        for (var tier : AuraTier.values()) {
            influences[tier.ordinal()] = new Influence(this, tier.ordinal());
        }
    }

    /** 生物只比较支配类型和等级。共用不可变结果，避免每个生物每刻分配对象。 */
    public record Influence(AuraType type, int level) {}

    /** 终端和实际生效逻辑共用同一套等级规则。 */
    public int hasteLevel(int level) {
        return 0;
    }

    public int machineSpeedPercent(int level, boolean awakened) {
        return 0;
    }

    Influence influence(int strength) {
        return influences[AuraTier.fromStrength(strength).ordinal()];
    }

    // 具体增益随共鸣之主实装。持续属性只在进入、离开或换级时调整，周期行为单独执行。
    public void onEnter(LivingEntity entity, int level) {}

    public void onExit(LivingEntity entity, int level) {}

    public void onLevelChanged(LivingEntity entity, int previous, int current) {
        onExit(entity, previous);
        onEnter(entity, current);
    }

    public void onTick(LivingEntity entity, int level) {}

    public void onHurt(LivingHurtEvent event, int level) {}

    public void onAttack(LivingHurtEvent event, int level) {}
}
