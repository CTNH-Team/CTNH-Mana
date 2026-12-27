package com.magicbee.ctnhmana.client.ponder.mana;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import com.github.L_Ender.cataclysm.init.ModItems;
import com.magicbee.ctnhmana.client.ponder.CTNHManaPonderSceneBuilder;
import com.magicbee.ctnhmana.common.blockentity.ElementRelayBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.FlowerBoxBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.RuneStandBlockEntity;
import com.magicbee.ctnhmana.common.flowerbox.FlowerElements;
import com.magicbee.ctnhmana.common.item.rune.RuneElementType;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.CMItems;
import vazkii.botania.common.block.BotaniaFlowerBlocks;
import vazkii.botania.common.item.BotaniaItems;

import static com.magicbee.ctnhmana.common.item.rune.RuneElementType.*;

public final class ElementRitualScenes {

    private ElementRitualScenes() {}

    private static Vec3 top(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos.above());
    }

    private static void show(CTNHManaPonderSceneBuilder scene, SceneBuildingUtil util, BlockPos pos) {
        scene.world().showSection(util.select().position(pos), Direction.DOWN);
    }

    private static void explain(CTNHManaPonderSceneBuilder scene, Vec3 point, int ticks, String en, String cn) {
        scene.showText(ticks, en, cn).pointAt(point).attachKeyFrame();
        scene.idle(ticks + 6);
    }

    // 只给思索世界的渲染器发送展示数据，不让临时花朵实际消耗燃料或经历枯萎。
    private static void plant(CTNHManaPonderSceneBuilder scene, BlockPos pos, ItemStack flower,
                              RuneElementType type, int amount) {
        scene.world().modifyBlockEntity(pos, FlowerBoxBlockEntity.class, box -> {
            var tag = new CompoundTag();
            tag.put("Flower", flower.save(new CompoundTag()));
            tag.putString("Element", type.getSerializedName());
            tag.putInt("Stored", amount);
            box.readPacketNBT(tag);
        });
    }

    private static void store(CTNHManaPonderSceneBuilder scene, BlockPos pos, RuneElementType type, int amount) {
        scene.world().modifyBlockEntity(pos, ElementRelayBlockEntity.class, node -> {
            var tag = new CompoundTag();
            tag.putString("Element", type.getSerializedName());
            tag.putInt("Stored", amount);
            tag.putBoolean("Locked", true);
            node.readPacketNBT(tag);
        });
    }

    private static void bind(CTNHManaPonderSceneBuilder scene, BlockPos source, BlockPos target) {
        for (var pos : new BlockPos[] { source, target }) {
            scene.overlay().showControls(top(pos), Pointing.DOWN, 25)
                    .withItem(new ItemStack(BotaniaItems.twigWand)).whileSneaking().rightClick();
            scene.idle(26);
        }
        scene.overlay().showLine(PonderPalette.GREEN, top(source), top(target), 40);
        PonderParticleUtil.sparkManaFlow(scene.effects(), top(source), top(target), FlowerElements.color(FIRE), 1, 35);
    }

    public static void flowerBox(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("element_flower_box", "Turning flower Mana into elements", "花格箱：让产魔花生成元素");
        scene.init5x5(util);
        var box = new BlockPos(2, 1, 2);
        var relay = new BlockPos(4, 1, 2);
        var flower = new ItemStack(BotaniaFlowerBlocks.thermalily);
        scene.idle(12);
        show(scene, util, box);
        scene.idle(15);
        scene.overlay().showControls(top(box), Pointing.DOWN, 40).rightClick().withItem(flower);
        scene.idle(12);
        plant(scene, box, flower, FIRE, 0);
        explain(scene, top(box), 70,
                "Right-click a flower box with a generating flower. This Thermalily can produce fire or earth.",
                "手持产魔花右键插入花格箱。炽玫瑰可供选择的元素有火和地。");

        scene.overlay().showControls(top(box), Pointing.DOWN, 27).rightClick();
        plant(scene, box, flower, EARTH, 0);
        explain(scene, top(box), 72,
                "While storage is empty, right-click with an empty hand to cycle elements. The rim shows your choice.",
                "储量为零时，空手右键切换元素。观察箱沿，金黄色代表地元素。");
        scene.overlay().showControls(top(box), Pointing.DOWN, 25).rightClick();
        plant(scene, box, flower, FIRE, 0);
        scene.idle(28);
        var lava = box.west();
        scene.overlay().showControls(top(lava), Pointing.DOWN, 30).rightClick()
                .withItem(new ItemStack(Items.LAVA_BUCKET));
        scene.world().setBlock(lava, Blocks.LAVA.defaultBlockState(), false);
        show(scene, util, lava);
        explain(scene, top(lava), 68,
                "Switch back to fire. The flower still needs its usual fuel, so place lava beside it.",
                "切回火元素。花朵仍按原来的条件工作，在炽玫瑰旁放一格岩浆。");
        scene.world().setBlock(lava, Blocks.AIR.defaultBlockState(), false);
        PonderParticleUtil.sparkManaFlow(scene.effects(), top(lava), top(box), FlowerElements.color(FIRE), 1, 30);
        plant(scene, box, flower, FIRE, 500);
        explain(scene, top(box), 80,
                "Each Mana the flower generates becomes one unit of the selected element. External Mana cannot be used.",
                "花朵自己产生的每 1 点魔力转化为 1 点选定元素。花格箱不接受外部魔力。");
        show(scene, util, relay);
        scene.idle(12);
        scene.showText(90,
                "A box holds one million units of one element. Bind it to a relay within 8 blocks to transfer energy.",
                "花格箱只能储存一种元素，上限 100 万。绑定 8 格内的中继节点即可送出库存。").pointAt(top(relay)).attachKeyFrame();
        bind(scene, box, relay);
        plant(scene, box, flower, FIRE, 0);
        store(scene, relay, FIRE, 500);
        scene.idle(44);
        scene.overlay().showControls(top(box), Pointing.DOWN, 32).whileSneaking().rightClick();
        plant(scene, box, ItemStack.EMPTY, FIRE, 0);
        scene.world().createItemEntity(top(box), Vec3.ZERO, flower.copy());
        explain(scene, top(box), 75,
                "Sneak-right-click without a wand to retrieve the flower. Its age and cooldown are preserved.",
                "收起法杖，潜行右键即可取花。花朵的枯萎计时和冷却都会保留。");
        scene.markAsFinished();
    }

    public static void relay(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("element_relay", "Linking elemental energy relays", "中继节点：跨高度绑定与串联");
        scene.init7x7(util);
        var box = new BlockPos(1, 1, 2);
        var first = new BlockPos(3, 2, 3);
        var second = new BlockPos(5, 1, 4);
        var flower = new ItemStack(BotaniaFlowerBlocks.endoflame);
        scene.idle(12);
        show(scene, util, box);
        plant(scene, box, flower, FIRE, 6000);
        show(scene, util, first.below());
        scene.idle(12);
        show(scene, util, first);
        scene.idle(14);
        scene.overlay().showControls(top(first), Pointing.DOWN, 35).rightClick();
        store(scene, first, FIRE, 0);
        explain(scene, top(first), 85,
                "Empty-hand right-click an empty relay to lock its element. In automatic mode the first delivery sets it.",
                "空仓时空手右键可锁定元素。循环回自动模式后，首次输入决定储存类型。");
        scene.showText(106, "In bind mode, sneak-right-click the flower box first, then the receiving relay.",
                "森林法杖切到绑定模式，先潜行右键花格箱，再潜行右键接收节点。").pointAt(top(box)).attachKeyFrame();
        bind(scene, box, first);
        plant(scene, box, flower, FIRE, 0);
        store(scene, first, FIRE, 6000);
        scene.idle(60);
        scene.overlay().showLine(PonderPalette.INPUT, top(box), top(first), 80);
        explain(scene, top(first), 80,
                "A flower box reaches 8 blocks. A relay reaches 15. Both distances include height.",
                "花格箱到中继最远 8 格，中继之间最远 15 格。按直线距离计算，高度差也算在内。");
        show(scene, util, second);
        scene.idle(12);
        scene.showText(100,
                "Select the high relay first, then the lower one. Transfers run every five ticks in that direction.",
                "先选高处的节点，再选低处的节点。元素每 5 刻沿选定方向传输一次。").pointAt(top(second)).attachKeyFrame();
        bind(scene, first, second);
        store(scene, first, FIRE, 0);
        store(scene, second, FIRE, 6000);
        scene.idle(54);
        scene.overlay().showLine(PonderPalette.GREEN, top(box), top(first), 82);
        scene.overlay().showLine(PonderPalette.GREEN, top(first), top(second), 82);
        explain(scene, top(second), 82,
                "Many sources can feed one relay. Each relay has one output and holds 100 million units of one element.",
                "一个节点能接收多路输入，只能指定一个输出。单种元素容量为 1 亿。");
        scene.overlay().showOutline(PonderPalette.RED, "no_loop", util.select().position(first), 78);
        explain(scene, top(first), 78,
                "Loops are rejected. A full or incompatible receiver leaves the excess at the source.",
                "不能接成回路。接收端已满或元素不符时，剩余能量会留在发送端。");
        explain(scene, top(second), 80,
                "Repeat the same pair to unlink it. Use four receiving relays at the corners of a ritual altar.",
                "按原顺序重复绑定即可断开。将四个接收节点放在仪式台四角，就能为仪式供能。");
        scene.markAsFinished();
    }

    public static void altar(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("element_ritual_altar", "Performing an elemental rune ritual", "元素共鸣仪式台：制作焚我莲");
        scene.init9x9(util);
        var base = new BlockPos(4, 1, 4);
        var focus = top(base.above()).add(0, 0.1, 0);
        scene.idle(14);
        show(scene, util, base);
        show(scene, util, base.above());
        explain(scene, focus, 65, "Leave a block of air above the altar. The crown is placed automatically.",
                "放置主仪式台前，在上方留一格空气。顶部会随底座一起放下。");

        // 四个角分别供给焚我莲正式配方的四种元素，测试配方使用另一种核心。
        BlockPos[] corners = { base.offset(-1, 0, -1), base.offset(1, 0, -1),
                base.offset(1, 0, 1), base.offset(-1, 0, 1) };
        RuneElementType[] types = { FIRE, SIN, EARTH, WIND };
        for (var corner : corners) {
            show(scene, util, corner);
            scene.idle(7);
        }
        scene.overlay().showOutline(PonderPalette.GREEN, "altar_footprint",
                util.select().fromTo(3, 1, 3, 5, 1, 5), 74);
        explain(scene, top(base), 74,
                "Place a relay on each diagonal beside the base. Each can still receive energy from flower boxes.",
                "在底座同层的四个对角放置中继。成型后，每个节点仍能接收花格箱输送的元素。");
        for (int i = 0; i < corners.length; i++) {
            store(scene, corners[i], types[i], 300 * (4 - i));
            scene.idle(8);
        }
        explain(scene, top(corners[0]), 98,
                "For an Anatta Lotus, stock 1,200 fire, 900 sin, 600 earth and 300 wind before starting.",
                "先备齐焚我莲所需的四种元素：火 1,200、罪孽 900、地 600、风 300。缺少任意一种都无法启动。");

        var core = CMItems.ORICHALCOS_SPIRIT.asStack();
        scene.overlay().showControls(focus, Pointing.DOWN, 38).rightClick().withItem(core);
        scene.idle(15);
        var floating = scene.world().createItemEntity(focus, Vec3.ZERO, core.copy());
        scene.world().modifyEntity(floating, entity -> {
            entity.setNoGravity(true);
            entity.setDeltaMovement(Vec3.ZERO);
        });
        explain(scene, focus, 72,
                "Open the altar and put one Spirit of Orichalcos in the left slot. It accepts one core at a time.",
                "打开仪式台，在左槽放入 1 个奥利哈精魄。主材料槽一次只能放 1 件。");

        BlockPos[] stands = { new BlockPos(1, 1, 4), new BlockPos(7, 1, 4), new BlockPos(4, 1, 1),
                new BlockPos(4, 1, 7), new BlockPos(2, 1, 2), new BlockPos(6, 1, 2), new BlockPos(6, 1, 6) };
        ItemStack[] materials = { new ItemStack(ModItems.FLAME_EYE.get(), 2),
                new ItemStack(BotaniaFlowerBlocks.endoflame, 2),
                new ItemStack(BotaniaFlowerBlocks.endoflame, 5), new ItemStack(BotaniaFlowerBlocks.thermalily, 4),
                CMItems.MUSPELHEIM_RUNE.asStack(4), new ItemStack(BotaniaItems.runeFire, 8),
                new ItemStack(Items.WHEAT_SEEDS) };
        for (var stand : stands) {
            show(scene, util, stand);
            scene.idle(4);
        }
        explain(scene, top(stands[0]), 86,
                "Place rune stands within four blocks of the base on each axis. EMI shows the ingredients, not fixed positions.",
                "符文支架可放在底座周围 9×9×9 内。按 EMI 备料即可，位置和高度都可以调整。");
        for (int i = 0; i < stands.length; i++) {
            var stack = materials[i];
            scene.overlay().showControls(top(stands[i]), Pointing.DOWN, 16).rightClick().withItem(stack);
            scene.world().modifyBlockEntity(stands[i], RuneStandBlockEntity.class, stand -> stand.insert(stack));
            scene.idle(17);
        }
        explain(scene, top(stands[5]), 82,
                "Eight fire runes fit on one stand. You can split stacks between stands. Only the required amount is taken.",
                "8 枚火符文可以放在同一个支架，也可以分开放。仪式只提取需要的数量，种子可任选一种。");
        for (var stand : stands) scene.overlay().showLine(PonderPalette.GREEN, top(stand), focus, 78);
        explain(scene, focus, 78, "Aim the wand at the altar. Green lines mean enough items. Orange means a shortfall.",
                "手持森林法杖瞄准仪式台。绿线表示材料足量，橙线表示数量不足。");
        scene.overlay().showOutline(PonderPalette.RED, "danger", util.select().fromTo(3, 1, 3, 5, 2, 5), 83);
        explain(scene, focus, 83,
                "Once absorption begins, removing the altar or any of the four relays detonates the core!",
                "从吸收开始直到仪式完成，拆掉台体或任一角的中继都会引爆核心！");
        scene.overlay().showControls(focus, Pointing.DOWN, 35).withItem(new ItemStack(BotaniaItems.twigWand))
                .rightClick();
        scene.showText(78, "Right-click without sneaking to begin. The altar draws in the offerings first.",
                "用森林法杖普通右键启动。仪式台先用 2 秒吸收支架上的材料。").pointAt(focus).attachKeyFrame();
        for (var stand : stands) {
            scene.world().modifyBlockEntity(stand, RuneStandBlockEntity.class, RuneStandBlockEntity::take);
            PonderParticleUtil.sparkManaFlow(scene.effects(), top(stand), focus, 0xE1ABEE, 0.6F, 32);
        }
        scene.idle(40);
        for (int i = 0; i < corners.length; i++) {
            PonderParticleUtil.sparkManaFlow(scene.effects(), top(corners[i]), focus, FlowerElements.color(types[i]), 1,
                    175);
        }
        scene.idle(40);
        scene.showText(92,
                "Element costs are paid as the progress bar advances. The four relays suspend outgoing transfers.",
                "读条期间按进度消耗元素。四角中继暂停向外转送，仍可继续接收元素。").pointAt(top(corners[1])).attachKeyFrame();
        scene.idle(95);
        scene.overlay().showOutline(PonderPalette.OUTPUT, "ritual_output", util.select().position(base.above()), 65);
        scene.showText(60, "Watch the GT progress bar or Jade. This recipe takes ten seconds after absorption.",
                "在 GT 界面或 Jade 中查看进度。吸收结束后，焚我莲还需运行 10 秒。").pointAt(focus);
        scene.idle(65);
        scene.world().modifyEntity(floating, Entity::discard);
        var result = scene.world().createItemEntity(focus, Vec3.ZERO, CMBlocks.ANATTA_LOTUS.asStack());
        scene.world().modifyEntity(result, entity -> entity.setNoGravity(true));
        scene.idle(12);
        scene.overlay().showControls(focus, Pointing.DOWN, 38).rightClick();
        scene.idle(20);
        scene.world().modifyEntity(result, Entity::discard);
        scene.overlay().showControls(focus, Pointing.DOWN, 36).withItem(CMBlocks.ANATTA_LOTUS.asStack());
        explain(scene, focus, 90,
                "Right-click empty-handed to collect the lotus. Matching outputs stack. Use the wand again for the next ritual.",
                "空手右键取出焚我莲，也可从右槽自动提取。同类成品可以叠加，每次仪式都要重新用法杖启动。");
        scene.markAsFinished();
    }
}
