package com.magicbee.ctnhmana.registry;

import com.magicbee.ctnhmana.client.render.ElementRelayRenderer;
import com.magicbee.ctnhmana.client.render.FlowerBoxRenderer;
import com.magicbee.ctnhmana.client.render.InstrumentCrystalRenderer;
import com.magicbee.ctnhmana.client.render.RuneStandRenderer;
import com.magicbee.ctnhmana.common.blockentity.ElementRelayBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.ElvenPlateBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.FlowerBoxBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.InstrumentCrystalBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.PixieHomeBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.RuneStandBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.WitherAconiteTrapBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.flower.AnattaLotusBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.flower.BlackVeinMarigoldBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.flower.BloodAntiarisBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.flower.ClockworkDandelionBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.flower.ConcertoRoseBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.flower.CrystalEpiphyllumBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.flower.DemonFlytrapBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.flower.GenethistleBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.flower.ParaRosiaBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.flower.TulpenmanieBlockEntity;
import com.tterrag.registrate.util.entry.BlockEntityEntry;

import static com.magicbee.ctnhmana.CTNHMana.REGISTRATE;

public class CMBlockEntities {

    public static void init() {}

    public static final BlockEntityEntry<PixieHomeBlockEntity> PIXIE_HOME = REGISTRATE
            .blockEntity("pixie_home", PixieHomeBlockEntity::new)
            .validBlocks(CMBlocks.PIXIE_HOME, CMBlocks.SAND_PIXIE_HOME)
            .register();

    public static final BlockEntityEntry<InstrumentCrystalBlockEntity> INSTRUMENT_CRYSTAL = REGISTRATE
            .blockEntity("instrument_crystal", InstrumentCrystalBlockEntity::new)
            .validBlock(CMBlocks.INSTRUMENT_CRYSTAL)
            .renderer(() -> InstrumentCrystalRenderer::new)
            .register();

    public static final BlockEntityEntry<ElementRelayBlockEntity> ELEMENT_RELAY = REGISTRATE
            .blockEntity("element_relay", ElementRelayBlockEntity::new)
            .validBlock(CMBlocks.ELEMENT_RELAY)
            .renderer(() -> ElementRelayRenderer::new)
            .register();

    public static final BlockEntityEntry<FlowerBoxBlockEntity> FLOWER_BOX = REGISTRATE
            .blockEntity("flower_box", FlowerBoxBlockEntity::new)
            .validBlock(CMBlocks.FLOWER_BOX)
            .renderer(() -> FlowerBoxRenderer::new)
            .register();

    public static final BlockEntityEntry<RuneStandBlockEntity> RUNE_STAND = REGISTRATE
            .blockEntity("rune_stand", RuneStandBlockEntity::new)
            .validBlock(CMBlocks.RUNE_STAND)
            .renderer(() -> RuneStandRenderer::new)
            .register();

    public static final BlockEntityEntry<ElvenPlateBlockEntity> ELVEN_PLATE = REGISTRATE
            .blockEntity("elven_plate", ElvenPlateBlockEntity::new)
            .validBlock(CMBlocks.ELVEN_PLATE)
            .register();

    public static final BlockEntityEntry<ConcertoRoseBlockEntity> CONCERTO_ROSE = REGISTRATE
            .blockEntity("concerto_rose", ConcertoRoseBlockEntity::new)
            .validBlocks(CMBlocks.CONCERTO_ROSE)
            .register();

    public static BlockEntityEntry<DemonFlytrapBlockEntity> DEMON_FLYTRAP = REGISTRATE
            .blockEntity("demon_flytrap", DemonFlytrapBlockEntity::new)
            .validBlocks(CMBlocks.DEMON_FLYTRAP)
            .register();

    public static BlockEntityEntry<BloodAntiarisBlockEntity> BLOOD_ANTIARIS = REGISTRATE
            .blockEntity("blood_antiaris", BloodAntiarisBlockEntity::new)
            .validBlocks(CMBlocks.BLOOD_ANTIARIS)
            .register();
    public static BlockEntityEntry<ClockworkDandelionBlockEntity> CLOCKWORK_DANDELION = REGISTRATE
            .blockEntity("clockwork_dandelion", ClockworkDandelionBlockEntity::new)
            .validBlocks(CMBlocks.CLOCKWORK_DANDELION)
            .register();
    public static BlockEntityEntry<CrystalEpiphyllumBlockEntity> CRYSTAL_EPIPHYLLUM = REGISTRATE
            .blockEntity("crystal_epiphyllum", CrystalEpiphyllumBlockEntity::new)
            .validBlocks(CMBlocks.CRYSTAL_EPIPHYLLUM)
            .register();
    public static BlockEntityEntry<BlackVeinMarigoldBlockEntity> BLACKVEIN_MARIGOLD = REGISTRATE
            .blockEntity("blackvein_marigold", BlackVeinMarigoldBlockEntity::new)
            .validBlocks(CMBlocks.BLACKVEIN_MARIGOLD)
            .register();
    public static BlockEntityEntry<TulpenmanieBlockEntity> SEMPER_AUGUSTUS = REGISTRATE
            .blockEntity("semper_augustus", TulpenmanieBlockEntity::new)
            .validBlocks(CMBlocks.SEMPER_AUGUSTUS)
            .register();
    public static BlockEntityEntry<ParaRosiaBlockEntity> PARAROSIA = REGISTRATE
            .blockEntity("pararosia", ParaRosiaBlockEntity::new)
            .validBlocks(CMBlocks.PARAROSIA)
            .register();
    public static BlockEntityEntry<AnattaLotusBlockEntity> ANATTA_LOTUS = REGISTRATE
            .blockEntity("anatta_lotus", AnattaLotusBlockEntity::new)
            .validBlocks(CMBlocks.ANATTA_LOTUS)
            .register();
    public static BlockEntityEntry<GenethistleBlockEntity> GENETHISTLE = REGISTRATE
            .blockEntity("genethistle", GenethistleBlockEntity::new)
            .validBlocks(CMBlocks.GENETHISTLE)
            .register();

    public static BlockEntityEntry<WitherAconiteTrapBlockEntity> WITHER_ACONITE_TRAP = REGISTRATE
            .blockEntity("wither_aconite_trap", WitherAconiteTrapBlockEntity::new)
            .validBlocks(CMBlocks.WITHER_ACONITE_TRAP)
            .register();
}
