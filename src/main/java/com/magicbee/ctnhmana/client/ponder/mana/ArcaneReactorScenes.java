package com.magicbee.ctnhmana.client.ponder.mana;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.block.property.GTBlockStateProperties;
import com.gregtechceu.gtceu.common.data.GTMachines;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.client.ponder.CTNHManaPonderSceneBuilder;
import com.magicbee.ctnhmana.client.ponder.machine.BroadcastChannelChange;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.CMMachines;
import com.magicbee.ctnhmana.registry.CMMaterials;
import com.magicbee.ctnhmana.registry.CMMultiblockMachines;
import com.magicbee.ctnhmana.registry.items.CMFuelItems;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.machine.MachineEdits;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.ui.MachineUI;
import vazkii.botania.common.item.BotaniaItems;

public final class ArcaneReactorScenes {

    private static final BlockPos CONTROLLER = new BlockPos(26, 4, 9);
    private static final BlockPos COOLANT = CONTROLLER.west(3);
    private static final BlockPos DYNAMO = CONTROLLER.east(3);
    private static final BlockPos OUTPUT = CONTROLLER.east(5);
    private static final BlockPos HEAT_HATCH = CONTROLLER.west(5);
    private static final BlockPos STABILITY_HATCH = CONTROLLER.west();
    private static final BlockPos BUS = CONTROLLER.east();
    private static final BlockPos EXTENDED_BUS = CONTROLLER.east(4);
    private static final BlockPos CORE = new BlockPos(26, 52, 26);
    private static final int CENTER = 12;
    private static final MachineUI REACTOR_UI = MachineUI.of(CMMultiblockMachines.AHCC)
            .forceMultiblockActivated().scale(0.48f);

    private ArcaneReactorScenes() {}

    private static Vec3 front(BlockPos pos) {
        return Vec3.atCenterOf(pos).add(0, 0, -0.5);
    }

    private static void panel(CTNHManaPonderSceneBuilder scene, SceneBuildingUtil util) {
        scene.configureBasePlate(20, 3, 13);
        scene.scaleSceneView(0.41f);
        scene.setSceneOffsetY(-3);
        scene.world().showSection(util.select().fromTo(20, 0, 6, 32, 1, 11), Direction.UP);
        scene.idle(8);
        scene.world().showSection(util.select().fromTo(20, 2, 9, 32, 6, 10), Direction.DOWN);
        scene.idle(18);
    }

    private static void focus(CTNHManaPonderSceneBuilder scene, SceneBuildingUtil util, BlockPos pos,
                              PonderPalette color, int ticks, String en, String cn) {
        scene.overlay().showOutline(color, pos, util.select().position(pos), ticks);
        scene.showText(ticks, en, cn).pointAt(front(pos)).colored(color).placeNearTarget().attachKeyFrame();
        scene.idle(ticks + 12);
    }

    public static void startup(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("ahcc_startup", "Starting the AHCC", "启动高能魔能压缩反应核心",
                "Infusion cells and runes", "注术单元与符文布局");
        panel(scene, util);
        focus(scene, util, CONTROLLER, PonderPalette.WHITE, 120,
                "Find the controller in the recess at the base of the AHCC. Its 5×5 grid holds one item per slot.",
                "在反应堆底部的凹槽里找到主方块。打开界面，5×5 的格子每格只能放一件物品。");
        focus(scene, util, DYNAMO, PonderPalette.OUTPUT, 105,
                "Fit a dynamo hatch in the field restriction casing to draw power from the reactor.",
                "在虚境力场约束机械方块处安装动力仓，接出反应堆产生的电能。");
        focus(scene, util, OUTPUT, PonderPalette.GREEN, 105,
                "Add an output bus with space for depleted cells and the remains of broken runes.",
                "再装上输出总线，留出空间接收耗尽的注术单元和符文崩解产物。");

        scene.showUI(REACTOR_UI).at(CONTROLLER).pointing(Pointing.RIGHT)
                .slot(11).withItem(new ItemStack(BotaniaItems.runeWater), 10).outlineSlot(11, 10)
                .slot(CENTER).withItem(CMFuelItems.ADVANCED_SPARK_STICK.asStack(), 140)
                .outlineSlot(CENTER, 140).show(266);
        focus(scene, util, CONTROLLER, PonderPalette.INPUT, 115,
                "Place a Rune of Water first. Runes modify the reaction, but they cannot start it on their own.",
                "先放一枚水之符文。符文可以调节反应，单放符文不会启动机器。");
        MachineEdits.setWorkingModel(scene, CONTROLLER, true, 24);
        focus(scene, util, CONTROLLER, PonderPalette.GREEN, 140,
                "With the structure formed and work enabled, inserting any infusion cell starts the cycle.",
                "结构成型并允许工作后，放入任意注术单元就会启动循环。这里在正中放入进阶注术单元。");

        scene.showUI(REACTOR_UI).at(CONTROLLER).pointing(Pointing.RIGHT)
                .slot(11).withItem(new ItemStack(BotaniaItems.runeWater))
                .slot(CENTER).withItem(CMFuelItems.ADVANCED_SPARK_STICK.asStack())
                .outlineSlot(11).outlineSlot(CENTER).show(145);
        focus(scene, util, CONTROLLER, PonderPalette.INPUT, 145,
                "Water affects cells sharing an edge. This cell now adds 7 heat instead of 8 and uses 0 stability instead of 2.",
                "水之符文只影响上下左右四格。紧挨着它的进阶单元每次产热从 8 降到 7，稳定度占用从 2 降到 0。");
        scene.showUI(REACTOR_UI).at(CONTROLLER).pointing(Pointing.RIGHT)
                .slot(11).withItem(new ItemStack(BotaniaItems.runeFire))
                .slot(CENTER).withItem(CMFuelItems.ADVANCED_SPARK_STICK.asStack())
                .outlineSlot(11).show(140);
        focus(scene, util, CONTROLLER, PonderPalette.RED, 140,
                "Try a Rune of Fire there instead. The same cell now adds 9 heat per check. The rune uses 1 stability.",
                "换成火之符文试试。同一个进阶单元每次产热升到 9，符文本身还要占用 1 点稳定度。");
        scene.markAsFinished();
    }

    public static void cycle(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("ahcc_cycle", "The AHCC cycle", "高能魔能压缩反应核心的工作循环",
                "From heat to EU", "产热、发电与维度稳定");
        scene.configureBasePlate(0, 0, 53);
        scene.scaleSceneView(0.067f);
        scene.setSceneOffsetY(-22);
        scene.showBasePlate();
        scene.idle(10);
        for (int bottom = 1; bottom <= 69; bottom += 10) {
            scene.world().showSection(util.select().fromTo(1, bottom, 1, 51, Math.min(bottom + 9, 69), 51),
                    Direction.DOWN);
            scene.idle(8);
        }
        scene.idle(12);
        scene.showText(120, "A normal cycle has two phases. First the AHCC builds up heat for 20 seconds.",
                "通常一轮循环分为两段。先进入产热模式，持续 20 秒。")
                .pointAt(Vec3.atCenterOf(CORE)).placeNearTarget().attachKeyFrame();
        MachineEdits.setWorkingModel(scene, CONTROLLER, true);
        var core = util.select().fromTo(25, 51, 25, 27, 53, 27);
        scene.world().modifyBlocks(core, state -> state.is(CMBlocks.MANA_COMPRESSED_CORE.get()) ?
                state.setValue(GTBlockStateProperties.ACTIVE, true) : state, false);
        for (int radius = 2; radius < 14; radius++) {
            scene.overlay().chaseBoundingBoxOutline(PonderPalette.RED, "heat", new AABB(CORE).inflate(radius), 15);
            scene.idle(10);
        }
        scene.idle(10);
        scene.showText(135,
                "Every 10 ticks the cells spend durability to add heat. One spark-tier cell adds 5 heat per check.",
                "每 10 tick（半秒）结算一次。火花级注术单元每次消耗 5 点耐久，积累 5 点热量。")
                .pointAt(front(CONTROLLER)).placeNearTarget().attachKeyFrame();
        for (int pulse = 0; pulse < 12; pulse++) {
            PonderParticleUtil.sparkManaFlow(scene.effects(), front(CONTROLLER), Vec3.atCenterOf(CORE),
                    0xff7722, 3, 4);
            scene.idle(10);
        }
        scene.idle(25);
        scene.overlay().showOutline(PonderPalette.RED, "core", core, 150);
        scene.showText(150,
                "More heat yields more EU. At half the heat limit the multiplier jumps. Exceeding the limit also strains stability.",
                "热量越多，发电量越高。达到热量上限的一半时，发电倍率跃升。超过上限会让稳定度迅速下降。")
                .pointAt(Vec3.atCenterOf(CORE)).placeNearTarget().attachKeyFrame();
        scene.rotateCameraY(90);
        scene.idle(80);
        scene.rotateCameraY(-90);
        scene.idle(80);

        PonderParticleUtil.sparkManaFlow(scene.effects(), Vec3.atCenterOf(CORE), front(DYNAMO), 0xffdb45, 4, 82);
        focus(scene, util, DYNAMO, PonderPalette.OUTPUT, 145,
                "At the end of heating, the AHCC converts the accumulated heat to EU in one batch. Stored EU flows out through the dynamo.",
                "产热结束时，累积热量一次性结算为 EU，先存入主机，再通过动力仓向外输出。");
        scene.world().modifyBlocks(core, state -> state.is(CMBlocks.MANA_COMPRESSED_CORE.get()) ?
                state.setValue(GTBlockStateProperties.ACTIVE, false) : state, false);
        scene.showText(145, "Stability returns to full. During the 10-second cooldown the cells stop producing heat.",
                "稳定度回满，进入 10 秒的维度稳定模式。这段时间内，注术单元暂停产热。")
                .pointAt(Vec3.atCenterOf(CORE)).colored(PonderPalette.INPUT).placeNearTarget().attachKeyFrame();
        for (int radius = 14; radius >= 3; radius--) {
            scene.overlay().chaseBoundingBoxOutline(PonderPalette.INPUT, "cool", new AABB(CORE).inflate(radius), 15);
            scene.idle(10);
        }
        scene.idle(35);
        scene.showUI(REACTOR_UI).at(CONTROLLER).pointing(Pointing.RIGHT)
                .slot(CENTER).withItem(CMFuelItems.SPARK_STICK.asStack())
                .slot(7).withItem(new ItemStack(BotaniaItems.runeAir), 18).outlineSlot(7, 18).show(145);
        focus(scene, util, CONTROLLER, PonderPalette.GREEN, 145,
                "Each Rune of Air cuts cooldown by one second, down to one second. If a cell remains, heating starts again.",
                "每枚风之符文缩短 1 秒冷却，最短冷却为 1 秒。冷却结束后，只要还有注术单元，就会再次产热。");
        scene.markAsFinished();
    }

    public static void stability(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("ahcc_stability", "Keeping the AHCC stable", "维持反应堆稳定",
                "Forced cooling and runaway reactions", "强冷与失控");
        panel(scene, util);
        scene.showUI(REACTOR_UI).at(CONTROLLER).pointing(Pointing.RIGHT)
                .slot(CENTER).withItem(CMFuelItems.MIXED_WILL_STICK.asStack(), 10)
                .outlineSlot(CENTER, 10).show(130);
        focus(scene, util, CONTROLLER, PonderPalette.GREEN, 130,
                "Start with 150 stability and a heat limit of 1,600. Each aggregated will cell occupies 5 stability.",
                "初始稳定度为 150，基础热量上限为 1600。每枚聚合意志注术单元会占用 5 点稳定度。");
        MachineEdits.setWorkingModel(scene, CONTROLLER, true);
        scene.effects().emitParticles(front(CONTROLLER),
                scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.FLAME, new Vec3(0, 0.06, 0)), 1, 90);
        focus(scene, util, CONTROLLER, PonderPalette.RED, 145,
                "Above half heat, pressure rises by 0.5 each check. Above the limit it rises even faster and eats into stability.",
                "热量超过上限的一半后，每次结算都会额外积累 0.5 点压力。超过上限后压力骤增，持续挤占稳定度。");
        scene.showUI(MachineUI.of(GTMachines.FLUID_IMPORT_HATCH[GTValues.EV])).at(COOLANT)
                .pointing(Pointing.RIGHT).scale(0.54f)
                .tank(0).withFluid(CMMaterials.MANA_STABLE_COOLDOWN.getFluid(10000), 12)
                .outlineTank(0, 12).show(155);
        focus(scene, util, COOLANT, PonderPalette.INPUT, 155,
                "Supply 10,000 mB of mana stabilizer through a fluid input hatch. During heating, each 10-tick check can consume another dose.",
                "从流体输入仓送入 10000 mB 魔力稳定剂触发强冷。产热期间每 10 tick 都可能消耗一份，留意供液速度。");
        PonderParticleUtil.sparkManaFlow(scene.effects(), front(COOLANT), front(CONTROLLER), 0x44caff, 2, 110);
        focus(scene, util, CONTROLLER, PonderPalette.INPUT, 150,
                "One dose leaves seven tenths of the heat and frees up to 10 occupied stability for that check. Accumulated pressure stays.",
                "一次强冷保留七成热量，本次结算最多释放 10 点被占用的稳定度。已经累积的压力仍然存在。");
        var winter = scene.showUI(REACTOR_UI).at(CONTROLLER).pointing(Pointing.RIGHT);
        for (int slot = 0; slot < 5; slot++) {
            winter.slot(slot).withItem(new ItemStack(BotaniaItems.runeWinter), 10 + slot * 12);
        }
        winter.show(155);
        focus(scene, util, CONTROLLER, PonderPalette.INPUT, 155,
                "Each Rune of Winter adds 2 to the relief and preserves more heat. Five runes raise the relief cap to 20.",
                "每枚冬之符文让强冷多释放 2 点稳定度，并保留更多热量。最多计入 5 枚，此时一次最多释放 20 点。");
        focus(scene, util, OUTPUT, PonderPalette.OUTPUT, 140,
                "Finish heating below half stability and runes may break. The lower the reading, the higher the risk.",
                "产热结束时，若稳定度不足一半，符文就有可能损坏并被弹出。稳定度越低，风险越大。");
        scene.effects().indicateRedstone(CONTROLLER);
        focus(scene, util, CONTROLLER, PonderPalette.RED, 150,
                "Keep the structure intact while running. If stability stays below zero for 20 ticks, the reactor shuts down and explodes.",
                "运行中切勿拆开结构。稳定度一旦连续 20 tick（1 秒）低于 0，反应堆就会停机并爆炸。");
        scene.showText(155,
                "The blast radius is 36 blocks, or 54 when Sin dominates. The dominant element can also spread fire, lava, earth or ice.",
                "爆炸半径为 36 格，罪孽元素主导时扩大到 54 格。根据主导元素，周围还可能出现烈火、岩浆、泥土或冰。")
                .pointAt(front(CONTROLLER)).colored(PonderPalette.RED).placeNearTarget().attachKeyFrame();
        scene.idle(20);
        scene.effects().emitParticles(front(CONTROLLER),
                scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.EXPLOSION, Vec3.ZERO), 3, 5);
        scene.world().hideSection(util.select().fromTo(20, 2, 9, 32, 6, 10), Direction.UP);
        scene.idle(145);
        scene.markAsFinished();
    }

    public static void channels(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("ahcc_channels", "Monitoring the AHCC", "监控高能魔能压缩反应核心",
                "Redstone channels and central control buses", "红石双频道与中央存储控制总线");
        panel(scene, util);
        scene.overlay().showOutline(PonderPalette.INPUT, "stability", util.select().position(STABILITY_HATCH), 125);
        focus(scene, util, HEAT_HATCH, PonderPalette.OUTPUT, 125,
                "Install two redstone broadcast hatches. Choose a channel in each hatch. Both readings update every 10 ticks during heating.",
                "装上两个红石信号广播仓，在各自的界面里选择频道。产热时，两个频道每 10 tick 刷新一次。");
        var broadcast = MachineUI.of(CMMachines.BROADCAST_HATCH).scale(0.55f);
        scene.showUI(broadcast).at(HEAT_HATCH).pointing(Pointing.RIGHT).show(160);
        scene.effects().indicateRedstone(HEAT_HATCH);
        focus(scene, util, HEAT_HATCH, PonderPalette.OUTPUT, 160,
                "Channel 0 reports heat. Zero heat gives 0. Positive heat gives 2, reaching half the limit gives 5, and reaching the limit gives 15.",
                "频道 0 监测热量。零热量时输出 0，开始积热后输出 2，达到上限的一半升至 5，达到或超过上限升至 15。");
        MachineEdits.add(scene, STABILITY_HATCH, new BroadcastChannelChange(1));
        scene.idle(5);
        scene.showUI(broadcast).at(STABILITY_HATCH).pointing(Pointing.RIGHT).show(160);
        scene.effects().indicateRedstone(STABILITY_HATCH);
        focus(scene, util, STABILITY_HATCH, PonderPalette.INPUT, 160,
                "Channel 1 rises as stability falls. At 150 stability it reads 0, at 75 it reads 1, and at 15 or less it jumps to 15.",
                "频道 1 监测稳定度，越不稳定，信号越强。以默认上限 150 为例，满值输出 0，剩 75 时输出 1，降至 15 或更低就输出 15。");
        scene.showUI(MachineUI.of(CMMachines.CENTRALCONTROL_BUS).showFullUI()).at(BUS)
                .pointing(Pointing.RIGHT).scale(0.48f)
                .outlineCircuitButton(10).expandCircuitTab(35).setCircuit(CENTER, 60)
                .slot(0).withItem(CMFuelItems.SPARK_STICK.asStack(), 90).show(165);
        focus(scene, util, BUS, PonderPalette.GREEN, 165,
                "Set the central control bus circuit to 12 and supply a cell. Every 5 ticks the bus tries to insert it into controller slot 12.",
                "把中央存储控制总线的编程电路设为 12，再送入注术单元。总线每 5 tick 尝试将它放进主机的 12 号槽。");
        scene.showUI(REACTOR_UI).at(CONTROLLER).pointing(Pointing.RIGHT)
                .outlineSlot(0).outlineSlot(CENTER, 35).outlineSlot(24, 70)
                .slot(CENTER).withItem(CMFuelItems.SPARK_STICK.asStack(), 35).show(140);
        focus(scene, util, CONTROLLER, PonderPalette.GREEN, 140,
                "Count across each row from the top left, starting at 0. Slot 12 is the center and slot 24 is the bottom right.",
                "主机槽位从左上角的 0 开始，逐行从左向右计数。12 号在正中央，24 号在右下角。");
        scene.effects().indicateRedstone(BUS);
        scene.overlay().showOutline(PonderPalette.OUTPUT, "ejection", util.select().position(OUTPUT), 155);
        PonderParticleUtil.sparkManaFlow(scene.effects(), front(CONTROLLER), front(OUTPUT), 0xffbe36, 1, 48);
        focus(scene, util, BUS, PonderPalette.RED, 155,
                "Pulse the front of the bus to eject the selected item to the output bus. The rising edge triggers once, then the bus can refill the slot.",
                "给总线正面一个红石脉冲。检测到上升沿时，目标槽物品会被弹到输出总线，随后即可补入新物品。");
        focus(scene, util, EXTENDED_BUS, PonderPalette.GREEN, 155,
                "The extended bus can target several slots. A single pulse ejects every configured nonempty slot. Keep enough output space free.",
                "拓展中央存储控制总线可指定多个槽位。一次脉冲会弹出所有已配置且非空的目标槽物品，记得给输出总线留足空间。");
        scene.markAsFinished();
    }
}
