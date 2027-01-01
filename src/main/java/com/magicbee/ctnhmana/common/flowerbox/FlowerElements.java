package com.magicbee.ctnhmana.common.flowerbox;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.google.common.collect.ImmutableMap;
import com.magicbee.ctnhmana.common.item.rune.RuneElementType;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.CMTags;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;
import vazkii.botania.common.lib.BotaniaTags;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static com.magicbee.ctnhmana.common.item.rune.RuneElementType.*;
import static io.github.lounode.extrabotany.common.block.flower.ExtrabotanyFlowerBlocks.*;
import static vazkii.botania.common.block.BotaniaFlowerBlocks.*;

/** 花格箱、物品提示与 EMI 共用同一份映射。元素标签也包含符文、燃料，不能单凭标签接受物品。 */
public final class FlowerElements {

    @CN({ "火元素", "水元素", "地元素", "风元素", "罪孽元素" })
    @EN({ "Fire", "Water", "Earth", "Wind", "Sin" })
    public static Lang[] names;

    @CN("花格箱可选元素")
    @EN("Flower box elements")
    public static Lang available;

    @CN("每 1 Mana 转化为 1 点元素")
    @EN("1 Mana = 1 element unit")
    public static Lang ratio;

    @CN("任选一种 · 转化不限速")
    @EN("Choose one · No rate limit")
    public static Lang choice;

    private FlowerElements() {}

    // 延迟到物品注册完成后再取得方块物品，避免语言收集提前触发方块注册。
    private static class Defaults {

        static final Map<Item, List<RuneElementType>> FLOWERS = ImmutableMap.<Item, List<RuneElementType>>builder()
                .put(endoflame.asItem(), List.of(FIRE))
                .put(hydroangeas.asItem(), List.of(WATER))
                .put(thermalily.asItem(), List.of(FIRE, EARTH))
                .put(entropinnyum.asItem(), List.of(FIRE, WIND))
                .put(gourmaryllis.asItem(), List.of(EARTH, SIN))
                .put(kekimurus.asItem(), List.of(SIN))
                .put(munchdew.asItem(), List.of(EARTH))
                .put(narslimmus.asItem(), List.of(WATER, EARTH))
                .put(rosaArcana.asItem(), List.of(WIND, SIN))
                .put(spectrolus.asItem(), List.of(EARTH, WIND))
                .put(rafflowsia.asItem(), List.of(EARTH, SIN))
                .put(shulkMeNot.asItem(), List.of(WIND, SIN))
                .put(dandelifeon.asItem(), List.of(WATER, EARTH, WIND))
                .put(reikarlily.asItem(), List.of(FIRE, WIND))
                .put(bellflower.asItem(), List.of(WIND))
                .put(stonesia.asItem(), List.of(EARTH))
                .put(edelweiss.asItem(), List.of(WATER, SIN))
                .put(resoncund.asItem(), List.of(WIND))
                .put(sunshineLily.asItem(), List.of(FIRE))
                .put(moonlightLily.asItem(), List.of(WATER))
                .put(twinstar.asItem(), List.of(FIRE, WATER))
                .put(omniviolet.asItem(), List.of(WIND, SIN))
                .put(tinkle.asItem(), List.of(EARTH, WIND))
                .put(bloodEnchantress.asItem(), List.of(WATER, SIN))
                .put(CMBlocks.BLOOD_ANTIARIS.get().asItem(), List.of(WATER, SIN))
                .put(CMBlocks.BLACKVEIN_MARIGOLD.get().asItem(), List.of(FIRE, EARTH))
                .put(CMBlocks.CLOCKWORK_DANDELION.get().asItem(), List.of(EARTH, WIND))
                .put(CMBlocks.CRYSTAL_EPIPHYLLUM.get().asItem(), List.of(WATER, WIND))
                .put(CMBlocks.ANATTA_LOTUS.get().asItem(), List.of(FIRE, SIN))
                .put(CMBlocks.PARAROSIA.get().asItem(), List.of(WIND, SIN))
                .put(CMBlocks.SEMPER_AUGUSTUS.get().asItem(), List.of(EARTH, SIN))
                .put(CMBlocks.GENETHISTLE.get().asItem(), List.of(FIRE, WATER, EARTH, WIND))
                .build();
    }

    public static Map<Item, List<RuneElementType>> defaults() {
        return Defaults.FLOWERS;
    }

    public static List<RuneElementType> of(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem)) return List.of();
        var fallback = defaults().get(stack.getItem());
        if (fallback == null && !stack.is(BotaniaTags.Items.GENERATING_SPECIAL_FLOWERS)) return List.of();
        var tagged = Arrays.stream(RuneElementType.values()).filter(type -> stack.is(tag(type))).toList();
        return tagged.isEmpty() && fallback != null ? fallback : tagged;
    }

    public static TagKey<Item> tag(RuneElementType type) {
        return switch (type) {
            case FIRE -> CMTags.ELEMENT_FIRE;
            case WATER -> CMTags.ELEMENT_WATER;
            case EARTH -> CMTags.ELEMENT_EARTH;
            case WIND -> CMTags.ELEMENT_WIND;
            case SIN -> CMTags.ELEMENT_SIN;
        };
    }

    public static int color(RuneElementType type) {
        return switch (type) {
            case FIRE -> 0xFF623D;
            case WATER -> 0x48CDFF;
            case EARTH -> 0xEDB355;
            case WIND -> 0x63EFAD;
            case SIN -> 0xC06AFF;
        };
    }

    public static MutableComponent name(RuneElementType type) {
        return names[type.ordinal()].translate().copy().withStyle(style -> style.withColor(color(type)));
    }

    public static Component choices(List<RuneElementType> elements) {
        var line = available.translate().copy();
        for (var type : elements) line.append(" ").append(name(type));
        return line;
    }
}
