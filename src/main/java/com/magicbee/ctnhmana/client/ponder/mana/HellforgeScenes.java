package com.magicbee.ctnhmana.client.ponder.mana;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.common.data.GTMachines;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.client.ponder.CTNHManaPonderSceneBuilder;
import com.magicbee.ctnhmana.client.ponder.machine.SoulInfusionChange;
import com.magicbee.ctnhmana.registry.CMMachines;
import com.magicbee.ctnhmana.registry.CMMultiblockMachines;
import dev.shadowsoffire.hostilenetworks.Hostile;
import dev.shadowsoffire.hostilenetworks.data.DataModelRegistry;
import dev.shadowsoffire.hostilenetworks.item.DataModelItem;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.machine.MachineEdits;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.ui.MachineUI;
import wayoftime.bloodmagic.api.compat.EnumDemonWillType;
import wayoftime.bloodmagic.common.item.BloodMagicItems;
import wayoftime.bloodmagic.common.item.soul.ItemSoulGem;

public final class HellforgeScenes {

    private static final int WILL_COLOR = 0x76E4FF;

    private HellforgeScenes() {}

    public static void will(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("hellforge_will", "Three ways to supply Demon Will", "为锻炉补充恶魔意志的三种方法",
                "Industrial Hellforge", "工业狱火锻炉");
        scene.init9x9(util);
        scene.scaleSceneView(0.37f);
        scene.setSceneOffsetY(-4);
        scene.idle(10);

        var forge = util.grid().at(4, 1, 1);
        var hatch = forge.west();
        var inlet = util.vector().blockSurface(hatch, Direction.NORTH);
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(12);
        scene.world().showSection(util.select().layersFrom(2), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showOutline(PonderPalette.INPUT, "hatch", util.select().position(hatch), 100);
        scene.showText(100, "The Hellforge draws the required Demon Will from this Blood Mana Hatch.",
                "工业狱火锻炉从血染魔力凝聚仓中抽取配方所需的恶魔意志。")
                .pointAt(inlet).attachKeyFrame();
        scene.idle(110);

        var target = util.grid().at(1, 1, 0);
        var chest = util.vector().centerOf(target).add(0, 0.6, 0);
        var mob = scene.world().createEntity(world -> {
            var husk = new Husk(EntityType.HUSK, world);
            husk.moveTo(target, 150, 0);
            husk.setNoAi(true);
            husk.setNoGravity(true);
            return husk;
        });
        scene.idle(15);
        scene.showText(125, "Kill a mob in the same chunk as the formed Hellforge's controller. Any weapon works.",
                "在已成型的锻炉控制器所在区块内击杀生物。这里用感知之剑，其他武器也可以。")
                .pointAt(chest).attachKeyFrame();
        scene.idle(45);
        scene.overlay().showControls(chest, Pointing.RIGHT, 35).leftClick()
                .withItem(BloodMagicItems.SENTIENT_SWORD.get().getDefaultInstance());
        scene.idle(20);
        scene.world().modifyEntity(mob, entity -> ((Husk) entity).hurtTime = 10);
        scene.idle(8);
        scene.world().modifyEntity(mob, Entity::discard);
        PonderParticleUtil.sparkManaFlow(scene.effects(), chest, inlet, WILL_COLOR, 2, 32);
        scene.idle(62);
        scene.overlay().showOutline(PonderPalette.GREEN, "will", util.select().position(hatch), 110);
        scene.showText(110, "Every 20 points of maximum health yield 1 Raw Will. Player deaths don't count.",
                "生物每有 20 点最大生命值，凝聚仓就能获得 1 点普通意志。玩家死亡不计入。")
                .pointAt(inlet);
        scene.idle(120);

        var gem = BloodMagicItems.COMMON_GEM.get().getDefaultInstance();
        if (gem.getItem() instanceof ItemSoulGem soulGem) {
            soulGem.setWill(EnumDemonWillType.DEFAULT, gem, 64);
        }
        var dropped = scene.world().createItemEntity(chest, Vec3.ZERO, gem.copy());
        scene.showText(90, "A dropped Tartaric Gem stays on the ground. Pick it up and open the hatch.",
                "丢在地上的魂石不会被锻炉吸收。捡起魂石，打开血染魔力凝聚仓。")
                .pointAt(util.vector().centerOf(target)).attachKeyFrame();
        scene.idle(70);
        scene.world().modifyEntity(dropped, Entity::discard);
        scene.idle(30);
        scene.showUI(MachineUI.of(CMMachines.BM_HATCH)).at(hatch).scale(0.6f).pointing(Pointing.RIGHT)
                .slot(2).withItem(gem, 15).outlineSlot(2, 10).show(130);
        scene.showText(130, "Place a charged gem below the Blood Orb. The hatch draws its Will by type every second.",
                "将存有意志的魂石放进血宝珠下方的槽位。凝聚仓每秒抽取一次意志，按种类分别储存。")
                .pointAt(inlet);
        scene.idle(145);

        var aboveForge = util.vector().topOf(forge.above(10));
        scene.overlay().showControls(aboveForge, Pointing.DOWN, 100)
                .withItem(CMMultiblockMachines.ETERNAL_WELL_OF_SUFFER.asStack());
        scene.showText(125,
                "For automatic supply, enable Soul Infusion in an Eternal Well of Suffering above the forge.",
                "要自动补充普通意志，可以在锻炉上方搭建永恒苦难之井，开启注魂模式。")
                .pointAt(aboveForge).attachKeyFrame();
        scene.idle(25);
        PonderParticleUtil.sparkManaFlow(scene.effects(), aboveForge, inlet, WILL_COLOR, 2, 70);
        scene.idle(110);
        scene.markAsFinished();
    }

    public static void link(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("hellforge_link", "Linking the well to the Hellforge", "让苦难之井为锻炉注魂",
                "Eternal Well of Suffering", "永恒苦难之井");
        scene.configureBasePlate(0, 0, 11);
        scene.scaleSceneView(0.22f);
        scene.setSceneOffsetY(-10);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(10);

        var forge = util.grid().at(5, 1, 2);
        var hatch = forge.west();
        var well = forge.above(11);
        var lava = util.grid().at(5, 10, 5);
        var lowerFace = util.vector().blockSurface(forge, Direction.NORTH);
        var upperFace = util.vector().blockSurface(well, Direction.NORTH);
        var inlet = util.vector().blockSurface(hatch, Direction.NORTH);
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showOutline(PonderPalette.GREEN, "forge", util.select().position(forge), 100);
        scene.overlay().showOutline(PonderPalette.INPUT, "hatch", util.select().position(hatch), 100);
        scene.showText(100, "Start with the Hellforge. Fit a Blood Mana Hatch beside its controller.",
                "从工业狱火锻炉的底座开始，在控制器旁装上血染魔力凝聚仓。")
                .pointAt(inlet).attachKeyFrame();
        scene.idle(40);
        for (int layer = 2; layer <= 9; layer++) {
            scene.world().showSection(util.select().layer(layer), Direction.DOWN);
            scene.idle(6);
        }
        scene.idle(22);
        var pool = util.select().position(lava);
        var poolTop = util.vector().topOf(lava);
        scene.world().showSection(util.select().layer(10).substract(pool), Direction.DOWN);
        scene.idle(20);
        scene.showText(100, "Fill the center of this ring with lava. This one source serves both machines.",
                "在这圈外壳中央倒入岩浆。锻炉和井共用这一格岩浆源。")
                .pointAt(poolTop).attachKeyFrame();
        scene.overlay().showControls(poolTop, Pointing.DOWN, 35).rightClick()
                .withItem(new ItemStack(Items.LAVA_BUCKET));
        scene.idle(20);
        scene.world().showSection(pool, Direction.DOWN);
        scene.overlay().showOutline(PonderPalette.RED, "lava", pool, 80);
        scene.idle(90);
        scene.world().showSection(util.select().layer(11), Direction.DOWN);
        scene.idle(12);
        scene.world().showSection(util.select().layer(12), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showOutline(PonderPalette.GREEN, "lower", util.select().position(forge), 130);
        scene.overlay().showOutline(PonderPalette.GREEN, "upper", util.select().position(well), 130);
        scene.overlay().showLine(PonderPalette.GREEN, lowerFace, upperFace, 130);
        scene.showText(130, "Place the well controller 11 blocks above the forge controller at the same X and Z.",
                "井的控制器要在锻炉控制器正上方 11 格。两者的 X 和 Z 坐标都要相同。")
                .pointAt(upperFace).attachKeyFrame();
        scene.idle(140);

        for (int layer = 13; layer <= 24; layer++) {
            scene.world().showSection(util.select().layer(layer), Direction.DOWN);
            scene.idle(5);
        }
        scene.idle(20);
        var front = util.select().fromTo(1, 9, 1, 9, 24, 4);
        scene.world().hideSection(front, Direction.NORTH);
        scene.idle(25);
        scene.overlay().showOutline(PonderPalette.RED, "shared", pool, 105);
        scene.showText(105, "In cross section, the bottom of the well overlaps the top three layers of the forge.",
                "从剖面看，井的底部与锻炉顶部重叠三层，共用的岩浆就在中间一层。")
                .pointAt(poolTop).attachKeyFrame();
        scene.idle(115);
        scene.world().showSection(front, Direction.SOUTH);
        scene.idle(25);

        var input = well.west(2);
        var modelStack = Hostile.Items.DATA_MODEL.get().getDefaultInstance();
        var model = DataModelRegistry.INSTANCE.getForEntity(EntityType.WITHER);
        if (model != null) {
            DataModelItem.setStoredModel(modelStack, model);
            DataModelItem.setData(modelStack, 300);
        }
        scene.overlay().showOutline(PonderPalette.INPUT, "model", util.select().position(input), 130);
        scene.showUI(MachineUI.of(GTMachines.DUAL_IMPORT_HATCH[GTValues.UV])).at(input).scale(0.55f)
                .pointing(Pointing.RIGHT).outlineSlot(0, 10).slot(0).withItem(modelStack, 15).show(125);
        scene.showText(130,
                "Power the well. To produce Life Essence, insert a supported model with at least 6 data points.",
                "给井供电，在输入总成中放入井支持的数据模型。模型至少要有 6 点数据才能产出生命源质。")
                .pointAt(util.vector().blockSurface(input, Direction.NORTH)).attachKeyFrame();
        scene.idle(145);
        scene.showUI(MachineUI.of(CMMultiblockMachines.ETERNAL_WELL_OF_SUFFER).forceMultiblockActivated())
                .at(well).scale(0.6f).pointing(Pointing.RIGHT).outlineButton(0, 15).show(130);
        MachineEdits.add(scene, well, new SoulInfusionChange(), 55);
        scene.showText(130, "Once the forge has formed, enable Soul Infusion at the bottom of the well's screen.",
                "确认下方的锻炉已成型，再点击井的控制器界面底部的注魂模式按钮。")
                .pointAt(upperFace).attachKeyFrame();
        scene.idle(145);
        scene.overlay().showOutline(PonderPalette.OUTPUT, "infused", util.select().position(hatch), 140);
        scene.showText(140,
                "The well stops outputting fluid. Each batch sends 1 Raw Will per full 666,666 mB of Life Essence to the hatch.",
                "注魂时，井停止输出流体。每轮配方完成后，原本产出的生命源质每满 666,666 mB，就向凝聚仓注入 1 点普通意志。")
                .pointAt(upperFace).attachKeyFrame();
        PonderParticleUtil.sparkManaFlow(scene.effects(), upperFace, inlet, WILL_COLOR, 2, 100);
        scene.idle(150);
        scene.markAsFinished();
    }
}
