package com.magicbee.ctnhmana.client.ponder.mana;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.common.data.GTMachines;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.client.ponder.CTNHManaPonderSceneBuilder;
import com.magicbee.ctnhmana.registry.CMItems;
import com.magicbee.ctnhmana.registry.CMMaterials;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.machine.MachineEdits;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.ui.MachineUI;

public final class QuasarEyeScenes {

    private static final BlockPos CONTROLLER = new BlockPos(15, 15, 1);
    private static final BlockPos INPUT = CONTROLLER.west(2);
    private static final BlockPos OUTPUT = CONTROLLER.east(2);
    private static final BlockPos DYNAMO = CONTROLLER.above(2);
    private static final BlockPos COIL = CONTROLLER.south(14);
    private static final MachineUI INPUT_UI = MachineUI.of(GTMachines.DUAL_IMPORT_HATCH[GTValues.EV])
            .showCircuit().scale(0.5f);

    private QuasarEyeScenes() {}

    public static void fueling(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("quasar_eye_fueling", "Fueling the Quasar Eye", "启动类星体之眼",
                "Mana and rune energy", "魔力燃料与符文能量");
        assemble(scene, util);

        scene.showUI(INPUT_UI).at(INPUT).pointing(Pointing.RIGHT)
                .setCircuit(0, 10).outlineCircuit(10)
                .tank(0).withFluid(CMMaterials.Mana.getFluid(1_100_000), 35).outlineTank(0, 35)
                .show(180);
        focus(scene, util, INPUT, PonderPalette.INPUT, 180,
                "Set circuit 0. Tier 1 needs 100,000 mB of Mana per base recipe plus 1,000,000 mB for first activation.",
                "把输入总成的电路设为 0。一级发电配方基础用量为 10 万 mB 凝聚魔力能量，首次激活另需 100 万 mB。");

        MachineEdits.setWorkingModel(scene, CONTROLLER, true);
        flow(scene, INPUT, CONTROLLER, 0x00CCFF, 85);
        focus(scene, util, CONTROLLER, PonderPalette.WHITE, 160,
                "Each cycle tries to draw the activation cost again. If Mana runs short, the same or a lower tier can still start.",
                "每轮都会尝试再扣激活所需的魔力。若这笔魔力不足，已激活的同级或低级配方仍可启动。");

        scene.showUI(INPUT_UI).at(INPUT).pointing(Pointing.RIGHT)
                .setCircuit(0, 0)
                .slot(0).withItem(CMItems.TWIST_RUNE.asStack(), 10).outlineSlot(0, 10)
                .slot(1).withItem(CMItems.HORIZEN_RUNE.asStack(), 45).outlineSlot(1, 45)
                .slot(2).withItem(CMItems.STARLIGHT_RUNE.asStack(), 80).outlineSlot(2, 80)
                .show(165);
        focus(scene, util, INPUT, PonderPalette.INPUT, 165,
                "Each cycle takes at most one rune of each kind. Twist, Horizen and Starlight add 32 each, for 96 together.",
                "每轮每种符文最多消耗一枚。扭曲、视域和星光符文各提供 32 点符文能量，三种一起投入可获得 96 点。");

        scene.showUI(INPUT_UI).at(INPUT).pointing(Pointing.RIGHT)
                .setCircuit(0, 0)
                .slot(0).withItem(CMItems.PROLIFERATION_RUNE.asStack(), 10).outlineSlot(0, 10)
                .slot(1).withItem(CMItems.QUASAR_RUNE.asStack(), 60).outlineSlot(1, 60)
                .show(135);
        flow(scene, INPUT, CONTROLLER, 0xCB67FF, 100);
        focus(scene, util, INPUT, PonderPalette.INPUT, 135,
                "A Proliferation Rune adds 16. A single Quasar Rune adds 512. Newly added energy affects the next calculation.",
                "增殖符文提供 16 点，类星体符文一次提供 512 点。新补充的能量会在下次计算配方时生效。");

        flow(scene, CONTROLLER, DYNAMO, 0xFFC84B, 110);
        focus(scene, util, DYNAMO, PonderPalette.OUTPUT, 170,
                "At 50 rune energy or less, efficiency is 0.5×. Above 50 it rises with diminishing returns, up to 2× at tier 1.",
                "符文能量不超过 50 点时，发电效率只有 0.5 倍。超过 50 点后，效率先快后慢地提升，一级燃料最高可达 2 倍。");
        focus(scene, util, CONTROLLER, PonderPalette.RED, 150,
                "Check rune energy on the controller. It drains every 100 working ticks, faster at higher levels. Breaking the structure resets it.",
                "在主方块查看符文能量。运行时每 100 刻扣除一次，存量越高消耗越快。结构失效会清空符文能量。");
        scene.markAsFinished();
    }

    public static void creation(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("quasar_eye_creation", "Storing and releasing energy", "类星体之眼的储能与释放",
                "Generation and creation", "发电与类星体创生");
        assemble(scene, util);

        MachineEdits.setWorkingModel(scene, CONTROLLER, true);
        flow(scene, CONTROLLER, DYNAMO, 0xFFC84B, 100);
        scene.effects().indicateSuccess(DYNAMO);
        focus(scene, util, DYNAMO, PonderPalette.OUTPUT, 145,
                "Connect the dynamo hatch to your grid. The tier 1 recipe starts at 67,108,864 EU/t before efficiency and parallel scaling.",
                "用动力仓接入电网。一级发电配方的基础功率为 67,108,864 EU/t，实际输出还受效率和并行影响。");

        var top = util.select().layersFrom(16).substract(util.select().fromTo(13, 16, 1, 17, 17, 1));
        scene.world().hideSection(top, Direction.UP);
        scene.idle(25);
        var center = Vec3.atCenterOf(COIL).add(0, 2, 0);
        PonderParticleUtil.sparkManaFlow(scene.effects(), front(CONTROLLER), center, 0xBF72FF, 2, 115);
        scene.overlay().showOutline(PonderPalette.FAST, COIL, util.select().position(COIL), 155);
        scene.showText(155,
                "The Eye also builds a reserve. With zero rune energy it stores nothing. More rune energy raises the gain even at the efficiency cap.",
                "发电时，类星体之眼还会积累能量。符文能量为零时没有储能收益。即使效率已达上限，补充符文仍能提高储能量。")
                .pointAt(center).colored(PonderPalette.FAST).placeNearTarget().attachKeyFrame();
        scene.idle(170);
        scene.world().showSection(top, Direction.DOWN);
        scene.idle(25);

        MachineEdits.setWorkingModel(scene, CONTROLLER, false);
        focus(scene, util, CONTROLLER, PonderPalette.WHITE, 145,
                "Check JEI for a Quasar Creation recipe before switching modes. Without one, the Eye cannot release its reserve.",
                "切换到「类星体创生」前，先在 JEI 确认有可用的创生配方。没有对应配方，就无法释放储能。");
        focus(scene, util, CONTROLLER, PonderPalette.WHITE, 150,
                "Each E on the controller represents 100 million EU. At 20 E, a matching recipe draws the whole reserve. Below 20 E it gets no boost.",
                "主方块上每 1 E 代表 1 亿 EU。储能达到 20 E 后，匹配的创生配方会一次用尽全部储能。低于 20 E 时没有加成。");
        scene.effects().indicateRedstone(OUTPUT);
        focus(scene, util, OUTPUT, PonderPalette.RED, 155,
                "Wait for at least 100 E. From 20 E up to 100 E, the Eye spends the reserve but the output multiplier rounds down to zero.",
                "建议至少存到 100 E 再创生。储能满 20 E 却不足 100 E 时，机器会清空储能，产出倍率却会向下取整为零。");

        MachineEdits.setWorkingModel(scene, CONTROLLER, true);
        flow(scene, CONTROLLER, DYNAMO, 0xFFC84B, 120);
        focus(scene, util, DYNAMO, PonderPalette.OUTPUT, 150,
                "At 200 E, the Eye divides 20 billion EU by 200. That gives a power multiplier of 100 million before output scaling.",
                "以 200 E 为例，先将储存的 200 亿 EU 除以 200，得到 1 亿倍的发电倍率，再计算产出倍率。");
        flow(scene, CONTROLLER, OUTPUT, 0x72E6CB, 115);
        focus(scene, util, OUTPUT, PonderPalette.GREEN, 165,
                "Each full 100 E yields one batch. At 200 E, collect twice the listed byproducts here. This also doubles tick outputs.",
                "每满 100 E 计一倍产出。200 E 时可在输出总成收取配方列出的双倍副产物，每刻的输出也会翻倍。");
        MachineEdits.setWorkingModel(scene, CONTROLLER, false);
        scene.idle(15);
        scene.markAsFinished();
    }

    private static void assemble(CTNHManaPonderSceneBuilder scene, SceneBuildingUtil util) {
        scene.configureBasePlate(0, 0, 31);
        scene.scaleSceneView(0.16f);
        scene.setSceneOffsetY(-12);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(10);
        for (int bottom = 1; bottom <= 29; bottom += 3) {
            scene.world().showSection(util.select().fromTo(1, bottom, 1, 29, Math.min(bottom + 2, 29), 29),
                    Direction.DOWN);
            scene.idle(4);
        }
        scene.idle(20);
    }

    private static Vec3 front(BlockPos pos) {
        return Vec3.atCenterOf(pos).add(0, 0, -0.5);
    }

    private static void flow(CTNHManaPonderSceneBuilder scene, BlockPos from, BlockPos to, int color, int ticks) {
        PonderParticleUtil.sparkManaFlow(scene.effects(), front(from), front(to), color, 2, ticks);
    }

    private static void focus(CTNHManaPonderSceneBuilder scene, SceneBuildingUtil util, BlockPos pos,
                              PonderPalette color, int ticks, String en, String cn) {
        scene.overlay().showOutline(color, pos, util.select().position(pos), ticks);
        scene.showText(ticks, en, cn).pointAt(front(pos)).colored(color).placeNearTarget().attachKeyFrame();
        scene.idle(ticks + 15);
    }
}
