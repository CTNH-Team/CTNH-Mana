package com.magicbee.ctnhmana.client.ponder.mana;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.common.data.GTMachines;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.client.ponder.CTNHManaPonderSceneBuilder;
import com.magicbee.ctnhmana.registry.CMItems;
import com.magicbee.ctnhmana.registry.CMMachines;
import com.magicbee.ctnhmana.registry.CMMultiblockMachines;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.ui.MachineUI;
import vazkii.botania.common.item.BotaniaItems;

public final class RunicLoomScene {

    private RunicLoomScene() {}

    private static void explain(CTNHManaPonderSceneBuilder scene, BlockPos pos, int ticks, String en, String cn) {
        scene.showText(ticks, en, cn).pointAt(Vec3.atCenterOf(pos)).attachKeyFrame();
        scene.idle(ticks + 6);
    }

    public static void engrave(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("runic_loom", "Engraving runes with elemental energy", "万象符文锻刻者与元素配比");
        scene.init9x9(util);
        scene.idle(10);
        var energy = new BlockPos(2, 1, 7);
        var input = energy.east();
        var controller = input.east();
        var catalyst = controller.east();
        var output = catalyst.east();
        var power = new BlockPos(1, 1, 6);
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(15);
        scene.world().setBlock(power, GTMachines.ENERGY_INPUT_HATCH[GTValues.LV].defaultBlockState(), true);
        scene.world().setBlock(input, GTMachines.ITEM_IMPORT_BUS[GTValues.LV].defaultBlockState(), true);
        scene.world().setBlock(output, GTMachines.ITEM_EXPORT_BUS[GTValues.LV].defaultBlockState(), true);
        explain(scene, power, 85, "Replace Pure Machine Casings with an energy hatch and item buses.",
                "在底座的纯净机械方块处安装能源仓、物品输入总线和输出总线。");
        scene.world().setBlock(energy, CMMachines.ELEMENT_ENERGY_HATCH.defaultBlockState(), true);
        scene.world().setBlock(catalyst, CMMachines.SPIRIT_CATALYST_HATCH.defaultBlockState(), true);
        explain(scene, catalyst, 90, "Add at least one elemental energy hatch and one catalyst hatch.",
                "再装上元素能量中介仓和精魄催化仓。两种仓室至少各一个，也可以装多个。");
        for (int y = 2; y <= 7; y++) {
            scene.world().showSection(util.select().layer(y), Direction.DOWN);
            scene.idle(7);
        }
        scene.overlay().showControls(Vec3.atCenterOf(energy), Pointing.DOWN, 40)
                .whileSneaking().rightClick().withItem(new ItemStack(BotaniaItems.twigWand));
        explain(scene, energy, 110, "Sneak-use the wand on a flower box or relay, then on the hatch.",
                "用森林法杖依次潜行右击花格箱或中继节点、中介仓。每个仓能同时储存五种元素，各一亿点。");
        scene.overlay().showControls(Vec3.atCenterOf(input), Pointing.DOWN, 40).withItem(CMItems.EMPTY_RUNE.asStack(4));
        explain(scene, input, 75, "Supply one Blank Rune per draw. Let's try four draws.",
                "每抽取一次消耗一个空无符文。先在输入总线放入四个。");

        scene.showUI(MachineUI.of(CMMachines.SPIRIT_CATALYST_HATCH)).at(catalyst).scale(0.6f)
                .slot(0).withItem(CMItems.WEAK_MANA_SPIRIT.asStack(4), 10)
                .slot(1).withItem(CMItems.SPIRIT_FIRE.asStack(), 35).outlineSlot(1, 35).show(108);
        explain(scene, catalyst, 110, "Four tier I essences give four tier I draws. Add a fire spirit to bias the mix.",
                "在催化仓放四枚一级精魄，抽取四次一级符文。再放一枚火之灵魄，准备提高火元素占比。");

        scene.showUI(MachineUI.of(CMMultiblockMachines.RUNIC_LOOM).forceMultiblockActivated())
                .at(controller).scale(0.5f).outlineButton(3, 15).show(210);
        explain(scene, controller, 105, "Set the fire spirit limit to one. Fire rises from 25 to 40 percent.",
                "灵魄用量默认是零。把火之灵魄上限调到一，四种等量元素中，火占比从四分之一升至五分之二。");
        explain(scene, controller, 100,
                "Pale segments show virtual energy. Hover over ? for all predictions above one percent.",
                "浅色段是灵魄提供的虚拟能量。上方显示最可能的四种符文，悬停问号可看概率超过百分之一的全部预测。");
        explain(scene, output, 95,
                "Higher tiers draw first. Each batch takes five seconds per tier of its highest draw.",
                "高阶精魄优先抽取。整批耗时取实际抽到的最高等级乘五秒，这批一级符文五秒后输出。");
        explain(scene, power, 85, "Voltage doubles the parallel limit per tier from four at ULV. Duration stays fixed.",
                "机器无法超频。ULV 最多四并行，之后每升一级并行上限翻倍，最高 2048。");
        scene.markAsFinished();
    }
}
