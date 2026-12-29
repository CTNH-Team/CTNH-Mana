package com.magicbee.ctnhmana.common.item.equipment;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import com.magicbee.ctnhmana.common.blocks.SubspaceTunnelBlock;
import com.magicbee.ctnhmana.data.HyperlinkDestinations;
import com.magicbee.ctnhmana.data.ManaData;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** 固定 ID 兼容已锁定的法杖和世界冷却记录。时长和冷却均以 tick 为单位。 */
public enum ArcaneSkill {

    MINING_STORM("mining_storm_i", new Spell(0, 60 * 20,
            player -> player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 30 * 20, 9)),
            ArcaneSkill::miningStormInfo)),
    PSIONIC_PULL("psionic_pull_i", new Spell(500, 300 * 20,
            player -> PsionicPull.mine(player, 7, 7), PsionicPull::description)),
    ABUNDANCE("abundance_i"),
    ANTI_ENTROPY("anti_entropy_i"),
    DOMAIN("domain_i", new Spell(250, 300 * 20, player -> ArcaneEffects.expandDomain(player, false),
            ArcaneSkill::domainDescription)),
    RESONATE("resonate_i", new Spell(500, 1000 * 20, ArcaneEffects::resonate, ArcaneSkill::resonanceDescription)),
    CHARGE("void_charge_i"),
    SWIFT("swift_cast_i"),
    PREACHER("instrument_preacher_i"),
    DECONSTRUCTION_BEAM("deconstruction_beam", new Spell(1000, 20 * 20,
            DeconstructionBeam::cast, DeconstructionBeam::description)),
    DEEP_COMPRESSION("deep_compression_i", DeepCompression.preview()),
    SUMMON_TUNNEL("summon_tunnel_i", SubspaceTunnelBlock.spell(null, 1)),
    FADED_ALCHEMY("faded_alchemy", new Spell(1200, 40 * 20, ArcaneEffects::fadedAlchemy,
            ArcaneSkill::alchemyDescription)),
    SHROUD_VOYAGE("shroud_voyage_i", new Spell(5000, 10 * 20, HyperlinkDestinations::navigate,
            ArcaneSkill::voyageDescription));

    @CN("虚境航行 I")
    @EN("Shroud Voyage I")
    public static Lang voyageText;
    @CN("跨维度随机传送到装有已绑定超链接卡的机器旁，包括其他玩家的机器。没有安全落点时不消耗能量")
    @EN("Travel across dimensions to a random machine with a linked Hyperlink Card, including other players' machines. No cost if no safe landing is found")
    public static Lang voyageInfo;

    private static Component voyageDescription() {
        return voyageInfo.translate();
    }

    @CN("褪色者的炼金术")
    @EN("Alchemy of the Faded")
    public static Lang alchemyText;
    @CN("对当前区块内其他生物造成 50 点虚境伤害。击杀非虚境生物时，每 20 点生命上限随机掉落 1 个铂系金属锭，至少 1 个")
    @EN("Deal 50 Shroud damage to other creatures in this chunk. Non-Shroud kills drop one random platinum-group ingot per 20 max health, minimum one")
    public static Lang alchemyInfo;

    private static Component alchemyDescription() {
        return alchemyInfo.translate();
    }

    @CN("迅捷施法 II")
    @EN("Swift Casting II")
    public static Lang swiftTwoText;
    @CN("器具传道者 III")
    @EN("Instrument Preacher III")
    public static Lang preacherThreeText;
    @CN("反熵能量 III")
    @EN("Anti-Entropy III")
    public static Lang entropyThreeText;
    @CN("虚境门扉开启时，每秒恢复最高共鸣等级 × 3 点虚境能量")
    @EN("While the Shroud gate is open, restore three times the highest resonance level per second")
    public static Lang entropyThreeInfo;
    @CN("应用隧道召唤 II")
    @EN("Summon ME Tunnel II")
    public static Lang summonTunnelTwoText;

    @CN("应用隧道召唤 I")
    @EN("Summon ME Tunnel I")
    public static Lang summonTunnelText;

    @CN("挖掘风暴 III")
    @EN("Mining Storm III")
    public static Lang stormThreeText;
    @CN("获得急迫 X 和饱和 X，持续 30 秒")
    @EN("Gain Haste X and Saturation X for 30 s")
    public static Lang stormThreeInfo;
    @CN("灵能牵引 III")
    @EN("Psionic Pull III")
    public static Lang pullThreeText;
    @CN("挖掘自身周围 12×12×12 内的矿石，获得 8 倍掉落")
    @EN("Mine ores in a 12×12×12 area for 8× the usual drops")
    public static Lang pullThreeInfo;
    @CN("领域展开 II")
    @EN("Domain Expansion II")
    public static Lang domainTwoText;
    @CN("自身周围 7×7 内，器具光环强度不足 2000 的位置额外增加 3000 点强度")
    @EN("Add 3,000 Instrument aura where strength is below 2,000 in a 7×7 area")
    public static Lang domainTwoInfo;
    @CN("共鸣机魂 II")
    @EN("Machine Spirit Resonance II")
    public static Lang resonateTwoText;
    @CN("器具传道者 II")
    @EN("Instrument Preacher II")
    public static Lang preacherTwoText;
    @CN("深度压缩 I")
    @EN("Deep Compression I")
    public static Lang compressionText;

    @CN("解构光束")
    @EN("Deconstruction Beam")
    public static Lang beamText;
    @CN("需要器具共鸣 III 级")
    @EN("Requires Instrument resonance III")
    public static Lang gtThreeRequired;
    @CN("需要器具共鸣 IV 级")
    @EN("Requires Instrument resonance IV")
    public static Lang gtFourRequired;

    @CN("领域展开 I")
    @EN("Domain Expansion I")
    public static Lang domainText;
    @CN("将自身周围 7×7 内不足 1000 的器具光环强度补至 2000")
    @EN("Set Instrument aura below 1,000 to 2,000 in a 7×7 area")
    public static Lang domainInfo;
    @CN("共鸣机魂 I")
    @EN("Machine Spirit Resonance I")
    public static Lang resonateText;
    @CN("自身周围 5×5×5 内运行中的机器推进 100 秒，最多完成当前配方")
    @EN("Advance running machines in a 5×5×5 area by 100 s, up to the current recipe's end")
    public static Lang resonateInfo;
    @CN("挖掘风暴 II")
    @EN("Mining Storm II")
    public static Lang stormTwoText;
    @CN("获得急迫 X 和饱食 II，持续 30 秒")
    @EN("Gain Haste X and Saturation II for 30 s")
    public static Lang stormTwoInfo;
    @CN("灵能牵引 II")
    @EN("Psionic Pull II")
    public static Lang pullTwoText;
    @CN("挖掘自身周围 7×7×7 内的矿石，获得 8 倍掉落")
    @EN("Mine ores in a 7×7×7 area for 8× the usual drops")
    public static Lang pullTwoInfo;
    @CN("虚奥充能 I")
    @EN("Void Charging I")
    public static Lang chargeText;
    @CN("每 10 秒为背包电池共充入至多 8,192,000 EU，充电成功消耗 100 虚境能量")
    @EN("Every 10 s, spend 100 energy to distribute up to 8,192,000 EU among inventory batteries")
    public static Lang chargeInfo;
    @CN("反熵能量 II")
    @EN("Anti-Entropy II")
    public static Lang entropyTwoText;
    @CN("虚境门扉开启时，每秒恢复最高共鸣等级 × 2 点虚境能量")
    @EN("While the Shroud gate is open, restore twice the highest resonance level per second")
    public static Lang entropyTwoInfo;
    @CN("迅捷施法 I")
    @EN("Swift Casting I")
    public static Lang swiftText;
    @CN("施法时冷却时间减少 %s")
    @EN("Reduce spell cooldowns by %s on cast")
    public static Lang swiftInfo;
    @CN("器具传道者 I")
    @EN("Instrument Preacher I")
    public static Lang preacherText;
    @CN("每 6 秒向周围 3×3 注入 %s 点器具光环，在其中每级减伤 %s")
    @EN("Spread %s Instrument aura in a 3×3 area every 6 s and take %s less damage per aura tier")
    public static Lang preacherInfo;
    @CN("需要 GT 共鸣 II 级")
    @EN("Requires GT resonance II")
    public static Lang gtTwoRequired;
    @CN("需要任意路线共鸣 II 级")
    @EN("Requires resonance II in any path")
    public static Lang anyTwoRequired;

    private static final Spell STORM_TWO = new Spell(50, 60 * 20, player -> ArcaneEffects.miningStorm(player, 2),
            () -> stormTwoInfo.translate());
    private static final Spell PULL_TWO = new Spell(500, 240 * 20, player -> PsionicPull.mine(player, 8, 7),
            () -> pullTwoInfo.translate());
    private static final Spell STORM_THREE = new Spell(100, 60 * 20, player -> ArcaneEffects.miningStorm(player, 10),
            () -> stormThreeInfo.translate());
    private static final Spell PULL_THREE = new Spell(1000, 240 * 20, player -> PsionicPull.mine(player, 8, 12),
            () -> pullThreeInfo.translate());
    private static final Spell DOMAIN_TWO = new Spell(1250, 300 * 20,
            player -> ArcaneEffects.expandDomain(player, true),
            () -> domainTwoInfo.translate());
    private static final Spell RESONATE_TWO = new Spell(1000, 800 * 20, ArcaneEffects::resonate,
            ArcaneSkill::resonanceDescription);

    @Key("ctnhmana.arcane_wand.mining_storm")
    @CN("挖掘风暴 I")
    @EN("Mining Storm I")
    public static Lang miningStormText;
    @Key("ctnhmana.arcane_wand.psionic_pull")
    @CN("灵能牵引 I")
    @EN("Psionic Pull I")
    public static Lang psionicPullText;
    @Key("ctnhmana.arcane_wand.abundance")
    @CN("丰饶的渴望 I")
    @EN("Longing for Plenty I")
    public static Lang abundanceText;
    @Key("ctnhmana.arcane_wand.anti_entropy")
    @CN("反熵能量 I")
    @EN("Anti-Entropy I")
    public static Lang antiEntropyText;
    @Key("ctnhmana.arcane_wand.abundance_info")
    @CN("每 20 秒为自己和 5 格内的玩家赋予急迫 I，持续 15 秒")
    @EN("Every 20 s, grant Haste I to yourself and players within 5 blocks for 15 s")
    public static Lang abundanceInfoText;
    @Key("ctnhmana.arcane_wand.anti_entropy_info")
    @CN("虚境门扉开启时，每秒恢复等同于最高共鸣等级的虚境能量")
    @EN("While the Shroud gate is open, restore energy equal to the highest resonance level each second")
    public static Lang antiEntropyInfoText;
    @Key("ctnhmana.arcane_wand.gt_required")
    @CN("需要 GT 共鸣 I 级")
    @EN("Requires GT resonance I")
    public static Lang gtRequiredText;
    @Key("ctnhmana.arcane_wand.any_required")
    @CN("需要任意路线共鸣 I 级")
    @EN("Requires resonance I in any path")
    public static Lang anyRequiredText;
    @Key("ctnhmana.arcane_wand.effect")
    @CN("%s %s · 持续 %s 秒")
    @EN("%s %s · %s s")
    public static Lang effectText;
    @Key("ctnhmana.arcane_wand.cost")
    @CN("消耗 %s 虚境能量 · 冷却 %s 秒")
    @EN("%s energy · %s s cooldown")
    public static Lang costText;

    public static final int PASSIVE_SLOTS = 1;
    public static final int ACTIVE_SLOTS = 2;
    public static final List<ArcaneSkill> ALL = List.of(values());

    public final String id;
    public final boolean active;
    private final Spell spell;

    ArcaneSkill(String id) {
        this(id, null);
    }

    ArcaneSkill(String id, @Nullable Spell spell) {
        this.id = id;
        this.spell = spell;
        this.active = spell != null;
    }

    public Component label(ItemStack stack) {
        int tier = ArcaneWandItem.skillTier(stack, this);
        boolean second = tier >= 2;
        Lang label = switch (this) {
            case MINING_STORM -> tier == 3 ? stormThreeText : second ? stormTwoText : miningStormText;
            case PSIONIC_PULL -> tier == 3 ? pullThreeText : second ? pullTwoText : psionicPullText;
            case ABUNDANCE -> abundanceText;
            case ANTI_ENTROPY -> tier == 3 ? entropyThreeText : second ? entropyTwoText : antiEntropyText;
            case DOMAIN -> second ? domainTwoText : domainText;
            case RESONATE -> second ? resonateTwoText : resonateText;
            case CHARGE -> chargeText;
            case SWIFT -> second ? swiftTwoText : swiftText;
            case PREACHER -> tier == 3 ? preacherThreeText : second ? preacherTwoText : preacherText;
            case DEEP_COMPRESSION -> compressionText;
            case SUMMON_TUNNEL -> second ? summonTunnelTwoText : summonTunnelText;
            case FADED_ALCHEMY -> alchemyText;
            case SHROUD_VOYAGE -> voyageText;
            case DECONSTRUCTION_BEAM -> beamText;
        };
        return label.translate();
    }

    static int preacherStrength(int tier) {
        return tier == 3 ? 200 : tier == 2 ? 100 : 50;
    }

    private Component passiveInfo(int tier) {
        return switch (this) {
            case ABUNDANCE -> abundanceInfoText.translate();
            case ANTI_ENTROPY -> (tier == 3 ? entropyThreeInfo : tier == 2 ? entropyTwoInfo : antiEntropyInfoText).translate();
            case CHARGE -> chargeInfo.translate();
            case SWIFT -> swiftInfo.translate(tier == 2 ? "20%" : "10%");
            case PREACHER -> preacherInfo.translate(preacherStrength(tier), tier >= 2 ? "12%" : "10%");
            default -> throw new IllegalStateException("Active spells have no passive description");
        };
    }

    public static ArcaneSkill byId(String id) {
        for (var skill : ALL) {
            if (skill.id.equals(id)) return skill;
        }
        return null;
    }

    /** 面板提示与服务端解锁校验共用同一份等级表。 */
    private int requiredTier() {
        return switch (this) {
            case MINING_STORM, PSIONIC_PULL, ABUNDANCE, ANTI_ENTROPY -> 1;
            case DOMAIN, RESONATE, CHARGE, PREACHER, SWIFT -> 2;
            case DECONSTRUCTION_BEAM, DEEP_COMPRESSION, SUMMON_TUNNEL -> 3;
            case FADED_ALCHEMY, SHROUD_VOYAGE -> 4;
        };
    }

    public Lang requirement() {
        if (this == ANTI_ENTROPY) return anyRequiredText;
        if (this == SWIFT) return anyTwoRequired;
        return switch (requiredTier()) {
            case 1 -> gtRequiredText;
            case 2 -> gtTwoRequired;
            case 3 -> gtThreeRequired;
            case 4 -> gtFourRequired;
            default -> throw new IllegalStateException("Unsupported spell tier for " + id);
        };
    }

    public int resonance(ManaData data) {
        if (this == ANTI_ENTROPY || this == SWIFT) {
            return highestResonance(data);
        }
        return data.getShroudContactLevel();
    }

    static int highestResonance(ManaData data) {
        int highest = 0;
        for (int level : data.get().values()) highest = Math.max(highest, level);
        return highest;
    }

    public boolean unlocked(ManaData data) {
        int required = requiredTier();
        return required == 4 ? data.hasIndustrialBroadcaster() : resonance(data) >= required;
    }

    public Spell spell(int tier) {
        if (!active) throw new IllegalStateException("Cannot cast a passive skill");
        if (tier == 1) return spell;
        return switch (this) {
            case MINING_STORM -> tier == 3 ? STORM_THREE : STORM_TWO;
            case PSIONIC_PULL -> tier == 3 ? PULL_THREE : PULL_TWO;
            case DOMAIN -> DOMAIN_TWO;
            case RESONATE -> RESONATE_TWO;
            case SUMMON_TUNNEL -> SubspaceTunnelBlock.spell(null, tier);
            default -> spell;
        };
    }

    public Component[] details(ItemStack stack) {
        int tier = ArcaneWandItem.skillTier(stack, this);
        Lang requirement = tier == 1 ? requirement() : switch (this) {
            case ANTI_ENTROPY -> tier == 3 ? gtFourRequired : anyTwoRequired;
            case PREACHER -> tier == 3 ? gtFourRequired : gtThreeRequired;
            case SWIFT, SUMMON_TUNNEL -> gtFourRequired;
            case MINING_STORM, PSIONIC_PULL -> tier == 3 ? gtThreeRequired : gtTwoRequired;
            default -> gtThreeRequired;
        };
        var required = requirement.translate();
        if (!active) return new Component[] { passiveInfo(tier), required };
        var spell = spell(tier);
        return new Component[] {
                spell.description.get(),
                (this == DEEP_COMPRESSION ? DeepCompression.costText : costText)
                        .translate(spell.cost, spell.cooldown / 20),
                required
        };
    }

    private static Component domainDescription() {
        return domainInfo.translate();
    }

    private static Component resonanceDescription() {
        return resonateInfo.translate();
    }

    private static Component miningStormInfo() {
        return effectText.translate(MobEffects.DIG_SPEED.getDisplayName(), 10, 30);
    }

    /** 施法成功才由法杖统一扣费和记录冷却。描述按需翻译，避免枚举初始化时读取语言字段。 */
    public record Spell(int cost, int cooldown, Predicate<ServerPlayer> action, Supplier<Component> description) {

        public boolean apply(ServerPlayer player) {
            return action.test(player);
        }
    }
}
