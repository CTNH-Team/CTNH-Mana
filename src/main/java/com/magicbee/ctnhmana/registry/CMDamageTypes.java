package com.magicbee.ctnhmana.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import com.magicbee.ctnhmana.CTNHMana;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

public final class CMDamageTypes {

    public static final ResourceKey<DamageType> TERRA_WAVE = ResourceKey.create(Registries.DAMAGE_TYPE,
            CTNHMana.id("terra_wave"));
    public static final ResourceKey<DamageType> SHROUD = ResourceKey.create(Registries.DAMAGE_TYPE,
            CTNHMana.id("shroud"));
    public static final TagKey<DamageType> IS_SHROUD = TagKey.create(Registries.DAMAGE_TYPE, CTNHMana.id("is_shroud"));

    private CMDamageTypes() {}

    /** 弹射物传入子弹和射手，直接攻击时两者都传攻击者。保留死亡归属和仇恨来源。 */
    public static DamageSource shroud(Level level, @Nullable Entity direct, @Nullable Entity attacker) {
        var type = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SHROUD);
        return new DamageSource(type, direct, attacker);
    }

    @Key("death.attack.ctnhmana.shroud")
    @CN("%1$s 被虚境吞没了")
    @EN("%1$s was consumed by the Shroud")
    public static Lang shroudDeath;

    @Key("death.attack.ctnhmana.shroud.player")
    @CN("%1$s 被 %2$s 拖入了虚境")
    @EN("%1$s was dragged into the Shroud by %2$s")
    public static Lang shroudDeathPlayer;

    @Key("death.attack.ctnhmana.shroud.item")
    @CN("%2$s 使用 %3$s 将 %1$s 拖入了虚境")
    @EN("%1$s was dragged into the Shroud by %2$s using %3$s")
    public static Lang shroudDeathItem;
}
