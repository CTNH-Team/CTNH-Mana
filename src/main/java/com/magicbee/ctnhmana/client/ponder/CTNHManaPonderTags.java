package com.magicbee.ctnhmana.client.ponder;

import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.CMMultiblockMachines;
import com.magicbee.ctnhmana.registry.multiblock.BloodMagic;
import com.magicbee.ctnhmana.registry.multiblock.Botania;
import com.magicbee.ctnhmana.registry.multiblock.Misc;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.CTNHPonderTagHelper;
import vazkii.botania.common.block.BotaniaBlocks;
import wayoftime.bloodmagic.common.item.BloodMagicItems;

import static com.magicbee.ctnhmana.CTNHMana.REGISTRATE;

public final class CTNHManaPonderTags {

    public static final ResourceLocation Mana = ResourceLocation.tryBuild(CTNHMana.MODID, "mana");

    private CTNHManaPonderTags() {}

    public static void register(PonderTagRegistrationHelper<ResourceLocation> helper) {
        CTNHPonderTagHelper.registerTag(REGISTRATE, helper, Mana,
                "CTNH Mana Machine", "CTNH魔力机器",
                "CTNH Mana Machine Ponders", "CTNH魔力机器思索")
                .addToIndex()
                .item(Items.AMETHYST_SHARD, true, false)
                .register();

        helper.addToTag(Mana)
                .add(CMBlocks.FLOWER_BOX.getId())
                .add(CMBlocks.ELEMENT_RELAY.getId())
                .add(Botania.ELEMENT_RITUAL_ALTAR.getId())
                .add(CMBlocks.RUNE_STAND.getId())
                .add(CMMultiblockMachines.MysticSpire.getId())
                .add(CMMultiblockMachines.INDUSTRIAL_ALTAR.getId())
                .add(CMMultiblockMachines.HELLFORGE.getId())
                .add(CMMultiblockMachines.ETERNAL_WELL_OF_SUFFER.getId())
                .add(BloodMagic.DEMON_WILL_GENERATOR.getId())
                .add(CMMultiblockMachines.RITUAL_MECHANICAL_ARRAY.getId())
                .add(Misc.NICOLL_DYSON_BEAMS.getId())
                .add(Misc.EYE_OF_QUASAR.getId())
                .add(CMMultiblockMachines.AHCC.getId())
                .add(BuiltInRegistries.BLOCK.getKey(BotaniaBlocks.felPumpkin))
                // .add(BuiltInRegistries.BLOCK.getKey(ModBlocks.centralRuneHolder))
                .add(BloodMagicItems.DUSK_RITUAL_DIVINER.getId())
                .add(BloodMagicItems.DOUBT_BUCKET.getId())
                .add(BuiltInRegistries.BLOCK.getKey(BotaniaBlocks.terraPlate));

        CTNHMana.LOGGER.info("Mana Ponder tags initialized");
    }
}
