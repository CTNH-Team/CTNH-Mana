package com.magicbee.ctnhmana.common.gui;

import com.gregtechceu.gtceu.api.gui.GuiTextures;

import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ChunkPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.common.aura.AuraTier;
import com.magicbee.ctnhmana.common.aura.AuraType;
import com.magicbee.ctnhmana.common.aura.PsionicAuraManager;
import com.magicbee.ctnhmana.data.ManaData;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.Arrays;

/** 沿用 GT 探矿仪的地图和右侧信息栏。地图朝北，每格一个区块，点击后切换到逐列视图。 */
public final class ShroudSurveyWidget extends WidgetGroup {

    public static final int SIDE = 7;
    private static final int RADIUS = SIDE / 2;
    private static final int CENTER = SIDE * SIDE / 2;
    private static final int CHUNK_SIZE = 26;
    private static final int COLUMN_SIZE = 11;
    private static final int MAP = SIDE * CHUNK_SIZE;
    private static final int ORIGIN = 5;
    private static final int RESET = 101;
    private static final int UPDATE = 102;
    private static final int MACHINE_SOUL = 103;
    private static final int[] EMPTY = new int[256];
    private static final AuraTier[] TIERS = AuraTier.values();

    @CN("灵能光环")
    @EN("Psionic auras")
    public static Lang title;
    @CN("区块  %s, %s")
    @EN("Chunk  %s, %s")
    public static Lang chunkLabel;
    @CN("未加载")
    @EN("Unloaded")
    public static Lang unloaded;
    @CN("无光环")
    @EN("No aura")
    public static Lang noAura;
    @CN("覆盖列均值  %s")
    @EN("Covered mean  %s")
    public static Lang mean;
    @CN("强度范围  %s – %s")
    @EN("Range  %s – %s")
    public static Lang range;
    @CN("覆盖  %s / 256")
    @EN("Coverage  %s / 256")
    public static Lang coverage;
    @CN("各级列数")
    @EN("Columns")
    public static Lang tierCounts;
    @CN("强度  %s")
    @EN("Strength  %s")
    public static Lang strength;
    @CN("强度  %s  ·  %s 级")
    @EN("Strength %s  ·  Lv. %s")
    public static Lang columnStrength;
    @CN("脚下  %s")
    @EN("At your feet  %s")
    public static Lang here;
    @CN("左键放大区块")
    @EN("Click to inspect")
    public static Lang inspect;
    @CN("右键返回总览")
    @EN("Right-click to return")
    public static Lang back;
    @CN("北 ↑  ·  白点为自身")
    @EN("N ↑  ·  White dot: you")
    public static Lang orientation;
    @CN("区块增益 · 按列生效")
    @EN("Chunk buffs by column")
    public static Lang chunkBuffs;
    @CN("暂无增益")
    @EN("No buffs")
    public static Lang noBuffs;
    @CN("魔力机器 %s")
    @EN("Mana machines %s")
    public static Lang machineBonus;

    // null 表示未加载。空白区块共享零数组，不能与未加载混为一谈。
    private final int[][] map = new int[SIDE * SIDE][];
    private final Summary[] summaries = new Summary[SIDE * SIDE];
    private int centerX;
    private int centerZ;
    private int zoom = -1;
    private int ticks;
    private boolean awakened;

    public ShroudSurveyWidget() {
        super(4, 4, 324, 192);
        addWidget(new ImageWidget(0, 0, 192, 192, GuiTextures.BACKGROUND_INVERSE));
        addWidget(new ImageWidget(194, 0, 130, 192, GuiTextures.BACKGROUND_INVERSE));
    }

    private void recenter(int x, int z) {
        centerX = x;
        centerZ = z;
        zoom = -1;
        Arrays.fill(map, null);
        Arrays.fill(summaries, null);
    }

    private int chunkX(int index) {
        return centerX + index % SIDE - RADIUS;
    }

    private int chunkZ(int index) {
        return centerZ + index / SIDE - RADIUS;
    }

    @Override
    public void writeInitialData(FriendlyByteBuf buffer) {
        super.writeInitialData(buffer);
        var center = gui.entityPlayer.chunkPosition();
        recenter(center.x, center.z);
        buffer.writeInt(centerX).writeInt(centerZ);
    }

    @Override
    public void readInitialData(FriendlyByteBuf buffer) {
        super.readInitialData(buffer);
        recenter(buffer.readInt(), buffer.readInt());
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!(gui.entityPlayer.level() instanceof ServerLevel level)) return;
        var center = gui.entityPlayer.chunkPosition();
        if (center.x != centerX || center.z != centerZ) {
            recenter(center.x, center.z);
            writeUpdateInfo(RESET, buffer -> buffer.writeInt(centerX).writeInt(centerZ));
            ticks = 0;
        }
        if (ticks++ % 20 != 0) return;
        // 激活机魂可能只改变增益，不改变任何列的强度。
        boolean active = ManaData.getOrCreate(level).hasAwakenedMachineSoul();
        if (active != awakened) {
            awakened = active;
            writeUpdateInfo(MACHINE_SOUL, buffer -> buffer.writeBoolean(awakened));
        }
        var manager = PsionicAuraManager.get(level);
        for (int i = 0; i < map.length; i++) {
            var pos = new ChunkPos(chunkX(i), chunkZ(i));
            int[] values = null;
            // 只查已加载区块和光环索引，不触发区块生成或额外的自然衰减。
            if (level.hasChunk(pos.x, pos.z)) {
                var data = manager.getChunkData(pos);
                values = EMPTY;
                if (data != null) {
                    values = new int[256];
                    for (int j = 0; j < values.length; j++) {
                        values[j] = data.strengthAt(pos.getMinBlockX() + (j & 15), pos.getMinBlockZ() + (j >> 4));
                    }
                }
            }
            if (Arrays.equals(map[i], values)) continue;
            map[i] = values;
            int index = i;
            writeUpdateInfo(UPDATE, buffer -> writeChunk(buffer, index));
        }
    }

    /** 同一矩阵注入的相邻列通常强度相同。按连续相同值压缩，每次只同步变化的区块。 */
    private void writeChunk(FriendlyByteBuf buffer, int index) {
        int[] values = map[index];
        buffer.writeByte(index);
        buffer.writeBoolean(values != null);
        if (values == null) return;
        for (int start = 0; start < values.length;) {
            int end = start + 1;
            while (end < values.length && values[end] == values[start]) end++;
            buffer.writeVarInt(end - start);
            buffer.writeVarInt(values[start]);
            start = end;
        }
    }

    @Override
    public void readUpdateInfo(int id, FriendlyByteBuf buffer) {
        if (id == MACHINE_SOUL) {
            awakened = buffer.readBoolean();
        } else if (id == RESET) {
            recenter(buffer.readInt(), buffer.readInt());
        } else if (id == UPDATE) {
            int index = buffer.readUnsignedByte();
            if (!buffer.readBoolean()) {
                map[index] = null;
                summaries[index] = null;
                if (zoom == index) zoom = -1;
                return;
            }
            int[] values = new int[256];
            for (int start = 0; start < values.length;) {
                int count = buffer.readVarInt();
                if (count <= 0 || count > values.length - start) throw new IllegalArgumentException("Invalid aura run");
                Arrays.fill(values, start, start + count, buffer.readVarInt());
                start += count;
            }
            map[index] = values;
            summaries[index] = summarize(values);
        } else {
            super.readUpdateInfo(id, buffer);
        }
    }

    private record Summary(int covered, int[] counts, int min, int max, int average) {}

    /** 均值只包含有光环的列，覆盖率另行显示，避免边缘稀释实际强度。 */
    private static Summary summarize(int[] values) {
        int covered = 0;
        int[] counts = new int[TIERS.length];
        int min = Integer.MAX_VALUE;
        int max = 0;
        long sum = 0;
        for (int value : values) {
            if (value == 0) continue;
            covered++;
            counts[AuraTier.fromStrength(value).ordinal()]++;
            min = Math.min(min, value);
            max = Math.max(max, value);
            sum += value;
        }
        return covered == 0 ? new Summary(0, counts, 0, 0, 0) :
                new Summary(covered, counts, min, max, (int) (sum / covered));
    }

    private int hovered(double mouseX, double mouseY) {
        int offset = zoom < 0 ? ORIGIN : ORIGIN + (MAP - 16 * COLUMN_SIZE) / 2;
        double x = mouseX - getPosition().x - offset;
        double y = mouseY - getPosition().y - offset;
        int step = zoom < 0 ? CHUNK_SIZE : COLUMN_SIZE;
        int side = zoom < 0 ? SIDE : 16;
        if (x < 0 || y < 0 || x >= side * step || y >= side * step) return -1;
        return (int) y / step * side + (int) x / step;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = hovered(mouseX, mouseY);
        if (zoom >= 0 && button == 1) {
            zoom = -1;
        } else if (zoom < 0 && button == 0 && index >= 0 && map[index] != null) {
            zoom = index;
        } else {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        playButtonClickSound();
        return true;
    }

    private static final int GOLD = 0xFFFFD278;
    private static final int SILVER = 0xFFB2C7D3;
    // 各级起点和 Ω 上限。分档插值，避免数百万点的高阶区间挤掉低阶的色差。
    private static final int[] DESIRE_COLORS = {
            0xFFFFFCE0, 0xFFFFF4A3, 0xFFFFE76B, 0xFFFFDC35, 0xFFFFD400, 0xFFFFC400
    };

    private static int color(int value) {
        if (value == 0) return 0xFF192C38;
        var tier = AuraTier.fromStrength(value);
        int i = tier.ordinal();
        int lower = i == 0 ? 0 : TIERS[i - 1].maxStrength;
        float t = (float) (value - lower) / (tier.maxStrength - lower);
        int start = DESIRE_COLORS[i];
        int end = DESIRE_COLORS[i + 1];
        int green = Math.round((start >> 8 & 255) * (1 - t) + (end >> 8 & 255) * t);
        int blue = Math.round((start & 255) * (1 - t) + (end & 255) * t);
        return 0xFFFF0000 | green << 8 | blue;
    }

    private static int tierColor(AuraTier tier) {
        return DESIRE_COLORS[tier.ordinal()];
    }

    @OnlyIn(Dist.CLIENT)
    private static void text(GuiGraphics graphics, String value, int x, int y, int width, int tint) {
        var font = Minecraft.getInstance().font;
        float scale = Math.min(1f, (float) width / Math.max(1, font.width(value)));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.drawString(font, value, 0, 0, tint, false);
        graphics.pose().popPose();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void drawInBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        super.drawInBackground(graphics, mouseX, mouseY, partialTicks);
        int x = getPosition().x;
        int y = getPosition().y;
        int hover = hovered(mouseX, mouseY);
        int index = zoom >= 0 ? zoom : hover >= 0 ? hover : CENTER;
        graphics.fill(x + 4, y + 4, x + 188, y + 188, 0xFF08121B);
        graphics.fill(x + 198, y + 4, x + 320, y + 188, 0xFF101D28);
        drawMap(graphics, x, y, hover);
        drawReadout(graphics, x + 203, y + 10, index, hover);
    }

    @OnlyIn(Dist.CLIENT)
    private void drawMap(GuiGraphics graphics, int x, int y, int hover) {
        int step = zoom < 0 ? CHUNK_SIZE : COLUMN_SIZE;
        int side = zoom < 0 ? SIDE : 16;
        int origin = ORIGIN + (MAP - side * step) / 2;
        var font = Minecraft.getInstance().font;
        for (int i = 0; i < side * side; i++) {
            int left = x + origin + (i % side) * step;
            int top = y + origin + (i / side) * step;
            var summary = summaries[zoom < 0 ? i : zoom];
            int value = summary == null ? 0 : zoom < 0 ? summary.average : map[zoom][i];
            graphics.fill(left, top, left + step - 1, top + step - 1, summary == null ? 0xFF101820 : color(value));
            if (zoom < 0) {
                String label = summary == null ? "?" : value == 0 ? "·" : Integer.toString(value);
                int width = Math.min(step - 4, font.width(label));
                text(graphics, label, left + (step - width) / 2, top + 8, step - 4,
                        value == 0 ? 0xFF708695 : 0xFF38240A);
                // 按累计列数计算分段终点，避免逐段向上取整后超过区块宽度。
                if (summary != null && summary.covered > 0) {
                    graphics.fill(left + 1, top + 20, left + 24, top + 24, 0xFF3C3017);
                    int total = 0;
                    int start = left + 2;
                    for (var tier : TIERS) {
                        total += summary.counts[tier.ordinal()];
                        int end = left + 2 + (total * 21 + 255) / 256;
                        if (end > start) graphics.fill(start, top + 21, end, top + 23, tierColor(tier));
                        start = end;
                    }
                }
            }
            if (i == hover) graphics.renderOutline(left, top, step - 1, step - 1,
                    value > 0 ? 0xFF49300A : 0xFFFFFFFF);
        }

        // 玩家白点使用世界方块坐标，负坐标下也能准确落到对应列。
        var player = gui.entityPlayer;
        int startX = chunkX(zoom < 0 ? 0 : zoom) << 4;
        int startZ = chunkZ(zoom < 0 ? 0 : zoom) << 4;
        int columns = zoom < 0 ? SIDE * 16 : 16;
        int dx = player.getBlockX() - startX;
        int dz = player.getBlockZ() - startZ;
        if (dx < 0 || dz < 0 || dx >= columns || dz >= columns) return;
        int px = x + origin + (2 * dx + 1) * side * step / (2 * columns);
        int py = y + origin + (2 * dz + 1) * side * step / (2 * columns);
        graphics.fill(px - 2, py - 2, px + 3, py + 3, 0xFF09202A);
        graphics.fill(px - 1, py - 1, px + 2, py + 2, 0xFFFFFFFF);
    }

    @OnlyIn(Dist.CLIENT)
    private void drawReadout(GuiGraphics graphics, int x, int y, int index, int hover) {
        var summary = summaries[index];
        text(graphics, (summary != null && summary.covered > 0 ? ShroudUi.desire : title)
                .translate().getString(), x, y, 112, GOLD);
        text(graphics, chunkLabel.translate(chunkX(index), chunkZ(index)).getString(), x, y + 12, 112, SILVER);
        if (summary == null || summary.covered == 0) {
            text(graphics, (summary == null ? unloaded : noAura).translate().getString(), x, y + 26, 112, SILVER);
        } else {
            text(graphics, mean.translate(summary.average).getString(), x, y + 26, 112, 0xFFFFFFFF);
            text(graphics, range.translate(summary.min, summary.max).getString(), x, y + 38, 112, SILVER);
            text(graphics, coverage.translate(summary.covered).getString(), x, y + 50, 112, SILVER);
            text(graphics, tierCounts.translate().getString(), x, y + 62, 36, SILVER);
            for (var tier : TIERS) {
                int slot = tier.ordinal() + 1;
                text(graphics, tier.symbol + " " + summary.counts[tier.ordinal()],
                        x + slot % 3 * 38, y + 62 + slot / 3 * 12, 35, tierColor(tier));
            }
        }
        graphics.fill(x, y + 84, x + 112, y + 85, 0xFF536675);
        drawBuffs(graphics, x, y + 87, summary);
        graphics.fill(x, y + 128, x + 112, y + 129, 0xFF536675);
        if (zoom >= 0 && hover >= 0) {
            int bx = (chunkX(zoom) << 4) + (hover & 15);
            int bz = (chunkZ(zoom) << 4) + (hover >> 4);
            int value = map[zoom][hover];
            text(graphics, "X " + bx + "  Z " + bz, x, y + 131, 112, SILVER);
            var tier = AuraTier.fromStrength(value);
            String reading = value == 0 ? strength.translate(0).getString() :
                    columnStrength.translate(value, tier.symbol).getString();
            text(graphics, reading, x, y + 143, 112, value == 0 ? SILVER : tierColor(tier));
        } else if (map[CENTER] != null) {
            var player = gui.entityPlayer;
            int column = (player.getBlockZ() & 15) * 16 + (player.getBlockX() & 15);
            int value = map[CENTER][column];
            var tier = AuraTier.fromStrength(value);
            text(graphics, here.translate(value).getString(), x, y + 131, 112, 0xFFFFFFFF);
            text(graphics, bonusText(tier), x, y + 143, 112, tier == AuraTier.ZERO ? SILVER : tierColor(tier));
        }
        text(graphics, orientation.translate().getString(), x, y + 156, 112, SILVER);
        text(graphics, (zoom < 0 ? inspect : back).translate().getString(), x, y + 168, 112, 0xFF7DE9CE);
    }

    @OnlyIn(Dist.CLIENT)
    private void drawBuffs(GuiGraphics graphics, int x, int y, Summary summary) {
        text(graphics, Component.translatableWithFallback(chunkBuffs.key(), "区块增益 · 按列生效").getString(),
                x, y, 112, GOLD);
        if (summary == null) {
            text(graphics, unloaded.translate().getString(), x, y + 12, 112, SILVER);
            return;
        }
        if (summary.max <= AuraTier.ZERO.maxStrength) {
            text(graphics, bonusText(AuraTier.ZERO), x, y + 12, 112, SILVER);
            return;
        }
        // III 和 Ω 共享急迫 V，最多显示三行；混合区块只列实际存在的档位。
        int row = y + 10;
        for (var tier : TIERS) {
            if (tier == AuraTier.ZERO || tier == AuraTier.OMEGA) continue;
            boolean omega = tier == AuraTier.III && summary.counts[AuraTier.OMEGA.ordinal()] > 0;
            boolean present = summary.counts[tier.ordinal()] > 0;
            if (!present && !omega) continue;
            String symbol = omega ? (present ? "III/Ω" : "Ω") : tier.symbol;
            text(graphics, symbol + "  " + bonusText(tier), x, row, 112, tierColor(tier));
            row += 10;
        }
    }

    private String bonusText(AuraTier tier) {
        var type = AuraType.INSTRUMENT_OF_DESIRE;
        int haste = type.hasteLevel(tier.ordinal());
        if (haste == 0) return Component.translatableWithFallback(noBuffs.key(), "暂无增益").getString();
        String effect = MobEffects.DIG_SPEED.getDisplayName().getString() + " " +
                Component.translatable("enchantment.level." + haste).getString();
        int speed = type.machineSpeedPercent(tier.ordinal(), awakened);
        if (speed == 0) return effect;
        return effect + " · " + Component.translatableWithFallback(machineBonus.key(), "魔力机器 %s",
                "+" + speed + "%").getString();
    }
}
