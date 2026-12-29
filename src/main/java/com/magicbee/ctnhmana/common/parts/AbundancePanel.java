package com.magicbee.ctnhmana.common.parts;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;

import com.lowdragmc.lowdraglib.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.data.AbundanceProject;
import com.magicbee.ctnhmana.data.ManaData;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;
import java.util.function.Supplier;

public final class AbundancePanel extends WidgetGroup {

    @CN({ "未连接", "等待矩阵启动项目", "丰饶的渴求", "献祭完成 · 仅充能", "器具圣械 · 仅充能" })
    @EN({ "Disconnected", "Awaiting project", "Desire for Abundance", "Complete · Charging", "Instrument · Charging" })
    public static Lang[] modes;
    @CN("种类 %s/20  ·  每种上限 100000")
    @EN("Types %s/20 · 100000 max each")
    public static Lang typeCount;
    @CN("每 %s 锭 +%s   余量 %s/%s")
    @EN("Per %s +%s · %s/%s paid")
    public static Lang charging;
    @CN("献祭锭 · 投入即消耗")
    @EN("Ingots · Consumed immediately")
    public static Lang inputHint;
    @CN("奥术精灵法杖 · 每 %s 锭充能 I +1 / II +2 / III +5 / Ω +10")
    @EN("Arcane Elven Wand · Per %s ingots I +1 / II +2 / III +5 / Ω +10")
    public static Lang wandHint;

    private static final int SIZE = 10;
    private final AbundanceHatch hatch;
    private final ImageWidget[] icons = new ImageWidget[SIZE];
    private final int[] amounts = new int[SIZE];
    private int page;
    private int ticks;
    private record View(int mode, int total, int types, int rate, int remainder, int page) {}
    private View view = new View(0, 0, 0, 0, 0, 0);

    public AbundancePanel(AbundanceHatch hatch) {
        super(0, 0, 198, 160);
        this.hatch = hatch;
        setBackground(GuiTextures.DISPLAY);
        addWidget(new SlotWidget(hatch.inventory.storage, 0, 6, 6, true, true)
                .setBackgroundTexture(GuiTextures.SLOT).setHoverTooltips(inputHint.translate()));
        addWidget(new SlotWidget(hatch.wand, 0, 174, 6, true, true)
                .setBackgroundTexture(GuiTextures.SLOT).setHoverTooltips(wandHint.translate(AbundanceHatch.BATCH)));
        line(25, 5, 148, () -> "§6" + modes[view.mode].translate().getString());
        line(25, 17, 148, () -> "§d" + charging.translate(AbundanceHatch.BATCH, view.rate,
                view.remainder, AbundanceHatch.BATCH).getString());
        line(4, 30, 190, () -> (view.total == AbundanceProject.GOAL ? "§a" : "§e") +
                view.total + " / " + AbundanceProject.GOAL);
        line(4, 42, 190, () -> typeCount.translate(view.types).getString());
        for (int i = 0; i < SIZE; i++) {
            int index = i;
            int x = 8 + (i % 2) * 94, y = 55 + (i / 2) * 17;
            icons[i] = new ImageWidget(x, y, 16, 16, IGuiTexture.EMPTY);
            addWidget(icons[i]);
            line(x + 17, y + 3, 67, () -> amounts[index] == 0 ? "" :
                    (amounts[index] == AbundanceProject.PER_TYPE ? "§a" : "§f") + amounts[index]);
        }
        line(69, 143, 60, () -> (view.page + 1) + " / " + pages(view.types));
        for (int delta : new int[] { -1, 1 }) {
            addWidget(new ButtonWidget(delta < 0 ? 43 : 135, 141, 20, 15,
                    new GuiTextureGroup(new ColorRectTexture(0xFF594461), new TextTexture(delta < 0 ? "<" : ">")),
                    click -> {
                        if (!click.isRemote) page = Mth.clamp(page + delta, 0, pages(view.types) - 1);
                    }));
        }
    }

    private static int pages(int types) {
        return Math.max(1, (types + SIZE - 1) / SIZE);
    }

    private void line(int x, int y, int width, Supplier<String> text) {
        addWidget(new ImageWidget(x, y, width, 11, new TextTexture(text).setWidth(width)));
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!(hatch.getLevel() instanceof ServerLevel level) || (ticks++ % 4 != 0 && page == view.page)) return;
        var data = ManaData.getOrCreate(level);
        var project = data.abundance;
        int mode = !hatch.isFormed() ? 0 : !hatch.matrix() ? 4 : project.complete() ? 3 :
                project.started() && data.getShroudContactLevel() == 2 ? 2 : 1;
        var next = new View(mode, project.total(), project.amounts().size(), hatch.rate(level), hatch.remainder, page);
        if (next.equals(view)) return;
        view = next;
        // 只发送当前页，展示图标使用单个锭，十万级计数单独编码。
        var entries = project.amounts().entrySet().stream().skip((long) page * SIZE).limit(SIZE).toList();
        writeUpdateInfo(71, buf -> {
            buf.writeVarInt(next.mode);
            buf.writeVarInt(next.total);
            buf.writeVarInt(next.types);
            buf.writeVarInt(next.rate);
            buf.writeVarInt(next.remainder);
            buf.writeVarInt(next.page);
            buf.writeVarInt(entries.size());
            for (var entry : entries) {
                buf.writeItem(entry.getKey().getDefaultInstance());
                buf.writeVarInt(entry.getValue());
            }
        });
    }

    @Override
    public void readUpdateInfo(int id, FriendlyByteBuf buf) {
        if (id != 71) {
            super.readUpdateInfo(id, buf);
            return;
        }
        view = new View(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt());
        int count = buf.readVarInt();
        for (int i = 0; i < SIZE; i++) {
            if (i < count) {
                var stack = buf.readItem();
                amounts[i] = buf.readVarInt();
                icons[i].setImage(new ItemStackTexture(stack));
                icons[i].setHoverTooltips(stack.getHoverName());
            } else {
                amounts[i] = 0;
                icons[i].setImage(IGuiTexture.EMPTY);
                icons[i].setHoverTooltips(List.of());
            }
        }
    }
}
