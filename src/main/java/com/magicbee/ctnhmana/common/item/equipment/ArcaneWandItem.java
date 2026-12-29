package com.magicbee.ctnhmana.common.item.equipment;

import com.lowdragmc.lowdraglib.gui.factory.HeldItemUIFactory;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import com.magicbee.ctnhmana.common.aura.AuraType;
import com.magicbee.ctnhmana.common.aura.PsionicAuraManager;
import com.magicbee.ctnhmana.common.blocks.SubspaceTunnelBlock;
import com.magicbee.ctnhmana.common.gui.ArcaneWandUi;
import com.magicbee.ctnhmana.data.ArcaneWandData;
import com.magicbee.ctnhmana.data.ManaData;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 奥术精灵法杖。能量及配置属于单把法杖，技能冷却属于世界中的玩家。 */
public class ArcaneWandItem extends Item implements HeldItemUIFactory.IHeldItemUIHolder {

    @Key("ctnhmana.arcane_wand.energy")
    @CN("虚境能量  %s / %s")
    @EN("Shroud energy  %s / %s")
    public static Lang energyText;
    @Key("ctnhmana.arcane_wand.locked")
    @CN("配置已锁定")
    @EN("Loadout locked")
    public static Lang lockedText;
    @CN("配置已解锁，按 N 重新选择技能")
    @EN("Loadout unlocked. Press N to change skills")
    public static Lang unlockedText;
    @CN("超越法杖改进")
    @EN("Transcendent Wand Upgrade")
    public static Lang upgradeTitle;
    @CN("超法杖改造")
    @EN("Super Wand Retrofit")
    public static Lang superUpgradeTitle;
    @Key("ctnhmana.arcane_wand.unbound")
    @CN("尚未绑定")
    @EN("Unbound")
    public static Lang unboundText;
    @Key("ctnhmana.arcane_wand.bound")
    @CN("绑定者：%s")
    @EN("Bound to %s")
    public static Lang boundText;
    @Key("ctnhmana.arcane_wand.denied")
    @CN("这把法杖已绑定其他使用者")
    @EN("This wand belongs to someone else")
    public static Lang deniedText;
    @Key("ctnhmana.arcane_wand.configure")
    @CN("请先打开法杖配置面板")
    @EN("Configure the wand first")
    public static Lang configureText;
    @Key("ctnhmana.arcane_wand.current")
    @CN("当前主动技能：%s")
    @EN("Selected spell: %s")
    public static Lang currentText;
    @Key("ctnhmana.arcane_wand.cooldown")
    @CN("%s 冷却中，剩余 %s 秒")
    @EN("%s is on cooldown for %s s")
    public static Lang cooldownText;
    @Key("ctnhmana.arcane_wand.empty")
    @CN("虚境能量不足")
    @EN("Not enough Shroud energy")
    public static Lang emptyText;
    @Key("ctnhmana.arcane_wand.cast")
    @CN("施法：%s · 剩余能量 %s")
    @EN("Cast: %s · %s energy left")
    public static Lang castText;
    @Key("ctnhmana.arcane_wand.no_effect")
    @CN("当前无法获得这个效果")
    @EN("This spell has no effect right now")
    public static Lang noEffectText;

    private static final int BASE_CAPACITY = 10_000;
    private static final String UPGRADED = "TranscendentWandUpgrade";
    private static final String ENERGY = "ShroudEnergy";
    private static final String OWNER = "WandOwner";
    private static final String OWNER_NAME = "WandOwnerName";
    private static final String ID = "ArcaneWandId";
    private static final String SKILLS = "EquippedSkills";
    private static final String SELECTED = "SelectedSkill";
    private static final String LOCK_VERSION = "WandLockVersion";
    private static final String EDITABLE = "WandEditable";
    private static final String GT_TWO = "WandGtTwo";
    private static final String GT_THREE = "WandGtThree";
    private static final String GT_FOUR = "WandGtFour";
    private static final String SUPER_UPGRADED = "WandSuperUpgraded";
    private static final String ANY_TWO = "WandAnyTwo";

    public ArcaneWandItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** 永久改进和配置解锁分别生效，解锁后旧技能在重新确认前仍然可用。 */
    private static void refreshWand(ItemStack stack, ServerLevel level) {
        var data = ManaData.getOrCreate(level);
        var tag = stack.getOrCreateTag();
        boolean gtTwo = data.getShroudContactLevel() >= 2;
        boolean anyTwo = gtTwo || ArcaneSkill.highestResonance(data) >= 2;
        applyUpgrades(stack, data);
        // 槽位改进永久保留，法术等级随全局共鸣变化。
        boolean gtThree = data.getShroudContactLevel() >= 3;
        boolean gtFour = data.hasIndustrialBroadcaster();
        if (tag.getBoolean(GT_FOUR) != gtFour) tag.putBoolean(GT_FOUR, gtFour);
        if (tag.getBoolean(GT_THREE) != gtThree) tag.putBoolean(GT_THREE, gtThree);
        if (tag.getBoolean(GT_TWO) != gtTwo) tag.putBoolean(GT_TWO, gtTwo);
        if (tag.getBoolean(ANY_TWO) != anyTwo) tag.putBoolean(ANY_TWO, anyTwo);
        if (!tag.hasUUID(OWNER) || !tag.contains(SKILLS, Tag.TAG_LIST)) return;
        long version = ArcaneWandData.get(level).unlockVersion(tag.getUUID(OWNER));
        if (tag.getLong(LOCK_VERSION) < version && !tag.getBoolean(EDITABLE)) {
            tag.putBoolean(EDITABLE, true);
        }
    }

    public static int skillTier(ItemStack stack, ArcaneSkill skill) {
        var tag = stack.getTag();
        if (tag == null) return 1;
        boolean third = tag.getBoolean(GT_THREE);
        boolean fourth = tag.getBoolean(GT_FOUR);
        return switch (skill) {
            case MINING_STORM, PSIONIC_PULL -> third ? 3 : tag.getBoolean(GT_TWO) ? 2 : 1;
            case DOMAIN, RESONATE -> third ? 2 : 1;
            case PREACHER -> fourth ? 3 : third ? 2 : 1;
            case ANTI_ENTROPY -> fourth ? 3 : tag.getBoolean(ANY_TWO) ? 2 : 1;
            case SWIFT, SUMMON_TUNNEL -> fourth ? 2 : 1;
            default -> 1;
        };
    }

    public static boolean editable(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(EDITABLE);
    }

    public static boolean upgraded(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(UPGRADED);
    }

    /** 也用于仓内法杖。仓室模拟投入时只在副本上计算，避免试插改变物品。 */
    public static void applyUpgrades(ItemStack stack, ManaData data) {
        if (!(stack.getItem() instanceof ArcaneWandItem)) return;
        if (data.getShroudContactLevel() >= 2 && !upgraded(stack)) stack.getOrCreateTag().putBoolean(UPGRADED, true);
        if (data.getShroudContactLevel() >= 4 && !superUpgraded(stack))
            stack.getOrCreateTag().putBoolean(SUPER_UPGRADED, true);
    }

    private static boolean superUpgraded(ItemStack stack) {
        return stack.hasTag() && stack.getTag().getBoolean(SUPER_UPGRADED);
    }

    public static int capacity(ItemStack stack) {
        return BASE_CAPACITY + (upgraded(stack) ? 10_000 : 0) + (superUpgraded(stack) ? 50_000 : 0);
    }

    public static int slots(ItemStack stack, boolean active) {
        return (active ? ArcaneSkill.ACTIVE_SLOTS : ArcaneSkill.PASSIVE_SLOTS)
                + (upgraded(stack) ? 1 : 0) + (superUpgraded(stack) ? 1 : 0);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return energy(stack) < capacity(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * energy(stack) / capacity(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xC587FF;
    }

    /** 兼容创造栏、指令和机器产出的无标签物品，读取提示时不修改客户端 NBT。 */
    public static void recharge(ItemStack stack, int amount) {
        if (amount > 0 && stack.getItem() instanceof ArcaneWandItem) {
            stack.getOrCreateTag().putInt(ENERGY, Math.min(capacity(stack), energy(stack) + amount));
        }
    }

    public static int energy(ItemStack stack) {
        var tag = stack.getTag();
        if (tag == null || !tag.contains(ENERGY, Tag.TAG_INT)) return BASE_CAPACITY;
        return Math.max(0, Math.min(capacity(stack), tag.getInt(ENERGY)));
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, Player player) {
        super.onCraftedBy(stack, level, player);
        if (level instanceof ServerLevel server) {
            refreshWand(stack, server);
            stack.getOrCreateTag().putInt(ENERGY, energy(stack));
        }
    }

    public static boolean ownedBy(ItemStack stack, Player player) {
        var tag = stack.getTag();
        return tag != null && tag.hasUUID(OWNER) && tag.getUUID(OWNER).equals(player.getUUID());
    }

    @Nullable
    public static UUID id(ItemStack stack) {
        var tag = stack.getTag();
        return tag != null && tag.hasUUID(ID) ? tag.getUUID(ID) : null;
    }

    /** 旧杖如果只装过已删除的占位主动技能，允许重新选择，保留绑定、能量与冷却。 */
    private static boolean hasLoadout(ItemStack stack) {
        var tag = stack.getTag();
        if (tag == null || !tag.contains(SKILLS, Tag.TAG_LIST)) return false;
        for (var entry : tag.getList(SKILLS, Tag.TAG_STRING)) {
            var skill = ArcaneSkill.byId(entry.getAsString());
            if (skill != null && skill.active) return true;
        }
        return false;
    }

    public static List<ArcaneSkill> equipped(ItemStack stack) {
        List<ArcaneSkill> result = new ArrayList<>();
        if (hasLoadout(stack)) {
            for (var entry : stack.getTag().getList(SKILLS, Tag.TAG_STRING)) {
                var skill = ArcaneSkill.byId(entry.getAsString());
                if (skill != null && !result.contains(skill)) result.add(skill);
            }
        }
        return result;
    }

    public static List<ArcaneSkill> activeSkills(ItemStack stack) {
        return equipped(stack).stream().filter(skill -> skill.active).toList();
    }

    @Nullable
    public static ArcaneSkill selected(ItemStack stack) {
        if (!hasLoadout(stack)) return null;
        var active = activeSkills(stack);
        var current = ArcaneSkill.byId(stack.getTag().getString(SELECTED));
        return active.contains(current) ? current : active.stream().findFirst().orElse(null);
    }

    /** N 键请求到达服务端时立即绑定。关闭面板会丢弃草稿，但不会解除绑定。 */
    public void openConfiguration(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(this) || player.containerMenu != player.inventoryMenu) return;
        CompoundTag tag = stack.getOrCreateTag();
        if (tag.hasUUID(OWNER) && !ownedBy(stack, player)) {
            player.displayClientMessage(deniedText.translate(), true);
            return;
        }
        refreshWand(stack, player.serverLevel());
        if (!tag.hasUUID(ID)) tag.putUUID(ID, UUID.randomUUID());
        tag.putUUID(OWNER, player.getUUID());
        tag.putString(OWNER_NAME, player.getGameProfile().getName());
        tag.putInt(ENERGY, energy(stack));
        ArcaneWandData.get(player.serverLevel()).bind(player.getUUID());
        player.inventoryMenu.broadcastChanges();
        HeldItemUIFactory.INSTANCE.openUI(player, InteractionHand.MAIN_HAND);
    }

    @Override
    public ModularUI createUI(Player player, HeldItemUIFactory.HeldItemHolder holder) {
        return new ArcaneWandUi(player, holder).create();
    }

    /** 客户端仅能请求选择已经装备的主动技能，切换时不改写装备栏和冷却。 */
    public static void select(ServerPlayer player, UUID wand, String skillId) {
        var stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof ArcaneWandItem) || !ownedBy(stack, player) ||
                !wand.equals(id(stack)) || !hasLoadout(stack))
            return;
        var skill = ArcaneSkill.byId(skillId);
        if (skill == null || !activeSkills(stack).contains(skill)) return;
        stack.getOrCreateTag().putString(SELECTED, skill.id);
        player.inventoryMenu.broadcastChanges();
        player.displayClientMessage(currentText.translate(skill.label(stack)), true);
    }

    /** 接收服务端面板自己维护的草稿，提交前复核当前法杖、槽位数和绑定者。 */
    public static boolean confirm(ServerPlayer player, UUID wand, List<ArcaneSkill> draft) {
        var stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof ArcaneWandItem) || !ownedBy(stack, player) ||
                wand == null || !wand.equals(id(stack)))
            return false;
        // 服务端按绑定者的解锁次数复核替换权限，客户端的可编辑标记只用于界面。
        long version = ArcaneWandData.get(player.serverLevel()).unlockVersion(player.getUUID());
        var tag = stack.getOrCreateTag();
        List<ArcaneSkill> fixed = tag.getLong(LOCK_VERSION) < version ? List.of() : equipped(stack);
        if (!fixed.isEmpty() && (!upgraded(stack) || draft.size() <= fixed.size() ||
                !draft.subList(0, fixed.size()).equals(fixed)))
            return false;
        var active = draft.stream().filter(skill -> skill.active).toList();
        if (active.isEmpty() || active.size() > slots(stack, true) ||
                draft.size() - active.size() > slots(stack, false) ||
                draft.stream().distinct().count() != draft.size())
            return false;
        for (var skill : draft.subList(fixed.size(), draft.size())) {
            if (!meetsRequirement(player, skill)) return false;
        }
        var list = new ListTag();
        for (var skill : draft) list.add(StringTag.valueOf(skill.id));
        tag.put(SKILLS, list);
        tag.putLong(LOCK_VERSION, version);
        tag.remove(EDITABLE);
        String current = tag.getString(SELECTED);
        if (active.stream().noneMatch(skill -> skill.id.equals(current))) tag.putString(SELECTED, active.get(0).id);
        return true;
    }

    private static boolean meetsRequirement(ServerPlayer player, ArcaneSkill skill) {
        var required = skill.requirement();
        if (skill.unlocked(ManaData.getOrCreate(player.serverLevel()))) return true;
        player.displayClientMessage(required.translate(), true);
        return false;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof ServerPlayer player) || player.tickCount % 20 != 0 ||
                !player.isAlive() || player.isSpectator())
            return;
        if (stack.hasTag() && stack.getTag().hasUUID(OWNER) && !ownedBy(stack, player)) return;
        refreshWand(stack, player.serverLevel());
        if (!hasLoadout(stack) || !ownedBy(stack, player)) return;

        var skills = equipped(stack);
        var world = player.serverLevel();
        var data = ManaData.getOrCreate(world);
        if (player.tickCount % 400 == 0 && skills.contains(ArcaneSkill.ABUNDANCE) &&
                ArcaneSkill.ABUNDANCE.unlocked(data)) {
            for (var target : world.players()) {
                if (target.isAlive() && !target.isSpectator() && player.distanceToSqr(target) <= 25) {
                    target.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 300, 0));
                }
            }
        }
        if (player.tickCount % 120 == 0 && skills.contains(ArcaneSkill.PREACHER) &&
                ArcaneSkill.PREACHER.unlocked(data)) {
            PsionicAuraManager.get(world).injectSquare(player.blockPosition(), 1, AuraType.INSTRUMENT_OF_DESIRE,
                    ArcaneSkill.preacherStrength(skillTier(stack, ArcaneSkill.PREACHER)));
        }
        if (player.tickCount % 200 == 0 && skills.contains(ArcaneSkill.CHARGE) && ArcaneSkill.CHARGE.unlocked(data) &&
                energy(stack) >= 100 && ArcaneEffects.chargeBatteries(player)) {
            stack.getOrCreateTag().putInt(ENERGY, energy(stack) - 100);
        }
        if (skills.contains(ArcaneSkill.ANTI_ENTROPY) && data.isZenithOpen() && energy(stack) < capacity(stack)) {
            int resonance = ArcaneSkill.ANTI_ENTROPY.resonance(data);
            int amount = resonance * skillTier(stack, ArcaneSkill.ANTI_ENTROPY);
            if (amount > 0) stack.getOrCreateTag().putInt(ENERGY, Math.min(capacity(stack), energy(stack) + amount));
        }
    }

    /** 伤害按玩家结算一次，多把携带传道者的法杖不重复减伤。 */
    public static float preacherReduction(ServerPlayer player) {
        var data = ManaData.getOrCreate(player.serverLevel());
        if (!ArcaneSkill.PREACHER.unlocked(data)) return 0;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (stack.getItem() instanceof ArcaneWandItem && ownedBy(stack, player) &&
                    equipped(stack).contains(ArcaneSkill.PREACHER)) {
                return data.getShroudContactLevel() >= 3 ? 0.12F : 0.10F;
            }
        }
        return 0;
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        var skill = selected(stack);
        if (skill != ArcaneSkill.DEEP_COMPRESSION && skill != ArcaneSkill.SUMMON_TUNNEL) {
            return super.onItemUseFirst(stack, context);
        }
        if (context.getPlayer() instanceof ServerPlayer player) {
            if (!ownedBy(stack, player)) player.displayClientMessage(deniedText.translate(), true);
            else cast(player, player.serverLevel(), stack, skill, context);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server && level instanceof ServerLevel world) {
            ArcaneSkill skill = selected(stack);
            if (stack.hasTag() && stack.getTag().hasUUID(OWNER) && !ownedBy(stack, player)) {
                player.displayClientMessage(deniedText.translate(), true);
            } else if (skill == null || !ownedBy(stack, player)) {
                player.displayClientMessage(configureText.translate(), true);
            } else {
                cast(server, world, stack, skill, null);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void cast(ServerPlayer player, ServerLevel level, ItemStack stack, ArcaneSkill skill,
                             @Nullable UseOnContext context) {
        if (!meetsRequirement(player, skill)) return;
        refreshWand(stack, level);
        var data = ArcaneWandData.get(level);
        long now = level.getServer().overworld().getGameTime();
        long remaining = data.remaining(player.getUUID(), skill.id, now);
        if (remaining > 0) {
            player.displayClientMessage(cooldownText.translate(skill.label(stack), (remaining + 19) / 20), true);
            return;
        }
        var spell = switch (skill) {
            case DEEP_COMPRESSION -> DeepCompression.prepare(player, context);
            case SUMMON_TUNNEL -> SubspaceTunnelBlock.spell(context, skillTier(stack, skill));
            default -> skill.spell(skillTier(stack, skill));
        };
        if (spell == null) {
            player.displayClientMessage(DeepCompression.invalidText.translate(), true);
            return;
        }
        int balance = energy(stack) - spell.cost();
        if (balance < 0) {
            player.displayClientMessage(emptyText.translate(), true);
            return;
        }
        if (!spell.apply(player)) {
            player.displayClientMessage((skill == ArcaneSkill.PSIONIC_PULL ? PsionicPull.noOres : noEffectText)
                    .translate(), true);
            return;
        }
        stack.getOrCreateTag().putInt(ENERGY, balance);
        boolean swift = equipped(stack).contains(ArcaneSkill.SWIFT) &&
                ArcaneSkill.SWIFT.unlocked(ManaData.getOrCreate(level));
        int cooldown = swift ? spell.cooldown() * (10 - skillTier(stack, ArcaneSkill.SWIFT)) / 10 : spell.cooldown();
        data.startCooldown(player.getUUID(), skill.id, now + cooldown);
        player.displayClientMessage(castText.translate(skill.label(stack), balance), true);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(energyText.translate(energy(stack), capacity(stack)).withStyle(ChatFormatting.LIGHT_PURPLE));
        if (superUpgraded(stack)) lines.add(superUpgradeTitle.translate().withStyle(ChatFormatting.GOLD));
        else if (upgraded(stack)) lines.add(upgradeTitle.translate().withStyle(ChatFormatting.AQUA));
        var tag = stack.getTag();
        lines.add(tag != null && tag.hasUUID(OWNER) ? boundText.translate(tag.getString(OWNER_NAME)) :
                unboundText.translate());
        var current = selected(stack);
        if (current != null) {
            lines.add((editable(stack) ? Component.translatableWithFallback(unlockedText.key(), "配置已解锁，按 N 重新选择技能") :
                    lockedText.translate()).withStyle(ChatFormatting.GOLD));
            lines.add(currentText.translate(current.label(stack)));
            lines.addAll(List.of(current.details(stack)));
        }
    }
}
