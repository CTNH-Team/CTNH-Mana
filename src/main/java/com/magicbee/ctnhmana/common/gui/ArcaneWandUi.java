package com.magicbee.ctnhmana.common.gui;

import com.lowdragmc.lowdraglib.gui.factory.HeldItemUIFactory;
import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.texture.*;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import com.magicbee.ctnhmana.common.item.equipment.ArcaneSkill;
import com.magicbee.ctnhmana.common.item.equipment.ArcaneWandItem;
import com.magicbee.ctnhmana.data.ManaData;
import com.magicbee.ctnhmana.registry.CMGuiTextures;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** 每次打开面板都从法杖创建独立草稿。按钮由 LDLib 同步，服务端不接受客户端上传的配置列表。 */
public final class ArcaneWandUi {

    @Key("ctnhmana.arcane_wand.skills")
    @CN("可选技能")
    @EN("Available skills")
    public static Lang skillsText;
    @Key("ctnhmana.arcane_wand.passives")
    @CN("被动装备栏")
    @EN("Passives")
    public static Lang passivesText;
    @Key("ctnhmana.arcane_wand.actives")
    @CN("主动装备栏")
    @EN("Active spells")
    public static Lang activesText;
    @Key("ctnhmana.arcane_wand.equip")
    @CN("点击添加或移除技能")
    @EN("Click to toggle")
    public static Lang equipText;
    @Key("ctnhmana.arcane_wand.confirm")
    @CN("确认并锁定")
    @EN("Confirm and lock")
    public static Lang confirmText;
    @Key("ctnhmana.arcane_wand.lock_until_ascension")
    @CN("确认后锁定，升华时可重新选择")
    @EN("Locks until ascension")
    public static Lang warningText;
    @Key("ctnhmana.arcane_wand.required")
    @CN("请至少装备一个主动技能")
    @EN("Equip at least one spell")
    public static Lang requiredText;
    @CN("尚未解锁技能")
    @EN("No skills unlocked")
    public static Lang noSkills;
    @CN("可补装，已锁定的技能无法替换")
    @EN("Existing skills stay locked")
    public static Lang appendOnly;
    @CN("补装并锁定")
    @EN("Add and lock")
    public static Lang confirmAddition;

    private static final int GOLD = 0xFFFFD484;
    private static final int LILAC = 0xFFE1CAFF;
    private final Player player;
    private final HeldItemUIFactory.HeldItemHolder holder;
    private final UUID wand;
    private final boolean locked;
    private final List<ArcaneSkill> fixed;
    private final int activeSlots;
    private final int passiveSlots;
    private final List<ArcaneSkill> draft;
    private ButtonWidget confirmButton;
    private final EnumMap<ArcaneSkill, ButtonWidget> buttons = new EnumMap<>(ArcaneSkill.class);
    private final EnumSet<ArcaneSkill> unlocked = EnumSet.noneOf(ArcaneSkill.class);
    private final WidgetGroup root = new SkillPanel();

    public ArcaneWandUi(Player player, HeldItemUIFactory.HeldItemHolder holder) {
        this.player = player;
        this.holder = holder;
        var stack = holder.getHeld();
        wand = ArcaneWandItem.id(stack);
        draft = ArcaneWandItem.equipped(stack);
        fixed = ArcaneWandItem.editable(stack) ? List.of() : List.copyOf(draft);
        activeSlots = ArcaneWandItem.slots(stack, true);
        passiveSlots = ArcaneWandItem.slots(stack, false);
        locked = !fixed.isEmpty() && (!ArcaneWandItem.upgraded(stack) || fixed.size() >= activeSlots + passiveSlots);
    }

    public ModularUI create() {
        root.setBackground(CMGuiTextures.SHROUND_BACKGROUND, new ColorBorderTexture(1, GOLD));
        panel(5, 5, 106, 198);
        label(9, 11, 98, GOLD, () -> skillsText.translate().getString());
        for (var skill : ArcaneSkill.ALL) {
            var button = new ButtonWidget(11, 27, 94, 11, new GuiTextureGroup(
                    new ColorRectTexture(skill.active ? 0xFF23223F : 0xFF10353A),
                    new TextTexture(() -> (draft.contains(skill) ? "§6◆ " : "") +
                            skill.label(holder.getHeld()).getString())),
                    click -> toggle(skill));
            if (!locked && !fixed.contains(skill)) button.setHoverTexture(new ColorBorderTexture(1, GOLD));
            button.setVisible(false);
            buttons.put(skill, button);
            root.addWidget(button);
        }
        label(9, 93, 98, LILAC, () -> unlocked.isEmpty() ? noSkills.translate().getString() : "");
        label(7, 186, 102, LILAC, () -> (locked ? ArcaneWandItem.lockedText : equipText).translate().getString());

        // 右上能量条仅显示当前杖的能量，不读取玩家共享冷却。
        panel(115, 5, 170, 38);
        int energy = ArcaneWandItem.energy(holder.getHeld());
        int capacity = ArcaneWandItem.capacity(holder.getHeld());
        label(118, 12, 164, LILAC, () -> ArcaneWandItem.energyText.translate(energy, capacity).getString());
        root.addWidget(new ImageWidget(126, 29, 148, 6, new ColorRectTexture(0xFF30243E)));
        int fill = energy * 148 / capacity;
        if (fill > 0) root.addWidget(new ImageWidget(126, 29, fill, 6, new ColorRectTexture(0xFFC587FF)));
        equipmentRow(false, 47, passiveSlots);
        equipmentRow(true, 102, activeSlots);

        // 升华或调试解锁后，旧配置作为可编辑草稿，关闭面板不会覆盖原配置。
        label(115, 161, 170, GOLD, () -> {
            if (locked) return ArcaneWandItem.lockedText.translate().getString();
            if (!fixed.isEmpty()) return appendOnly.translate().getString();
            if (draft.stream().noneMatch(skill -> skill.active)) return requiredText.translate().getString();
            return Component.translatableWithFallback(warningText.key(), "确认后锁定，升华时可重新选择").getString();
        });
        if (!locked) {
            confirmButton = new ButtonWidget(138, 178, 124, 22, new GuiTextureGroup(
                    new ColorRectTexture(0xFF342145), new ColorBorderTexture(1, GOLD),
                    new TextTexture((fixed.isEmpty() ? confirmText : confirmAddition).translate().getString())),
                    click -> {
                        if (!click.isRemote && player instanceof ServerPlayer server &&
                                ArcaneWandItem.confirm(server, wand, draft)) {
                            server.closeContainer();
                            server.inventoryMenu.broadcastChanges();
                            server.displayClientMessage(ArcaneWandItem.lockedText.translate(), true);
                        }
                    });
            confirmButton.setHoverTexture(new ColorBorderTexture(2, GOLD));
            root.addWidget(confirmButton);
            updateConfirmButton();
        }
        return new ModularUI(290, 208, holder, player).widget(root);
    }

    private void panel(int x, int y, int width, int height) {
        root.addWidget(new ImageWidget(x, y, width, height, new GuiTextureGroup(
                new ColorRectTexture(0xD4111021), new ColorBorderTexture(1, 0xFF766089))));
    }

    private void label(int x, int y, int width, int color, Supplier<String> text) {
        root.addWidget(new ImageWidget(x, y, width, 12, new TextTexture(text).setWidth(width).setColor(color)));
    }

    private void equipmentRow(boolean active, int y, int slots) {
        panel(115, y, 170, 51);
        label(118, y + 5, 164, GOLD, () -> (active ? activesText : passivesText).translate().getString());
        int width = 162 / slots;
        for (int i = 0; i < slots; i++) {
            int slot = i;
            root.addWidget(new ButtonWidget(120 + i * width, y + 21, width - 2, 23,
                    new GuiTextureGroup(new ColorBorderTexture(1, 0xFF816D93), new TextTexture(() -> {
                        var skill = at(active, slot);
                        return skill == null ? "—" : skill.label(holder.getHeld()).getString();
                    }).setWidth(width - 4)), click -> {
                        var skill = at(active, slot);
                        if (skill != null) toggle(skill);
                    }));
        }
    }

    private ArcaneSkill at(boolean active, int index) {
        return draft.stream().filter(skill -> skill.active == active && unlocked.contains(skill))
                .skip(index).findFirst().orElse(null);
    }

    /** 同一技能不可重复装备。再次点击左侧技能或右侧槽位即可卸下。 */
    private void toggle(ArcaneSkill skill) {
        if (locked || fixed.contains(skill) || !unlocked.contains(skill)) return;
        if (!draft.remove(skill)) {
            int capacity = skill.active ? activeSlots : passiveSlots;
            if (draft.stream().filter(entry -> entry.active == skill.active).count() >= capacity) return;
            draft.add(skill);
        }
        updateConfirmButton();
    }

    private void updateConfirmButton() {
        if (confirmButton != null) {
            confirmButton.setActive(draft.size() > fixed.size() && draft.stream().anyMatch(skill -> skill.active));
        }
    }

    /** 控件编号两端固定，只同步服务端判定的解锁状态，避免隐藏按钮导致点击错位。 */
    private final class SkillPanel extends WidgetGroup {

        private static final int UNLOCK_UPDATE = 100;
        private int lastMask;

        private SkillPanel() {
            super(0, 0, 290, 208);
        }

        private int unlockedMask() {
            if (!(player instanceof ServerPlayer server)) return 0;
            var data = ManaData.getOrCreate(server.serverLevel());
            int mask = 0;
            for (var skill : ArcaneSkill.ALL) {
                if (skill.unlocked(data)) mask |= 1 << skill.ordinal();
            }
            return mask;
        }

        private void showUnlocked(int mask) {
            lastMask = mask;
            unlocked.clear();
            for (var skill : ArcaneSkill.ALL) {
                var button = buttons.get(skill);
                boolean visible = (mask & (1 << skill.ordinal())) != 0;
                button.setVisible(visible);
                if (visible) {
                    button.setHoverTooltips(skill.details(holder.getHeld()));
                    // 为 IV 级技能保留空间，末行不能盖住下方的装备提示。
                    button.setSelfPosition(11, 24 + unlocked.size() * 11);
                    unlocked.add(skill);
                }
            }
            draft.removeIf(skill -> !fixed.contains(skill) && !unlocked.contains(skill));
            updateConfirmButton();
        }

        @Override
        public void writeInitialData(FriendlyByteBuf buffer) {
            super.writeInitialData(buffer);
            showUnlocked(unlockedMask());
            buffer.writeVarInt(lastMask);
        }

        @Override
        public void readInitialData(FriendlyByteBuf buffer) {
            super.readInitialData(buffer);
            showUnlocked(buffer.readVarInt());
        }

        @Override
        public void detectAndSendChanges() {
            super.detectAndSendChanges();
            int mask = unlockedMask();
            if (mask == lastMask) return;
            showUnlocked(mask);
            writeUpdateInfo(UNLOCK_UPDATE, buffer -> buffer.writeVarInt(mask));
        }

        @Override
        public void readUpdateInfo(int id, FriendlyByteBuf buffer) {
            if (id == UNLOCK_UPDATE) showUnlocked(buffer.readVarInt());
            else super.readUpdateInfo(id, buffer);
        }
    }
}
