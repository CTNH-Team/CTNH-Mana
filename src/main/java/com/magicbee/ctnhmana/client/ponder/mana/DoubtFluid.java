package com.magicbee.ctnhmana.client.ponder.mana;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import com.magicbee.ctnhmana.client.ponder.CTNHManaPonderSceneBuilder;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import tech.vixhentx.mcmod.ctnhlib.client.ponder.AE2CablePonderHelper;
import wayoftime.bloodmagic.common.fluid.BloodMagicFluids;
import wayoftime.bloodmagic.common.item.BloodMagicItems;

import java.util.ArrayList;

public final class DoubtFluid {

    private DoubtFluid() {}

    public static void obtain(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        scene.title("doubt_fluid", "Turning Life Essence into Doubt", "让生命源质化为疑惑液",
                "Bucket of Doubt", "疑惑液桶");
        scene.init5x5(util);
        scene.idle(10);

        var pool = util.grid().at(2, 1, 2);
        var surface = util.vector().blockSurface(pool, Direction.UP);
        var fluid = util.select().position(pool);
        scene.world().showSection(util.select().layer(1).substract(fluid), Direction.DOWN);
        scene.idle(20);
        scene.showText(70, "Pour a bucket of Life Essence into the pool.", "往池中倒入一桶生命源质。")
                .pointAt(surface).attachKeyFrame();
        scene.overlay().showControls(surface, Pointing.RIGHT, 35).rightClick()
                .withItem(BloodMagicItems.LIFE_ESSENCE_BUCKET.get().getDefaultInstance());
        scene.idle(15);
        scene.world().showSection(fluid, Direction.DOWN);
        scene.idle(65);

        var mob = scene.world().createEntity(world -> {
            var husk = new Husk(EntityType.HUSK, world);
            husk.moveTo(pool, 150, 0);
            husk.setNoAi(true);
            husk.setNoGravity(true);
            return husk;
        });
        scene.idle(15);
        scene.showText(100, "Kill a mob while its feet are in the Life Essence. Players don't count.",
                "让生物站在生命源质里，再将它击杀。玩家死亡不会触发转化。")
                .pointAt(surface.add(0, 0.6, 0)).attachKeyFrame();
        scene.idle(50);
        scene.overlay().showControls(surface.add(0, 0.5, 0), Pointing.RIGHT, 35).leftClick()
                .withItem(Items.IRON_SWORD.getDefaultInstance());
        scene.idle(20);
        scene.world().modifyEntity(mob, entity -> ((Husk) entity).hurtTime = 10);
        scene.idle(8);
        scene.world().modifyEntity(mob, Entity::discard);
        convert(scene, pool, surface);
        scene.idle(32);

        scene.showText(90, "Only the block of Life Essence at the mob's feet turns into Doubt.",
                "只有生物脚下那一格生命源质会变成疑惑液。")
                .pointAt(surface).attachKeyFrame();
        scene.idle(100);
        scene.showText(65, "Scoop up the Doubt with an empty bucket.", "用空桶盛起疑惑液。")
                .pointAt(surface).attachKeyFrame();
        scene.overlay().showControls(surface, Pointing.RIGHT, 30).rightClick()
                .withItem(Items.BUCKET.getDefaultInstance());
        scene.idle(40);
        scene.world().setBlock(pool, Blocks.AIR.defaultBlockState(), false);
        scene.overlay().showControls(surface, Pointing.RIGHT, 40)
                .withItem(BloodMagicItems.DOUBT_BUCKET.get().getDefaultInstance());
        scene.idle(75);
        scene.markAsFinished();
    }

    public static void automate(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new CTNHManaPonderSceneBuilder(builder);
        var cables = new AE2CablePonderHelper(scene, util);
        scene.title("doubt_fluid_automation", "Automating Doubt with ME Planes", "用 ME 面板自动生产疑惑液",
                "Bucket of Doubt", "疑惑液桶");
        scene.init9x9(util);
        scene.idle(10);

        var pool = util.grid().at(5, 2, 2);
        var outlet = pool.below();
        var tank = outlet.north().west();
        var flytrap = util.grid().at(1, 2, 4);
        var manaPool = flytrap.below().north();
        var drill = pool.above().east();
        var feed = pool.west(2).above();

        cables.showSectionAndConnect(tank, outlet.east(), Direction.DOWN);
        scene.idle(20);
        scene.overlay().showOutline(PonderPalette.OUTPUT, "outlet", util.select().position(outlet), 90);
        scene.showText(100, "Face an ME Annihilation Plane up into the pool. Power it on a separate subnet.",
                "在池底装一块朝上的 ME 破坏面板，接入单独供电的回收子网。")
                .pointAt(util.vector().topOf(outlet)).attachKeyFrame();
        scene.idle(110);

        scene.overlay().showOutline(PonderPalette.GREEN, "filter", util.select().position(outlet.north()), 110);
        scene.showText(125,
                "Filter the subnet's only Storage Bus to accept Doubt alone. Otherwise it can drain the Life Essence too.",
                "回收子网只接这一个存储总线，过滤设为只接收疑惑液，否则生命源质也会被抽走。")
                .pointAt(util.vector().topOf(outlet.north())).attachKeyFrame();
        scene.overlay().showControls(util.vector().topOf(tank), Pointing.DOWN, 60)
                .withItem(BloodMagicItems.DOUBT_BUCKET.get().getDefaultInstance());
        scene.idle(135);

        cables.showSectionAndConnect(feed.below(), feed.north(), Direction.DOWN);
        cables.showSectionAndConnect(pool.west(), Direction.EAST);
        scene.idle(20);
        scene.showText(105,
                "Feed the input network through an ME Interface. Set the side Formation Plane to place Life Essence.",
                "通过 ME 接口向供料网络送入原料。侧面的成型面板对准池内，只放置生命源质（LP）。")
                .pointAt(util.vector().blockSurface(pool.west(), Direction.EAST)).attachKeyFrame();
        scene.idle(35);
        scene.world().showSection(util.select().position(pool), Direction.DOWN);
        scene.idle(80);

        cables.showSectionAndConnect(feed.above(), pool.above(2), Direction.DOWN);
        scene.idle(20);
        scene.showText(110,
                "Set the top Formation Plane to block mode and filter it to Infested Stone. Place it directly above the liquid.",
                "顶部的成型面板朝下，设为方块模式，过滤虫蚀石头。让石头紧贴生命源质上方。")
                .pointAt(util.vector().blockSurface(pool.above(2), Direction.DOWN)).attachKeyFrame();
        scene.idle(35);
        scene.world().showSection(util.select().position(pool.above()), Direction.DOWN);
        scene.idle(85);

        scene.world().showSection(util.select().fromTo(drill, drill.east()), Direction.WEST);
        scene.idle(15);
        scene.world().setKineticSpeed(util.select().fromTo(drill, drill.east()), 64);
        scene.showText(95,
                "Power a Mechanical Drill facing the stone. Enclose the shaft so the silverfish falls into the pool.",
                "给对准虫蚀石头的动力钻头接上动力。用玻璃围住通道，让蠹虫落进池里。")
                .pointAt(util.vector().topOf(drill)).attachKeyFrame();
        scene.idle(30);
        for (var side : new Direction[] { Direction.NORTH, Direction.SOUTH }) {
            scene.world().showSection(util.select().fromTo(pool.relative(side), pool.relative(side).above()),
                    Direction.DOWN);
        }
        scene.world().showSection(util.select().position(pool.east()).add(util.select().position(pool.above().west())),
                Direction.DOWN);
        scene.idle(75);

        scene.world().showSection(util.select().fromTo(manaPool, flytrap.below()), Direction.DOWN);
        scene.idle(15);
        scene.world().showSection(util.select().position(flytrap), Direction.DOWN);
        scene.idle(20);
        scene.showText(135,
                "Bind a Demon Flytrap to a Mana Pool. Every second it spends 666 Mana to attack all monsters within 6 blocks.",
                "在池边种下恶魔捕蝇草，绑定魔力池。它每秒消耗 666 魔力，攻击周围 6 格内的所有怪物。")
                .pointAt(util.vector().centerOf(flytrap)).attachKeyFrame();
        PonderParticleUtil.sparkManaFlow(scene.effects(), util.vector().centerOf(manaPool),
                util.vector().centerOf(flytrap), 0x00CCFF, 1, 85);
        scene.idle(145);

        scene.world().hideSection(util.select().fromTo(pool.north(), pool.north().above()), Direction.NORTH);
        scene.idle(20);
        scene.showText(115,
                "Time the drill so the silverfish lands in the Life Essence before the flytrap strikes. Its death turns the liquid into Doubt.",
                "调整钻头的工作节奏，让蠹虫在捕蝇草攻击前落入生命源质。蠹虫死在池中，液体就会变成疑惑液。")
                .pointAt(util.vector().centerOf(pool)).attachKeyFrame();
        runCycle(scene, flytrap, tank, pool);
        scene.showText(115,
                "The subnet collects only Doubt. Keep supplying Life Essence and Infested Stone to repeat the cycle.",
                "子网只收走疑惑液。持续送入生命源质和虫蚀石头，两块成型面板就会自动补料，开始下一轮。")
                .pointAt(util.vector().topOf(tank)).attachKeyFrame();
        runCycle(scene, flytrap, tank, pool);
        scene.world().showSection(util.select().fromTo(pool.north(), pool.north().above()), Direction.SOUTH);
        scene.idle(20);

        var middle = pool.south(2);
        var last = pool.south(4);
        scene.showText(130,
                "Stack three slices side by side, sharing the glass walls. Give each pool its own drill and three ME planes.",
                "再并排加两片，共用中间的玻璃隔墙。每片都装一个钻头、两块成型面板和一块破坏面板。")
                .pointAt(util.vector().topOf(pool.south().above())).attachKeyFrame();
        for (var slice : new BlockPos[] { middle, last }) {
            cables.showSectionAndConnect(slice.north().below(), slice.below(), Direction.DOWN);
            cables.showSectionAndConnect(slice.west(2).north(), slice.west(2).above(), Direction.DOWN);
            cables.showSectionAndConnect(slice.west(), slice.east(2).above(), Direction.DOWN);
            cables.showSectionAndConnect(slice.west(2).above(2), slice.above(2), Direction.DOWN);
            scene.world().showSection(util.select().fromTo(slice.south(), slice.south().above()), Direction.DOWN);
            scene.idle(20);
            scene.world().setKineticSpeed(util.select().fromTo(slice.east().above(), slice.east(2).above()), 64);
        }
        scene.idle(100);
        scene.overlay().showOutline(PonderPalette.GREEN, "inputs", util.select().fromTo(feed.below(), last.west(2)),
                115);
        scene.overlay().showOutline(PonderPalette.OUTPUT, "outputs", util.select().fromTo(outlet, last.below()), 115);
        scene.showText(125,
                "Extend the two networks separately. All three Annihilation Planes share the same filtered Storage Bus.",
                "分别延伸供料线和回收线，不要把它们接在一起。三块破坏面板共用一个只收疑惑液的存储总线。")
                .pointAt(util.vector().topOf(outlet.north())).attachKeyFrame();
        scene.idle(135);

        // Cut away the supply side so all three conversions are visible at once.
        cables.hideSectionAndDisconnect(feed.north().below(), last.west().above(), Direction.WEST);
        scene.idle(20);
        scene.showText(120,
                "One Demon Flytrap covers all three pools. When all three silverfish die in the liquid, the tank gains three buckets of Doubt.",
                "一株恶魔捕蝇草就能覆盖这三格液池。三只蠹虫同时死在液体里，储罐一次就能收到三桶疑惑液。")
                .pointAt(util.vector().centerOf(flytrap)).attachKeyFrame();
        runCycle(scene, flytrap, tank, pool, middle, last);
        cables.showSectionAndConnect(feed.north().below(), last.west().above(), Direction.EAST);
        scene.idle(35);
        scene.markAsFinished();
    }

    private static void runCycle(CTNHManaPonderSceneBuilder scene, BlockPos flytrap, BlockPos tank, BlockPos... pools) {
        for (int i = 0; i < 10; i++) {
            for (var pool : pools) scene.world().incrementBlockBreakingProgress(pool.above());
            scene.idle(2);
        }
        var mobs = new ArrayList<ElementLink<EntityElement>>();
        for (var pool : pools) {
            mobs.add(scene.world().createEntity(world -> {
                var silverfish = new Silverfish(EntityType.SILVERFISH, world);
                silverfish.moveTo(pool.above(), 150, 0);
                silverfish.setNoAi(true);
                silverfish.setNoGravity(true);
                return silverfish;
            }));
        }
        scene.idle(10);
        for (int i = 1; i <= 10; i++) {
            for (int j = 0; j < pools.length; j++) {
                var pos = Vec3.atBottomCenterOf(pools[j].above()).add(0, -i / 10.0, 0);
                scene.world().modifyEntity(mobs.get(j), entity -> entity.setPos(pos));
            }
            scene.idle(1);
        }
        for (var pool : pools) {
            PonderParticleUtil.sparkManaFlow(scene.effects(), Vec3.atCenterOf(flytrap), Vec3.atCenterOf(pool),
                    0x2AF5E1, 2, 10);
        }
        scene.idle(20);
        for (var mob : mobs) scene.world().modifyEntity(mob, entity -> ((Silverfish) entity).hurtTime = 10);
        scene.idle(6);
        for (var mob : mobs) scene.world().modifyEntity(mob, Entity::discard);
        for (var pool : pools) convert(scene, pool, Vec3.atCenterOf(pool));
        scene.idle(25);
        for (var pool : pools) scene.world().setBlock(pool, Blocks.AIR.defaultBlockState(), false);
        scene.world().modifyBlockEntity(tank, FluidTankBlockEntity.class, be -> be.getTankInventory().fill(
                new FluidStack(BloodMagicFluids.DOUBT_FLUID.get(), 1000 * pools.length),
                IFluidHandler.FluidAction.EXECUTE));
        scene.effects().indicateSuccess(tank);
        scene.idle(15);
        for (var pool : pools) {
            scene.world().setBlock(pool, BloodMagicFluids.LIFE_ESSENCE_BLOCK.get().defaultBlockState(), false);
        }
        scene.idle(15);
        for (var pool : pools) scene.world().setBlock(pool.above(), Blocks.INFESTED_STONE.defaultBlockState(), false);
        scene.idle(20);
    }

    private static void convert(CTNHManaPonderSceneBuilder scene, BlockPos pool, Vec3 particles) {
        scene.effects().emitParticles(particles,
                scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.POOF, new Vec3(0, 0.05, 0)), 5, 3);
        scene.world().setBlock(pool, BloodMagicFluids.DOUBT_BLOCK.get().defaultBlockState(), false);
    }
}
