package com.magicbee.ctnhmana.registry;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;

import com.magicbee.ctnhmana.client.render.ArcaneCogwheelRenderer;
import com.magicbee.ctnhmana.client.render.SeerHandRenderer;
import com.magicbee.ctnhmana.client.render.VoidArmRenderer;
import com.magicbee.ctnhmana.common.kinetics.ArcaneCogwheelBlock;
import com.magicbee.ctnhmana.common.kinetics.ArcaneCogwheelBlockEntity;
import com.magicbee.ctnhmana.common.kinetics.SeerHandBlock;
import com.magicbee.ctnhmana.common.kinetics.SeerHandBlockEntity;
import com.magicbee.ctnhmana.common.kinetics.VoidArmBlock;
import com.magicbee.ctnhmana.common.kinetics.VoidArmBlockEntity;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmItem;
import com.simibubi.create.content.kinetics.simpleRelays.BracketedKineticBlockModel;
import com.simibubi.create.content.kinetics.simpleRelays.CogwheelBlockItem;
import com.simibubi.create.content.processing.AssemblyOperatorBlockItem;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;

import static com.magicbee.ctnhmana.CTNHMana.REGISTRATE;

public final class CMKinetics {

    static {
        REGISTRATE.creativeModeTab(() -> CMCreativeModeTabs.BLOCK);
    }

    public static final BlockEntry<VoidArmBlock> VOID_ARM = REGISTRATE
            .block("void_mechanical_arm", VoidArmBlock::new)
            .cnlang("虚空动力臂")
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.noOcclusion())
            .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.MINEABLE_WITH_PICKAXE)
            .onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> VoidArmBlock.IMPACT))
            .blockstate((ctx, provider) -> {})
            .item(ArmItem::new)
            .onRegister(item -> TooltipModifier.REGISTRY.register(item, new KineticStats(item.getBlock())))
            .model((ctx, provider) -> {})
            .build().register();

    public static final BlockEntry<ArcaneCogwheelBlock> ARCANE_COGWHEEL = REGISTRATE
            .block("arcane_spinning_cogwheel", ArcaneCogwheelBlock::new)
            .cnlang("奥术自旋齿轮")
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.sound(SoundType.WOOD).noOcclusion())
            .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.MINEABLE_WITH_PICKAXE)
            .onRegister(CreateRegistrate.blockModel(() -> BracketedKineticBlockModel::new))
            .onRegister(BlockStressValues.setGeneratorSpeed(ArcaneCogwheelBlock.RPM))
            // Create 按每转容量登记，实际总容量还会乘以转速。
            .onRegister(block -> BlockStressValues.CAPACITIES.register(block,
                    () -> (double) ArcaneCogwheelBlock.CAPACITY / ArcaneCogwheelBlock.RPM))
            .blockstate((ctx, provider) -> {})
            .item(CogwheelBlockItem::new)
            .onRegister(item -> TooltipModifier.REGISTRY.register(item, new KineticStats(item.getBlock())))
            .model((ctx, provider) -> {})
            .build().register();

    public static final BlockEntry<SeerHandBlock> SEER_HAND = REGISTRATE
            .block("seer_hand", SeerHandBlock::new)
            .cnlang("远视者之手")
            .lang("Seer's Hand")
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.noOcclusion())
            .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.MINEABLE_WITH_PICKAXE)
            .onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> 0.5))
            .blockstate((ctx, provider) -> {})
            .item(AssemblyOperatorBlockItem::new)
            .onRegister(item -> TooltipModifier.REGISTRY.register(item, new KineticStats(item.getBlock())))
            .model((ctx, provider) -> {})
            .build().register();

    public static final BlockEntityEntry<SeerHandBlockEntity> SEER_HAND_ENTITY = REGISTRATE
            .blockEntity("seer_hand", SeerHandBlockEntity::new)
            .validBlock(SEER_HAND)
            .renderer(() -> SeerHandRenderer::new)
            .register();

    public static final BlockEntityEntry<VoidArmBlockEntity> VOID_ARM_ENTITY = REGISTRATE
            .blockEntity("void_mechanical_arm", VoidArmBlockEntity::new)
            .validBlock(VOID_ARM)
            .renderer(() -> VoidArmRenderer::new)
            .register();

    public static final BlockEntityEntry<ArcaneCogwheelBlockEntity> ARCANE_COGWHEEL_ENTITY = REGISTRATE
            .blockEntity("arcane_spinning_cogwheel", ArcaneCogwheelBlockEntity::new)
            .validBlock(ARCANE_COGWHEEL)
            .renderer(() -> ArcaneCogwheelRenderer::new)
            .register();

    public static void init() {}
}
