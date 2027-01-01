package com.magicbee.ctnhmana.common.gui;

import com.lowdragmc.lowdraglib.gui.texture.ColorBorderTexture;
import com.lowdragmc.lowdraglib.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.ResourceTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.common.multiblock.WishPool;
import com.magicbee.ctnhmana.common.multiblock.WishingWill;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

/** 机器与 EMI 共用卡池贴图，机器略微加宽，EMI 保持原比例。 */
public final class WishPanel extends WidgetGroup {

    public static final int WIDTH = 336;
    public static final int HEIGHT = 160;

    @CN({ "选择卡池", "单抽 · 输入总线消耗 1 枚许愿蜂", "十连 · 输入总线消耗 10 枚许愿蜂", "无需供电 · 每轮 10 秒 · 奖励送入输出总线" })
    @EN({ "Select pool", "Single · 1 Wish Bee from the input bus", "Ten wishes · 10 Wish Bees from the input bus",
            "No EU · 10 s per batch · Rewards go to the output bus" })
    public static Lang[] labels;

    @CN({ "单抽 · 1 枚许愿蜂 + 1 个恶魔钢块", "十连 · 10 枚许愿蜂 + 10 个恶魔钢块" })
    @EN({ "Single · 1 Wish Bee + 1 Hellforged Block", "Ten wishes · 10 Wish Bees + 10 Hellforged Blocks" })
    public static Lang[] demonCosts;

    @CN("已抽 %s / %s 保底")
    @EN("Draws %s / %s")
    public static Lang pityProgress;

    public static WidgetGroup banner(WishPool pool, int width) {
        return banner(pool, width, width / 2);
    }

    private static WidgetGroup banner(WishPool pool, int width, int height) {
        var group = new WidgetGroup(0, 0, width, height);
        group.setBackground(new ResourceTexture(pool.banner));
        group.addWidget(new ImageWidget(width - width / 10, 0, width / 10, height / 5, IGuiTexture.EMPTY)
                .setHoverTooltips(pool.odds()));
        if (pool == WishPool.DEMON_FEAST) {
            group.addWidget(new ImageWidget(width * 54 / 100, height / 10, width / 3, height * 2 / 5, IGuiTexture.EMPTY)
                    .setHoverTooltips(WishPool.demonRules[2].translate()));
            group.addWidget(new ImageWidget(width / 2, height / 2, width * 2 / 5, height / 3, IGuiTexture.EMPTY)
                    .setHoverTooltips(pool.grandName()));
        } else group.addWidget(new ImageWidget(width * 58 / 100, height * 2 / 9, width / 4, height * 2 / 5, IGuiTexture.EMPTY)
                .setHoverTooltips(pool.grandName()));
        group.addWidget(new ImageWidget(0, height * 2 / 5, width * 2 / 5, height / 3, IGuiTexture.EMPTY)
                .setHoverTooltips(pool.guarantee(0), pool.guarantee(1)));
        return group;
    }

    public WishPanel(WishingWill machine) {
        super(0, 0, WIDTH, HEIGHT);
        setBackground(new ColorRectTexture(0xFF281932));
        for (var pool : WishPool.values()) {
            var page = banner(pool, WIDTH, HEIGHT);
            page.setVisible(pool == machine.selected());
            addWidget(page);
        }
        int menuHeight = WishPool.values().length * 20;
        int barY = HEIGHT * 209 / 240;
        // 机器独立记录各池的已完成抽数，EMI 没有对应的机器实例。
        addWidget(new ImageWidget(11, 115, 122, 16, new GuiTextureGroup(
                new ColorRectTexture(0xFF302039), new ColorBorderTexture(1, 0xFFDB9A60),
                new TextTexture(() -> pityProgress.translate(machine.progress(), machine.selected().cycle).getString())
                        .setWidth(118).setColor(0xFFFFE3A0))));
        var menu = new WidgetGroup(6, barY - menuHeight, 118, menuHeight);
        for (var pool : WishPool.values()) {
            menu.addWidget(new ButtonWidget(0, pool.ordinal() * 20, 118, 20, new GuiTextureGroup(
                    new ColorRectTexture(0xFF362142), new ColorBorderTexture(1, 0xFFFACB88),
                    new TextTexture(pool.title().getString()).setColor(0xFFFFE6A1)), click -> {
                        if (!click.isRemote) machine.select(pool);
                        menu.setVisible(false).setActive(false);
                    }).setHoverTooltips(pool.odds()));
        }
        menu.setVisible(false).setActive(false);
        addWidget(new ButtonWidget(4, barY, WIDTH * 133 / 480, HEIGHT - barY - 2, IGuiTexture.EMPTY,
                click -> {
                    boolean open = !menu.isVisible() && machine.getRecipeLogic().getLastRecipe() == null;
                    menu.setVisible(open).setActive(open);
                }).setHoverTexture(new ColorBorderTexture(1, 0xFFFFE2AA))
                .setHoverTooltips(labels[0].translate(), labels[3].translate()));
        for (int i = 0; i < 2; i++) {
            boolean ten = i == 1;
            // 按 480×240 底图上的按钮边界定位，选中线跟随热区。
            int x = WIDTH * (292 + 87 * i) / 480;
            int y = HEIGHT * 212 / 240;
            int w = WIDTH * 82 / 480;
            int h = HEIGHT * 235 / 240 - y;
            buttons[i] = new ButtonWidget(x, y, w, h, IGuiTexture.EMPTY, click -> {
                if (!click.isRemote) machine.setTenfold(ten);
            });
            buttons[i].setHoverTexture(new ColorBorderTexture(1, 0xFFF9DDAC));
            addWidget(buttons[i]);
            highlights[i] = new ImageWidget(x, y + h, w, 1, new ColorRectTexture(0xFFFFD46A));
            highlights[i].setVisible(machine.tenfold() == ten);
            addWidget(highlights[i]);
        }
        addWidget(menu);
        this.machine = machine;
        updateCosts();
    }

    private final WishingWill machine;
    private final ImageWidget[] highlights = new ImageWidget[2];
    private final ButtonWidget[] buttons = new ButtonWidget[2];
    private WishPool displayed;

    private void updateCosts() {
        displayed = machine.selected();
        for (int i = 0; i < buttons.length; i++) {
            var cost = displayed == WishPool.DEMON_FEAST ? demonCosts[i] : labels[i + 1];
            buttons[i].setHoverTooltips(cost.translate(), labels[3].translate());
        }
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (displayed != machine.selected()) updateCosts();
        highlights[0].setVisible(!machine.tenfold());
        highlights[1].setVisible(machine.tenfold());
        for (var pool : WishPool.values()) widgets.get(pool.ordinal()).setVisible(pool == machine.selected());
    }
}
