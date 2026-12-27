package com.magicbee.ctnhmana.common.multiblock.loom;

import com.gregtechceu.gtceu.api.gui.GuiTextures;

import com.lowdragmc.lowdraglib.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib.gui.texture.ProgressTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.ProgressWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.common.blockentity.ElementRelayBlockEntity;
import com.magicbee.ctnhmana.common.flowerbox.FlowerElements;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** 只有打开面板时才计算预览。客户端只接收显示数据，不能指定抽取结果或真实消耗。 */
public final class LoomPanel extends WidgetGroup {

    static final int WIDTH = 316;
    static final int HEIGHT = 188;

    @CN("下轮预测")
    @EN("Next batch")
    public static Lang preview;

    @CN("并行")
    @EN("Parallel")
    public static Lang parallel;

    @CN("灵魄上限")
    @EN("Spirit cap")
    public static Lang limit;

    @CN("实际元素能量 %s / %s（灵魄补充 +%s）")
    @EN("Real element energy %s / %s (spirit bonus +%s)")
    public static Lang realEnergy;
    @CN("基础比例 %s%% · 灵魄调整 %s%%")
    @EN("Base share %s%% · spirit adjustment %s%%")
    public static Lang elementShare;

    private static final int[] BASE = { 0xFFE85032, 0xFF3588ED, 0xFF4DCB92, 0xFFD6A044, 0xFF9A45D6 };
    private static final int[] PALE = { 0xFFFFAA87, 0xFF9BD5FF, 0xFFB3F5D1, 0xFFFFE0A1, 0xFFD9A4FF };
    private static final Rune[] RUNES = Rune.values();
    private final RunicLoomMachine loom;
    private final ImageWidget[] icons = new ImageWidget[4];
    private final ImageWidget forecast = new ImageWidget(292, 9, 16, 16,
            new GuiTextureGroup(new ColorRectTexture(0xFF394455), new TextTexture("?").setColor(0xFFFFE0A1)));
    private final ProgressTexture[] real = new ProgressTexture[5];
    private final ProgressTexture[] total = new ProgressTexture[5];
    private final ImageWidget[] totalBars = new ImageWidget[5];
    private final double[] shares = new double[5];
    private final double[] spiritAdjustments = new double[5];
    private final double[] chances = new double[4];
    private final int[] caps = new int[5];
    private int max, active, setting;
    private int[] tiers = new int[4];
    private long refresh;

    LoomPanel(RunicLoomMachine loom) {
        super(0, 0, WIDTH, HEIGHT);
        this.loom = loom;
        setBackground(GuiTextures.DISPLAY);
        label(8, 15, 60, () -> preview.translate().getString());
        for (int i = 0; i < 4; i++) {
            int index = i;
            int x = 69 + 54 * i;
            icons[i] = new ImageWidget(x + 18, 6, 18, 18, IGuiTexture.EMPTY);
            addWidget(icons[i]);
            label(x, 27, 54, () -> percent(chances[index]));
        }
        addWidget(forecast);
        // 各阶独立占列，满并行时四位数也不会挤到进度箭头上。
        String[] numerals = { "I", "II", "III", "IV" };
        for (int i = 0; i < 4; i++) {
            int index = i;
            label(5 + 50 * i, 47, 49, () -> numerals[index] + " ×" + tiers[index]);
        }
        addWidget(new ProgressWidget(loom.getRecipeLogic()::getProgressPercent, 209, 44, 24, 16,
                GuiTextures.PROGRESS_BAR_ARROW));
        label(236, 47, 74, () -> active * 7 + " EU/t");
        label(6, 68, 115, () -> parallel.translate().getString() + "  " + active + "/" + max);
        adjust(126, 65, () -> Integer.toString(setting),
                delta -> loom.parallelLimit = Mth.clamp(loom.parallelLimit + delta, 1, RuneDraw.MAX));
        label(231, 68, 76, () -> limit.translate().getString());
        for (int i = 0; i < 5; i++) {
            int e = i;
            int y = 89 + 19 * i;
            label(5, y, 52, () -> FlowerElements.name(LoomItems.ELEMENTS[e]).getString());
            // 先画浅色总量，再以深色覆盖真实部分，两层共用整批有效能量作分母。
            total[e] = new ProgressTexture(new ColorRectTexture(0xFF20232D), new ColorRectTexture(PALE[e]));
            real[e] = new ProgressTexture(IGuiTexture.EMPTY, new ColorRectTexture(BASE[e]));
            totalBars[e] = new ImageWidget(61, y + 1, 80, 9, new GuiTextureGroup(total[e], real[e]));
            addWidget(totalBars[e]);
            label(143, y, 86, () -> percentWithSpirit(shares[e], spiritAdjustments[e]));
            adjust(231, y - 3, () -> Integer.toString(caps[e]), delta -> loom.adjustCatalystLimit(e, delta));
        }
        if (loom.isRemote() && loom.getLevel() instanceof PonderLevel) showExample();
    }

    // 思索世界没有服务端同步。仅在面板中演示四枚低阶精魄和一枚火之灵魄，不写入机器库存。
    private void showExample() {
        max = setting = 4;
        tiers[0] = active = 4;
        caps[0] = 1;
        long[] energy = { 5000, 5000, 5000, 5000, 0 };
        var example = new RuneDraw(energy, caps);
        example.preview(new int[] { 4, 0, 0, 0 }, max);
        showEnergy(energy, new long[] { RuneDraw.VALUE, 0, 0, 0, 0 }, ElementRelayBlockEntity.CAPACITY);
        double sum = Arrays.stream(example.expected).sum();
        showForecast(ranking(example), rune -> example.expected[rune.ordinal()] / sum);
    }

    private static List<Rune> ranking(RuneDraw draw) {
        return Arrays.stream(RUNES)
                .filter(r -> draw.expected[r.ordinal()] > 0)
                .sorted(Comparator.comparingDouble((Rune r) -> draw.expected[r.ordinal()]).reversed())
                .toList();
    }

    private void showRune(int index, Rune rune, double chance) {
        var stack = LoomItems.result(rune).getDefaultInstance();
        chances[index] = chance;
        icons[index].setImage(new ItemStackTexture(stack));
        icons[index].setHoverTooltips(stack.getHoverName());
    }

    private static String percent(double value) {
        return value == 0 ? "—" : String.format(Locale.ROOT, "%.1f%%", value * 100);
    }

    private static String percentWithSpirit(double value, double adjustment) {
        if (value == 0) return "—";
        return String.format(Locale.ROOT, "%.1f%%(%+.1f%%)", value * 100, adjustment * 100);
    }

    private void label(int x, int y, int width, Supplier<String> text) {
        // LDLib 的 TextTexture 会再次将动态文本传给 I18n.get，字面百分号需要转义。
        var texture = new TextTexture(() -> text.get().replace("%", "%%")).setWidth(width);
        addWidget(new ImageWidget(x, y, width, 11, texture));
    }

    private void adjust(int x, int y, Supplier<String> text, IntConsumer change) {
        label(x + 18, y + 3, 40, text);
        for (int sign : new int[] { -1, 1 }) {
            addWidget(new ButtonWidget(x + (sign > 0 ? 60 : 0), y, 16, 16,
                    new GuiTextureGroup(new ColorRectTexture(0xFF394455), new TextTexture(sign > 0 ? "+" : "-")),
                    click -> {
                        if (click.isRemote) return;
                        change.accept(sign * (click.isCtrlClick ? 64 : click.isShiftClick ? 8 : 1));
                        loom.markDirty();
                        refresh = 0;
                    }));
        }
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (loom.getOffsetTimer() < refresh) return;
        refresh = loom.getOffsetTimer() + 10;
        var stock = loom.snapshot();
        var next = new RuneDraw(stock.energy(), stock.catalysts());
        next.preview(stock.items(), loom.previewLimit());
        var current = loom.getRecipeLogic().getLastRecipe();
        writeUpdateInfo(31, buf -> {
            buf.writeVarInt(loom.parallel());
            buf.writeVarInt(loom.parallelLimit);
            buf.writeVarIntArray(current == null ? new int[4] : current.data.getIntArray("RuneTiers"));
            // 每种元素都有独立的完整仓容，虚元素只参与本轮配比，不扩充仓容。
            buf.writeVarLong((long) stock.sources().size() * ElementRelayBlockEntity.CAPACITY);
            for (int e = 0; e < 5; e++) {
                buf.writeVarLong(stock.energy()[e]);
                buf.writeVarInt(stock.catalysts()[e]);
                buf.writeVarInt(loom.catalystLimits[e]);
            }
            double sum = Arrays.stream(next.expected).sum();
            // 前四个图标与问号共用同一份排名，过滤小概率项后不重新归一化。
            var ranked = ranking(next);
            buf.writeVarInt(ranked.size());
            for (Rune rune : ranked) {
                buf.writeVarInt(rune.ordinal());
                buf.writeDouble(next.expected[rune.ordinal()] / sum);
            }
        });
    }

    @Override
    public void readUpdateInfo(int id, FriendlyByteBuf buf) {
        if (id != 31) {
            super.readUpdateInfo(id, buf);
            return;
        }
        max = buf.readVarInt();
        setting = buf.readVarInt();
        tiers = buf.readVarIntArray(4);
        active = Arrays.stream(tiers).sum();
        long capacity = buf.readVarLong();
        long[] energy = new long[5];
        long[] virtual = new long[5];
        for (int e = 0; e < 5; e++) {
            energy[e] = buf.readVarLong();
            virtual[e] = (long) buf.readVarInt() * RuneDraw.VALUE;
            caps[e] = buf.readVarInt();
        }
        showEnergy(energy, virtual, capacity);
        readForecast(buf);
    }

    private void showEnergy(long[] energy, long[] virtual, long capacity) {
        long realTotal = Arrays.stream(energy).sum();
        long sum = realTotal + Arrays.stream(virtual).sum();
        for (int e = 0; e < 5; e++) {
            double totalShare = (double) (energy[e] + virtual[e]) / Math.max(1, sum);
            double baseShare = (double) energy[e] / Math.max(1, realTotal);
            double spiritAdjustment = totalShare - baseShare;
            shares[e] = totalShare;
            spiritAdjustments[e] = spiritAdjustment;
            total[e].setProgress(totalShare);
            real[e].setProgress((double) energy[e] / Math.max(1, sum));
            List<Component> tooltip = List.of(
                    realEnergy.translate(String.format(Locale.ROOT, "%,d", energy[e]),
                            String.format(Locale.ROOT, "%,d", capacity),
                            String.format(Locale.ROOT, "%,d", virtual[e])),
                    elementShare.translate(String.format(Locale.ROOT, "%.1f", baseShare * 100),
                            String.format(Locale.ROOT, "%+.1f", spiritAdjustment * 100)));
            totalBars[e].setHoverTooltips(tooltip);
        }
    }

    private void readForecast(FriendlyByteBuf buf) {
        int count = buf.readVarInt();
        var ranked = new ArrayList<Rune>(count);
        double[] probabilities = new double[RUNES.length];
        for (int i = 0; i < count; i++) {
            Rune rune = RUNES[buf.readVarInt()];
            ranked.add(rune);
            probabilities[rune.ordinal()] = buf.readDouble();
        }
        showForecast(ranked, rune -> probabilities[rune.ordinal()]);
    }

    private void showForecast(List<Rune> ranked, java.util.function.ToDoubleFunction<Rune> probability) {
        var lines = new ArrayList<Component>();
        lines.add(preview.translate().copy().append(" (>1%)").withStyle(ChatFormatting.GOLD));
        int count = ranked.size();
        for (int i = 0; i < count; i++) {
            Rune rune = ranked.get(i);
            double chance = probability.applyAsDouble(rune);
            if (i >= icons.length && chance <= 0.01) continue;
            var stack = LoomItems.result(rune).getDefaultInstance();
            if (i < icons.length) showRune(i, rune, chance);
            // 按未舍入的概率严格筛选，恰好 1% 的符文不列入提示。
            if (chance > 0.01) {
                lines.add(stack.getHoverName().copy().append(Component.literal(
                        String.format(Locale.ROOT, "  %.2f%%", chance * 100)).withStyle(ChatFormatting.AQUA)));
            }
        }
        for (int i = count; i < icons.length; i++) {
            chances[i] = 0;
            icons[i].setImage(IGuiTexture.EMPTY);
            icons[i].setHoverTooltips(List.of());
        }
        if (lines.size() == 1) lines.add(Component.literal("—"));
        forecast.setHoverTooltips(lines);
    }
}
