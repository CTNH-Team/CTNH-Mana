package com.magicbee.ctnhmana.common.item;

import com.lowdragmc.lowdraglib.gui.factory.HeldItemUIFactory;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.texture.ColorBorderTexture;
import com.lowdragmc.lowdraglib.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ComponentPanelWidget;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.api.recipe.condition.ZenithCondition;
import com.magicbee.ctnhmana.common.event.DestructionSeason;
import com.magicbee.ctnhmana.common.world.Alfheim;
import com.magicbee.ctnhmana.data.ArcaneWandData;
import com.magicbee.ctnhmana.data.ManaData;
import com.magicbee.ctnhmana.registry.CMGuiTextures;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;
import java.util.function.Consumer;

/** 深境之星。开门状态属于当前维度，法杖调试只作用于使用者。 */
public class ZenithDebugToolItem extends Item implements HeldItemUIFactory.IHeldItemUIHolder {

    @CN("深境之星")
    @EN("Star of the Depths")
    public static Lang starName;
    @CN("debug工具")
    @EN("Debug tool")
    public static Lang debugTool;
    @CN("超越第四面墙的力量")
    @EN("Power beyond the fourth wall")
    public static Lang fourthWall;
    @CN("立即完成所有冷却")
    @EN("Reset all cooldowns")
    public static Lang finishCooldowns;
    @CN("解锁所有法杖")
    @EN("Unlock all wands")
    public static Lang unlockWands;
    @CN("你的所有法杖技能已冷却完毕")
    @EN("All your wand spells are ready")
    public static Lang cooldownsFinished;
    @CN("你的所有法杖已解锁，按 N 重新选择技能")
    @EN("Your wands are unlocked. Press N to change skills")
    public static Lang wandsUnlocked;

    @CN("虚境是否开启")
    @EN("Shroud open")
    public static Lang openState;
    @CN("开启 / 关闭")
    @EN("Toggle")
    public static Lang toggle;
    @CN("亚尔夫海姆 · 毁灭季")
    @EN("Alfheim · Season of Ruin")
    public static Lang ruinSeason;
    @CN("切换毁灭季")
    @EN("Toggle ruin")
    public static Lang toggleRuin;
    @CN("超主等级 · 当前维度共享")
    @EN("Overlord levels · This dimension")
    public static Lang paths;
    @CN("已开启")
    @EN("Open")
    public static Lang opened;
    @CN("未开启")
    @EN("Closed")
    public static Lang closed;

    public ZenithDebugToolItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatableWithFallback(starName.key(), "深境之星");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatableWithFallback(debugTool.key(), "debug工具").withStyle(ChatFormatting.DARK_PURPLE));
        lines.add(Component.translatableWithFallback(fourthWall.key(), "超越第四面墙的力量").withStyle(ChatFormatting.AQUA));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            HeldItemUIFactory.INSTANCE.openUI(serverPlayer, hand);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    private static Component state(boolean active) {
        return active ? Component.translatableWithFallback(opened.key(), "已开启").withStyle(ChatFormatting.GREEN) :
                Component.translatableWithFallback(closed.key(), "未开启").withStyle(ChatFormatting.GRAY);
    }

    @Override
    public ModularUI createUI(Player player, HeldItemUIFactory.HeldItemHolder holder) {
        var ui = new ModularUI(270, 211, holder, player).background(CMGuiTextures.SHROUND_BACKGROUND);
        // 面板由服务端提供文本，客户端无需读取或保存世界数据。
        ui.widget(new ComponentPanelWidget(14, 17, lines -> {
            lines.clear();
            if (player.level() instanceof ServerLevel level) {
                lines.add(Component.translatableWithFallback(openState.key(), "虚境是否开启").append("  ")
                        .append(state(ManaData.getOrCreate(level).isZenithOpen())));
            }
        }).setMaxWidthLimit(158));
        ui.widget(new ButtonWidget(178, 10, 80, 23, new GuiTextureGroup(
                new ColorRectTexture(0xFF283051), new ColorBorderTexture(1, 0xFFB69251),
                new TextTexture(() -> Component.translatableWithFallback(toggle.key(), "开启 / 关闭").getString())),
                click -> {
                    if (click.isRemote || !(player.level() instanceof ServerLevel level) ||
                            !holder.getHeld().is(this))
                        return;
                    // 调试开关不触发入侵、不给予等级，也不删除已经取得的接触记录。
                    var data = ManaData.getOrCreate(level);
                    data.setZenithOpen(!data.isZenithOpen());
                }).setHoverTexture(new ColorBorderTexture(2, 0xFFFFD681)));
        ui.widget(new ImageWidget(12, 40, 246, 1, new ColorRectTexture(0xFFB69251)));
        ui.widget(new ImageWidget(12, 44, 246, 12,
                new TextTexture(() -> Component.translatableWithFallback(paths.key(), "超主等级 · 当前维度共享").getString())
                        .setColor(0xFFFFD681)));
        for (int i = 0; i < ManaData.PATHS.size(); i++) {
            String type = ManaData.PATHS.get(i);
            int y = 58 + i * 19;
            ui.widget(new ComponentPanelWidget(14, y + 3, lines -> {
                lines.clear();
                if (!(player.level() instanceof ServerLevel level)) return;
                var data = ManaData.getOrCreate(level);
                int tier = data.get().getOrDefault(type, 0);
                lines.add(Component.literal(type + "   ").append(state(data.isZenithOpen() && tier > 0))
                        .append("   " + tier + " · ").append(ZenithCondition.contactName(tier)));
            }).setMaxWidthLimit(188));
            ui.widget(levelButton(205, y, type, -1, player, holder));
            ui.widget(levelButton(233, y, type, 1, player, holder));
        }
        ui.widget(new ImageWidget(12, 137, 246, 1, new ColorRectTexture(0xFFB69251)));
        ui.widget(wandButton(12, player, holder, finishCooldowns, "立即完成所有冷却", server -> {
            ArcaneWandData.get(server.serverLevel()).finishCooldowns(server.getUUID());
            server.displayClientMessage(Component.translatableWithFallback(cooldownsFinished.key(),
                    "你的所有法杖技能已冷却完毕"), true);
        }));
        ui.widget(wandButton(138, player, holder, unlockWands, "解锁所有法杖", server -> {
            ArcaneWandData.get(server.serverLevel()).unlockWands(server.getUUID());
            server.displayClientMessage(Component.translatableWithFallback(wandsUnlocked.key(),
                    "你的所有法杖已解锁，按 N 重新选择技能"), true);
        }));
        // 深境之星可从其他维度操作，季节始终属于亚尔夫海姆。
        ui.widget(new ComponentPanelWidget(14, 184, lines -> {
            lines.clear();
            if (!(player instanceof ServerPlayer server)) return;
            var level = server.serverLevel().getServer().getLevel(Alfheim.LEVEL);
            if (level != null) {
                lines.add(Component.translatableWithFallback(ruinSeason.key(), "亚尔夫海姆 · 毁灭季")
                        .append("  ").append(state(DestructionSeason.isActive(level))));
            }
        }).setMaxWidthLimit(158));
        ui.widget(new ButtonWidget(178, 177, 80, 23, new GuiTextureGroup(
                new ColorRectTexture(0xFF382250), new ColorBorderTexture(1, 0xFFBB75ED),
                new TextTexture(() -> Component.translatableWithFallback(toggleRuin.key(), "切换毁灭季").getString())),
                click -> {
                    if (click.isRemote || !(player instanceof ServerPlayer server) || !holder.getHeld().is(this))
                        return;
                    var level = server.serverLevel().getServer().getLevel(Alfheim.LEVEL);
                    if (level == null) return;
                    boolean entering = !DestructionSeason.isActive(level);
                    if (entering && server.serverLevel() == level) server.closeContainer();
                    DestructionSeason.set(level, entering);
                }).setHoverTexture(new ColorBorderTexture(2, 0xFFE6AEFF)));
        return ui;
    }

    private ButtonWidget levelButton(int x, int y, String type, int delta, Player player,
                                     HeldItemUIFactory.HeldItemHolder holder) {
        var button = new ButtonWidget(x, y, 25, 16, new GuiTextureGroup(
                new ColorRectTexture(0xFF283051), new ColorBorderTexture(1, 0xFFB69251),
                new TextTexture(delta > 0 ? "+" : "-")), click -> {
                    if (click.isRemote || !(player instanceof ServerPlayer server) || !holder.getHeld().is(this))
                        return;
                    // 调试只改当前维度的指定路线，不执行升华流程。
                    var data = ManaData.getOrCreate(server.serverLevel());
                    int old = data.get().getOrDefault(type, 0);
                    int tier = Math.max(0, Math.min(5, old + delta));
                    if (tier != old) data.ChangeLevel(type, tier);
                });
        button.setHoverTexture(new ColorBorderTexture(2, 0xFFFFD681));
        return button;
    }

    private ButtonWidget wandButton(int x, Player player, HeldItemUIFactory.HeldItemHolder holder, Lang label,
                                    String fallback, Consumer<ServerPlayer> action) {
        var button = new ButtonWidget(x, 147, 120, 23, new GuiTextureGroup(
                new ColorRectTexture(0xFF283051), new ColorBorderTexture(1, 0xFFB69251),
                new TextTexture(() -> Component.translatableWithFallback(label.key(), fallback).getString())),
                click -> {
                    if (!click.isRemote && player instanceof ServerPlayer server && holder.getHeld().is(this)) {
                        action.accept(server);
                    }
                });
        button.setHoverTexture(new ColorBorderTexture(2, 0xFFFFD681));
        return button;
    }
}
