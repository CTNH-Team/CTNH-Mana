package com.magicbee.ctnhmana.client.ponder.mana;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.common.data.machines.GCYMMachines;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.client.ponder.CTNHManaPonderSceneBuilder;
import com.magicbee.ctnhmana.registry.CMItems;
import com.magicbee.ctnhmana.registry.multiblock.Misc;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.machine.MachineEdits;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.ui.MachineUI;
import vazkii.botania.common.block.BotaniaBlocks;
import wayoftime.bloodmagic.common.item.BloodMagicItems;

public final class DysonBeamScenes {

    private static final BlockPos CONTROLLER = new BlockPos(24, 7, 1);
    private static final BlockPos MANA = new BlockPos(20, 8, 2);
    private static final BlockPos INPUT = new BlockPos(20, 6, 2);
    private static final BlockPos PARALLEL = new BlockPos(17, 8, 3);
    private static final BlockPos ENERGY = new BlockPos(17, 6, 3);
    private static final BlockPos OUTPUT = new BlockPos(28, 8, 2);
    private static final MachineUI INPUT_UI = MachineUI.of(GTMachines.DUAL_IMPORT_HATCH[GTValues.UV])
            .showFullUI().scale(0.46f);
    private static final MachineUI RUNES = MachineUI.of(Misc.NICOLL_DYSON_BEAMS).scale(0.58f);

    private DysonBeamScenes() {}

    private static Vec3 front(BlockPos pos) {
        return Vec3.atCenterOf(pos).add(0, 0, -0.5);
    }

    private static void showFront(CTNHManaPonderSceneBuilder scene, SceneBuildingUtil util) {
        scene.configureBasePlate(15, 0, 15);
        scene.scaleSceneView(0.36f);
        scene.setSceneOffsetY(-5);
        scene.world().showSection(util.select().fromTo(15, 0, 0, 29, 0, 14), Direction.UP);
        scene.idle(8);
        scene.world().showSection(util.select().fromTo(15, 1, 1, 29, 10, 6), Direction.DOWN);
        scene.idle(20);
    }

    private static void explain(CTNHManaPonderSceneBuilder scene, SceneBuildingUtil util, BlockPos target,
                                PonderPalette color, int ticks, String en, String cn) {
        scene.overlay().showOutline(color, target, util.select().position(target), ticks);
        scene.showText(ticks, en, cn).pointAt(front(target)).colored(color).attachKeyFrame();
        scene.idle(ticks + 12);
    }

    public static void charging(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("dyson_beam_charging", "Charging the beam", "为光束注能", "Nicoll Dyson Beams", "尼魔尔—戴森光束");
        showFront(scene, util);

        scene.overlay().showOutline(PonderPalette.WHITE, ENERGY, util.select().position(ENERGY), 140);
        explain(scene, util, MANA, PonderPalette.INPUT, 140,
                "Fit a Mana Hatch in the fusion casing to form the beam. Connect power to the Energy Input Hatch.",
                "在聚变机壳处装上魔力凝聚仓，光束才能成型。再给能源仓接电。");

        PonderParticleUtil.sparkManaFlow(scene.effects(), front(MANA), front(CONTROLLER), 0x00CCFF, 1, 125);
        explain(scene, util, MANA, PonderPalette.INPUT, 155,
                "Keep over 100,000 Mana in this hatch. Even when idle, the beam draws up to 100,000 once per second.",
                "仓内魔力必须超过 10 万。即使空闲，光束也会每秒抽取一次，默认每次最多抽取 10 万。");

        MachineEdits.setParallel(scene, PARALLEL, 4);
        scene.showUI(MachineUI.of(GCYMMachines.PARALLEL_HATCH[GTValues.UV]).scale(0.65f))
                .at(PARALLEL).pointing(Pointing.RIGHT).show(160);
        explain(scene, util, PARALLEL, PonderPalette.WHITE, 160,
                "Set the Parallel Control Hatch to 4. The next recipe sets the draw limit to 400,000 per second. It still runs once.",
                "把并行控制仓调到 4。匹配下一份配方时，每秒抽取上限升至 40 万，配方仍只跑一份。");

        scene.showUI(INPUT_UI).at(INPUT).pointing(Pointing.RIGHT)
                .outlineCircuitButton(10).expandCircuitTab(25).setCircuit(24, 40)
                .tank(0).withFluid(GTMaterials.PCBCoolant.getFluid(100), 55).outlineTank(0, 55).show(165);
        MachineEdits.setWorkingModel(scene, CONTROLLER, true, 75);
        PonderParticleUtil.sparkManaFlow(scene.effects(), front(MANA), front(CONTROLLER), 0x00CCFF, 3, 100);
        explain(scene, util, INPUT, PonderPalette.INPUT, 165,
                "Circuit 24 and 100 mB of PCB Coolant start a five-second cycle at 1 EU/t. It needs and spends zero Mana.",
                "在输入总成设置 24 号电路，加入 100 mB 多氯联苯冷却液。配方以 1 EU/t 运行 5 秒，既无魔力门槛，也不消耗魔力。");

        MachineEdits.setWorkingModel(scene, CONTROLLER, false);
        explain(scene, util, CONTROLLER, PonderPalette.WHITE, 140,
                "The beam starts with room for one million Mana. Charging stops at the cap and any excess in the last draw is lost.",
                "光束初始能储存 100 万魔力。充满后停止抽取，最后一次抽取中超出上限的部分会损失。");

        var input = scene.showUI(INPUT_UI).at(INPUT).pointing(Pointing.RIGHT)
                .expandCircuitTab(10).setCircuit(1, 25);
        for (int slot = 0; slot < 16; slot++) {
            input.slot(slot).withItem(new ItemStack(BotaniaBlocks.livingrock, 64), 35 + slot * 3);
        }
        input.show(150);
        explain(scene, util, INPUT, PonderPalette.INPUT, 150,
                "Switch to circuit 1 and supply 1,024 Livingrock. Blank Slates require 500,000 stored Mana to start.",
                "切换到 1 号电路，放入 1024 块活石。制作空白石板时，光束内至少要有 50 万魔力才能启动。");

        MachineEdits.setWorkingModel(scene, CONTROLLER, true);
        var output = scene.showUI(MachineUI.of(GTMachines.ITEM_EXPORT_BUS[GTValues.UV]).scale(0.55f))
                .at(OUTPUT).pointing(Pointing.RIGHT);
        for (int slot = 0; slot < 16; slot++) {
            output.slot(slot).withItem(new ItemStack(BloodMagicItems.SLATE.get(), 64), 15 + slot * 3);
        }
        output.show(145);
        explain(scene, util, OUTPUT, PonderPalette.OUTPUT, 145,
                "Starting the batch costs just 100,000 Mana. Collect 1,024 Blank Slates from the output bus.",
                "启动时实际只扣除 10 万魔力。加工完成后，从输出总线收取 1024 块空白石板。");
        MachineEdits.setWorkingModel(scene, CONTROLLER, false);
        scene.markAsFinished();
    }

    public static void runes(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("dyson_beam_runes", "Balancing the four runes", "平衡四种符文", "Nicoll Dyson Beams", "尼魔尔—戴森光束");
        showFront(scene, util);
        scene.showUI(RUNES).at(CONTROLLER).pointing(Pointing.RIGHT)
                .outlineSlot(0).outlineSlot(1, 10).outlineSlot(2, 20).outlineSlot(3, 30).show(135);
        explain(scene, util, CONTROLLER, PonderPalette.WHITE, 135,
                "The controller has four slots for tier V runes. The more Mana you store, the harder it is to keep the beam stable.",
                "主机有四个五级符文槽。光束储存的魔力越多，越难保持稳定。");

        scene.showUI(RUNES).at(CONTROLLER).pointing(Pointing.RIGHT)
                .slot(0).withItem(CMItems.TWIST_RUNE.asStack(4), 10).outlineSlot(0).show(160);
        explain(scene, util, CONTROLLER, PonderPalette.RED, 160,
                "Each Twist Rune cuts one percent off the base duration, up to 90 percent. At UV with 500,000 Mana, four lower stability to −8.",
                "每枚扭曲符文缩短百分之一的基础用时，最多缩短九成。UV 级储存 50 万魔力时，四枚就会让稳定值降到 −8。");

        scene.showUI(RUNES).at(CONTROLLER).pointing(Pointing.RIGHT)
                .slot(0).withItem(CMItems.TWIST_RUNE.asStack(4))
                .slot(1).withItem(CMItems.STARLIGHT_RUNE.asStack(3), 20).outlineSlot(1, 15).show(150);
        explain(scene, util, CONTROLLER, PonderPalette.GREEN, 150,
                "Each Starlight Rune adds 4 stability and trims one percent of base EU/t. Three bring stability back to +4.",
                "每枚星光符文增加 4 点稳定值，并降低百分之一的基础耗电功率。放入三枚，稳定值就回到 +4。");

        scene.showUI(RUNES).at(CONTROLLER).pointing(Pointing.RIGHT)
                .slot(0).withItem(CMItems.TWIST_RUNE.asStack(4))
                .slot(1).withItem(CMItems.STARLIGHT_RUNE.asStack(3))
                .slot(2).withItem(CMItems.HORIZEN_RUNE.asStack(), 20).outlineSlot(2, 15).show(160);
        explain(scene, util, CONTROLLER, PonderPalette.GREEN, 160,
                "One Horizen Rune softens the Twist penalty and adds five percent to each charge. Starting a recipe raises capacity to 1,125,000.",
                "一枚视域符文能减轻扭曲带来的不稳定，每次注能多获得百分之五的魔力。启动配方时，上限升到 112.5 万。");

        PonderParticleUtil.sparkManaFlow(scene.effects(), front(MANA), front(CONTROLLER), 0x00CCFF, 2, 105);
        explain(scene, util, MANA, PonderPalette.INPUT, 155,
                "Stability is +14 at 500,000 Mana but only +1.5 at full charge. Recheck it whenever a recipe consumes a rune.",
                "按这组配置，储存 50 万魔力时稳定值为 +14，充满后只剩 +1.5。启动配方可能消耗符文，记得复查。");

        scene.showUI(RUNES).at(CONTROLLER).pointing(Pointing.RIGHT)
                .slot(0).withItem(CMItems.TWIST_RUNE.asStack(4))
                .slot(1).withItem(CMItems.STARLIGHT_RUNE.asStack(3))
                .slot(2).withItem(CMItems.HORIZEN_RUNE.asStack())
                .slot(3).withItem(CMItems.QUASAR_RUNE.asStack(), 20).outlineSlot(3, 15).show(170);
        explain(scene, util, CONTROLLER, PonderPalette.RED, 170,
                "A Quasar Rune multiplies consumable inputs, outputs and EU/t by ten. It forces overload even with positive stability.",
                "一枚类星体符文就会把耗材、产出和耗电功率都放大到十倍。即使稳定值为正，运行时也会过载。");
        scene.markAsFinished();
    }

    private static Vec3 segment(double index) {
        double angle = Math.PI * index / 10;
        return new Vec3(24.5 - 23 * Math.sin(angle), 10.5, 24.5 - 23 * Math.cos(angle));
    }

    public static void overload(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("dyson_beam_overload", "Recovering from overload", "从过载中恢复", "Nicoll Dyson Beams", "尼魔尔—戴森光束");
        scene.configureBasePlate(0, 0, 49);
        scene.scaleSceneView(0.095f);
        scene.setSceneOffsetY(-15);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        for (int layer = 1; layer <= 47; layer += 6) {
            scene.world().showSection(util.select().fromTo(1, layer, 1, 47, Math.min(47, layer + 5), 47),
                    Direction.DOWN);
            scene.idle(5);
        }
        scene.idle(20);
        MachineEdits.setWorkingModel(scene, CONTROLLER, true);
        scene.showText(145,
                "While working, the beam checks for negative stability or a Quasar Rune. Either adds one point per check.",
                "光束在运行中检查稳定值和符文。只要稳定值为负，或装有类星体符文，每次检查就增加 1 点过载度。")
                .pointAt(front(CONTROLLER)).attachKeyFrame();
        scene.idle(160);

        scene.showUI(RUNES).at(CONTROLLER).pointing(Pointing.RIGHT)
                .slot(3).withItem(CMItems.QUASAR_RUNE.asStack()).outlineSlot(3).show(125);
        scene.showText(125,
                "With Quasar alone, each check adds one point every 20 ticks. Each red arc represents one point.",
                "只装类星体符文时，每 20 刻检查一次，过载度增加 1 点。每段红弧代表 1 点。")
                .pointAt(segment(0)).colored(PonderPalette.RED).attachKeyFrame();
        for (int step = 0; step < 6; step++) {
            scene.idle(20);
            scene.overlay().showBigLine(PonderPalette.RED, segment(step), segment(step + 0.92), 240 - 40 * step);
        }
        scene.idle(20);
        scene.showText(145,
                "Remove Quasar and restore stability to zero or above. Keep running to shed one point per check. Idle time won't help.",
                "取出类星体符文，让稳定值回到零或以上。继续运行，每次检查就能消退 1 点过载度。停机等待无法恢复。")
                .pointAt(segment(3)).colored(PonderPalette.GREEN).attachKeyFrame();
        scene.idle(160);

        scene.showUI(RUNES).at(CONTROLLER).pointing(Pointing.RIGHT)
                .slot(0).withItem(CMItems.TWIST_RUNE.asStack(25)).outlineSlot(0).show(140);
        scene.showText(140,
                "Twist Runes shorten the interval to as little as five ticks. Here, 25 destabilize the charged beam and give 15 ticks per check.",
                "扭曲符文还会缩短检查间隔，最短为 5 刻。这里放入 25 枚，充满魔力的光束失稳，每 15 刻检查一次。")
                .pointAt(front(CONTROLLER)).attachKeyFrame();
        for (int step = 0; step < 20; step++) {
            scene.idle(15);
            scene.overlay().showBigLine(PonderPalette.RED, segment(step), segment(step + 0.92), (20 - step) * 15);
            if (step == 9) {
                scene.showText(140,
                        "At 10 of 20 the controller reports damage. You can still lower overload, but the damage warning stays.",
                        "过载度达到 10/20 时，主机会报告机器损坏。此时仍能降低过载度，但损坏标记会保留。")
                        .pointAt(segment(10)).colored(PonderPalette.RED).attachKeyFrame();
            }
        }
        MachineEdits.setWorkingModel(scene, CONTROLLER, false);
        scene.effects().emitParticles(Vec3.atCenterOf(CONTROLLER),
                scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.EXPLOSION_EMITTER, Vec3.ZERO), 1, 2);
        scene.world().hideSection(util.select().layersFrom(1), Direction.DOWN);
        scene.showText(135,
                "At 20 the beam explodes. Check your rune balance at full charge before leaving the machine unattended.",
                "过载度达到 20 时，光束就会爆炸。让机器自动运行前，先确认充满魔力时符文仍能维持稳定。")
                .pointAt(front(CONTROLLER)).colored(PonderPalette.RED).attachKeyFrame();
        scene.idle(150);
        scene.markAsFinished();
    }
}
