package com.magicbee.ctnhmana.client.ponder.mana;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.common.data.GTMachines;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.client.ponder.CTNHManaPonderSceneBuilder;
import com.magicbee.ctnhmana.common.ritual.MachineRitualStoneHost;
import com.magicbee.ctnhmana.registry.CMMachines;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.machine.MachineEdits;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.ui.MachineUI;
import wayoftime.bloodmagic.common.item.BloodMagicItems;

public final class RitualArrayScenes {

    private static final BlockPos CONTROLLER = new BlockPos(22, 4, 22);
    private static final BlockPos HATCH = new BlockPos(33, 4, 22);
    private static final BlockPos INPUT = new BlockPos(15, 3, 22);
    private static final BlockPos POWER = new BlockPos(22, 3, 29);
    private static final BlockPos OUTPUT = new BlockPos(22, 3, 15);

    private RitualArrayScenes() {}

    public static void operation(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("ritual_array_operation", "Automating the Ritual of the Green Grove", "自动触发翠谷之仪",
                "Ritual Mechanical Array", "仪祭索引者");
        scene.configureBasePlate(0, 0, 45);
        scene.scaleSceneView(0.11f);
        scene.setSceneOffsetY(-3);
        scene.showBasePlate();
        scene.idle(10);
        for (int layer = 1; layer <= 4; layer++) {
            scene.world().showSection(util.select().layer(layer), Direction.DOWN);
            scene.idle(8);
        }
        scene.idle(15);
        var center = util.vector().topOf(CONTROLLER);
        scene.overlay().showOutline(PonderPalette.GREEN, CONTROLLER, util.select().position(CONTROLLER), 120);
        scene.showText(140,
                "The array runs Blood Magic rituals from recipes. Each completed recipe triggers one ritual.",
                "仪祭索引者按配方运行血魔法仪式。每完成一次配方，就触发一次对应的仪式。")
                .pointAt(center).attachKeyFrame();
        scene.idle(155);

        var hatch = util.vector().topOf(HATCH);
        scene.overlay().showOutline(PonderPalette.INPUT, HATCH, util.select().position(HATCH), 145);
        scene.showUI(MachineUI.of(CMMachines.BM_HATCH)).at(HATCH).scale(0.6f).pointing(Pointing.RIGHT)
                .outlineSlot(1, 10).slot(1).withItem(BloodMagicItems.MASTER_BLOOD_ORB.get().getDefaultInstance(), 25)
                .show(145);
        scene.showText(145, "Place a bound Blood Orb in the Blood Mana Hatch. Its owner becomes the ritual owner.",
                "在血染魔力凝聚仓的宝珠槽放入已绑定的血之宝珠。宝珠的主人就是仪式的主人。")
                .pointAt(hatch).attachKeyFrame();
        scene.idle(160);

        scene.showText(155,
                "Feed Life Essence to the hatch. The hatch can also draw LP from the owner's Soul Network to replenish Mana.",
                "向凝聚仓输入生命源质。仓内魔力未满时，凝聚仓也会从宝珠主人的灵魂网络抽取 LP，转成魔力。")
                .pointAt(hatch).attachKeyFrame();
        scene.overlay().showOutline(PonderPalette.RED, HATCH, util.select().position(HATCH), 130);
        scene.idle(170);
        scene.showText(165,
                "Before each recipe, the array fills its own LP reserve from hatch Mana first, then Life Essence. Rituals spend this reserve.",
                "配方开始前，索引者先将仓内魔力折算成 LP，再抽取生命源质，补充机器的 LP 缓存。仪式从这份缓存中扣费。")
                .pointAt(center).attachKeyFrame();
        PonderParticleUtil.sparkManaFlow(scene.effects(), hatch, center, 0xDF2038, 3, 100);
        scene.idle(180);

        int radius = MachineRitualStoneHost.RITUAL_RADIUS;
        scene.showText(150,
                "This outline shows a slice of the ritual area. It extends 21 blocks from the controller in all six directions.",
                "方框标出了仪式范围的水平截面。从主方块向上、下、东、南、西、北各延伸 21 格，形成 43×43×43 的区域。")
                .pointAt(center).attachKeyFrame();
        for (int extent = 1; extent <= radius; extent += 2) {
            scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, "range",
                    new AABB(CONTROLLER).inflate(extent, 0, extent),
                    extent == radius ? 105 : 8);
            scene.idle(4);
        }
        scene.idle(120);

        var crops = util.select().fromTo(17, 3, 3, 19, 3, 5);
        var field = util.vector().topOf(18, 3, 4);
        scene.world().setBlocks(util.select().fromTo(17, 2, 3, 19, 2, 5),
                Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7), false);
        scene.world().setBlocks(crops, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 1), false);
        scene.overlay().showOutline(PonderPalette.GREEN, "wheat", crops, 125);
        scene.showText(140,
                "Plant wheat inside the area. Leave a few carrots on the ground nearby to test the item collector.",
                "在范围内种一小片小麦，再把几根胡萝卜丢在旁边，稍后就能看到自动收集的效果。")
                .pointAt(field).attachKeyFrame();
        scene.idle(35);
        var drop = util.vector().topOf(21, 1, 4);
        var carrots = new ItemStack(Items.CARROT, 3);
        var dropped = scene.world().createItemEntity(drop.add(0, 1, 0), Vec3.ZERO, carrots.copy());
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.OUTPUT, "carrots", new AABB(new BlockPos(21, 2, 4)), 90);
        scene.idle(120);

        scene.overlay().showOutline(PonderPalette.RED, POWER, util.select().position(POWER), 65);
        scene.showText(155,
                "Supply power and insert one Bone Meal into the input bus. The array consumes it to run the Ritual of the Green Grove.",
                "接通电源，往输入总线放入 1 份骨粉。索引者会消耗这份骨粉，运行翠谷之仪。")
                .pointAt(util.vector().topOf(INPUT)).attachKeyFrame();
        scene.idle(25);
        scene.overlay().showOutline(PonderPalette.INPUT, INPUT, util.select().position(INPUT), 115);
        scene.showUI(MachineUI.of(GTMachines.ITEM_IMPORT_BUS[GTValues.LV])).at(INPUT).scale(0.65f)
                .outlineSlot(0).slot(0).withItem(new ItemStack(Items.BONE_MEAL), 15).show(115);
        scene.idle(145);

        MachineEdits.setWorkingModel(scene, CONTROLLER, true);
        PonderParticleUtil.sparkManaFlow(scene.effects(), hatch, center, 0xDF2038, 3, 30);
        scene.idle(40);
        MachineEdits.setWorkingModel(scene, CONTROLLER, false);
        scene.showText(130, "At the end of the cycle, the ritual gives crops in range a chance to grow.",
                "配方完成时，翠谷之仪会让范围内的作物有机会加速生长。")
                .pointAt(field).attachKeyFrame();
        PonderParticleUtil.sparkManaFlow(scene.effects(), center, field, 0x76DC40, 4, 50);
        scene.idle(25);
        for (int row = 3; row <= 5; row++) {
            scene.world().setBlocks(util.select().fromTo(17, 3, row, 19, 3, row),
                    Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, row + 1), false);
            scene.effects().indicateSuccess(new BlockPos(18, 3, row));
            scene.idle(8);
        }
        scene.idle(95);

        var output = util.vector().topOf(OUTPUT);
        scene.showText(160,
                "After the ritual, the output bus collects loose items in the same area. If a whole stack won't fit, it stays on the ground.",
                "仪式结束后，输出总线会收取同一范围内的掉落物。装不下整组时，这组物品会留在原地。")
                .pointAt(output).attachKeyFrame();
        scene.overlay().showBigLine(PonderPalette.OUTPUT, drop, output, 55);
        scene.overlay().showOutline(PonderPalette.OUTPUT, OUTPUT, util.select().position(OUTPUT), 145);
        scene.idle(25);
        scene.world().modifyEntity(dropped, Entity::discard);
        scene.showUI(MachineUI.of(GTMachines.ITEM_EXPORT_BUS[GTValues.LV])).at(OUTPUT).scale(0.65f)
                .outlineSlot(0).slot(0).withItem(carrots, 10).show(125);
        scene.idle(150);
        scene.markAsFinished();
    }
}
