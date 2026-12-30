package com.magicbee.ctnhmana.client.ponder;

import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.client.ponder.mana.ArcaneReactorScenes;
import com.magicbee.ctnhmana.client.ponder.mana.DemonWillScenes;
import com.magicbee.ctnhmana.client.ponder.mana.DoubtFluid;
import com.magicbee.ctnhmana.client.ponder.mana.DysonBeamScenes;
import com.magicbee.ctnhmana.client.ponder.mana.ElementRitualScenes;
import com.magicbee.ctnhmana.client.ponder.mana.HellforgeScenes;
import com.magicbee.ctnhmana.client.ponder.mana.IndustrialAltar;
import com.magicbee.ctnhmana.client.ponder.mana.MagicRituals;
import com.magicbee.ctnhmana.client.ponder.mana.MysticSpire;
import com.magicbee.ctnhmana.client.ponder.mana.QuasarEyeScenes;
import com.magicbee.ctnhmana.client.ponder.mana.RitualArrayScenes;
import com.magicbee.ctnhmana.client.ponder.mana.RunicLoomScene;
import com.magicbee.ctnhmana.client.ponder.mana.TerraPlate;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.CMItems;
import com.magicbee.ctnhmana.registry.CMMachines;
import com.magicbee.ctnhmana.registry.CMMultiblockMachines;
import com.magicbee.ctnhmana.registry.multiblock.BloodMagic;
import com.magicbee.ctnhmana.registry.multiblock.Botania;
import com.magicbee.ctnhmana.registry.multiblock.Misc;
import vazkii.botania.common.block.BotaniaBlocks;
import wayoftime.bloodmagic.common.item.BloodMagicItems;

public final class CTNHManaPonderScenes {

    private CTNHManaPonderScenes() {}

    public static void register(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(CMMultiblockMachines.RUNIC_LOOM.getId(), CMMachines.ELEMENT_ENERGY_HATCH.getId(),
                CMMachines.SPIRIT_CATALYST_HATCH.getId(), CMItems.EMPTY_RUNE.getId())
                .addStoryBoard("runic_loom/common", RunicLoomScene::engrave, CTNHManaPonderTags.Mana);

        // 同一组教程从各自的操作开始，左右翻页即可查看上游和下游。
        var box = CMBlocks.FLOWER_BOX.getId();
        var relay = CMBlocks.ELEMENT_RELAY.getId();
        var altar = Botania.ELEMENT_RITUAL_ALTAR.getId();
        var stand = CMBlocks.RUNE_STAND.getId();
        helper.forComponents(box)
                .addStoryBoard("element_ritual/flower_box", ElementRitualScenes::flowerBox, CTNHManaPonderTags.Mana)
                .addStoryBoard("element_ritual/relay", ElementRitualScenes::relay, CTNHManaPonderTags.Mana)
                .addStoryBoard("element_ritual/altar", ElementRitualScenes::altar, CTNHManaPonderTags.Mana);
        helper.forComponents(relay)
                .addStoryBoard("element_ritual/relay", ElementRitualScenes::relay, CTNHManaPonderTags.Mana)
                .addStoryBoard("element_ritual/altar", ElementRitualScenes::altar, CTNHManaPonderTags.Mana)
                .addStoryBoard("element_ritual/flower_box", ElementRitualScenes::flowerBox, CTNHManaPonderTags.Mana);
        helper.forComponents(altar, stand)
                .addStoryBoard("element_ritual/altar", ElementRitualScenes::altar, CTNHManaPonderTags.Mana)
                .addStoryBoard("element_ritual/flower_box", ElementRitualScenes::flowerBox, CTNHManaPonderTags.Mana)
                .addStoryBoard("element_ritual/relay", ElementRitualScenes::relay, CTNHManaPonderTags.Mana);

        helper.forComponents(CMMultiblockMachines.MysticSpire.getId())
                .addStoryBoard("mysticspire/scene1", MysticSpire::Scene1, CTNHManaPonderTags.Mana)
                .addStoryBoard("mysticspire/scene2", MysticSpire::Scene2, CTNHManaPonderTags.Mana)
                .addStoryBoard("mysticspire/scene3", MysticSpire::Scene3, CTNHManaPonderTags.Mana);

        helper.forComponents(CMMultiblockMachines.INDUSTRIAL_ALTAR.getId())
                .addStoryBoard("industrial_altar/common", IndustrialAltar::Common, CTNHManaPonderTags.Mana);

        helper.forComponents(CMMultiblockMachines.HELLFORGE.getId())
                .addStoryBoard("hellforge/hellforge_will", HellforgeScenes::will, CTNHManaPonderTags.Mana);
        helper.forComponents(CMMultiblockMachines.HELLFORGE.getId(),
                CMMultiblockMachines.ETERNAL_WELL_OF_SUFFER.getId())
                .addStoryBoard("hellforge/hellforge_link", HellforgeScenes::link, CTNHManaPonderTags.Mana);

        helper.forComponents(BloodMagic.DEMON_WILL_GENERATOR.getId())
                .addStoryBoard("demon_will/placement", DemonWillScenes::placement, CTNHManaPonderTags.Mana)
                .addStoryBoard("demon_will/generation", DemonWillScenes::generation, CTNHManaPonderTags.Mana)
                .addStoryBoard("demon_will/upgrades", DemonWillScenes::upgrades, CTNHManaPonderTags.Mana);

        helper.forComponents(CMMultiblockMachines.RITUAL_MECHANICAL_ARRAY.getId())
                .addStoryBoard("ritual_array/operation", RitualArrayScenes::operation, CTNHManaPonderTags.Mana);

        helper.forComponents(Misc.NICOLL_DYSON_BEAMS.getId())
                .addStoryBoard("dyson_beam/charging", DysonBeamScenes::charging, CTNHManaPonderTags.Mana)
                .addStoryBoard("dyson_beam/runes", DysonBeamScenes::runes, CTNHManaPonderTags.Mana)
                .addStoryBoard("dyson_beam/overload", DysonBeamScenes::overload, CTNHManaPonderTags.Mana);

        helper.forComponents(Misc.EYE_OF_QUASAR.getId())
                .addStoryBoard("quasar_eye/fueling", QuasarEyeScenes::fueling, CTNHManaPonderTags.Mana)
                .addStoryBoard("quasar_eye/creation", QuasarEyeScenes::creation, CTNHManaPonderTags.Mana);

        helper.forComponents(CMMultiblockMachines.AHCC.getId())
                .addStoryBoard("ahcc/startup", ArcaneReactorScenes::startup, CTNHManaPonderTags.Mana)
                .addStoryBoard("ahcc/cycle", ArcaneReactorScenes::cycle, CTNHManaPonderTags.Mana)
                .addStoryBoard("ahcc/stability", ArcaneReactorScenes::stability, CTNHManaPonderTags.Mana)
                .addStoryBoard("ahcc/channels", ArcaneReactorScenes::channels, CTNHManaPonderTags.Mana);

        helper.forComponents(BuiltInRegistries.BLOCK.getKey(BotaniaBlocks.felPumpkin))
                .addStoryBoard("blaze/common", MagicRituals::Blaze, CTNHManaPonderTags.Mana);

        // helper.forComponents(BuiltInRegistries.BLOCK.getKey(ModBlocks.centralRuneHolder))
        // .addStoryBoard("rune_rituals/common", MagicRituals::RuneRitual, CTNHManaPonderTags.Mana);

        helper.forComponents(BloodMagicItems.DUSK_RITUAL_DIVINER.getId())
                .addStoryBoard("ritual_diviner/common", MagicRituals::RitualDiviner, CTNHManaPonderTags.Mana);

        helper.forComponents(BloodMagicItems.DOUBT_BUCKET.getId())
                .addStoryBoard("doubt_fluid", DoubtFluid::obtain, CTNHManaPonderTags.Mana)
                .addStoryBoard("doubt_fluid_automation", DoubtFluid::automate, CTNHManaPonderTags.Mana);

        helper.forComponents(BuiltInRegistries.BLOCK.getKey(BotaniaBlocks.terraPlate))
                .addStoryBoard("terra_plate/common", TerraPlate::common, CTNHManaPonderTags.Mana);

        CTNHMana.LOGGER.info("Mana Ponder scenes initialized");
    }
}
