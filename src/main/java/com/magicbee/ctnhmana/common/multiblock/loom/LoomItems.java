package com.magicbee.ctnhmana.common.multiblock.loom;

import net.minecraft.world.item.Item;

import com.magicbee.ctnhmana.common.item.rune.RuneElementType;
import com.magicbee.ctnhmana.registry.CMItems;
import vazkii.botania.common.item.BotaniaItems;

/** 游戏注册对象与计算器之间的映射，仅在仓室交互或配方运行时读取。 */
final class LoomItems {

    static final RuneElementType[] ELEMENTS = {
            RuneElementType.FIRE, RuneElementType.WATER, RuneElementType.WIND, RuneElementType.EARTH,
            RuneElementType.SIN
    };

    // 前四项为蕴魔精魄，后五项为元素灵魄。不要按物品注册顺序推导阶级。
    private static final Item[] INPUT = {
            CMItems.WEAK_MANA_SPIRIT.get(), CMItems.ASCENDING_MANA_SPIRIT.get(),
            CMItems.GIGA_MANA_SPIRIT.get(), CMItems.RAINBOW_MANA_SPIRIT.get(),
            CMItems.SPIRIT_FIRE.get(), CMItems.SPIRIT_WATER.get(), CMItems.SPIRIT_WIND.get(),
            CMItems.SPIRIT_EARTH.get(), CMItems.SPIRIT_SIN.get()
    };

    private LoomItems() {}

    static Item essence(int tier) {
        return INPUT[tier - 1];
    }

    static int index(Item item) {
        for (int i = 0; i < INPUT.length; i++) if (INPUT[i] == item) return i;
        return -1;
    }

    static Item result(Rune rune) {
        return switch (rune) {
            case FIRE -> BotaniaItems.runeFire;
            case WATER -> BotaniaItems.runeWater;
            case AIR -> BotaniaItems.runeAir;
            case EARTH -> BotaniaItems.runeEarth;
            case SPRING -> BotaniaItems.runeSpring;
            case SUMMER -> BotaniaItems.runeSummer;
            case AUTUMN -> BotaniaItems.runeAutumn;
            case WINTER -> BotaniaItems.runeWinter;
            case MANA -> BotaniaItems.runeMana;
            case LUST -> BotaniaItems.runeLust;
            case GLUTTONY -> BotaniaItems.runeGluttony;
            case GREED -> BotaniaItems.runeGreed;
            case SLOTH -> BotaniaItems.runeSloth;
            case WRATH -> BotaniaItems.runeWrath;
            case ENVY -> BotaniaItems.runeEnvy;
            case PRIDE -> BotaniaItems.runePride;
            case ASGARD -> CMItems.ASGARD_RUNE.get();
            case VANAHEIM -> CMItems.VANAHEIM_RUNE.get();
            case ALFHEIM -> CMItems.ALFHEIM_RUNE.get();
            case MIDGARD -> CMItems.MIDGARD_RUNE.get();
            case JOETUNHEIM -> CMItems.JOETUNHEIM_RUNE.get();
            case MUSPELHEIM -> CMItems.MUSPELHEIM_RUNE.get();
            case NIFLHEIM -> CMItems.NIFLHEIM_RUNE.get();
            case NIDAVELLIR -> CMItems.NIDAVELLIR_RUNE.get();
            case HELHEIM -> CMItems.HELHEIM_RUNE.get();
        };
    }
}
