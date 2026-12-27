package com.magicbee.ctnhmana.data.tags;

import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

import com.magicbee.ctnhmana.common.flowerbox.FlowerElements;
import com.magicbee.ctnhmana.registry.CMTags;
import com.tterrag.registrate.providers.RegistrateTagsProvider;
import dev.shadowsoffire.apotheosis.adventure.Adventure;

import java.util.Objects;

import static com.magicbee.ctnhmana.registry.CMItems.*;
import static com.magicbee.ctnhmana.registry.CMTags.*;
import static vazkii.botania.common.item.BotaniaItems.*;

public class ItemTags {

    public static void init(RegistrateTagsProvider<Item> provider) {
        FlowerElements.defaults().forEach((flower, elements) -> {
            for (var element : elements) create(provider, FlowerElements.tag(element), flower);
        });
        create(provider, CMTags.ELEMENT_WATER, runeWater, runeSpring, runeWinter, runeSloth, runeMana,
                STARLIGHT_RUNE.get(), QUASAR_RUNE.get(), PROLIFERATION_RUNE.get(),
                VANAHEIM_RUNE.get(), ALFHEIM_RUNE.get(), JOETUNHEIM_RUNE.get(), NIFLHEIM_RUNE.get(),
                HELHEIM_RUNE.get());
        create(provider, CMTags.ELEMENT_FIRE, runeFire, runeSummer, runeWrath, runeMana, HORIZEN_RUNE.get(),
                STARLIGHT_RUNE.get(), TWIST_RUNE.get(), QUASAR_RUNE.get(),
                ASGARD_RUNE.get(), MUSPELHEIM_RUNE.get(), NIDAVELLIR_RUNE.get());
        create(provider, CMTags.ELEMENT_EARTH, runeEarth, runeAutumn, runeWinter, runeGluttony, runeMana,
                HORIZEN_RUNE.get(), STARLIGHT_RUNE.get(), TWIST_RUNE.get(), QUASAR_RUNE.get(),
                PROLIFERATION_RUNE.get(), VANAHEIM_RUNE.get(), MIDGARD_RUNE.get(), JOETUNHEIM_RUNE.get(),
                MUSPELHEIM_RUNE.get(), NIDAVELLIR_RUNE.get());
        create(provider, CMTags.ELEMENT_WIND, runeAir, runeSpring, runeSummer, runeAutumn, runeMana,
                HORIZEN_RUNE.get(), QUASAR_RUNE.get(), PROLIFERATION_RUNE.get(),
                ASGARD_RUNE.get(), ALFHEIM_RUNE.get(), MIDGARD_RUNE.get(), NIFLHEIM_RUNE.get());
        create(provider, CMTags.ELEMENT_SIN, runeMana, runeLust, runeGluttony, runeGreed, runeSloth, runeWrath,
                runeEnvy, runePride, TWIST_RUNE.get(), QUASAR_RUNE.get(), HELHEIM_RUNE.get());
        create(provider, TIER1_RUNES, runeWater, runeFire, runeEarth, runeAir);
        create(provider, TIER2_RUNES, runeSpring, runeSummer, runeAutumn, runeWinter, runeMana);
        create(provider, TIER3_RUNES, runeLust, runeGluttony, runeGreed, runeSloth, runeWrath, runeEnvy, runePride);
        create(provider, TIER4_RUNES, ASGARD_RUNE.get(), VANAHEIM_RUNE.get(), ALFHEIM_RUNE.get(),
                MIDGARD_RUNE.get(), JOETUNHEIM_RUNE.get(), MUSPELHEIM_RUNE.get(), NIFLHEIM_RUNE.get(),
                NIDAVELLIR_RUNE.get(), HELHEIM_RUNE.get());
        create(provider, TIER5_RUNES, HORIZEN_RUNE.get(), STARLIGHT_RUNE.get(), TWIST_RUNE.get(), QUASAR_RUNE.get(),
                PROLIFERATION_RUNE.get());
        create(provider, SPIRE_UPDATE, UPGRADE_RUNE_SPEED_1.get(), UPGRADE_RUNE_SPEED_2.get(),
                UPGRADE_RUNE_SPEED_3.get(),
                UPGRADE_RUNE_RANGE_1.get(), UPGRADE_RUNE_RANGE_2.get(), UPGRADE_RUNE_RANGE_3.get(),
                UPGRADE_RUNE_ALPHA.get(),
                UPGRADE_RUNE_TRANSLOCATION_1.get(), UPGRADE_RUNE_TRANSLOCATION_2.get(),
                UPGRADE_RUNE_TRANSLOCATION_3.get(),
                UPGRADE_RUNE_OMEGA.get());
        // 神话宝石仅一种 Item，NBT 区分具体种类；Tag 供携刻机通用 EMI 配方查表
        create(provider, APOTHEOSIS_GEMS, Adventure.Items.GEM.get());
    }

    public static void create(RegistrateTagsProvider<Item> provider, TagKey<Item> tagKey, Item... rls) {
        var builder = provider.addTag(tagKey);
        for (Item item : rls) {
            builder.addOptional(Objects.requireNonNull(ForgeRegistries.ITEMS.getKey(item)));
        }
    }
}
