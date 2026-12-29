package com.magicbee.ctnhmana.common.gui;

import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyUIProvider;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;

import com.lowdragmc.lowdraglib.gui.texture.*;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.ProgressWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.utils.Position;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.api.recipe.condition.ZenithCondition;
import com.magicbee.ctnhmana.common.aura.AuraType;
import com.magicbee.ctnhmana.common.aura.PsionicAuraManager;
import com.magicbee.ctnhmana.common.aura.PsionicAuraManager.AscensionSurvey;
import com.magicbee.ctnhmana.common.item.equipment.ArcaneWandItem;
import com.magicbee.ctnhmana.common.multiblock.ZenithMatrixMachine;
import com.magicbee.ctnhmana.data.AbundanceProject;
import com.magicbee.ctnhmana.data.ManaData;
import com.magicbee.ctnhmana.registry.CMGuiTextures;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/** 天顶矩阵的两个页签。象限和等级选择只属于本次界面，探索结果由服务端结算。 */
public class ShroudUi implements IFancyUIProvider {

    private static final int GOLD = 0xFFFFD681;
    private static final int SILVER = 0xFFBBCBD6;
    private static final ResourceTexture DIAL = texture("celestial_dial");
    private static final ResourceTexture DIVIDER = texture("celestial_divider");
    private static final ResourceTexture EYE = texture("eye");
    private static final ResourceTexture EYE_LIT = texture("eye_lit");
    private static final ResourceTexture TIER = texture("tier");
    private static final ResourceTexture TIER_LIT = texture("tier_lit");
    private static final String[] NUMERALS = { "I", "II", "III", "IV", "V" };

    // 图标按等级和列排列，前三级的说明与虚境.md 同序。
    private static final Item[][] EFFECTS = {
            { Items.AMETHYST_SHARD, Items.SPYGLASS, Items.ENDER_PEARL, Items.BOOK },
            { Items.GHAST_TEAR, Items.BLAZE_POWDER, Items.GOLDEN_APPLE, Items.COMPASS },
            { Items.BLAZE_ROD, Items.ECHO_SHARD, Items.NETHER_STAR, Items.DIAMOND },
            { Items.ENDER_EYE, Items.TOTEM_OF_UNDYING, Items.BEACON, Items.ELYTRA },
            { Items.END_CRYSTAL, Items.DRAGON_EGG, Items.ENCHANTED_BOOK, Items.NETHERITE_INGOT }
    };

    @CN("虚境探索")
    @EN("Explore the Shroud")
    public static Lang explore;
    @CN("虚境等级")
    @EN("Shroud tiers")
    public static Lang tiers;
    @CN("渴求之器具")
    @EN("Instrument of Desire")
    public static Lang desire;
    @CN("共鸣之主：%s")
    @EN("Resonance patron: %s")
    public static Lang resonancePatron;
    @CN("未知存在")
    @EN("Undiscovered")
    public static Lang unknown;
    @CN("效果待定")
    @EN("Effect pending")
    public static Lang pending;
    @CN("接触等级 %s")
    @EN("Contact level %s")
    public static Lang contact;
    @CN("进入下一级的条件")
    @EN("Next tier requirements")
    public static Lang requirements;
    @CN("升华")
    @EN("Ascend")
    public static Lang ascend;
    @CN("放入探索物品")
    @EN("Insert an offering")
    public static Lang offering;
    @CN("I 级灵能光环扩散格数 %s/%s")
    @EN("Tier I aura coverage %s/%s")
    public static Lang auraCoverage;
    @CN("选择 II 级查看升华条件")
    @EN("Select II to view requirements")
    public static Lang selectSecondTier;
    @CN("已升华至 GT II")
    @EN("Ascended to GT II")
    public static Lang ascended;
    @CN("光环覆盖不足")
    @EN("Insufficient aura coverage")
    public static Lang needCoverage;
    @CN("升华材料不足")
    @EN("Missing materials")
    public static Lang needMaterials;
    @CN("需要成型的天顶矩阵")
    @EN("Form the Zenith Matrix first")
    public static Lang needMatrix;
    @CN("提交下列材料，升华至 GT II")
    @EN("Submit these items to ascend to GT II")
    public static Lang submitMaterials;
    @CN("%s 级及以上光环格数")
    @EN("Aura columns at tier %s+")
    public static Lang tierColumns;
    @CN("灵能光环中的机器")
    @EN("Machines in aura")
    public static Lang auraMachines;
    @CN("特殊项目：丰饶的渴求")
    @EN("Project: Desire for Abundance")
    public static Lang specialProject;
    @CN("准备执行特殊项目")
    @EN("Prepare special project")
    public static Lang prepareProject;
    @CN("在天顶矩阵的丰饶献祭仓献祭至少 20 种锭，共 200 万个，每种最多 10 万个。")
    @EN("Offer 2,000,000 ingots of at least 20 types in the Zenith Matrix. Limit 100,000 per type.")
    public static Lang projectHint;
    @CN("确认升华至 GT III")
    @EN("Confirm GT III")
    public static Lang confirmThird;
    @CN("已升华至 GT III")
    @EN("Ascended to GT III")
    public static Lang thirdComplete;
    @CN("请满足上方升华条件")
    @EN("Meet the requirements above")
    public static Lang thirdMissing;

    @CN("虚境的奥秘尚待探索")
    @EN("The mysteries of the Shroud await exploration")
    public static Lang locked;
    @CN("探索中")
    @EN("Exploring")
    public static Lang exploring;
    @CN("请检查结构及 UV 供电")
    @EN("Check structure and UV power")
    public static Lang checkPower;

    // 各条按标题、机制、叙述分行。中文原文也用作尚未生成语言包时的回退文本。
    @CN({
            "灵能扩散理论",
            "天顶矩阵作用范围内，渴求之器具光环强度每秒 +5。",
            "激活 I 级器具光环效果。",
            "我们新揭示的实体的力量在这个世界还过于微弱，为了增强它的力量，我们必须将虚境的影响直接作用于现实之中。"
    })
    @EN({
            "Psionic Diffusion Theory",
            "The Zenith Matrix adds 5 Instrument of Desire aura strength per second within its range.",
            "Activates the level I aura of the Instrument of Desire.",
            "The entity we have uncovered is still too weak in this world. To strengthen it, we must bring the Shroud's influence directly into reality."
    })
    public static Lang[] psionicDiffusion;

    @CN("光环影响")
    @EN("Aura effects")
    public static Lang auraEffects;
    @CN("魔力机器速度 %s")
    @EN("Mana speed %s")
    public static Lang auraMachineSpeed;

    private static final String GAZE_NAME = "丰饶的注视";
    private static final String GAZE_EFFECT = "解锁成本更低的视域符文制作方案。";
    private static final String GAZE_LORE = "主以注视祝福我们，我们也以注视回应。";
    @CN({ GAZE_NAME, GAZE_EFFECT, GAZE_LORE })
    @EN({
            "Gaze of Abundance",
            "Unlocks a cheaper recipe for the Rune of Sight.",
            "Our patron blesses us with a gaze, and we return it."
    })
    public static Lang[] abundantGaze;

    private static final String WAND_NAME = "超越法杖制作方案";
    private static final String WAND_EFFECT = "解锁奥术精灵法杖的制作方案。";
    private static final String WAND_LORE = "旧有的法杖已无法承载奥术的本质。我们需要一根更强大的法杖。";
    @CN({ WAND_NAME, WAND_EFFECT, WAND_LORE })
    @EN({
            "Transcendent Wand Design",
            "Unlocks the recipe for the Arcane Elven Wand.",
            "Our old wands can no longer hold the essence of the arcane. We need a more powerful wand."
    })
    public static Lang[] transcendentWand;

    private static final String MINER_NAME = "黄金挖掘者";
    private static final String MINER_EFFECT = "天顶矩阵为周围的玩家提供急迫 II，并为奥术精灵法杖解锁更多法术类型。";
    private static final String MINER_LORE = "要让我们的产线如虚境般宏伟，我们就必须获得更多原料。";
    @CN({ MINER_NAME, MINER_EFFECT, MINER_LORE })
    @EN({
            "Golden Digger",
            "The Zenith Matrix grants Haste II to nearby players and unlocks more spell types for the Arcane Elven Wand.",
            "To make our production lines as grand as the Shroud, we must gather more raw materials."
    })
    public static Lang[] goldenDigger;

    @CN({
            "器具扩散者",
            "解锁器具圣械，一种传播灵能光环的机器。",
            "器具光环现在可达到 II 级。",
            "在现实中留下我们繁荣和渴求的信标。"
    })
    @EN({
            "Instrument Diffuser",
            "Unlocks the Sacred Instrument, a machine that spreads psionic auras.",
            "The Instrument of Desire aura can now reach level II.",
            "Leave a beacon of our prosperity and desire in the physical world."
    })
    public static Lang[] instrumentDiffuser;

    @CN({
            "激活机魂",
            "为奥术精灵法杖解锁更多法术类型。",
            "I 级器具光环新增效果：魔力机器运行速度 +5%%。",
            "谁说机器和流水线没有灵魂？"
    })
    @EN({
            "Awaken the Machine Spirit",
            "Unlocks more spell types for the Arcane Elven Wand.",
            "The level I Instrument of Desire aura now makes mana machines run 5%% faster.",
            "Who says machines and assembly lines have no soul?"
    })
    public static Lang[] machineSpirit;

    @CN({
            "科学世纪的炼金术",
            "魔力反应器解锁更多特殊合成配方。",
            "“炼金术”往往被认为是迷信的产物，毫无流线价值可言，",
            "但是在我们的改进下，我们的魔力反应器也可以模拟过去的奇迹。"
    })
    @EN({
            "Alchemy in the Age of Science",
            "Unlocks more special crafting recipes for the Mana Reactor.",
            "Alchemy was often dismissed as superstition with no place on a production line.",
            "With our improvements, the Mana Reactor can recreate the miracles of the past."
    })
    public static Lang[] scientificAlchemy;

    @CN({
            "奥术精灵法杖增加 1 个被动槽和 1 个主动槽。",
            "虚境能量上限 +10,000。",
            "更强，更玄奥。"
    })
    @EN({
            "Adds one passive slot and one active slot to the Arcane Elven Wand.",
            "Increases Shroud energy capacity by 10,000.",
            "Greater power. Deeper mysteries."
    })
    public static Lang[] wandUpgrade;

    @CN({
            "过度消耗",
            "所有魔力机器耗能 +20%%。",
            "这股力量对主世界的渗透愈发强大，",
            "但这只是一些必要的代价罢了。"
    })
    @EN({
            "Excessive Consumption",
            "All mana machines consume 20%% more energy.",
            "This power seeps ever deeper into the Overworld.",
            "A necessary price, nothing more."
    })
    public static Lang[] excessiveConsumption;

    @CN({
            "机魂共体",
            "解锁强大的自动化机器的制作配方。",
            "为奥术精灵法杖解锁更多法术类型。",
            "“用虚境的力量，我们完全可以让机魂自己行动起来，",
            "何乐而不为呢？”"
    })
    @EN({
            "Machine Spirit Communion",
            "Unlocks recipes for powerful automation machines.",
            "Unlocks more spell types for the Arcane Elven Wand.",
            "“With the power of the Shroud, we could let machine spirits act on their own.",
            "Why wouldn't we?”"
    })
    public static Lang[] machineCommunion;

    @CN({
            "超能光环",
            "器具圣械作用范围 +50%%。",
            "范围内每有一台机器，每次注入的光环强度就增加 1 点，最多增加 20 点。",
            "II 级器具光环覆盖整个区块时，该区块内每有一台机器运行，",
            "魔力机器运行速度就提高 5%%，最高提高 50%%。",
            "器具光环现在可达到 III 级，为光环内的玩家提供急迫 V。",
            "没有什么比我们的光环更加荣耀。"
    })
    @EN({
            "Empowered Aura",
            "Increases the Sacred Instrument's range by 50%%.",
            "Each machine in range adds 1 strength per pulse, up to 20.",
            "When a tier II Instrument aura covers an entire chunk, each running machine",
            "in that chunk increases mana machine speed by 5%%, up to 50%%.",
            "The Instrument aura can now reach tier III, granting players Haste V.",
            "Nothing shines more gloriously than our aura."
    })
    public static Lang[] empoweredAura;

    @CN({
            "究极魔力金属理论",
            "魔力反应器解锁新的配方，最终将通向一种超能金属。",
            "绝对的媒介，绝对的繁荣，即使投入亿万材料也必须珍惜。"
    })
    @EN({
            "Ultimate Mana Metal Theory",
            "Unlocks new Mana Reactor recipes that lead to a supercharged metal.",
            "The perfect medium. Absolute prosperity. Treasure it, even at the cost of countless materials."
    })
    public static Lang[] ultimateManaMetal;

    @CN({ "消耗性欲望", "魔力机器额外耗电 +30%%。", "器具光环中的其他机器耗电 +20%%。", "永远无法填满此等欲望。" })
    @EN({ "Consuming Desire", "Mana machines consume 30%% more power.",
            "Other machines in the Instrument aura consume 20%% more power.", "No bounty can sate such desire." })
    public static Lang[] consumingDesire;

    @CN({ "产业广播者", "天顶尖塔的任意强化槽可放入一张已绑定的超链接卡。", "扩散时从 AE 网络抽取 EU，聚焦时向网络送出 EU，中转时不交换 EU。",
            "解锁更多奥术精灵法杖的法术类型。", "我们的光环无处不在，我们的机器无处不在，", "我们对产业的渴求永不满足。" })
    @EN({ "Industrial Broadcaster", "Insert one linked Hyperlink Card in any Zenith Spire upgrade slot",
            "to draw EU in diffusion modes or supply EU in focus mode. Relay skips ME exchange.", "Unlocks more spell types for the Arcane Elven Wand.",
            "Our auras are everywhere. Our machines are everywhere.", "Our hunger for industry knows no end." })
    public static Lang[] industrialBroadcaster;

    @CN({ "神圣工业化", "解锁器具圣械的神圣加速功能。", "在 III 级器具光环中，装备流水线视野的魔力机器",
            "魔力批处理上限 +333。", "见证如此之神圣。" })
    @EN({ "Sacred Industrialization", "Unlocks divine acceleration for the Sacred Instrument.",
            "In a tier III Instrument aura, mana machines with Assembly Line Vision",
            "gain +333 maximum mana batch size.", "Witness such divinity." })
    public static Lang[] sacredIndustrialization;

    @CN({ "超法杖改造", "奥术精灵法杖虚境能量上限 +50,000。", "被动槽位 +1，主动槽位 +1。", "我们便是行走的传教者。" })
    @EN({ "Super Wand Retrofit", "Arcane Elven Wands gain 50,000 Shroud energy capacity.",
            "+1 passive slot and +1 active slot.", "We are the wandering preachers." })
    public static Lang[] superWandRetrofit;

    private static List<Component> gtFourthTierEffect(int column) {
        Lang[] lines = switch (column) {
            case 0 -> consumingDesire;
            case 1 -> industrialBroadcaster;
            case 2 -> sacredIndustrialization;
            case 3 -> superWandRetrofit;
            default -> throw new IllegalArgumentException("Unknown GT tier IV effect: " + column);
        };
        return effectLines(lines, lines[0], 1, column == 1 ? 2 : 1);
    }

    private static List<Component> gtThirdTierEffect(int column) {
        Lang[] lines = switch (column) {
            case 0 -> excessiveConsumption;
            case 1 -> machineCommunion;
            case 2 -> empoweredAura;
            case 3 -> ultimateManaMetal;
            default -> throw new IllegalArgumentException("Unknown GT tier III effect: " + column);
        };
        return effectLines(lines, lines[0], 1, column < 2 ? 2 : 1);
    }

    private static List<Component> gtSecondTierEffect(int column) {
        Lang[] lines = switch (column) {
            case 0 -> instrumentDiffuser;
            case 1 -> machineSpirit;
            case 2 -> scientificAlchemy;
            case 3 -> wandUpgrade;
            default -> throw new IllegalArgumentException("Unknown GT tier II effect: " + column);
        };
        var title = column == 3 ? ArcaneWandItem.upgradeTitle : lines[0];
        return effectLines(lines, title, column == 3 ? 0 : 1, column == 2 ? 2 : 1);
    }

    private static List<Component> effectLines(Lang[] lines, Lang title, int firstEffect, int loreLines) {
        var result = new ArrayList<Component>(lines.length + 1);
        result.add(title.translate().withStyle(ChatFormatting.GOLD));
        int loreStart = lines.length - loreLines;
        for (int i = firstEffect; i < lines.length; i++) {
            var line = lines[i].translate();
            if (i >= loreStart) line.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
            result.add(line);
        }
        return result;
    }

    /** LDLib 把列表元素逐行显示，斜体只应用于最后一行，不影响效果数值。 */
    private static List<Component> gtEffect(int column) {
        return switch (column) {
            case 0 -> List.of(
                    psionicDiffusion[0].translate().withStyle(ChatFormatting.GOLD),
                    psionicDiffusion[1].translate(),
                    psionicDiffusion[2].translate(),
                    psionicDiffusion[3].translate().withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            case 1 -> tooltip(abundantGaze, GAZE_NAME, GAZE_EFFECT, GAZE_LORE);
            case 2 -> tooltip(transcendentWand, WAND_NAME, WAND_EFFECT, WAND_LORE);
            case 3 -> tooltip(goldenDigger, MINER_NAME, MINER_EFFECT, MINER_LORE);
            default -> List.of(pending.translate());
        };
    }

    private static List<Component> tooltip(Lang[] lines, String name, String effect, String lore) {
        return List.of(
                Component.translatableWithFallback(lines[0].key(), name).withStyle(ChatFormatting.GOLD),
                Component.translatableWithFallback(lines[1].key(), effect),
                Component.translatableWithFallback(lines[2].key(), lore)
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    private final ZenithMatrixMachine machine;
    private final boolean levels;
    private int selected;
    private boolean clicked;
    private WidgetGroup secondTierPanel;
    private ThirdTierPanel thirdTierPanel;

    public ShroudUi(ZenithMatrixMachine machine, boolean levels) {
        this.machine = machine;
        this.levels = levels;
        selected = levels ? Math.min(5, Math.max(2, machine.getContactLevel() + 1)) : 0;
    }

    private static ResourceTexture texture(String name) {
        return new ResourceTexture("ctnhmana:textures/gui/shroud/" + name + ".png");
    }

    /** 保留 GT 原有背包和槽位编号。宽屏将背包停靠在右栏，窄屏交回 GT 排在底部。 */
    public static class MatrixWindow extends FancyMachineUIWidget {

        public MatrixWindow(ZenithMatrixMachine matrix) {
            super(matrix, 198, 208);
        }

        @Override
        protected void setupFancyUI(IFancyUIProvider provider, boolean showInventory) {
            if (!(provider instanceof ShroudUi shroud) || playerInventory == null) {
                super.setupFancyUI(provider, showInventory);
                return;
            }
            shroud.layout = Layout.forMachine(shroud.machine, playerInventory.getSize().height);
            Layout box = shroud.layout;
            super.setupFancyUI(provider, showInventory && !box.docked);
            if (showInventory && box.docked) {
                playerInventory.setSelfPosition(new Position(
                        border + box.left + (box.right() - playerInventory.getSize().width) / 2,
                        border + box.height - playerInventory.getSize().height - 2));
                playerInventory.setActive(true);
                playerInventory.setVisible(true);
            }
        }
    }

    /** 只在客户端读取 GUI 缩放后的窗口。服务端控件顺序不依赖分辨率。 */
    private record Layout(int width, int height, int left, int controls, boolean docked) {

        static Layout forMachine(ZenithMatrixMachine machine, int inventoryHeight) {
            int width = 800;
            int height = 450;
            if (machine.isRemote()) {
                var window = net.minecraft.client.Minecraft.getInstance().getWindow();
                width = window.getGuiScaledWidth();
                height = window.getGuiScaledHeight();
            }
            // 给两侧页签、标题栏和 GT 外框留白。极宽屏限制宽高比，避免拉长卡片。
            int h = height - 46;
            int w = Math.min(width - 64, (int) (h * 2.25));
            boolean dock = w >= 398 && h - inventoryHeight >= 140;
            if (!dock) h -= inventoryHeight;
            int right = Math.max(dock ? 178 : 124, Math.round(w * 0.4f));
            return new Layout(w, h, w - right, dock ? h - inventoryHeight - 6 : h, dock);
        }

        int right() {
            return width - left;
        }
    }

    // 默认尺寸供独立预览使用；正式页签每次打开时由 MatrixWindow 按当前分辨率重排。
    private Layout layout = new Layout(736, 404, 442, 312, true);

    @Override
    public Widget createMainPage(FancyMachineUIWidget parent) {
        int width = layout.width;
        int height = layout.height;
        var page = new WidgetGroup(0, 0, width, height);
        page.setBackground(CMGuiTextures.SHROUND_BACKGROUND, new ColorBorderTexture(1, 0xFF947447));
        if (levels && machine.getContactLevel() < 1) {
            // 锁定页面也为右下方的背包留白，不创建升华物品槽。
            int h = layout.controls;
            int size = Math.min(h * 2 / 3, width / 3);
            page.addWidget(new ImageWidget((width - size) / 2, h / 24, size, size, DIAL));
            page.addWidget(new ImageWidget(width / 2 - size / 4, h / 24 + size * 3 / 8, size / 2, size / 4, EYE));
            label(page, width / 2, h * 4 / 5, width - 20, h / 11f, 0xFFE5CAFF,
                    () -> Component.translatableWithFallback(locked.key(), "虚境的奥秘尚待探索").getString());
            return page;
        }
        var panel = new WidgetGroup(layout.left, 0, layout.right(), height);
        panel.setBackground(new ColorRectTexture(0xE509171E), new ColorBorderTexture(1, 0xFFA9834D));
        if (levels) addLevels(page, panel);
        else addWheel(page, panel);
        // 两端保持相同的控件顺序，仅改变布局和装饰分隔线的位置。
        panel.addWidget(new ImageWidget(8, layout.controls - 2, layout.right() - 16, 1,
                new ColorRectTexture(0xFF8E754B)));
        page.addWidget(panel);
        return page;
    }

    /** 中心坐标定位。文字按自身字号缩放，避免连同整张面板拉伸。 */
    private static void label(WidgetGroup group, int cx, int cy, int width, float fontHeight, int color,
                              Supplier<String> text) {
        float scale = Math.max(0.75f, fontHeight / 9f);
        int contentWidth = Math.max(1, (int) (width / scale));
        var texture = new TextTexture(text).setWidth(contentWidth).setColor(color).scale(scale);
        group.addWidget(new ImageWidget(cx - contentWidth / 2, cy - 5, contentWidth, 11, texture));
    }

    private void select(int index) {
        selected = index;
        clicked = false;
        if (levels && thirdTierPanel != null) {
            secondTierPanel.setVisible(index != 3);
            secondTierPanel.setActive(index != 3);
            thirdTierPanel.setVisible(index == 3);
            thirdTierPanel.setActive(index == 3);
        }
    }

    /** 连线两端取实际行中心，避免分辨率变化后线段和节点错位。 */
    private void addTierTrack(WidgetGroup page, int track, int row) {
        int center = track / 2;
        int top = layout.height / 2 - row * 2;
        int line = Math.max(3, track / 3);
        page.addWidget(new ImageWidget(center - line / 4, top, line / 2, row * 4, new ColorRectTexture(0xFF423A46)));
        var glow = texture("tier_link_lit");
        var litNode = texture("tier_node_lit");
        var dimNode = texture("tier_node");
        for (int i = 1; i < NUMERALS.length; i++) {
            int target = i + 1;
            page.addWidget(new ImageWidget(center - line / 2, top + (i - 1) * row, line, row,
                    () -> machine.getContactLevel() >= target ? glow : IGuiTexture.EMPTY));
        }
        for (int i = 0; i < NUMERALS.length; i++) {
            int level = i + 1;
            int cy = top + i * row;
            page.addWidget(new ImageWidget(1, cy - track / 2, track - 2, track - 2,
                    () -> machine.getContactLevel() >= level ? litNode : dimNode));
            label(page, center, cy, track - 2, track * 0.36f, SILVER,
                    () -> (machine.getContactLevel() >= level ? "§e" : "") + NUMERALS[level - 1]);
        }
    }

    private void addLevels(WidgetGroup page, WidgetGroup panel) {
        int row = (layout.height - 6) / 5;
        int track = Math.min(row * 4 / 5, layout.left / 8);
        int card = layout.left - track - 5;
        int cardHeight = row * 9 / 10;
        addTierTrack(page, track, row);
        var selection = new ColorBorderTexture(1, 0xFF9EDAD3);
        for (int i = 0; i < EFFECTS.length; i++) {
            int level = i + 1;
            int cy = layout.height / 2 + (i - 2) * row;
            int y = cy - cardHeight / 2;
            page.addWidget(new ImageWidget(track, y, card, cardHeight,
                    () -> machine.getContactLevel() >= level ? TIER_LIT : TIER));
            page.addWidget(new ImageWidget(track, y, card, cardHeight,
                    () -> selected == level ? selection : IGuiTexture.EMPTY));
            int titleX = track + card / 5;
            label(page, titleX, cy - row / 6, card * 2 / 5, Math.min(row * 0.31f, card / 15f), GOLD,
                    () -> ZenithCondition.contactName(level).getString());
            label(page, titleX, cy + row / 6, card * 2 / 5, Math.min(row * 0.21f, card / 23f), SILVER,
                    () -> contact.translate(level).getString());
            page.addWidget(new ButtonWidget(track, y, card, cardHeight, IGuiTexture.EMPTY, click -> select(level))
                    .setHoverTexture(new ColorBorderTexture(1, GOLD)));
            // 直接按卡片纹理中的四个六边形中心定位，图标和悬浮范围同尺寸。
            int size = Math.min(cardHeight * 3 / 5, card / 10);
            for (int n = 0; n < EFFECTS[i].length; n++) {
                var item = new ItemStackTexture(EFFECTS[i][n]);
                var dim = new GuiTextureGroup(item, new ColorRectTexture(0x990C151D));
                int cx = track + card * (307 + 87 * n) / 624;
                var icon = new ImageWidget(cx - size / 2, cy - size / 2, size, size,
                        () -> machine.getContactLevel() >= level ? item : dim);
                if (level == 1) icon.setHoverTooltips(gtEffect(n));
                else if (level == 2) icon.setHoverTooltips(gtSecondTierEffect(n));
                else if (level == 3) icon.setHoverTooltips(gtThirdTierEffect(n));
                else if (level == 4) icon.setHoverTooltips(gtFourthTierEffect(n));
                else icon.setHoverTooltips(pending.translate());
                page.addWidget(icon);
            }
        }

        int w = layout.right();
        int h = layout.controls;
        float font = Math.min(h / 15f, w / 15f);
        // 共鸣之主取决于 GT 路线，预览其他等级时不改变。TextTexture 用格式码单独染色名称。
        label(panel, w / 2, h * 6 / 100, w - 8, font, SILVER,
                () -> Component.translatableWithFallback(resonancePatron.key(), "共鸣之主：%s",
                        "§6" + desire.translate().getString() + "§r").getString());
        label(panel, w / 2, h * 15 / 100, w - 8, font, GOLD, () -> contact.translate(
                ZenithCondition.contactName(machine.getContactLevel())).getString());
        panel.addWidget(new ImageWidget(w / 12, h / 5, w * 5 / 6, h / 22, DIVIDER));
        // 两页共用同一组真实库存槽，切换升华目标不改变容器槽位编号。
        secondTierPanel = new WidgetGroup(0, 0, w, h);
        addSecondTier(secondTierPanel, w, h, font);
        panel.addWidget(secondTierPanel);
        thirdTierPanel = new ThirdTierPanel(w, h, font);
        panel.addWidget(thirdTierPanel);
        select(selected);
        int spacing = Math.max(18, w / 7);
        for (int i = 0; i < 6; i++) {
            addSlot(panel, i + 1, (w + (2 * i - 5) * spacing) / 2, h * 69 / 100, Math.min(spacing, h / 7));
        }
    }

    private void addSecondTier(WidgetGroup panel, int w, int h, float font) {
        label(panel, w / 2, h * 29 / 100, w - 8, font * 0.9f, SILVER,
                () -> selected == 2 ? "GT I → II" : requirements.translate().getString());
        label(panel, w / 2, h * 38 / 100, w - 8, Math.min(font, (w - 8) / 17f), GOLD, this::coverageText);
        var materials = ZenithMatrixMachine.ascensionMaterials();
        List<Component> submissionTips = new ArrayList<>();
        submissionTips.add(submitMaterials.translate());
        int iconSize = Math.min(w / 9, h / 10);
        for (int i = 0; i < materials.size(); i++) {
            var material = materials.get(i);
            var icon = new ItemStackTexture(material);
            int x = w * i / 3 + 3;
            var image = new ImageWidget(x, h * 48 / 100 - iconSize / 2, iconSize, iconSize,
                    () -> showingAscension() ? icon : IGuiTexture.EMPTY);
            var requirement = material.getDefaultInstance().getHoverName().copy()
                    .append(" × " + ZenithMatrixMachine.ASCENSION_AMOUNT);
            submissionTips.add(requirement);
            image.setHoverTooltips(requirement);
            panel.addWidget(image);
            label(panel, x + iconSize + (w / 3 - iconSize - 4) / 2, h * 48 / 100, w / 3 - iconSize - 4,
                    font * 0.72f, SILVER, () -> {
                        if (!showingAscension()) return "";
                        int goal = ZenithMatrixMachine.ASCENSION_AMOUNT;
                        int count = Math.min(goal, machine.submittedAmount(material));
                        return (count == goal ? "§a" : "§7") + count + "/" + goal;
                    });
        }
        panel.addWidget(new ButtonWidget(w / 8, h * 78 / 100, w * 3 / 4, h * 11 / 100, new GuiTextureGroup(
                new ColorRectTexture(0xFF16403B), new ColorBorderTexture(1, GOLD),
                new TextTexture(() -> ascend.translate().getString()).setColor(GOLD).scale(font / 8f)),
                click -> {
                    clicked = true;
                    if (!click.isRemote) machine.tryAscend(selected);
                }).setHoverTexture(new ColorBorderTexture(2, GOLD))
                .setHoverTooltips(submissionTips));
        label(panel, w / 2, h * 94 / 100, w - 8, font * 0.85f, SILVER, () -> {
            if (!clicked || !showingAscension()) return "";
            if (!machine.isFormed()) return needMatrix.translate().getString();
            if (machine.getAscensionColumns() < ZenithMatrixMachine.ASCENSION_COLUMNS) {
                return needCoverage.translate().getString();
            }
            for (var item : materials) {
                if (machine.submittedAmount(item) < ZenithMatrixMachine.ASCENSION_AMOUNT) {
                    return needMaterials.translate().getString();
                }
            }
            return "";
        });
    }

    /** 仅在预览 III 级时同步统计，完整献祭明细只发送给正在查看献祭仓的玩家。 */
    private final class ThirdTierPanel extends WidgetGroup {

        private static final int SURVEY = 100;
        private int ticks;
        private boolean started;
        private int offered;
        private AscensionSurvey progress = new AscensionSurvey(0, 0, 0);

        private ThirdTierPanel(int w, int h, float font) {
            super(0, 0, w, h);
            label(this, w / 2, h * 28 / 100, w - 8, font * 0.9f, GOLD, () -> "GT II → III");
            addGoal(w, h * 35 / 100, font, () -> columnLabel("I"), () -> progress.tierOne(),
                    AscensionSurvey.TIER_ONE_GOAL);
            addGoal(w, h * 42 / 100, font, () -> columnLabel("II"), () -> progress.tierTwo(),
                    AscensionSurvey.TIER_TWO_GOAL);
            addGoal(w, h * 49 / 100, font,
                    () -> Component.translatableWithFallback(auraMachines.key(), "灵能光环中的机器").getString(),
                    () -> progress.machines(), AscensionSurvey.MACHINE_GOAL);
            label(this, w / 2, h * 56 / 100, w - 8, font * 0.8f, 0xFFD6A6FF,
                    () -> specialProject.translate().getString());

            var rune = ZenithMatrixMachine.thirdTierMaterial();
            int size = Math.max(10, Math.min(w / 9, h / 10));
            addWidget(new ImageWidget(w / 8, h * 83 / 100 - size / 2, size, size, new ItemStackTexture(rune))
                    .setHoverTooltips(
                            rune.getDescription().copy().append(" × " + ZenithMatrixMachine.ASCENSION_AMOUNT)));
            label(this, w * 57 / 100, h * 83 / 100, w * 2 / 3, font * 0.8f, SILVER,
                    () -> rune.getDescription().getString() + "  " +
                            counter(machine.submittedAmount(rune), ZenithMatrixMachine.ASCENSION_AMOUNT));
            addWidget(new ButtonWidget(w / 12, h * 89 / 100, w * 5 / 6, h / 10, new GuiTextureGroup(
                    new ColorRectTexture(0xFF16403B), new ColorBorderTexture(1, GOLD),
                    new TextTexture(this::actionText).setColor(GOLD).scale(font / 9f)), click -> {
                        if (!click.isRemote && selected == 3 && getGui().entityPlayer instanceof ServerPlayer player &&
                                (!started || offered == AbundanceProject.GOAL)) {
                            machine.abundanceAction(player, started);
                        }
                    }).setHoverTexture(new ColorBorderTexture(2, GOLD)).setHoverTooltips(projectHint.translate()));
        }

        private String actionText() {
            if (machine.getContactLevel() >= 3) return thirdComplete.translate().getString();
            if (!machine.isFormed()) return needMatrix.translate().getString();
            if (machine.getContactLevel() != 2) return "§7GT II → III";
            if (!started) return prepareProject.translate().getString();
            if (offered < AbundanceProject.GOAL) return counter(offered, AbundanceProject.GOAL);
            if (!progress.satisfied() ||
                    machine.submittedAmount(ZenithMatrixMachine.thirdTierMaterial()) < ZenithMatrixMachine.ASCENSION_AMOUNT)
                return thirdMissing.translate().getString();
            return confirmThird.translate().getString();
        }

        private String columnLabel(String tier) {
            return Component.translatableWithFallback(tierColumns.key(), "%s 级及以上光环格数", tier).getString();
        }

        private String counter(int value, int goal) {
            return (value >= goal ? "§a" : "§e") + Math.min(value, goal) + "/" + goal;
        }

        private void addGoal(int w, int y, float font, Supplier<String> name, IntSupplier count, int goal) {
            int split = w * 59 / 100;
            float size = Math.min(font * 0.78f, (split - 6) / 11f);
            label(this, split / 2, y, split - 6, size, SILVER, name);
            label(this, (w + split) / 2, y, w - split - 4, size, GOLD, () -> counter(count.getAsInt(), goal));
        }

        @Override
        public void detectAndSendChanges() {
            super.detectAndSendChanges();
            if (selected != 3 || ticks++ % 20 != 0 || !(machine.getLevel() instanceof ServerLevel level)) return;
            var current = PsionicAuraManager.get(level).ascensionSurvey();
            var project = ManaData.getOrCreate(level).abundance;
            if (current.equals(progress) && started == project.started() && offered == project.total()) return;
            progress = current;
            started = project.started();
            offered = project.total();
            writeUpdateInfo(SURVEY, buffer -> {
                buffer.writeVarInt(current.tierOne());
                buffer.writeVarInt(current.tierTwo());
                buffer.writeVarInt(current.machines());
                buffer.writeBoolean(started);
                buffer.writeVarInt(offered);
            });
        }

        @Override
        public void readUpdateInfo(int id, FriendlyByteBuf buffer) {
            if (id == SURVEY) {
                progress = new AscensionSurvey(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
                started = buffer.readBoolean();
                offered = buffer.readVarInt();
            } else {
                super.readUpdateInfo(id, buffer);
            }
        }
    }

    private boolean showingAscension() {
        return selected == 2 && machine.getContactLevel() == 1;
    }

    private String coverageText() {
        if (selected != 2) {
            return (machine.getContactLevel() == 1 ? selectSecondTier : pending).translate().getString();
        }
        if (machine.getContactLevel() >= 2) return "§a" + ascended.translate().getString();
        int goal = ZenithMatrixMachine.ASCENSION_COLUMNS;
        int count = machine.getAscensionColumns();
        return (count >= goal ? "§a" : "§e") + auraCoverage.translate(count, goal).getString();
    }

    private void addSlot(WidgetGroup panel, int index, int x, int y, int frame) {
        frame = Math.max(18, frame);
        panel.addWidget(new ImageWidget(x - frame / 2, y - frame / 2, frame, frame,
                new ColorBorderTexture(1, 0xFF866D46)));
        panel.addWidget(new SlotWidget(machine.getShroudItems(), index, x - 9, y - 9));
    }

    private void addWheel(WidgetGroup page, WidgetGroup panel) {
        int cx = layout.left / 2;
        int cy = layout.height / 2;
        int radius = Math.min(cx, cy) - 4;
        int outer = radius * 90 / 100;
        int inner = outer * 92 / 237;
        int halfWidth = outer * 275 / 237;
        int halfHeight = outer * 168 / 237;
        page.addWidget(new ImageWidget(cx - radius, cy - radius, radius * 2, radius * 2, texture("shroud_wheel_bg")));
        for (int i = 0; i < 4; i++) {
            int quadrant = i;
            int angle = i * 90;
            var base = i == 0 ? texture("quadrant_desire") : CMGuiTextures.QUADRANT_NEUTRAL.copy();
            // 原图留白也围绕同一圆心旋转。碰撞范围取可见扇形的内外半径。
            var arc = new ArcButtonWidget(cx - halfWidth, cy - halfHeight, halfWidth * 2, halfHeight * 2,
                    base.rotate(angle), click -> select(quadrant));
            arc.setInnerRadius(inner);
            arc.setOuterRadius(outer);
            arc.setStartAngle((angle + 315) % 360);
            arc.setEndAngle(angle + 45);
            arc.setHoverTexture(i == 0 ? new GuiTextureGroup(texture("quadrant_desire"),
                    CMGuiTextures.QUADRANT_NEUTRAL_SELECTED_BORDER) :
                    CMGuiTextures.QUADRANT_NEUTRAL_SELECTED.copy().rotate(angle));
            arc.setHoverTooltips(i == 0 ? desire.translate().withStyle(ChatFormatting.GOLD) : unknown.translate());
            page.addWidget(arc);
        }
        page.addWidget(new ImageWidget(cx - inner, cy - inner, inner * 2, inner * 2, CMGuiTextures.SHROUND_RING));
        page.addWidget(new ImageWidget(cx - radius, cy - radius, radius * 2, radius * 2, DIAL));
        addEye(page, cx - inner * 2 / 3, cy - inner / 3, inner * 4 / 3, inner * 2 / 3);

        int w = layout.right();
        int h = layout.controls;
        float font = Math.min(h / 16f, w / 15f);
        int cxPanel = w / 2;
        label(panel, cxPanel, h / 12, w - 8, font * 1.25f, SILVER, () -> {
            if (selected != 0) return unknown.translate().getString();
            return "§6" + desire.translate().getString();
        });
        panel.addWidget(new ImageWidget(w / 12, h * 14 / 100, w * 5 / 6, h / 20, DIVIDER));

        // 供品、实际槽位、探索按钮共用一行，给下方的光环说明留出独立空间。
        var patron = new ItemStackTexture(Items.GOLDEN_APPLE);
        var unidentified = texture("unknown_patron");
        int y = h * 30 / 100;
        int size = Math.max(18, Math.min(h / 6, w / 7));
        int spacing = w * 28 / 100;
        panel.addWidget(new ImageWidget(cxPanel - spacing - size / 2, y - size / 2, size, size,
                () -> selected == 0 ? patron : unidentified));
        addSlot(panel, 0, cxPanel, y, size);
        int eyeWidth = Math.min(size * 2, w / 3);
        addEye(panel, cxPanel + spacing - eyeWidth / 2, y - eyeWidth / 4, eyeWidth, eyeWidth / 2);
        label(panel, cxPanel, h * 45 / 100, w - 8, font, SILVER, this::exploreStatus);
        label(panel, cxPanel, h * 54 / 100, w - 8, font * 0.85f, GOLD,
                () -> "1 A UV · " + ZenithMatrixMachine.EXPLORE_TICKS / 20 + " s");
        panel.addWidget(new ProgressWidget(() -> machine.getContactLevel() >= 1 ? 1.0 :
                machine.isExploring() ? (double) machine.getRecipeLogic().getProgress() /
                        ZenithMatrixMachine.EXPLORE_TICKS : 0.0,
                w / 10, h * 60 / 100, w * 4 / 5, Math.max(2, h / 40), CMGuiTextures.PROGRESS_BAR_MANA));

        label(panel, cxPanel, h * 68 / 100, w - 8, font * 0.9f, GOLD,
                () -> selected == 0 ? auraEffects.translate().getString() : "");
        // 三档共用列宽，光环等级和急迫等级分别显示。
        float rowFont = Math.min(font * 0.85f, (w - 10) / 19f);
        for (int tier = 1; tier <= 3; tier++) {
            addAuraRow(panel, w, h * (69 + tier * 8) / 100, rowFont, tier);
        }
    }

    private void addAuraRow(WidgetGroup panel, int w, int y, float font, int tier) {
        String numeral = NUMERALS[tier - 1];
        String haste = NUMERALS[AuraType.INSTRUMENT_OF_DESIRE.hasteLevel(tier) - 1];
        String speed = "+" + AuraType.INSTRUMENT_OF_DESIRE.machineSpeedPercent(tier, true) + "%";
        label(panel, w * 10 / 100, y, w / 9, font, GOLD,
                () -> selected == 0 ? numeral : "");
        label(panel, w * 29 / 100, y, w / 4, font, SILVER,
                () -> selected == 0 ? (machine.getContactLevel() >= tier ? "§a" : "§7") +
                        MobEffects.DIG_SPEED.getDisplayName().getString() + " " + haste : "");
        label(panel, w * 69 / 100, y, w * 53 / 100, font, SILVER, () -> {
            if (selected != 0) return "";
            if (tier == 1 && machine.getContactLevel() < 2) return "§7—";
            // 百分号作为参数传入，避免被语言格式化器解析成占位符。
            return (machine.getContactLevel() >= Math.max(2, tier) ? "§a" : "§7") +
                    Component.translatableWithFallback(auraMachineSpeed.key(), "魔力机器速度 %s", speed).getString();
        });
    }

    private boolean contacted() {
        return machine.isExploring() || machine.getContactLevel() >= 1;
    }

    private String exploreStatus() {
        if (selected != 0) return unknown.translate().getString();
        if (machine.getContactLevel() >= 1) return ZenithCondition.contactName(machine.getContactLevel()).getString();
        if (machine.isExploring()) return Component.translatableWithFallback(exploring.key(), "探索中").getString();
        if (!canExplore()) return Items.GOLDEN_APPLE.getDescription().getString() + " × 1";
        return clicked ? Component.translatableWithFallback(checkPower.key(), "请检查结构及 UV 供电").getString() :
                explore.translate().getString();
    }

    /** 两个眼睛共享同一入口。客户端只显示反馈，服务端核对供品并启动配方。 */
    private void addEye(WidgetGroup group, int x, int y, int width, int height) {
        group.addWidget(new ImageWidget(x, y, width, height,
                () -> canExplore() || (selected == 0 && contacted()) ? EYE_LIT : EYE));
        group.addWidget(new ButtonWidget(x, y, width, height, IGuiTexture.EMPTY, click -> {
            if (!canExplore()) return;
            clicked = true;
            if (!click.isRemote) machine.tryExplore();
        }).setHoverTexture(new ColorBorderTexture(1, GOLD))
                .setHoverTooltips(Items.GOLDEN_APPLE.getDescription().copy().append(" × 1 · " +
                        ZenithMatrixMachine.EXPLORE_EUT + " EU/t")));
    }

    private boolean canExplore() {
        return selected == 0 && !contacted() && machine.getShroudItems().getStackInSlot(0).is(Items.GOLDEN_APPLE);
    }

    @Override
    public IGuiTexture getTabIcon() {
        return levels ? new ItemStackTexture(Items.NETHER_STAR) : CMGuiTextures.SHROUND_RING;
    }

    @Override
    public Component getTitle() {
        return (levels ? tiers : explore).translate();
    }
}
