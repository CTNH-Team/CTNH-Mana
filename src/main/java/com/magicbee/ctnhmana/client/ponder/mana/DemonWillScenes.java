package com.magicbee.ctnhmana.client.ponder.mana;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.common.data.GTMachines;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

import com.magicbee.ctnhmana.client.ponder.CTNHManaPonderSceneBuilder;
import com.magicbee.ctnhmana.registry.CMItems;
import com.magicbee.ctnhmana.registry.multiblock.BloodMagic;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.machine.MachineEdits;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.ui.MachineUI;
import wayoftime.bloodmagic.common.block.BloodMagicBlocks;
import wayoftime.bloodmagic.common.fluid.BloodMagicFluids;
import wayoftime.bloodmagic.common.item.BloodMagicItems;

public final class DemonWillScenes {

    private static final BlockPos CONTROLLER = new BlockPos(17, 3, 16);
    private static final BlockPos INPUT = CONTROLLER.west();
    private static final BlockPos OUTPUT = CONTROLLER.east();
    private static final BlockPos HIGH = CONTROLLER.offset(10, 40, -9);
    private static final BlockPos LOW = CONTROLLER.offset(-10, 40, 11);
    private static final MachineUI CONTROLLER_UI = MachineUI.of(BloodMagic.DEMON_WILL_GENERATOR)
            .forceMultiblockActivated().scale(0.46f);
    private static final MachineUI INPUT_UI = MachineUI.of(GTMachines.DUAL_IMPORT_HATCH[GTValues.EV]);

    private DemonWillScenes() {}

    public static void placement(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("demon_will_placement", "Finding the two Will chunks", "定位两个意志区块",
                "Demon Will Generator", "觉恋贴贴发电机");
        scene.configureBasePlate(0, 0, 35);
        scene.scaleSceneView(0.096f);
        scene.setSceneOffsetY(-18);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(12);
        scene.world().showSection(util.select().layersFrom(1), Direction.DOWN);
        scene.idle(25);
        scene.showText(130, "The generator samples Will in the chunks containing these two Hellforged Blocks.",
                "发电机读取两块恶魔合金各自所在区块的意志浓度。")
                .pointAt(Vec3.atCenterOf(HIGH)).attachKeyFrame();
        for (var anchor : new BlockPos[] { HIGH, LOW }) {
            scene.overlay().showOutline(PonderPalette.OUTPUT, anchor, util.select().position(anchor), 110);
            scene.effects().indicateSuccess(anchor);
            scene.idle(20);
        }
        scene.idle(100);

        var anchors = util.select().position(HIGH).add(util.select().position(LOW));
        scene.world().hideSection(util.select().layersFrom(8).substract(anchors), Direction.UP);
        scene.idle(25);
        scene.showUI(CONTROLLER_UI).at(CONTROLLER).outlineButton(0, 20).show(140);
        scene.showText(140, "Once formed, use the controller's highlight button to mark both anchors for 20 seconds.",
                "结构成型后，点击控制器里的「显示锚定的恶魔合金」，两个锚点会高亮 20 秒。")
                .pointAt(Vec3.atCenterOf(CONTROLLER)).attachKeyFrame();
        scene.idle(155);

        scene.showText(125, "Press F3 + G to show chunk borders. Trace each anchor straight down to the ground.",
                "按 F3 + G 显示区块边界。从每块合金竖直向下看，就能找到对应区块。")
                .pointAt(Vec3.atCenterOf(LOW)).attachKeyFrame();
        grid(scene, 425);
        for (var anchor : new BlockPos[] { HIGH, LOW }) {
            scene.overlay().showBigLine(PonderPalette.OUTPUT, Vec3.atCenterOf(anchor), ground(anchor), 415);
        }
        scene.idle(135);
        chunk(scene, util, CONTROLLER, PonderPalette.RED, 120);
        scene.showText(120, "Here the controller occupies a third chunk. Supplying Will there misses both anchors.",
                "这里控制器在第三个区块。只往红框里补充意志，两处锚点都采不到。")
                .colored(PonderPalette.RED).pointAt(ground(CONTROLLER)).attachKeyFrame();
        scene.idle(130);
        chunk(scene, util, HIGH, PonderPalette.GREEN, 145);
        chunk(scene, util, LOW, PonderPalette.INPUT, 145);
        scene.showText(145, "Build over two Will supplies of different strengths, or feed just one marked chunk.",
                "选址时让两个锚点分别落在浓度不同的区块，也可以只向其中一个区块补充意志。")
                .pointAt(ground(HIGH)).attachKeyFrame();
        PonderParticleUtil.sparkManaFlow(scene.effects(), ground(HIGH), Vec3.atCenterOf(HIGH), 0x66FFB5, 3, 90);
        scene.idle(160);
        scene.world().showSection(util.select().layersFrom(8).substract(anchors), Direction.DOWN);
        scene.idle(25);
        scene.markAsFinished();
    }

    public static void generation(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("demon_will_generation", "Generating power from a Will difference", "用意志浓度差发电",
                "Demon Will Generator", "觉恋贴贴发电机");
        scene.configureBasePlate(0, 0, 35);
        scene.scaleSceneView(0.135f);
        scene.setSceneOffsetY(-9);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.world().showSection(util.select().fromTo(14, 1, 14, 20, 5, 20), Direction.DOWN);
        scene.idle(25);
        scene.showUI(INPUT_UI.showFullUI().scale(0.5f)).at(INPUT)
                .outlineCircuitButton(10).expandCircuitTab(35).setCircuit(0, 60).show(140);
        scene.showText(140, "Set the input's Programmed Circuit to 0 and connect the Energy Output Hatch.",
                "在输入总成里把编程电路设为 0，再接好动力仓。")
                .pointAt(Vec3.atCenterOf(INPUT)).attachKeyFrame();
        scene.idle(155);

        grid(scene, 760);
        chunk(scene, util, HIGH, PonderPalette.OUTPUT, 760);
        chunk(scene, util, LOW, PonderPalette.INPUT, 760);
        scene.showText(130, "These bars show the same type of Will in two chunks. At 60 and 10, the difference is 50.",
                "两根色柱表示两个区块中同一种意志的浓度。高侧 60，低侧 10，差值为 50。")
                .pointAt(top(HIGH, 30)).attachKeyFrame();
        bar(scene, util, LOW, 1, 5, Blocks.LIGHT_BLUE_STAINED_GLASS);
        scene.idle(15);
        bar(scene, util, HIGH, 1, 30, Blocks.ORANGE_STAINED_GLASS);
        scene.idle(125);
        scene.showText(155, "Without a core, add the differences for all Will types. Skip types below 5 on both sides.",
                "不装核心时，各类意志的浓度差取绝对值后相加。两侧浓度都低于 5 的类型不计。")
                .pointAt(top(LOW, 5)).attachKeyFrame();
        scene.idle(165);
        scene.showText(145, "The sum must exceed 5 before runes can help. A larger gap yields more power.",
                "总差值必须大于 5，符文加成才会生效并产生电力。差值越大，发电量越高。")
                .pointAt(Vec3.atCenterOf(OUTPUT)).attachKeyFrame();
        MachineEdits.setWorkingModel(scene, CONTROLLER, true);
        scene.effects().indicateSuccess(OUTPUT);
        scene.idle(155);

        scene.showText(155,
                "The high side loses 16 percent of the gap. Half reaches the low side. Here, 8 leave and 4 arrive.",
                "每轮高侧扣掉差值的百分之十六，低侧只收到其中一半。这里高侧减少 8，低侧增加 4。")
                .pointAt(top(HIGH, 26)).attachKeyFrame();
        scene.world().hideSection(util.select().fromTo(26, 27, 6, 28, 30, 8), Direction.DOWN);
        PonderParticleUtil.sparkManaFlow(scene.effects(), top(HIGH, 26), top(LOW, 7), 0xFFA640, 4, 75);
        scene.idle(30);
        bar(scene, util, LOW, 6, 7, Blocks.LIGHT_BLUE_STAINED_GLASS);
        scene.idle(135);
        scene.showText(135, "Now 52 and 14 are only 38 apart. Replenish the high side to sustain output.",
                "两侧变成 52 和 14，差值缩到 38。持续给高侧补充意志，才能维持发电量。")
                .pointAt(top(HIGH, 26)).attachKeyFrame();
        scene.idle(60);
        bar(scene, util, HIGH, 27, 30, Blocks.ORANGE_STAINED_GLASS);
        scene.idle(85);
        scene.showText(140, "In normal mode, a balanced mix of Will types in each chunk improves efficiency.",
                "普通模式还会考虑两侧的意志多样性。每个区块内各类意志的占比越均衡，效率越高。")
                .pointAt(Vec3.atCenterOf(CONTROLLER)).attachKeyFrame();
        int[] colors = { 0xFF705C, 0x52DE9F, 0xAC84FA, 0xFFA640 };
        for (var anchor : new BlockPos[] { HIGH, LOW }) {
            for (int type = 0; type < colors.length; type++) {
                var start = ground(anchor).add(type % 2 * 4 - 2, 0, type / 2 * 4 - 2);
                PonderParticleUtil.sparkManaFlow(scene.effects(), start, start.add(0, 10, 0), colors[type], 2, 100);
            }
        }
        scene.idle(150);
        scene.markAsFinished();
    }

    public static void upgrades(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("demon_will_upgrades", "Blood Orbs, Will Cores and runes", "宝珠、意志核心与符文强化",
                "Demon Will Generator", "觉恋贴贴发电机");
        scene.configureBasePlate(6, 6, 23);
        scene.scaleSceneView(0.235f);
        scene.setSceneOffsetY(-3);
        scene.world().showSection(util.select().fromTo(6, 0, 6, 28, 0, 28), Direction.UP);
        scene.world().showSection(util.select().fromTo(15, 1, 15, 19, 5, 19), Direction.DOWN);
        scene.idle(25);
        scene.showUI(CONTROLLER_UI).at(CONTROLLER).outlineSlot(0)
                .slot(0).withItem(BloodMagicItems.MASTER_BLOOD_ORB.get().getDefaultInstance(), 25).show(155);
        scene.showText(155,
                "Insert a bound Blood Orb in the controller. Orb Runes divert power to its owner's Soul Network as LP.",
                "在控制器中放入已绑定的血之宝珠，再装宝珠符文，就能把部分发电量转为主人的灵魂网络 LP。")
                .pointAt(Vec3.atCenterOf(CONTROLLER)).attachKeyFrame();
        scene.idle(170);
        scene.showUI(CONTROLLER_UI).at(CONTROLLER).outlineSlot(0)
                .slot(0).withItem(CMItems.VENGEFUL_CORE.asStack(), 20).show(160);
        scene.showText(160,
                "Replace the orb with a Vengeful Core to use only Vengeful Will. Its effective difference doubles.",
                "把同一格里的宝珠换成复仇核心，就只计算复仇意志，且有效差值翻倍。")
                .pointAt(Vec3.atCenterOf(CONTROLLER)).attachKeyFrame();
        scene.idle(175);
        scene.showText(135,
                "Specialization fixes diversity at 0.8. Every second of operation has a 1 in 20 chance to consume the core.",
                "专精时多样性系数固定为 0.8。运行中每秒有二十分之一的概率消耗核心。")
                .pointAt(Vec3.atCenterOf(CONTROLLER)).attachKeyFrame();
        scene.idle(145);

        scene.showUI(INPUT_UI.scale(0.65f)).at(INPUT).outlineTank(0)
                .tank(0).withFluid(new FluidStack(BloodMagicFluids.DOUBT_FLUID.get(), 1000), 15).show(140);
        scene.showText(140, "Keep supplying Doubt to double output. The base cost is 1,000 mB per second.",
                "持续向输入总成供给困惑液，基础强化倍率为 2 倍，每秒消耗 1,000 mB。")
                .pointAt(Vec3.atCenterOf(INPUT)).attachKeyFrame();
        scene.idle(155);

        var rings = scene.world().showIndependentSection(util.select().fromTo(8, 35, 8, 26, 37, 26)
                .substract(util.select().fromTo(15, 35, 15, 19, 37, 19)), Direction.DOWN);
        scene.world().moveSection(rings, new Vec3(0, -32, 0), 35);
        scene.idle(45);
        scene.showText(130, "These two upper rings hold 72 runes. Replace blank runes here. Tier II runes count twice.",
                "这里把上方两圈符文移到近处展示。共 72 个位置可替换空白符文，二阶符文按两级计算。")
                .pointAt(Vec3.atCenterOf(new BlockPos(17, 3, 8))).attachKeyFrame();
        scene.idle(140);
        rune(scene, util, 15, BloodMagicBlocks.SACRIFICE_RUNE.get());
        scene.showText(145,
                "One Sacrifice or Self-Sacrifice level raises the boost to 2.1× and the cost to 1,200 mB per second.",
                "装一级牺牲或自我牺牲符文，强化倍率升到 2.1 倍，困惑液消耗也升到每秒 1,200 mB。")
                .pointAt(Vec3.atCenterOf(new BlockPos(15, 3, 8))).attachKeyFrame();
        scene.idle(155);
        rune(scene, util, 16, BloodMagicBlocks.CAPACITY_RUNE.get());
        scene.showText(150,
                "Each Capacity level adds 1 to the gap. Each Augmented Capacity level then adds five percent of that sum.",
                "每级增容符文先给差值加 1。超容符文再按加完后的数值，每级增加百分之五。")
                .pointAt(Vec3.atCenterOf(new BlockPos(16, 3, 8))).attachKeyFrame();
        scene.idle(40);
        rune(scene, util, 17, BloodMagicBlocks.AUGMENTED_CAPACITY_RUNE.get());
        scene.idle(120);
        rune(scene, util, 18, BloodMagicBlocks.ORB_RUNE.get());
        scene.showText(135,
                "With a linked orb, each Orb Rune level converts 0.1 percent of gross output to LP, up to 1 percent.",
                "链接宝珠后，每级宝珠符文将毛发电量的千分之一转为 LP，最多转化百分之一。")
                .pointAt(Vec3.atCenterOf(new BlockPos(18, 3, 8))).attachKeyFrame();
        scene.idle(145);
        rune(scene, util, 19, BloodMagicBlocks.DISPLACEMENT_RUNE.get());
        scene.showText(140,
                "Displacement converts Raw Will in each chunk into all four types, up to 2 of each per level per cycle.",
                "转位符文把两侧的空白意志分成四种属性意志。每轮、每侧、每级最多各转出 2 点。")
                .pointAt(Vec3.atCenterOf(new BlockPos(19, 3, 8))).attachKeyFrame();
        scene.idle(150);
        rune(scene, util, 14, 9, BloodMagicBlocks.SPEED_RUNE_2.get());
        scene.showText(145, "Speed Runes extend the cycle by 10 percent per level. This tier II rune adds 20 percent.",
                "速度符文每级延长一成发电时间。装上这枚二阶速度符文，每轮发电时间就会延长两成。")
                .pointAt(Vec3.atCenterOf(new BlockPos(14, 3, 9))).attachKeyFrame();
        scene.idle(155);
        rune(scene, util, 13, 9, BloodMagicBlocks.CHARGING_RUNE.get());
        scene.showText(110, "Charging Runes appear in the controller's tally but currently have no effect.",
                "控制器会统计充能符文的等级，但它目前没有实际效果。")
                .pointAt(Vec3.atCenterOf(new BlockPos(13, 3, 9))).attachKeyFrame();
        scene.idle(120);
        scene.markAsFinished();
    }

    private static Vec3 ground(BlockPos anchor) {
        return new Vec3(anchor.getX() + 0.5, 1.05, anchor.getZ() + 0.5);
    }

    private static Vec3 top(BlockPos anchor, int height) {
        return ground(anchor).add(0, height, 0);
    }

    private static void grid(CTNHManaPonderSceneBuilder scene, int ticks) {
        for (int edge = 16; edge < 35; edge += 16) {
            scene.overlay().showBigLine(PonderPalette.WHITE, new Vec3(edge, 1.05, 0), new Vec3(edge, 1.05, 35), ticks);
            scene.overlay().showBigLine(PonderPalette.WHITE, new Vec3(0, 1.05, edge), new Vec3(35, 1.05, edge), ticks);
        }
    }

    private static void chunk(CTNHManaPonderSceneBuilder scene, SceneBuildingUtil util, BlockPos anchor,
                              PonderPalette color, int ticks) {
        int minX = anchor.getX() & ~15;
        int minZ = anchor.getZ() & ~15;
        scene.overlay().showOutline(color, anchor, util.select().fromTo(minX, 0, minZ, minX + 15, 0, minZ + 15), ticks);
    }

    private static void bar(CTNHManaPonderSceneBuilder scene, SceneBuildingUtil util, BlockPos anchor,
                            int from, int to, Block glass) {
        int centerX = anchor.getX();
        int centerZ = anchor.getZ();
        var layers = util.select().fromTo(centerX - 1, from, centerZ - 1, centerX + 1, to, centerZ + 1);
        scene.world().setBlocks(layers, glass.defaultBlockState(), false);
        scene.world().showSection(layers, Direction.UP);
    }

    private static void rune(CTNHManaPonderSceneBuilder scene, SceneBuildingUtil util, int runeX, Block rune) {
        rune(scene, util, runeX, 8, rune);
    }

    private static void rune(CTNHManaPonderSceneBuilder scene, SceneBuildingUtil util, int runeX, int runeZ,
                             Block rune) {
        var pos = util.grid().at(runeX, 35, runeZ);
        scene.world().setBlock(pos, rune.defaultBlockState(), false);
        scene.overlay().showOutline(PonderPalette.OUTPUT, pos, util.select().position(pos.below(32)), 105);
    }
}
