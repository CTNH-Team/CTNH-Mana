package com.magicbee.ctnhmana.registry;

import com.gregtechceu.gtceu.api.GTCEuAPI;
import com.gregtechceu.gtceu.api.block.ActiveBlock;
import com.gregtechceu.gtceu.api.block.ICoilType;
import com.gregtechceu.gtceu.api.block.property.GTBlockStateProperties;
import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.common.block.CoilBlock;
import com.gregtechceu.gtceu.common.data.models.GTModels;
import com.gregtechceu.gtceu.data.recipe.CustomTags;

import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.GlassBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.MossBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SandBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.WaterlilyBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.ApplyExplosionDecay;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.client.model.generators.ModelFile;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.blocks.CoilType;
import com.magicbee.ctnhmana.common.blocks.DoubleWaterPlantBlock;
import com.magicbee.ctnhmana.common.blocks.DreamSaplingBlock;
import com.magicbee.ctnhmana.common.blocks.ElementRelayBlock;
import com.magicbee.ctnhmana.common.blocks.ElvenBerriesBlock;
import com.magicbee.ctnhmana.common.blocks.ElvenPlateBlock;
import com.magicbee.ctnhmana.common.blocks.FlowerBoxBlock;
import com.magicbee.ctnhmana.common.blocks.ForgottenLanternBlock;
import com.magicbee.ctnhmana.common.blocks.FrameBlock;
import com.magicbee.ctnhmana.common.blocks.GlimmerGrassBlock;
import com.magicbee.ctnhmana.common.blocks.GlowingWorldLeavesBlock;
import com.magicbee.ctnhmana.common.blocks.InstrumentCrystalBlock;
import com.magicbee.ctnhmana.common.blocks.IridescentClusterBlock;
import com.magicbee.ctnhmana.common.blocks.ManaHiveBlock;
import com.magicbee.ctnhmana.common.blocks.PixieHomeBlock;
import com.magicbee.ctnhmana.common.blocks.PsionicPowerTriggerBlock;
import com.magicbee.ctnhmana.common.blocks.RitualCrownBlock;
import com.magicbee.ctnhmana.common.blocks.RuneBlock;
import com.magicbee.ctnhmana.common.blocks.RuneStandBlock;
import com.magicbee.ctnhmana.common.blocks.WitherAconiteTrapBlock;
import com.magicbee.ctnhmana.common.event.DestructionSeason;
import com.magicbee.ctnhmana.common.item.TooltipsBlockItem;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullBiConsumer;
import com.tterrag.registrate.util.nullness.NonNullFunction;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import vazkii.botania.common.block.BotaniaBlocks;
import vazkii.botania.forge.block.ForgeSpecialFlowerBlock;

import java.util.List;

import static com.magicbee.ctnhmana.CTNHMana.REGISTRATE;
import static com.magicbee.ctnhmana.data.lang.ChineseLangHandler.*;

public class CMBlocks {

    // Forge 从烘焙模型读取渲染层，数据生成和服务端注册均无需加载客户端 RenderType。
    private static final String CUTOUT = "minecraft:cutout";
    private static final String CUTOUT_MIPPED = "minecraft:cutout_mipped";
    private static final String TRANSLUCENT = "minecraft:translucent";

    private static void crossModel(DataGenContext<Block, ? extends Block> ctx, RegistrateBlockstateProvider provider,
                                   String layer) {
        provider.simpleBlock(ctx.getEntry(),
                provider.models().cross(ctx.getName(), provider.blockTexture(ctx.getEntry()))
                        .renderType(layer));
    }

    public static BlockEntry<RuneBlock> createRuneBlock(String name, String cnName, ResourceLocation texture) {
        return createRuneBlock(name, cnName, RuneBlock::new, texture, () -> Blocks.IRON_BLOCK,
                CUTOUT_MIPPED);
    }

    @SuppressWarnings("all")
    public static BlockEntry<RuneBlock> createRuneBlock(String name,
                                                        String cnName,
                                                        NonNullFunction<BlockBehaviour.Properties, RuneBlock> blockSupplier,
                                                        ResourceLocation texture,
                                                        NonNullSupplier<? extends Block> properties,
                                                        String layer) {
        return REGISTRATE.block(name, blockSupplier)
                .cnlang(cnName)
                .initialProperties(properties)
                .properties(p -> p.isValidSpawn((state, level, pos, ent) -> false))
                .blockstate((ctx, prov) -> {
                    prov.simpleBlock(ctx.getEntry(), prov.models().cubeAll(name, texture).renderType(layer));
                })
                .tag(CustomTags.MINEABLE_WITH_WRENCH, BlockTags.MINEABLE_WITH_PICKAXE)
                .item(BlockItem::new)
                .build()
                .register();
    }

    public static BlockEntry<ActiveBlock> createActiveCasing(String name, String cnName, String baseModelPath) {
        return REGISTRATE.block(name, ActiveBlock::new)
                .cnlang(cnName)
                .initialProperties(() -> Blocks.IRON_BLOCK)
                .blockstate(GTModels.createActiveModel(CTNHMana.id(baseModelPath)))
                .tag(GTToolType.WRENCH.harvestTags.get(0), BlockTags.MINEABLE_WITH_PICKAXE)
                .item(BlockItem::new)
                .model((ctx, prov) -> prov.withExistingParent(prov.name(ctx), CTNHMana.id(baseModelPath)))
                .build()
                .register();
    }

    @SuppressWarnings("all")
    public static BlockEntry<Block> createCasingBlock(String name,
                                                      String cnName,
                                                      NonNullFunction<BlockBehaviour.Properties, Block> blockSupplier,
                                                      ResourceLocation texture,
                                                      NonNullSupplier<? extends Block> properties,
                                                      String layer) {
        return REGISTRATE.block(name, blockSupplier)
                .cnlang(cnName)

                .initialProperties(properties)
                .properties(p -> p.isValidSpawn((state, level, pos, ent) -> false))
                .blockstate((ctx, prov) -> {
                    prov.simpleBlock(ctx.getEntry(), prov.models().cubeAll(name, texture).renderType(layer));
                })
                .tag(CustomTags.MINEABLE_WITH_WRENCH, BlockTags.MINEABLE_WITH_PICKAXE)
                .item(BlockItem::new)
                .build()
                .register();
    }

    public static BlockEntry<Block> createCasingBlock(String name,
                                                      String cnName,
                                                      NonNullFunction<BlockBehaviour.Properties, Block> blockSupplier,
                                                      ResourceLocation texture,
                                                      NonNullSupplier<? extends Block> properties,
                                                      String layer,
                                                      boolean noOcclusion) {
        return REGISTRATE.block(name, blockSupplier)
                .cnlang(cnName)
                .initialProperties(properties)
                .properties(p -> {
                    BlockBehaviour.Properties props = p.isValidSpawn((state, level, pos, ent) -> false);
                    if (noOcclusion) {
                        props = props.noOcclusion();
                    }
                    return props;
                })
                .blockstate((ctx, prov) -> {
                    prov.simpleBlock(ctx.getEntry(), prov.models().cubeAll(name, texture).renderType(layer));
                })
                .tag(CustomTags.MINEABLE_WITH_WRENCH, BlockTags.MINEABLE_WITH_PICKAXE)
                .item(BlockItem::new)
                .build()
                .register();
    }

    public static NonNullBiConsumer<DataGenContext<Block, CoilBlock>, RegistrateBlockstateProvider> createCoilModel(String name,
                                                                                                                    ICoilType coilType) {
        return (ctx, prov) -> {
            ActiveBlock block = ctx.getEntry();
            ModelFile inactive = prov.models().cubeAll(name, coilType.getTexture()).renderType(CUTOUT_MIPPED);
            ModelFile active = prov.models().withExistingParent(name + "_active", CTNHMana.id("block/cube_2_layer/all"))
                    .texture("bot_all", coilType.getTexture())
                    .texture("top_all", coilType.getTexture().withSuffix("_bloom"))
                    .renderType(CUTOUT_MIPPED);
            prov.getVariantBuilder(block)
                    .partialState().with(GTBlockStateProperties.ACTIVE, false).modelForState().modelFile(inactive)
                    .addModel()
                    .partialState().with(GTBlockStateProperties.ACTIVE, true).modelForState().modelFile(active)
                    .addModel();
        };
    }

    @SuppressWarnings("all")
    private static BlockEntry<CoilBlock> createCoilBlock(String cnName, ICoilType coilType) {
        BlockEntry<CoilBlock> coilBlock = REGISTRATE
                .block("%s_coil_block".formatted(coilType.getName()), p -> new CoilBlock(p, coilType))
                .cnlang(cnName)
                .initialProperties(() -> Blocks.IRON_BLOCK)
                .properties(p -> p.isValidSpawn((state, level, pos, ent) -> false))
                .blockstate(createCoilModel("%s_coil_block".formatted(coilType.getName()), coilType))
                .tag(GTToolType.WRENCH.harvestTags.get(0), BlockTags.MINEABLE_WITH_PICKAXE)
                .item(BlockItem::new)
                .build()
                .register();
        GTCEuAPI.HEATING_COILS.put(coilType, coilBlock);
        return coilBlock;
    }

    public static BlockEntry<Block> createCasingBlock(String name, String cnName, ResourceLocation texture) {
        return createCasingBlock(name, cnName, Block::new, texture, () -> Blocks.IRON_BLOCK,
                CUTOUT_MIPPED);
    }

    public static BlockEntry<Block> createFrameBlock(String name, String cnName, ResourceLocation texture,
                                                     String layer) {
        return createCasingBlock(name, cnName, FrameBlock::new, texture, () -> Blocks.IRON_BLOCK,
                layer, true);
    }

    private static BlockEntry<Block> createGlassCasingBlock(String name, String cnName, ResourceLocation texture,
                                                            String layer) {
        return createCasingBlock(name, cnName, GlassBlock::new, texture, () -> Blocks.GLASS, layer);
    }

    public static void init() {}

    public static final BlockEntry<ManaHiveBlock> MANA_HIVE = REGISTRATE
            .block("mana_hive", ManaHiveBlock::new)
            .cnlang("魔力蜂巢").lang("Mana Hive")
            .initialProperties(() -> Blocks.BEEHIVE)
            .blockstate((ctx, provider) -> {
                provider.horizontalBlock(ctx.get(), state -> {
                    String prefix = state.getValue(ManaHiveBlock.RUINED) ? "ruin_" : "";
                    String honey = state.getValue(ManaHiveBlock.HONEY_LEVEL) == 5 ? "_honey" : "";
                    return provider.models().getExistingFile(CTNHMana.id("block/" + prefix + "mana_hive" + honey));
                });
            })
            .loot((table, block) -> table.add(block, ManaHiveBlock.drops(block)))
            .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.BEEHIVES)
            .item().model((ctx, provider) -> provider.withExistingParent(ctx.getName(),
                    CTNHMana.id("block/mana_hive")))
            .build().register();

    public static final BlockEntry<PixieHomeBlock> PIXIE_HOME = REGISTRATE
            .block("pixie_home", PixieHomeBlock::new)
            .cnlang("小精灵之家")
            .lang("Pixie Home")
            .initialProperties(() -> Blocks.OAK_PLANKS)
            .properties(p -> p.noOcclusion().lightLevel(s -> 8).pushReaction(PushReaction.BLOCK))
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(), provider.models()
                    .getExistingFile(CTNHMana.id("block/pixie_home"))))
            .tag(BlockTags.MINEABLE_WITH_AXE)
            .item().model((ctx, provider) -> provider.withExistingParent(ctx.getName(),
                    CTNHMana.id("block/pixie_home")))
            .build().register();

    public static final BlockEntry<PixieHomeBlock> SAND_PIXIE_HOME = REGISTRATE
            .block("sand_pixie_home", p -> new PixieHomeBlock(p, true))
            .cnlang("沙地小精灵之家").lang("Desert Pixie Home")
            .initialProperties(() -> Blocks.OAK_PLANKS)
            .properties(p -> p.noOcclusion().lightLevel(s -> 8).pushReaction(PushReaction.BLOCK))
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(), provider.models()
                    .getExistingFile(CTNHMana.id("block/sand_pixie_home"))))
            .tag(BlockTags.MINEABLE_WITH_AXE)
            .item().model((ctx, provider) -> provider.withExistingParent(ctx.getName(),
                    CTNHMana.id("block/sand_pixie_home")))
            .build().register();

    public static final BlockEntry<ElvenBerriesBlock> ELVEN_BERRIES = REGISTRATE
            .block("elven_berries", ElvenBerriesBlock::new)
            .cnlang("精灵浆果")
            .lang("Elven Berries")
            .initialProperties(() -> Blocks.CAVE_VINES)
            .properties(p -> p.randomTicks().lightLevel(CaveVines.emission(14)))
            .blockstate((ctx, provider) -> vineModels(ctx.get(), provider, "elven_berries"))
            .tag(BlockTags.CAVE_VINES)
            .loot((table, block) -> table.add(block, berryDrops(block)))
            .item().properties(p -> p.food(Foods.GLOW_BERRIES))
            .model((ctx, provider) -> provider.generated(ctx, CTNHMana.id("item/elven_berries"))).build()
            .register();

    public static final BlockEntry<ElvenBerriesBlock.Vine> ELVEN_VINES = REGISTRATE
            .block("elven_vines", ElvenBerriesBlock.Vine::new)
            .cnlang("精灵浆果藤")
            .lang("Elven Berry Vines")
            .initialProperties(() -> Blocks.CAVE_VINES_PLANT)
            .properties(p -> p.lightLevel(CaveVines.emission(14)))
            .blockstate((ctx, provider) -> vineModels(ctx.get(), provider, "elven_vines"))
            .tag(BlockTags.CAVE_VINES)
            .loot((table, block) -> table.add(block, berryDrops(block)))
            .register();

    private static void vineModels(Block block, RegistrateBlockstateProvider provider, String name) {
        var variants = provider.getVariantBuilder(block);
        for (boolean ripe : new boolean[] { false, true }) {
            String model = ripe ? name + "_ripe" : name;
            variants.partialState().with(CaveVines.BERRIES, ripe).modelForState()
                    .modelFile(provider.models().cross(model, CTNHMana.id("block/" + model)).renderType(CUTOUT))
                    .addModel();
        }
    }

    private static LootTable.Builder berryDrops(Block block) {
        return LootTable.lootTable().withPool(LootPool.lootPool()
                .add(LootItem.lootTableItem(ELVEN_BERRIES.get()))
                .when(ExplosionCondition.survivesExplosion())
                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                        .setProperties(
                                StatePropertiesPredicate.Builder.properties().hasProperty(CaveVines.BERRIES, true))));
    }

    public static final BlockEntry<BushBlock> RAINBOW_PETALS = REGISTRATE
            .block("rainbow_petals", CMBlocks::rainbowPetals)
            .cnlang("虹彩花瓣")
            .lang("Rainbow Petals")
            .initialProperties(() -> Blocks.PINK_PETALS)
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(), provider.models()
                    .getExistingFile(CTNHMana.id("block/rainbow_petals"))))
            .item().model(GTModels::rubberTreeSaplingModel).build()
            .register();

    private static BushBlock rainbowPetals(BlockBehaviour.Properties properties) {
        return new BushBlock(properties) {

            private final VoxelShape shape = Block.box(0, 0, 0, 16, 1, 16);

            @Override
            public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
                return shape;
            }
        };
    }

    public static final BlockEntry<CropBlock> FADED_WHEAT_CROP = REGISTRATE
            .block("faded_wheat_crop", CMBlocks::fadedWheat)
            .cnlang("褪色麦").lang("Faded Wheat")
            .initialProperties(() -> Blocks.WHEAT)
            .properties(p -> p.randomTicks().noCollission().instabreak())
            .tag(BlockTags.CROPS)
            .blockstate((ctx, provider) -> {
                var variants = provider.getVariantBuilder(ctx.get());
                for (int age : CropBlock.AGE.getPossibleValues()) {
                    String name = "faded_wheat_stage" + age;
                    var model = provider.models().withExistingParent(name, provider.mcLoc("block/crop"))
                            .texture("crop", CTNHMana.id("block/" + name)).renderType(CUTOUT);
                    variants.partialState().with(CropBlock.AGE, age).modelForState().modelFile(model).addModel();
                }
            })
            .loot((table, crop) -> table.add(crop, fadedWheatDrops(crop)))
            .register();

    private static CropBlock fadedWheat(BlockBehaviour.Properties properties) {
        return new CropBlock(properties) {

            @Override
            protected ItemLike getBaseSeedId() {
                return CMItems.FADED_SEEDS.get();
            }
        };
    }

    // 未成熟时只返还种子。成熟时收获一份褪色麦，额外种子沿用小麦的时运计算。
    private static LootTable.Builder fadedWheatDrops(CropBlock crop) {
        var ripe = LootItemBlockStatePropertyCondition.hasBlockStateProperties(crop)
                .setProperties(
                        StatePropertiesPredicate.Builder.properties().hasProperty(CropBlock.AGE, crop.getMaxAge()));
        var seeds = CMItems.FADED_SEEDS.get();
        return LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(CMItems.FADED_WHEAT.get())
                        .when(ripe).otherwise(LootItem.lootTableItem(seeds))))
                .withPool(LootPool.lootPool().when(ripe).add(LootItem.lootTableItem(seeds)
                        .apply(ApplyBonusCount.addBonusBinomialDistributionCount(Enchantments.BLOCK_FORTUNE, 0.5714286F,
                                3))))
                .apply(ApplyExplosionDecay.explosionDecay());
    }

    public static final BlockEntry<BushBlock> ELVEN_ALOE = REGISTRATE
            .block("elven_aloe", CMBlocks::elvenAloe)
            .cnlang("精灵芦荟")
            .lang("Elven Aloe")
            .initialProperties(() -> Blocks.BLUE_ORCHID)
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT))
            .item().model(GTModels::rubberTreeSaplingModel).build()
            .register();

    private static BushBlock elvenAloe(BlockBehaviour.Properties properties) {
        return new BushBlock(properties) {

            @Override
            public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
                return DestructionSeason.harvest(builder.getLevel(), super.getDrops(state, builder),
                        asItem(), CMItems.FADED_ALOE.get());
            }
        };
    }

    public static final BlockEntry<MossBlock> GLIMMERING_MOSS = REGISTRATE
            .block("glimmering_moss", MossBlock::new)
            .cnlang("微光苔藓")
            .lang("Glimmering Moss")
            .initialProperties(() -> Blocks.MOSS_BLOCK)
            .properties(p -> p.lightLevel(state -> 9))
            .blockstate((ctx, provider) -> {
                // 微光点随苔藓旋转，成片铺设时打散重复纹样。
                var moss = provider.models().cubeAll(ctx.getName(), provider.blockTexture(ctx.get()));
                provider.getVariantBuilder(ctx.get()).partialState().modelForState()
                        .modelFile(moss).nextModel()
                        .modelFile(moss).rotationY(90).nextModel()
                        .modelFile(moss).rotationY(180).nextModel()
                        .modelFile(moss).rotationY(270).addModel();
            })
            .tag(BlockTags.DIRT, BlockTags.MINEABLE_WITH_HOE)
            .item().build()
            .register();

    public static final BlockEntry<WaterlilyBlock> OASIS_LILY = REGISTRATE
            .block("oasis_lily", CMBlocks::oasisLily)
            .cnlang("绿洲睡莲")
            .lang("Oasis Water Lily")
            .initialProperties(() -> Blocks.LILY_PAD)
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(), provider.models()
                    .getExistingFile(CTNHMana.id("block/oasis_lily"))))
            .item(PlaceOnWaterBlockItem::new)
            .model((ctx, provider) -> provider.generated(ctx, CTNHMana.id("block/oasis_lily"))).build()
            .register();

    private static WaterlilyBlock oasisLily(BlockBehaviour.Properties properties) {
        return new WaterlilyBlock(properties) {};
    }

    // 普通装饰植株，没有产魔方块实体和枯萎计时。
    public static final BlockEntry<BushBlock> ORNAMENTAL_HYDROANGEAS = REGISTRATE
            .block("ornamental_hydroangeas", CMBlocks::decorativePlant)
            .cnlang("装饰水绣球")
            .lang("Ornamental Hydroangeas")
            .initialProperties(() -> Blocks.BLUE_ORCHID)
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(), provider.models().cross(ctx.getName(),
                    ResourceLocation.fromNamespaceAndPath("botania", "block/hydroangeas")).renderType(CUTOUT)))
            .item().model((ctx, provider) -> provider.generated(ctx,
                    ResourceLocation.fromNamespaceAndPath("botania", "block/hydroangeas")))
            .build()
            .register();

    private static BushBlock decorativePlant(BlockBehaviour.Properties properties) {
        return new BushBlock(properties) {};
    }

    private static void doublePlantModels(DataGenContext<Block, ? extends Block> ctx,
                                          RegistrateBlockstateProvider provider) {
        var builder = provider.getVariantBuilder(ctx.get());
        for (var half : DoubleBlockHalf.values()) {
            String name = ctx.getName() + "_" + half.getSerializedName();
            builder.partialState().with(DoublePlantBlock.HALF, half).modelForState()
                    .modelFile(provider.models().cross(name, CTNHMana.id("block/" + name)).renderType(CUTOUT))
                    .addModel();
        }
    }

    private static LootTable.Builder doublePlantDrop(Block block) {
        // 上下半株共用掉落表，只从下半株掉落一次。
        return LootTable.lootTable().withPool(LootPool.lootPool()
                .add(LootItem.lootTableItem(block))
                .when(ExplosionCondition.survivesExplosion())
                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                        .setProperties(StatePropertiesPredicate.Builder.properties()
                                .hasProperty(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER))));
    }

    public static final BlockEntry<DoubleWaterPlantBlock> ELVEN_REED = REGISTRATE
            .block("elven_reed", p -> new DoubleWaterPlantBlock(p, false))
            .cnlang("精灵芦苇")
            .lang("Elven Reed")
            .initialProperties(() -> Blocks.TALL_GRASS)
            .blockstate(CMBlocks::doublePlantModels)
            .loot((table, block) -> table.add(block, doublePlantDrop(block)))
            .item().model(GTModels::rubberTreeSaplingModel).build()
            .register();

    public static final BlockEntry<DoubleWaterPlantBlock> SPARKLING_GRASS = REGISTRATE
            .block("sparkling_grass", p -> new DoubleWaterPlantBlock(p, true))
            .cnlang("闪光草")
            .lang("Sparkling Grass")
            .initialProperties(() -> Blocks.TALL_GRASS)
            .properties(p -> p.lightLevel(state -> 12))
            .blockstate(CMBlocks::doublePlantModels)
            .loot((table, block) -> table.add(block, doublePlantDrop(block)))
            .item().model(GTModels::rubberTreeSaplingModel).build()
            .register();

    public static final BlockEntry<GlimmerGrassBlock> GLIMMER_GRASS = REGISTRATE
            .block("glimmer_grass", GlimmerGrassBlock::new)
            .cnlang("微光草")
            .lang("Glimmer Grass")
            .initialProperties(() -> Blocks.TALL_GRASS)
            .properties(p -> p.lightLevel(state -> 6))
            .blockstate(CMBlocks::doublePlantModels)
            .loot((table, block) -> table.add(block, doublePlantDrop(block)))
            .item().model(GTModels::rubberTreeSaplingModel).build()
            .register();

    public static final BlockEntry<GrassBlock> ELVEN_GRASS_BLOCK = REGISTRATE
            .block("elven_grass_block", GrassBlock::new)
            .cnlang("精灵草方块")
            .lang("Elven Grass Block")
            .initialProperties(() -> Blocks.GRASS_BLOCK)
            .blockstate((ctx, provider) -> {
                // 直接使用彩色草面，避免群系染色遮住浅粉色草尖。
                var texture = provider.blockTexture(ctx.get());
                var dirt = provider.blockTexture(Blocks.DIRT);
                var top = texture.withSuffix("_top");
                var grass = provider.models().cubeBottomTop(ctx.getName(), texture.withSuffix("_side"), dirt, top);
                var snowy = provider.models().cubeBottomTop(ctx.getName() + "_snow",
                        provider.mcLoc("block/grass_block_snow"), dirt, top);
                // 铺成草地时打散粉色高光的方向，避免形成规则的点阵。
                provider.getVariantBuilder(ctx.get())
                        .partialState().with(GrassBlock.SNOWY, false).modelForState()
                        .modelFile(grass).nextModel()
                        .modelFile(grass).rotationY(90).nextModel()
                        .modelFile(grass).rotationY(180).nextModel()
                        .modelFile(grass).rotationY(270).addModel()
                        .partialState().with(GrassBlock.SNOWY, true).modelForState().modelFile(snowy).addModel();
            })
            .loot((table, block) -> table.add(block, table.createSingleItemTableWithSilkTouch(block, Blocks.DIRT)))
            .tag(BlockTags.DIRT, BlockTags.MINEABLE_WITH_SHOVEL)
            .item().tag(ItemTags.DIRT).build()
            .register();

    // 固定侵蚀外观，不随季节切换，也不参与普通草方块的蔓延和退化。
    public static final BlockEntry<Block> ERODED_LIVINGROCK = REGISTRATE
            .block("eroded_livingrock", Block::new)
            .cnlang("被侵蚀的活石")
            .lang("Eroded Livingrock")
            .initialProperties(() -> BotaniaBlocks.livingrock)
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(), provider.models()
                    .getExistingFile(CTNHMana.id("block/eroded_livingrock"))))
            .loot((table, block) -> table.dropOther(block, BotaniaBlocks.livingrock))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item().build().register();

    /** 虹境荒漠的基础地表，使用粉、青、金三色方纹点缀。 */
    public static final BlockEntry<SandBlock> IRIDESCENT_SAND = REGISTRATE
            .block("iridescent_sand", p -> new SandBlock(0xF4CFDC, p))
            .cnlang("虹晶沙").lang("Iridescent Sand")
            .initialProperties(() -> Blocks.SAND)
            .properties(p -> p.mapColor(MapColor.COLOR_PINK))
            .blockstate((ctx, provider) -> {
                var sand = provider.models().cubeAll(ctx.getName(), provider.blockTexture(ctx.get()));
                provider.getVariantBuilder(ctx.get()).partialState().modelForState()
                        .modelFile(sand).nextModel()
                        .modelFile(sand).rotationY(90).nextModel()
                        .modelFile(sand).rotationY(180).nextModel()
                        .modelFile(sand).rotationY(270).addModel();
            })
            .tag(BlockTags.MINEABLE_WITH_SHOVEL, BlockTags.SAND)
            .item().tag(ItemTags.SAND).build().register();

    public static final BlockEntry<Block> IRIDESCENT_SANDSTONE = REGISTRATE
            .block("iridescent_sandstone", Block::new)
            .cnlang("虹晶沙岩").lang("Iridescent Sandstone")
            .initialProperties(() -> Blocks.SANDSTONE)
            .properties(p -> p.mapColor(MapColor.COLOR_PINK))
            .blockstate((ctx, provider) -> {
                var side = provider.blockTexture(ctx.get());
                provider.simpleBlock(ctx.get(), provider.models().cubeBottomTop(ctx.getName(), side,
                        side.withSuffix("_bottom"), side.withSuffix("_top")));
            })
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item().build().register();

    // 延迟到玩家用斧时才访问去皮方块，同时兼容支持 Forge 去皮动作的 GT 工具。
    private static RotatedPillarBlock fadedLog(BlockBehaviour.Properties properties) {
        return new RotatedPillarBlock(properties) {

            @Override
            public BlockState getToolModifiedState(BlockState state, UseOnContext context, ToolAction action,
                                                   boolean simulate) {
                if (action == ToolActions.AXE_STRIP && context.getItemInHand().canPerformAction(action)) {
                    var stripped = state.is(FADED_DREAMWOOD.get()) ? STRIPPED_FADED_DREAMWOOD :
                            STRIPPED_FADED_DREAMWOOD_WOOD;
                    return stripped.getDefaultState().setValue(AXIS, state.getValue(AXIS));
                }
                return super.getToolModifiedState(state, context, action, simulate);
            }
        };
    }

    public static final BlockEntry<RotatedPillarBlock> FADED_DREAMWOOD = REGISTRATE
            .block("faded_dreamwood", CMBlocks::fadedLog)
            .cnlang("失色梦之木").lang("Faded Dreamwood")
            .initialProperties(() -> BotaniaBlocks.dreamwoodLog)
            .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
            .blockstate((ctx, provider) -> provider.axisBlock(ctx.get(), provider.blockTexture(ctx.get()),
                    provider.blockTexture(ctx.get()).withSuffix("_top")))
            .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.LOGS)
            .item().tag(ItemTags.LOGS).build().register();

    public static final BlockEntry<RotatedPillarBlock> STRIPPED_FADED_DREAMWOOD = REGISTRATE
            .block("faded_stripped_dreamwood", RotatedPillarBlock::new)
            .cnlang("去皮失色梦之木").lang("Stripped Faded Dreamwood")
            .initialProperties(() -> Blocks.STRIPPED_BIRCH_LOG)
            .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
            .blockstate((ctx, provider) -> provider.logBlock(ctx.get()))
            .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.LOGS)
            .item().tag(ItemTags.LOGS).build().register();

    public static final BlockEntry<RotatedPillarBlock> FADED_DREAMWOOD_WOOD = REGISTRATE
            .block("faded_dreamwood_wood", CMBlocks::fadedLog)
            .cnlang("六面失色梦之木").lang("Faded Dreamwood Bark")
            .initialProperties(() -> Blocks.BIRCH_WOOD)
            .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
            .blockstate((ctx, provider) -> provider.axisBlock(ctx.get(), provider.blockTexture(FADED_DREAMWOOD.get()),
                    provider.blockTexture(FADED_DREAMWOOD.get())))
            .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.LOGS)
            .item().tag(ItemTags.LOGS).build().register();

    public static final BlockEntry<RotatedPillarBlock> STRIPPED_FADED_DREAMWOOD_WOOD = REGISTRATE
            .block("faded_stripped_dreamwood_wood", RotatedPillarBlock::new)
            .cnlang("去皮六面失色梦之木").lang("Stripped Faded Dreamwood Bark")
            .initialProperties(() -> Blocks.STRIPPED_BIRCH_WOOD)
            .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
            .blockstate((ctx, provider) -> provider.axisBlock(ctx.get(),
                    provider.blockTexture(STRIPPED_FADED_DREAMWOOD.get()),
                    provider.blockTexture(STRIPPED_FADED_DREAMWOOD.get())))
            .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.LOGS)
            .item().tag(ItemTags.LOGS).build().register();

    public static final BlockEntry<Block> FADED_STONE = REGISTRATE
            .block("faded_stone", Block::new)
            .cnlang("失色之石").lang("Faded Stone")
            .initialProperties(() -> BotaniaBlocks.livingrock)
            .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get()))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item().build().register();

    public static final BlockEntry<GlassBlock> FADED_GLASS = REGISTRATE
            .block("faded_glass", GlassBlock::new)
            .cnlang("失色玻璃").lang("Faded Glass")
            .initialProperties(() -> Blocks.GLASS)
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(), provider.models()
                    .cubeAll(ctx.getName(), provider.blockTexture(ctx.get())).renderType(TRANSLUCENT)))
            .item().build().register();

    public static final BlockEntry<BushBlock> FADED_MYSTICAL_FLOWER = REGISTRATE
            .block("faded_mystical_flower", CMBlocks::decorativePlant)
            .cnlang("失色魔力花").lang("Faded Mystical Flower")
            .initialProperties(() -> Blocks.BLUE_ORCHID)
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT))
            .item().model(GTModels::rubberTreeSaplingModel).build().register();

    public static final BlockEntry<FlowerPotBlock> POTTED_FADED_MYSTICAL_FLOWER = REGISTRATE
            .block("potted_faded_mystical_flower", p -> new FlowerPotBlock(
                    () -> (FlowerPotBlock) Blocks.FLOWER_POT, FADED_MYSTICAL_FLOWER, p))
            .cnlang("失色魔力花盆栽").lang("Potted Faded Mystical Flower")
            .initialProperties(() -> Blocks.POTTED_DANDELION)
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(), provider.models()
                    .withExistingParent(ctx.getName(), provider.mcLoc("block/flower_pot_cross"))
                    .texture("plant", provider.blockTexture(FADED_MYSTICAL_FLOWER.get())).renderType(CUTOUT)))
            .loot((table, block) -> table.add(block, LootTable.lootTable()
                    .withPool(LootPool.lootPool().add(LootItem.lootTableItem(Blocks.FLOWER_POT))
                            .when(ExplosionCondition.survivesExplosion()))
                    .withPool(LootPool.lootPool().add(LootItem.lootTableItem(FADED_MYSTICAL_FLOWER.get()))
                            .when(ExplosionCondition.survivesExplosion()))))
            .tag(BlockTags.FLOWER_POTS).register();

    public static final BlockEntry<LeavesBlock> FADED_DREAM_LEAVES = REGISTRATE
            .block("faded_dream_leaves", LeavesBlock::new)
            .cnlang("失色梦之叶").lang("Faded Dream Leaves")
            .initialProperties(() -> Blocks.SPRUCE_LEAVES)
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(),
                    provider.models().cubeAll(ctx.getName(), provider.blockTexture(ctx.get()))
                            .renderType(CUTOUT_MIPPED)))
            .tag(BlockTags.LEAVES, BlockTags.MINEABLE_WITH_HOE)
            .item().tag(ItemTags.LEAVES).build().register();

    // 遗忘之城的墙、楼梯和台阶共用母材贴图，换季时只替换纹理。
    private static BlockEntry<Block> fadedMasonry(String name, String cn, String en) {
        return REGISTRATE.block("faded_" + name, Block::new)
                .cnlang(cn).lang(en)
                .initialProperties(() -> Blocks.STONE_BRICKS)
                .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
                .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get()))
                .tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .item().build().register();
    }

    private static BlockEntry<StairBlock> fadedStairs(String name, String cn, String en, BlockEntry<Block> base) {
        boolean wood = base == FADED_DREAMWOOD_PLANKS;
        return REGISTRATE.block("faded_" + name + "_stairs", p -> new StairBlock(base::getDefaultState, p))
                .cnlang(cn + "楼梯").lang(en + " Stairs")
                .initialProperties(() -> wood ? Blocks.BIRCH_STAIRS : Blocks.STONE_BRICK_STAIRS)
                .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
                .tag(wood ? BlockTags.WOODEN_STAIRS : BlockTags.STAIRS,
                        wood ? BlockTags.MINEABLE_WITH_AXE : BlockTags.MINEABLE_WITH_PICKAXE)
                .blockstate((ctx, provider) -> provider.stairsBlock(ctx.get(), provider.blockTexture(base.get())))
                .item().tag(wood ? ItemTags.WOODEN_STAIRS : ItemTags.STAIRS).build().register();
    }

    private static BlockEntry<SlabBlock> fadedSlab(String name, String cn, String en, BlockEntry<Block> base) {
        boolean wood = base == FADED_DREAMWOOD_PLANKS;
        return REGISTRATE.block("faded_" + name + "_slab", SlabBlock::new)
                .cnlang(cn + "台阶").lang(en + " Slab")
                .initialProperties(() -> wood ? Blocks.BIRCH_SLAB : Blocks.STONE_BRICK_SLAB)
                .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
                .tag(wood ? BlockTags.WOODEN_SLABS : BlockTags.SLABS,
                        wood ? BlockTags.MINEABLE_WITH_AXE : BlockTags.MINEABLE_WITH_PICKAXE)
                .blockstate((ctx, provider) -> provider.slabBlock(ctx.get(), provider.blockTexture(base.get()),
                        provider.blockTexture(base.get())))
                .loot((table, block) -> table.add(block, table.createSlabItemTable(block)))
                .item().tag(wood ? ItemTags.WOODEN_SLABS : ItemTags.SLABS).build().register();
    }

    public static final BlockEntry<Block> FADED_LIVINGROCK_BRICKS = fadedMasonry("livingrock_bricks", "失色活石砖",
            "Faded Livingrock Bricks");
    public static final BlockEntry<Block> CRACKED_FADED_LIVINGROCK_BRICKS = fadedMasonry("cracked_livingrock_bricks",
            "裂纹失色活石砖", "Cracked Faded Livingrock Bricks");
    public static final BlockEntry<Block> CHISELED_FADED_LIVINGROCK_BRICKS = fadedMasonry("chiseled_livingrock_bricks",
            "雕刻失色活石砖", "Chiseled Faded Livingrock Bricks");
    public static final BlockEntry<Block> FADED_PAVING_STONE = fadedMasonry("paving_stone", "失色铺路石",
            "Faded Paving Stone");
    public static final BlockEntry<Block> FADED_STAR_CHART_BRICK = fadedMasonry("star_chart_brick", "失色星图砖",
            "Faded Star Chart Brick");
    public static final BlockEntry<Block> FADED_TILES = fadedMasonry("tiles", "失色瓦片", "Faded Tiles");
    public static final BlockEntry<RotatedPillarBlock> FADED_LIVINGROCK_PILLAR = REGISTRATE
            .block("faded_livingrock_pillar", RotatedPillarBlock::new)
            .cnlang("失色活石柱").lang("Faded Livingrock Pillar")
            .initialProperties(() -> Blocks.QUARTZ_PILLAR)
            .blockstate((ctx, provider) -> provider.axisBlock(ctx.get(), provider.blockTexture(ctx.get()),
                    provider.blockTexture(ctx.get()).withSuffix("_top")))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item().build().register();
    public static final BlockEntry<Block> FADED_DREAMWOOD_PLANKS = REGISTRATE
            .block("faded_dreamwood_planks", Block::new)
            .cnlang("失色梦之木板").lang("Faded Dreamwood Planks")
            .initialProperties(() -> Blocks.BIRCH_PLANKS)
            .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get()))
            .tag(BlockTags.PLANKS, BlockTags.MINEABLE_WITH_AXE)
            .item().tag(ItemTags.PLANKS).build().register();

    public static final BlockEntry<StairBlock> FADED_LIVINGROCK_BRICK_STAIRS = fadedStairs("livingrock_brick", "失色活石砖",
            "Faded Livingrock Brick", FADED_LIVINGROCK_BRICKS);
    public static final BlockEntry<SlabBlock> FADED_LIVINGROCK_BRICK_SLAB = fadedSlab("livingrock_brick", "失色活石砖",
            "Faded Livingrock Brick", FADED_LIVINGROCK_BRICKS);
    public static final BlockEntry<StairBlock> FADED_DREAMWOOD_STAIRS = fadedStairs("dreamwood", "失色梦之木",
            "Faded Dreamwood", FADED_DREAMWOOD_PLANKS);
    public static final BlockEntry<SlabBlock> FADED_DREAMWOOD_SLAB = fadedSlab("dreamwood", "失色梦之木", "Faded Dreamwood",
            FADED_DREAMWOOD_PLANKS);
    public static final BlockEntry<StairBlock> FADED_TILE_STAIRS = fadedStairs("tile", "失色瓦", "Faded Tile",
            FADED_TILES);
    public static final BlockEntry<SlabBlock> FADED_TILE_SLAB = fadedSlab("tile", "失色瓦", "Faded Tile", FADED_TILES);

    public static final BlockEntry<WallBlock> FADED_LIVINGROCK_BRICK_WALL = REGISTRATE
            .block("faded_livingrock_brick_wall", WallBlock::new)
            .cnlang("失色活石砖墙").lang("Faded Livingrock Brick Wall")
            .initialProperties(() -> Blocks.STONE_BRICK_WALL)
            .tag(BlockTags.WALLS, BlockTags.MINEABLE_WITH_PICKAXE)
            .blockstate((ctx, provider) -> provider.wallBlock(ctx.get(),
                    provider.blockTexture(FADED_LIVINGROCK_BRICKS.get())))
            .item().model((ctx, provider) -> provider.wallInventory(ctx.getName(),
                    FADED_LIVINGROCK_BRICKS.getId().withPrefix("block/")))
            .tag(ItemTags.WALLS).build().register();
    public static final BlockEntry<FenceBlock> FADED_DREAMWOOD_FENCE = REGISTRATE
            .block("faded_dreamwood_fence", FenceBlock::new)
            .cnlang("失色梦之木栅栏").lang("Faded Dreamwood Fence")
            .initialProperties(() -> Blocks.BIRCH_FENCE)
            .tag(BlockTags.WOODEN_FENCES, BlockTags.MINEABLE_WITH_AXE)
            .blockstate((ctx, provider) -> provider.fenceBlock(ctx.get(),
                    provider.blockTexture(FADED_DREAMWOOD_PLANKS.get())))
            .item().model((ctx, provider) -> provider.fenceInventory(ctx.getName(),
                    FADED_DREAMWOOD_PLANKS.getId().withPrefix("block/")))
            .tag(ItemTags.WOODEN_FENCES).build().register();
    public static final BlockEntry<FenceGateBlock> FADED_DREAMWOOD_FENCE_GATE = REGISTRATE
            .block("faded_dreamwood_fence_gate", p -> new FenceGateBlock(p, WoodType.BIRCH))
            .cnlang("失色梦之木栅栏门").lang("Faded Dreamwood Fence Gate")
            .initialProperties(() -> Blocks.BIRCH_FENCE_GATE)
            .blockstate((ctx, provider) -> provider.fenceGateBlock(ctx.get(),
                    provider.blockTexture(FADED_DREAMWOOD_PLANKS.get())))
            .tag(BlockTags.FENCE_GATES, BlockTags.MINEABLE_WITH_AXE)
            .item().tag(ItemTags.FENCE_GATES).build().register();

    public static final BlockEntry<TrapDoorBlock> FADED_DREAMWOOD_TRAPDOOR = REGISTRATE
            .block("faded_dreamwood_trapdoor", p -> new TrapDoorBlock(p, BlockSetType.BIRCH))
            .cnlang("失色梦之木活板门").lang("Faded Dreamwood Trapdoor")
            .initialProperties(() -> Blocks.BIRCH_TRAPDOOR)
            .blockstate((ctx, provider) -> provider.trapdoorBlockWithRenderType(ctx.get(),
                    provider.blockTexture(ctx.get()), true, CUTOUT))
            .tag(BlockTags.WOODEN_TRAPDOORS, BlockTags.MINEABLE_WITH_AXE)
            .item()
            .model((ctx, provider) -> provider.trapdoorOrientableBottom(ctx.getName(),
                    ctx.getId().withPrefix("block/")))
            .tag(ItemTags.WOODEN_TRAPDOORS).build().register();

    public static final BlockEntry<ButtonBlock> FADED_DREAMWOOD_BUTTON = REGISTRATE
            .block("faded_dreamwood_button", p -> new ButtonBlock(p, BlockSetType.BIRCH, 30, true))
            .cnlang("失色梦之木按钮").lang("Faded Dreamwood Button")
            .initialProperties(() -> Blocks.BIRCH_BUTTON)
            .blockstate((ctx, provider) -> provider.buttonBlock(ctx.get(),
                    provider.blockTexture(FADED_DREAMWOOD_PLANKS.get())))
            .tag(BlockTags.WOODEN_BUTTONS, BlockTags.MINEABLE_WITH_AXE)
            .item().model((ctx, provider) -> provider.buttonInventory(ctx.getName(),
                    FADED_DREAMWOOD_PLANKS.getId().withPrefix("block/")))
            .tag(ItemTags.WOODEN_BUTTONS).build().register();

    public static final BlockEntry<PressurePlateBlock> FADED_DREAMWOOD_PRESSURE_PLATE = REGISTRATE
            .block("faded_dreamwood_pressure_plate",
                    p -> new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING, p, BlockSetType.BIRCH))
            .cnlang("失色梦之木压力板").lang("Faded Dreamwood Pressure Plate")
            .initialProperties(() -> Blocks.BIRCH_PRESSURE_PLATE)
            .blockstate((ctx, provider) -> provider.pressurePlateBlock(ctx.get(),
                    provider.blockTexture(FADED_DREAMWOOD_PLANKS.get())))
            .tag(BlockTags.WOODEN_PRESSURE_PLATES, BlockTags.MINEABLE_WITH_AXE)
            .item().tag(ItemTags.WOODEN_PRESSURE_PLATES).build().register();

    public static final BlockEntry<IronBarsBlock> FADED_GLASS_PANE = REGISTRATE
            .block("faded_glass_pane", IronBarsBlock::new)
            .cnlang("失色玻璃板").lang("Faded Glass Pane")
            .initialProperties(() -> Blocks.GLASS_PANE)
            .blockstate((ctx, provider) -> provider.paneBlockWithRenderType(ctx.get(),
                    provider.blockTexture(FADED_GLASS.get()), provider.blockTexture(ctx.get()).withSuffix("_top"),
                    TRANSLUCENT))
            .item().model((ctx, provider) -> provider.singleTexture(ctx.getName(), provider.mcLoc("item/generated"),
                    "layer0", FADED_GLASS.getId().withPrefix("block/")))
            .build().register();

    public static final BlockEntry<DoorBlock> FADED_DOOR = REGISTRATE
            .block("faded_door", p -> new DoorBlock(p, BlockSetType.BIRCH))
            .cnlang("失色之门").lang("Faded Door")
            .initialProperties(() -> Blocks.BIRCH_DOOR)
            .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
            .blockstate((ctx, provider) -> provider.doorBlockWithRenderType(ctx.get(),
                    provider.blockTexture(ctx.get()).withSuffix("_bottom"),
                    provider.blockTexture(ctx.get()).withSuffix("_top"), CUTOUT))
            .loot((table, block) -> table.add(block, table.createDoorTable(block)))
            .tag(BlockTags.WOODEN_DOORS, BlockTags.MINEABLE_WITH_AXE)
            .item(DoubleHighBlockItem::new).model((ctx, provider) -> provider.generated(ctx))
            .tag(ItemTags.WOODEN_DOORS).build().register();

    public static final BlockEntry<Block> FADED_BOOKSHELF = REGISTRATE
            .block("faded_bookshelf", Block::new)
            .cnlang("失色书架").lang("Faded Bookshelf")
            .initialProperties(() -> Blocks.BOOKSHELF)
            .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY))
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(), provider.models().cubeColumn(
                    ctx.getName(), provider.blockTexture(ctx.get()),
                    provider.blockTexture(FADED_DREAMWOOD_PLANKS.get()))))
            .tag(BlockTags.MINEABLE_WITH_AXE, BlockTags.ENCHANTMENT_POWER_PROVIDER)
            .item().build().register();

    public static final BlockEntry<Block> FIELD_BLACKSTONE = REGISTRATE
            .block("field_blackstone", Block::new)
            .cnlang("立场黑石").lang("Field Blackstone")
            .initialProperties(() -> Blocks.POLISHED_BLACKSTONE)
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get()))
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item().build().register();

    // 避难所专用，不生成独立物品；普通立场黑石仍可以回收。
    public static final BlockEntry<Block> SHELTER_BLACKSTONE = REGISTRATE
            .block("shelter_blackstone", Block::new)
            .cnlang("不可破坏的立场黑石").lang("Unbreakable Field Blackstone")
            .initialProperties(() -> Blocks.POLISHED_BLACKSTONE)
            .properties(p -> p.strength(-1.0F, 3600000.0F).pushReaction(PushReaction.BLOCK).noLootTable())
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(), provider.models()
                    .cubeAll(ctx.getName(), provider.blockTexture(FIELD_BLACKSTONE.get()))))
            .tag(BlockTags.WITHER_IMMUNE, BlockTags.DRAGON_IMMUNE)
            .register();

    public static final BlockEntry<PsionicPowerTriggerBlock> PSIONIC_POWER_TRIGGER = REGISTRATE
            .block("psionic_power_trigger", PsionicPowerTriggerBlock::new)
            .cnlang("灵能力量触发器").lang("Psionic Power Trigger")
            .initialProperties(() -> Blocks.POLISHED_BLACKSTONE)
            .blockstate((ctx, provider) -> {
                var variants = provider.getVariantBuilder(ctx.get());
                var texture = provider.blockTexture(ctx.get());
                var idle = provider.models().cubeAll(ctx.getName(), texture);
                var active = provider.models().cubeAll(ctx.getName() + "_active", texture.withSuffix("_active"));
                var ruin = provider.models().cubeAll(ctx.getName() + "_ruin", texture.withSuffix("_ruin"));
                for (int power : PsionicPowerTriggerBlock.POWER.getPossibleValues()) {
                    variants.partialState().with(PsionicPowerTriggerBlock.POWER, power)
                            .modelForState().modelFile(power == 0 ? idle : power == 13 ? ruin : active).addModel();
                }
            })
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item().build().register();

    public static final BlockEntry<ForgottenLanternBlock> FORGOTTEN_LANTERN = REGISTRATE
            .block("forgotten_lantern", ForgottenLanternBlock::new)
            .cnlang("遗忘灯笼").lang("Forgotten Lantern")
            .initialProperties(() -> Blocks.LANTERN)
            .properties(p -> p.mapColor(MapColor.SNOW).lightLevel(s -> s.getValue(ForgottenLanternBlock.LIT) ? 15 : 0))
            .blockstate((ctx, provider) -> {
                var variants = provider.getVariantBuilder(ctx.get());
                for (boolean hanging : new boolean[] { false, true }) {
                    var model = provider.models().withExistingParent(ctx.getName() + (hanging ? "_hanging" : ""),
                            provider.mcLoc("block/template_" + (hanging ? "hanging_" : "") + "lantern"))
                            .texture("lantern", provider.blockTexture(ctx.get())).renderType(CUTOUT);
                    variants.partialState().with(ForgottenLanternBlock.HANGING, hanging)
                            .modelForState().modelFile(model).addModel();
                }
            })
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item().model((ctx, provider) -> provider.generated(ctx)).build().register();

    public static final BlockEntry<Block> FORGOTTEN_PATH = REGISTRATE
            .block("forgotten_path", Block::new)
            .cnlang("遗忘土径").lang("Forgotten Path")
            .initialProperties(() -> Blocks.DIRT)
            .properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY).sound(SoundType.GRASS))
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(), provider.models().cubeBottomTop(
                    ctx.getName(), provider.blockTexture(ctx.get()).withSuffix("_side"),
                    provider.blockTexture(ctx.get()).withSuffix("_bottom"),
                    provider.blockTexture(ctx.get()).withSuffix("_top"))))
            .tag(BlockTags.MINEABLE_WITH_SHOVEL, BlockTags.DIRT)
            .item().build().register();

    public static final BlockEntry<IridescentClusterBlock> IRIDESCENT_CLUSTER = REGISTRATE
            .block("iridescent_cluster", IridescentClusterBlock::new)
            .cnlang("虹彩晶簇").lang("Iridescent Cluster")
            .initialProperties(() -> Blocks.AMETHYST_CLUSTER)
            .properties(p -> p.noCollission().noOcclusion().randomTicks()
                    .lightLevel(s -> 3 + s.getValue(IridescentClusterBlock.AGE) * 3))
            .blockstate((ctx, provider) -> {
                for (int age = 0; age <= 2; age++) {
                    String name = ctx.getName() + (age == 2 ? "" : "_" + age);
                    provider.getVariantBuilder(ctx.get()).partialState().with(IridescentClusterBlock.AGE, age)
                            .modelForState().modelFile(provider.models().cross(name, CTNHMana.id("block/" + name))
                                    .renderType(TRANSLUCENT))
                            .addModel();
                }
            })
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            // 沿用原物品 ID，晶体和晶簇分别使用物品名与方块名。种下时使用默认的晶芽状态。
            .item(ItemNameBlockItem::new)
            .lang("Iridescent Crystal")
            .model((ctx, provider) -> provider.generated(ctx, CTNHMana.id("item/iridescent_crystal")))
            .build().register();

    public static final BlockEntry<CactusBlock> CAMOUFLAGE_CACTUS = REGISTRATE
            .block("camouflage_cactus", CMBlocks::camouflageCactus)
            .cnlang("迷彩仙人掌").lang("Camouflage Cactus")
            .initialProperties(() -> Blocks.CACTUS)
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(),
                    provider.models().withExistingParent(ctx.getName(), provider.mcLoc("block/cactus"))
                            .texture("particle", provider.blockTexture(ctx.get()))
                            .texture("side", provider.blockTexture(ctx.get()))
                            .texture("top", CTNHMana.id("block/camouflage_cactus_top"))
                            .texture("bottom", CTNHMana.id("block/camouflage_cactus_bottom")).renderType(CUTOUT)))
            .item().build().register();

    private static CactusBlock camouflageCactus(BlockBehaviour.Properties properties) {
        return new CactusBlock(properties) {

            @Override
            public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
                return DestructionSeason.harvest(builder.getLevel(), super.getDrops(state, builder),
                        asItem(), CMItems.SHROUD_CACTUS_FRUIT.get());
            }

            // Forge 只为原版仙人掌特判同种叠生，补上迷彩仙人掌自身，其余条件沿用原版。
            @Override
            public boolean canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction facing,
                                           IPlantable plant) {
                return facing == Direction.UP && plant == this ||
                        super.canSustainPlant(state, level, pos, facing, plant);
            }
        };
    }

    public static final BlockEntry<Block> ERODED_ELVEN_GRASS_BLOCK = REGISTRATE
            .block("eroded_elven_grass_block", Block::new)
            .cnlang("被侵蚀的精灵草方块")
            .lang("Eroded Elven Grass Block")
            .initialProperties(() -> Blocks.DIRT)
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(), provider.models()
                    .getExistingFile(CTNHMana.id("block/elven_grass_block_ruin"))))
            .loot((table, block) -> table.dropOther(block, ELVEN_GRASS_BLOCK.get()))
            .tag(BlockTags.MINEABLE_WITH_SHOVEL, BlockTags.DEAD_BUSH_MAY_PLACE_ON)
            .item().model((ctx, provider) -> provider.withExistingParent(ctx.getName(),
                    CTNHMana.id("block/elven_grass_block_ruin")))
            .build().register();

    public static final BlockEntry<Block> WITHERED_ELVEN_GRASS_BLOCK = REGISTRATE
            .block("withered_elven_grass_block", Block::new)
            .cnlang("枯萎的精灵草方块")
            .lang("Withered Elven Grass Block")
            .initialProperties(() -> Blocks.DIRT)
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(), provider.models().cubeBottomTop(
                    ctx.getName(), provider.blockTexture(ctx.get()).withSuffix("_side"),
                    provider.blockTexture(Blocks.DIRT), provider.blockTexture(ctx.get()).withSuffix("_top"))))
            .loot((table, block) -> table.dropOther(block, block))
            .tag(BlockTags.MINEABLE_WITH_SHOVEL, BlockTags.DEAD_BUSH_MAY_PLACE_ON)
            .item().build().register();

    public static final BlockEntry<BushBlock> VOID_GRASS = REGISTRATE
            .block("void_grass", CMBlocks::voidGrass)
            .cnlang("空无草")
            .lang("Void Grass")
            .initialProperties(() -> Blocks.GRASS)
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT))
            .item().model(GTModels::rubberTreeSaplingModel).build()
            .register();

    private static BushBlock voidGrass(BlockBehaviour.Properties properties) {
        return new BushBlock(properties) {

            // 荒野的两种草皮都不属于普通泥土，单独允许空无草在其上扎根。
            @Override
            protected boolean mayPlaceOn(BlockState soil, BlockGetter level, BlockPos pos) {
                return soil.is(ERODED_ELVEN_GRASS_BLOCK.get()) || soil.is(WITHERED_ELVEN_GRASS_BLOCK.get()) ||
                        super.mayPlaceOn(soil, level, pos);
            }
        };
    }

    public static final BlockEntry<RotatedPillarBlock> WORLD_TREE_LOG = worldWood("world_tree_log", "世界树原木",
            "World Tree Log");
    public static final BlockEntry<RotatedPillarBlock> WORLD_TREE_ROOT = worldWood("world_tree_root", "世界树根",
            "World Tree Root");
    public static final BlockEntry<Block> WORLD_TREE_LEAVES = worldLeaves("world_tree_leaves", "世界树叶",
            "World Tree Leaves", Block::new, 10);
    public static final BlockEntry<RotatedPillarBlock> SCORCHED_WORLD_TREE_LOG = worldWood("scorched_world_tree_log",
            "烧灼的世界树原木", "Scorched World Tree Log", 3);
    public static final BlockEntry<RotatedPillarBlock> SCORCHED_WORLD_TREE_ROOT = worldWood("scorched_world_tree_root",
            "烧灼的世界树根", "Scorched World Tree Root");
    public static final BlockEntry<Block> SCORCHED_WORLD_TREE_LEAVES = worldLeaves("scorched_world_tree_leaves",
            "烧灼的世界树叶", "Scorched World Tree Leaves",
            GlowingWorldLeavesBlock::scorched, 10);
    public static final BlockEntry<RotatedPillarBlock> CORRODED_WORLD_TREE_LOG = worldWood("corroded_world_tree_log",
            "被腐蚀的世界树原木", "Corroded World Tree Log");
    public static final BlockEntry<RotatedPillarBlock> CORRODED_WORLD_TREE_ROOT = worldWood("corroded_world_tree_root",
            "被腐蚀的世界树根", "Corroded World Tree Root");
    public static final BlockEntry<Block> CORRODED_WORLD_TREE_LEAVES = worldLeaves("corroded_world_tree_leaves",
            "被腐蚀的世界树叶", "Corroded World Tree Leaves",
            GlowingWorldLeavesBlock::corroded, 10);

    private static BlockEntry<RotatedPillarBlock> worldWood(String name, String cn, String en) {
        return worldWood(name, cn, en, 0);
    }

    private static BlockEntry<RotatedPillarBlock> worldWood(String name, String cn, String en, int light) {
        // 使用不可燃的下界木属性，避免从橡木复制熔岩引燃标记。原木与根不加入可燃木材标签。
        return REGISTRATE.block(name, RotatedPillarBlock::new).cnlang(cn).lang(en)
                .initialProperties(() -> Blocks.WARPED_STEM)
                .properties(p -> p.sound(SoundType.WOOD).mapColor(
                        state -> state.getValue(RotatedPillarBlock.AXIS).isVertical() ? MapColor.WOOD : MapColor.PODZOL)
                        .lightLevel(state -> light))
                .blockstate((ctx, provider) -> provider.axisBlock(ctx.get(), provider.blockTexture(ctx.get()),
                        CTNHMana.id("block/" + name + "_top")))
                .tag(BlockTags.MINEABLE_WITH_AXE)
                .item().build().register();
    }

    // 巨型树冠远超原版树叶的距离上限，使用固定叶块，不触发距离更新和随机枯萎。
    private static BlockEntry<Block> worldLeaves(String name, String cn, String en,
                                                 NonNullFunction<BlockBehaviour.Properties, Block> factory, int light) {
        return REGISTRATE.block(name, factory).cnlang(cn).lang(en)
                .initialProperties(() -> Blocks.WARPED_WART_BLOCK)
                .properties(p -> p.mapColor(MapColor.PLANT).strength(0.2F).sound(SoundType.GRASS).noOcclusion()
                        .pushReaction(PushReaction.DESTROY).isValidSpawn((state, level, pos, type) -> false)
                        .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)
                        .isRedstoneConductor((state, level, pos) -> false).lightLevel(state -> light)
                        .emissiveRendering((state, level, pos) -> light > 0))
                .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(),
                        provider.models().cubeAll(name, provider.blockTexture(ctx.get())).renderType(CUTOUT_MIPPED)))
                .tag(BlockTags.MINEABLE_WITH_HOE)
                .item().build().register();
    }

    public static final BlockEntry<Block> WORLD_TREE_HEART = REGISTRATE
            .block("world_tree_heart", CMBlocks::worldTreeHeart)
            .cnlang("世界树之心").lang("Heart of the World Tree")
            // 树心没有 AXIS 属性，不能复用原木依赖轴向的地图颜色函数。
            .initialProperties(() -> Blocks.WARPED_PLANKS)
            .properties(p -> p.mapColor(MapColor.WOOD).sound(SoundType.WOOD)
                    .noOcclusion().lightLevel(s -> 15).pushReaction(PushReaction.BLOCK))
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(),
                    provider.models().getExistingFile(CTNHMana.id("block/world_tree_heart"))))
            .tag(BlockTags.MINEABLE_WITH_AXE)
            .item().model((ctx, provider) -> provider.withExistingParent(ctx.getName(),
                    CTNHMana.id("block/world_tree_heart")))
            .build().register();

    private static Block worldTreeHeart(BlockBehaviour.Properties properties) {
        return new Block(properties) {

            @Override
            public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
                return Block.box(1, 1, 1, 15, 15, 15);
            }
        };
    }

    public static final BlockEntry<DreamSaplingBlock> DREAM_SAPLING = REGISTRATE
            .block("dream_sapling", DreamSaplingBlock::new)
            .cnlang("梦之木树苗")
            .lang("Dream Sapling")
            .initialProperties(() -> Blocks.SPRUCE_SAPLING)
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT))
            .tag(BlockTags.SAPLINGS)
            .item().model(GTModels::rubberTreeSaplingModel).tag(ItemTags.SAPLINGS).build()
            .register();

    public static final BlockEntry<LeavesBlock> DREAM_LEAVES = REGISTRATE
            .block("dream_leaves", LeavesBlock::new)
            .cnlang("梦之叶")
            .lang("Dream Leaves")
            .initialProperties(() -> Blocks.SPRUCE_LEAVES)
            // 彩虹由贴图自身插值，避免群系草木色把亮部染绿。
            .blockstate((ctx, provider) -> provider.simpleBlock(ctx.get(),
                    provider.models().cubeAll(ctx.getName(), provider.blockTexture(ctx.get()))
                            .renderType(CUTOUT_MIPPED)))
            .loot((table, block) -> table.add(block,
                    table.createLeavesDrops(block, DREAM_SAPLING.get(),
                            new float[] { 0.05F, 0.0625F, 0.083333336F, 0.1F })))
            .tag(BlockTags.LEAVES, BlockTags.MINEABLE_WITH_HOE)
            .item().tag(ItemTags.LEAVES).build()
            .register();

    public static final BlockEntry<RitualCrownBlock> RITUAL_CROWN = REGISTRATE
            .block("ritual_crown", RitualCrownBlock::new)
            .cnlang("元素共鸣仪式台上部")
            .lang("Elemental Ritual Crown")
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK))
            .blockstate((ctx, prov) -> {})
            .loot((provider, block) -> {})
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .register();

    public static final BlockEntry<InstrumentCrystalBlock> INSTRUMENT_CRYSTAL = REGISTRATE
            .block("instrument_crystal", InstrumentCrystalBlock::new)
            .cnlang("器具水晶").lang("Instrument Crystal")
            .initialProperties(() -> Blocks.AMETHYST_BLOCK)
            .properties(p -> p.noOcclusion().lightLevel(s -> s.getValue(InstrumentCrystalBlock.LIGHT)))
            .blockstate((ctx, prov) -> {})
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item(BlockItem::new).model((ctx, prov) -> {}).build().register();

    public static final BlockEntry<ElementRelayBlock> ELEMENT_RELAY = REGISTRATE
            .block("element_relay", ElementRelayBlock::new)
            .cnlang("元素能量中继节点")
            .lang("Elemental Energy Relay")
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.noOcclusion().pushReaction(PushReaction.BLOCK))
            .blockstate((ctx, prov) -> {})
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item(BlockItem::new)
            .model((ctx, prov) -> {})
            .build().register();

    public static final BlockEntry<FlowerBoxBlock> FLOWER_BOX = REGISTRATE
            .block("flower_box", FlowerBoxBlock::new)
            .cnlang("花格箱")
            .lang("Elemental Flower Box")
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.noOcclusion().pushReaction(PushReaction.BLOCK))
            .blockstate((ctx, prov) -> {})
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item(BlockItem::new)
            .model((ctx, prov) -> {})
            .build().register();

    public static final BlockEntry<RuneStandBlock> RUNE_STAND = REGISTRATE
            .block("rune_stand", RuneStandBlock::new)
            .cnlang("符文支架")
            .lang("Rune Stand")
            .initialProperties(() -> Blocks.STONE)
            .properties(p -> p.noOcclusion().pushReaction(PushReaction.BLOCK))
            .blockstate((ctx, prov) -> {})
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item(BlockItem::new)
            .model((ctx, prov) -> {})
            .build().register();

    public static final BlockEntry<ElvenPlateBlock> ELVEN_PLATE = REGISTRATE
            .block("elven_plate", ElvenPlateBlock::new)
            .cnlang("精灵凝聚板")
            .lang("Elven Agglomeration Plate")
            .initialProperties(() -> Blocks.LAPIS_BLOCK)
            .properties(p -> p.noOcclusion())
            .blockstate((ctx, prov) -> {})
            .tag(BlockTags.MINEABLE_WITH_PICKAXE)
            .item(BlockItem::new)
            .model((ctx, prov) -> {})
            .build()
            .register();

    public static final BlockEntry<Block> LIVING_ROCK_CASING = createCasingBlock("living_rock_casing", "纯净机械方块",
            CTNHMana.id("block/casings/living_rock_casing"));
    public static final BlockEntry<Block> ZENITH_CASING_BLOCK = createCasingBlock(
            "zenith_casing", "天顶强化机械方块", CTNHMana.id("block/casings/zenith_casing"));
    public static final BlockEntry<Block> ELEMENTIUM_CASING = createCasingBlock(
            "elementium_casing", "源质钢机械外壳", CTNHMana.id("block/casings/elementium_casing"));
    public static final BlockEntry<Block> MANA_STEEL_CASING = createCasingBlock(
            "mana_steel_casing", "魔力钢机械外壳", CTNHMana.id("block/casings/mana_steel_casing"));
    public static final BlockEntry<Block> TERRA_STEEL_CASING = createCasingBlock(
            "terra_steel_casing", "泰拉钢机械外壳", CTNHMana.id("block/casings/terra_steel_casing"));
    public static final BlockEntry<Block> SOUL_LOCKING_CASING = createCasingBlock("soul_lock_blackcasing", "黑石锢魂外壳",
            CTNHMana.id("block/casings/soul_lock_blackcasing"));
    public static final BlockEntry<CoilBlock> SHROUD_MANA_COIL = createCoilBlock("虚境魔力线圈", CoilType.SHROUD_MANA);
    public static final BlockEntry<Block> ZENITH_EYE = REGISTRATE
            .block("zenith_eye", Block::new)
            .cnlang("§5天顶之眼")
            .initialProperties(() -> Blocks.IRON_BLOCK)
            .properties(p -> p.isValidSpawn((state, level, pos, ent) -> false))
            .blockstate((ctx, prov) -> {
                prov.simpleBlock(
                        ctx.getEntry(),
                        prov.models().getExistingFile(CTNHMana.id("block/zenith_eye")));
            })
            .tag(CustomTags.MINEABLE_WITH_WRENCH, BlockTags.MINEABLE_WITH_PICKAXE)
            .item(BlockItem::new)

            .build()
            .register();
    public static final BlockEntry<Block> FIELD_RESTRICTION_CASING = createCasingBlock(
            "field_restriction_casing", "虚境力场约束机械方块",
            CTNHMana.id("block/casings/depth_force_field_stabilizing_casing"));
    public static final BlockEntry<Block> AURA_CONVERGENCE_CASING = createCasingBlock("aura_convergence_casing",
            "立场汇聚机械方块", CTNHMana.id("block/casings/aura_convergence_block"));
    public static final BlockEntry<Block> ALF_STEEL_CASING = createCasingBlock(
            "alfsteel_casing", "精灵钢机械外壳", CTNHMana.id("block/casings/alfsteel_casing"));
    public static final BlockEntry<Block> ZENITH_CASING_GEARBOX = createCasingBlock(
            "zenith_casing_gearbox", "天顶强化魔力齿轮箱机械方块", CTNHMana.id("block/casings/gearbox/zenith_casing_gearbox"));
    public static final BlockEntry<Block> UNFADING_GARDEN_CASING = createCasingBlock("unfading_garden_casing", "不凋花园方块",
            CTNHMana.id("block/casings/unfading_garden_casing"));
    public static final BlockEntry<Block> FABRIC = createCasingBlock(
            "fabric", "魔力丝绸方块", CTNHMana.id("block/fabric"));
    public static final BlockEntry<Block> ELEMENTIUM_PIPE_CASING = createCasingBlock("elementium_pipe_casing",
            "源质钢管道机械方块",
            CTNHMana.id("block/casings/pipe/elementium_pipe_casing"));
    public static final BlockEntry<Block> ELEMENTIUM_NORMAL_FLUID_PIPE = createCasingBlock(
            "elementium_normal_fluid_pipe", "源质管道方块",
            CTNHMana.id("block/casings/pipe/elementium_normal_fluid_pipe"));
    public static final BlockEntry<Block> CASING_MANASTEEL_GEARBOX = createCasingBlock("mana_steel_gearbox_casing",
            "魔力钢齿轮箱方块",
            CTNHMana.id("block/casings/gearbox/mana_steel_gearbox_casing"));
    public static final BlockEntry<Block> QUASAR_ENERGY_STABILIZATION_CASING = createCasingBlock(
            "quasar_energy_stabilization_casing", "类星体能量稳定机械外壳",
            CTNHMana.id("block/casings/quasar_energy_stabilization_casing"));
    public static final BlockEntry<Block> TWISTED_FUSION_CASING = createCasingBlock("twisted_fusion_casing", "扭曲聚变外壳",
            CTNHMana.id("block/casings/twisted_fusion_casing"));
    public static final BlockEntry<Block> MANA_FUSION_CASING = createCasingBlock("mana_fusion_casing", "魔力聚变外壳",
            CTNHMana.id("block/casings/mana_fusion_casing"));
    public static final BlockEntry<Block> CASING_BLOOD = createCasingBlock(
            "blood_casing", "血染机械方块", CTNHMana.id("block/casings/blood_casing"));
    public static final BlockEntry<Block> DUSK_MECHANICAL_BLOCK = createCasingBlock(
            "dusk_mechanical_block", "薄暮机械方块", CTNHMana.id("block/altar/dusk_mechanical_block"));
    public static final BlockEntry<Block> ZENITH_WILL_MECHANICAL_BLOCK = createCasingBlock(
            "zenith_will_mechanical_block", "穹顶意志机械方块",
            CTNHMana.id("block/altar/zenith_will_mechanical_block"));
    public static final BlockEntry<Block> BLOOD_RITUAL_MECHANICAL_BLOCK = createCasingBlock(
            "blood_ritual_mechanical_block", "血祭机械方块",
            CTNHMana.id("block/altar/blood_ritual_mechanical_block"));
    public static final BlockEntry<Block> RITUAL_MECHANICAL_BLOCK = createCasingBlock(
            "ritual_mechanical_block", "仪祭机械方块", CTNHMana.id("block/altar/ritual_mechanical_block"));
    public static final BlockEntry<Block> RITUAL_COLUM_BLOCK = createCasingBlock(
            "ritual_colum_block", "仪祭基柱方块", CTNHMana.id("block/altar/ritual_mechanical_block"));
    public static final BlockEntry<Block> CASING_FORCE_FILED = createCasingBlock(
            "force_field_casing", "力场领域机械方块", CTNHMana.id("block/casings/force_field_casing"));
    public static final BlockEntry<Block> CASING_BLOODLOGIC = createCasingBlock(
            "bloodlogic_casing", "生命逻辑传感机械方块", CTNHMana.id("block/casings/bloodlogic_casing"));
    public static final BlockEntry<Block> ARCANE_CONSTRAINT_COATED_GLASS = createGlassCasingBlock(
            "arcane_resistance_coated_glass", "奥能约束覆层玻璃", CTNHMana.id("block/casings/arcane_resistance_coated_glass"),
            TRANSLUCENT);
    public static final BlockEntry<Block> ARCANE_SHIELDING_COATED_GLASS = createGlassCasingBlock(
            "arcane_shielding_coated_glass", "奥能屏蔽覆层玻璃", CTNHMana.id("block/casings/arcane_resistance_coated_glass"),
            CUTOUT_MIPPED);
    public static final BlockEntry<Block> ENHANCED_MANA_GLASS = createGlassCasingBlock(
            "enhanced_mana_glass", "强化魔力玻璃", CTNHMana.id("block/casings/enhanced_mana_glass"),
            TRANSLUCENT);
    public static final BlockEntry<Block> ARCANE_REACTOR_BLOCK = createCasingBlock(
            "arcane_reactor_block", "奥能反应堆覆层方块", CTNHMana.id("block/casings/arcane_reactor_block"));
    public static final BlockEntry<Block> ELEMENTAL_RADIATION_SUPPRESSION_BLOCK = createCasingBlock(
            "elemental_radiation_suppression_block", "元素辐射抑制方块",
            CTNHMana.id("block/casings/elemental_radiation_suppression_block"));
    public static final BlockEntry<Block> ARCANE_FLOW_ACCELERATED_CONDUIT_BLOCK = createCasingBlock(
            "arcane_flow_accelerated_conduit_block", "魔流束加速管道方块",
            CTNHMana.id("block/casings/arcane_flow_accelerated_conduit_block"));
    public static final BlockEntry<Block> ASTRAL_TELEPORTER_FRAME = createCasingBlock(
            "astral_teleporter_frame", "星辉传送门框架",
            CTNHMana.id("block/casings/astral_teleporter_frame"));
    public static final BlockEntry<Block> ASTRAL_BEACON_BLOCK = createCasingBlock(
            "astral_beacon_block", "星辉信标方块", CTNHMana.id("block/casings/astral_beacon_block"));
    public static final BlockEntry<Block> ELEMENTAL_CASING_GEARBOX = createCasingBlock(
            "elemental_casing_gearbox", "源质钢齿轮箱机械方块",
            CTNHMana.id("block/casings/gearbox/elemental_steel_gearbox_casing"));
    public static final BlockEntry<Block> ELF_STEEL_CASING_GEARBOX = createCasingBlock(
            "elf_steel_casing_gearbox", "精灵钢齿轮箱机械方块", CTNHMana.id("block/casings/gearbox/elf_steel_gearbox_casing"));
    public static final BlockEntry<Block> ORICHALCOS_STEEL_CASING_GEARBOX = createCasingBlock(
            "orichalcos_steel_casing_gearbox", "奥利哈钢齿轮箱机械方块",
            CTNHMana.id("block/casings/gearbox/orichalcos_gearbox_casing"));
    public static final BlockEntry<Block> DAMAGED_ORICHALCOS_FRAME = createFrameBlock(
            "damaged_orichalcos_frame", "破损的奥利哈框架",
            CTNHMana.id("block/casings/frames/damaged_orichalcos_frame"), CUTOUT_MIPPED);
    public static final BlockEntry<Block> DAMAGED_FIELD_RESTRICTION_CASING = createCasingBlock(
            "damaged_field_restriction_casing", "破损的虚境力场约束机械方块",
            CTNHMana.id("block/casings/damaged_field_restriction_casing"));
    public static final BlockEntry<Block> ORICHALCOS_FRAME = createFrameBlock(
            "orichalcos_frame", "奥利哈框架", CTNHMana.id("block/casings/frames/orichalcos_frame"),
            TRANSLUCENT);
    public static final BlockEntry<Block> ELEMENTIUM_FRAME = createFrameBlock(
            "elementium_frame", "源质钢框架", CTNHMana.id("block/casings/frames/elementium_frame"),
            TRANSLUCENT);
    public static final BlockEntry<Block> ALFSTEEL_FRAME = createFrameBlock(
            "alfsteel_frame", "精灵钢框架", CTNHMana.id("block/casings/frames/alfsteel_frame"),
            TRANSLUCENT);
    public static final BlockEntry<Block> MANA_STEEL_FRAME = createFrameBlock(
            "mana_steel_frame", "魔力钢框架", CTNHMana.id("block/casings/frames/mana_steel_frame"),
            TRANSLUCENT);
    public static final BlockEntry<Block> TERRA_STEEL_FRAME = createFrameBlock(
            "terra_steel_frame", "泰拉钢框架", CTNHMana.id("block/casings/frames/terra_steel_frame"),
            TRANSLUCENT);
    public static final BlockEntry<Block> SUPERNORMAL_MAGIC_CALCULATE_CORE = createCasingBlock(
            "supernormal_magic_calculate_core", "超因果奥术运算核心",
            CTNHMana.id("block/casings/supernormal_magic_calculate_casing"));
    public static final BlockEntry<Block> MANA_SHATTER_CORE = createCasingBlock(
            "mana_shatter_core", "魔力粉碎核心", CTNHMana.id("block/casings/core/mana_shatter_core"));
    public static final BlockEntry<Block> MANA_REFINEMENT_CORE = createCasingBlock(
            "mana_refinement_core", "魔力精细核心", CTNHMana.id("block/casings/core/mana_refinement_core"));
    public static final BlockEntry<Block> MANA_FORGE_CORE = createCasingBlock(
            "mana_forge_core", "魔力锻压核心", CTNHMana.id("block/casings/core/mana_forge_core"));
    public static final BlockEntry<Block> PURE_MAGIC_CALCULATE_CORE = createCasingBlock(
            "pure_magic_calculate_core", "纯净魔力计算核心", CTNHMana.id("block/casings/pure_magic_calculate_casing"));
    public static final BlockEntry<ForgeSpecialFlowerBlock> CONCERTO_ROSE = REGISTRATE
            .block("concerto_rose", properties -> new ForgeSpecialFlowerBlock(MobEffects.REGENERATION, 1,
                    BlockBehaviour.Properties.copy(Blocks.POPPY), () -> CMBlockEntities.CONCERTO_ROSE.get()))
            .cnlang("协奏玫瑰").lang("Concerto Rose")
            .initialProperties(() -> Blocks.POPPY)
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT_MIPPED))
            .item((block, props) -> (BlockItem) new TooltipsBlockItem(block, props, concertoRoseLang))
            .model(GTModels::rubberTreeSaplingModel)
            .build().register();

    public static final BlockEntry<ForgeSpecialFlowerBlock> DEMON_FLYTRAP = REGISTRATE
            .block("demon_flytrap",
                    properties -> new ForgeSpecialFlowerBlock(MobEffects.HARM, 20,
                            BlockBehaviour.Properties.copy(Blocks.POPPY), () -> CMBlockEntities.DEMON_FLYTRAP.get()))
            .cnlang("恶魔捕蝇草")
            .initialProperties(() -> Blocks.POPPY)
            .lang("Demon Flytrap")
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT_MIPPED))
            .item((block, props) -> (BlockItem) new TooltipsBlockItem(block, props, flyTrapLang))
            .model(GTModels::rubberTreeSaplingModel)
            .build()
            .register();
    public static final BlockEntry<ForgeSpecialFlowerBlock> BLOOD_ANTIARIS = REGISTRATE
            .block("blood_antiaris",
                    properties -> new ForgeSpecialFlowerBlock(MobEffects.HARM, 20,
                            BlockBehaviour.Properties.copy(Blocks.POPPY), () -> CMBlockEntities.BLOOD_ANTIARIS.get()))
            .cnlang("见血封喉")
            .initialProperties(() -> Blocks.POPPY)
            .lang("Blood Antiaris")
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT_MIPPED))
            .item()

            .model(GTModels::rubberTreeSaplingModel)
            .build()
            .register();
    public static final BlockEntry<ForgeSpecialFlowerBlock> CLOCKWORK_DANDELION = REGISTRATE
            .block("clockwork_dandelion", properties -> new ForgeSpecialFlowerBlock(MobEffects.MOVEMENT_SPEED, 20,
                    BlockBehaviour.Properties.copy(Blocks.POPPY), () -> CMBlockEntities.CLOCKWORK_DANDELION.get()))
            .cnlang("发条蒲公英").lang("Clockwork Dandelion")
            .initialProperties(() -> Blocks.POPPY)
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT_MIPPED))
            .item((block, props) -> (BlockItem) new TooltipsBlockItem(block, props, clockworkDandelionLang))
            .model(GTModels::rubberTreeSaplingModel)
            .build()
            .register();
    public static final BlockEntry<ForgeSpecialFlowerBlock> CRYSTAL_EPIPHYLLUM = REGISTRATE
            .block("crystal_epiphyllum", properties -> new ForgeSpecialFlowerBlock(MobEffects.GLOWING, 20,
                    BlockBehaviour.Properties.copy(Blocks.POPPY), () -> CMBlockEntities.CRYSTAL_EPIPHYLLUM.get()))
            .cnlang("蚀晶昙花").lang("Crystal Epiphyllum")
            .initialProperties(() -> Blocks.POPPY)
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT_MIPPED))
            .item((block, props) -> (BlockItem) new TooltipsBlockItem(block, props, crystalEpiphyllumLang))
            .model(GTModels::rubberTreeSaplingModel)
            .build()
            .register();
    public static final BlockEntry<ForgeSpecialFlowerBlock> BLACKVEIN_MARIGOLD = REGISTRATE
            .block("blackvein_marigold", properties -> new ForgeSpecialFlowerBlock(MobEffects.DIG_SPEED, 20,
                    BlockBehaviour.Properties.copy(Blocks.POPPY), () -> CMBlockEntities.BLACKVEIN_MARIGOLD.get()))
            .cnlang("黑脉金盏花")
            .initialProperties(() -> Blocks.POPPY)
            .lang("blackvein_marigold")
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT_MIPPED))
            .item((block, props) -> (BlockItem) new TooltipsBlockItem(block, props, blackVeinFlowerLang))
            .model(GTModels::rubberTreeSaplingModel)
            .build()
            .register();
    public static final BlockEntry<ForgeSpecialFlowerBlock> SEMPER_AUGUSTUS = REGISTRATE
            .block("semper_augustus",
                    properties -> new ForgeSpecialFlowerBlock(MobEffects.DIG_SPEED, 20,
                            BlockBehaviour.Properties.copy(Blocks.POPPY), () -> CMBlockEntities.SEMPER_AUGUSTUS.get()))
            .cnlang("§6永远的奥古斯都")
            .initialProperties(() -> Blocks.POPPY)
            .lang("blackvein_marigold")
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT_MIPPED))
            .item((block, props) -> (BlockItem) new TooltipsBlockItem(block, props, tulpenmanieFlowerLang))
            .model(GTModels::rubberTreeSaplingModel)
            .build()
            .register();
    public static final BlockEntry<ForgeSpecialFlowerBlock> PARAROSIA = REGISTRATE
            .block("pararosia",
                    properties -> new ForgeSpecialFlowerBlock(MobEffects.DIG_SPEED, 20,
                            BlockBehaviour.Properties.copy(Blocks.POPPY), () -> CMBlockEntities.PARAROSIA.get()))
            .cnlang("迷心蔷薇")
            .initialProperties(() -> Blocks.POPPY)
            .lang("ParaRosia")
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT_MIPPED))
            .item((block, props) -> (BlockItem) new TooltipsBlockItem(block, props, ParaRosiaLang))
            .model(GTModels::rubberTreeSaplingModel)
            .build()
            .register();
    public static final BlockEntry<ForgeSpecialFlowerBlock> ANATTA_LOTUS = REGISTRATE
            .block("anatta_lotus",
                    properties -> new ForgeSpecialFlowerBlock(MobEffects.DIG_SPEED, 20,
                            BlockBehaviour.Properties.copy(Blocks.POPPY), () -> CMBlockEntities.ANATTA_LOTUS.get()))
            .cnlang("焚我莲")
            .initialProperties(() -> Blocks.POPPY)
            .lang("Anatta Lotus")
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT_MIPPED))
            .item((block, props) -> (BlockItem) new TooltipsBlockItem(block, props, burnMeLotusLang))
            .model(GTModels::rubberTreeSaplingModel)
            .build()
            .register();
    public static final BlockEntry<ForgeSpecialFlowerBlock> GENETHISTLE = REGISTRATE
            .block("genethistle",
                    properties -> new ForgeSpecialFlowerBlock(MobEffects.DIG_SPEED, 20,
                            BlockBehaviour.Properties.copy(Blocks.POPPY), () -> CMBlockEntities.GENETHISTLE.get()))
            .cnlang("创世蓟")
            .initialProperties(() -> Blocks.POPPY)
            .lang("Genethistle")
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT_MIPPED))
            .item((block, props) -> (BlockItem) new TooltipsBlockItem(block, props, genethistleLang))
            .model(GTModels::rubberTreeSaplingModel)
            .build()
            .register();
    public static final BlockEntry<Block> Tulpenmanie = REGISTRATE
            .block("tulpenmanie", Block::new)
            .cnlang("§8泡沫郁金香")
            .initialProperties(() -> Blocks.POPPY)
            .lang("tulpenmanie")
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT_MIPPED))
            .item((block, props) -> (BlockItem) new TooltipsBlockItem(block, props, bubleFlowerLang))
            .model(GTModels::rubberTreeSaplingModel)
            .build()
            .register();
    public static final BlockEntry<WitherAconiteTrapBlock> WITHER_ACONITE_TRAP = REGISTRATE
            .block("wither_aconite_trap", WitherAconiteTrapBlock::new)
            .cnlang("恶意凋零菟葵")
            .lang("Malicious Wither Aconite")
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT_MIPPED))
            .properties(p -> p.noCollission().noOcclusion().instabreak()
                    .pushReaction(PushReaction.BLOCK)
                    .isValidSpawn((state, level, pos, ent) -> false))
            .register();

    public static final BlockEntry<Block> PURE_LOGIC_CASING = createCasingBlock("pure_logic_casing", "纯净魔力逻辑传输方块",
            CTNHMana.id("block/casings/pure_logic_casing"));
    public static final BlockEntry<Block> RUNE_CARRIER_BLOCK = createCasingBlock(
            "rune_carrier_block", "符文载体方块", CTNHMana.id("block/casings/runictexture/rune_stone_0"));
    public static final BlockEntry<RuneBlock> WINTER_RUNE_STONE = createRuneBlock(
            "winter_rune_stone", "冬之符文石", CTNHMana.id("block/casings/runictexture/rune_stone_1"));
    public static final BlockEntry<RuneBlock> MANA_RUNE_STONE = createRuneBlock(
            "mana_rune_stone", "魔力符文石", CTNHMana.id("block/casings/runictexture/rune_stone_2"));
    public static final BlockEntry<RuneBlock> SIN_GLUTTONY_RUNE_STONE = createRuneBlock(
            "sin_gluttony_rune_stone", "暴食符文石", CTNHMana.id("block/casings/runictexture/rune_stone_3"));
    public static final BlockEntry<RuneBlock> SIN_PRIDE_RUNE_STONE = createRuneBlock(
            "sin_pride_rune_stone", "傲慢符文石", CTNHMana.id("block/casings/runictexture/rune_stone_4"));
    public static final BlockEntry<RuneBlock> SIN_WRATH_RUNE_STONE = createRuneBlock(
            "sin_wrath_rune_stone", "暴怒符文石", CTNHMana.id("block/casings/runictexture/rune_stone_5"));
    public static final BlockEntry<RuneBlock> FIRE_RUNE_STONE = createRuneBlock(
            "fire_rune_stone", "火之符文石", CTNHMana.id("block/casings/runictexture/rune_stone_6"));
    public static final BlockEntry<RuneBlock> AUTUMN_RUNE_STONE = createRuneBlock(
            "autumn_rune_stone", "秋之符文石", CTNHMana.id("block/casings/runictexture/rune_stone_7"));
    public static final BlockEntry<RuneBlock> EARTH_RUNE_STONE = createRuneBlock(
            "earth_rune_stone", "地之符文石", CTNHMana.id("block/casings/runictexture/rune_stone_8"));
    public static final BlockEntry<RuneBlock> SIN_GREED_RUNE_STONE = createRuneBlock(
            "sin_greed_rune_stone", "贪婪符文石", CTNHMana.id("block/casings/runictexture/rune_stone_9"));
    public static final BlockEntry<RuneBlock> SUMMER_RUNE_STONE = createRuneBlock(
            "summer_rune_stone", "夏之符文石", CTNHMana.id("block/casings/runictexture/rune_stone_10"));
    public static final BlockEntry<RuneBlock> WIND_RUNE_STONE = createRuneBlock(
            "wind_rune_stone", "风之符文石", CTNHMana.id("block/casings/runictexture/rune_stone_11"));
    public static final BlockEntry<RuneBlock> WATER_RUNE_STONE = createRuneBlock(
            "water_rune_stone", "水之符文石", CTNHMana.id("block/casings/runictexture/rune_stone_12"));
    public static final BlockEntry<RuneBlock> SIN_ENVY_RUNE_STONE = createRuneBlock(
            "sin_envy_rune_stone", "嫉妒符文石", CTNHMana.id("block/casings/runictexture/rune_stone_13"));
    public static final BlockEntry<RuneBlock> SIN_LUST_RUNE_STONE = createRuneBlock(
            "sin_lust_rune_stone", "欲望符文石", CTNHMana.id("block/casings/runictexture/rune_stone_14"));
    public static final BlockEntry<RuneBlock> SPRING_RUNE_STONE = createRuneBlock(
            "spring_rune_stone", "春之符文石", CTNHMana.id("block/casings/runictexture/rune_stone_15"));
    public static final BlockEntry<RuneBlock> SIN_SLOTH_RUNE_STONE = createRuneBlock(
            "sin_sloth_rune_stone", "懒惰符文石", CTNHMana.id("block/casings/runictexture/rune_stone_16"));
    public static final BlockEntry<Block> RUNE_STONE_PERFECT = createCasingBlock(
            "rune_stone_perfect", "完美的符文石", CTNHMana.id("block/casings/runictexture/rune_stone_perfect"));

    // 扭曲线圈方块
    public static final BlockEntry<ActiveBlock> REALITY_TWISTED_COIL = createActiveCasing(
            "reality_twisted_coil", "现实扭曲线圈", "block/coil/reality_twisted_coil");
    public static final BlockEntry<ActiveBlock> DIMENSION_TWISTED_COIL = createActiveCasing(
            "dimension_twisted_coil", "维度扭曲线圈", "block/coil/dimension_twisted_coil");
    public static final BlockEntry<ActiveBlock> MATERIAL_TWISTED_COIL = createActiveCasing(
            "material_twisted_coil", "物质扭曲线圈", "block/coil/material_twisted_coil");
    public static final BlockEntry<ActiveBlock> TERMINAL_TWISTED_COIL = createActiveCasing(
            "terminal_twisted_coil", "终末扭曲线圈", "block/coil/terminal_twisted_coil");
    public static final BlockEntry<ActiveBlock> AURA_FROZEN_COIL = createActiveCasing(
            "aura_frozen_coil", "立场冰封线圈", "block/flux/aura_frozen_coil");

    // 2.17 方块（材质路径 block/casings/）
    public static final BlockEntry<Block> ARCANE_LASER_CONDUIT_BLOCK = createCasingBlock(
            "arcane_laser_conduit_block", "奥能激光传导方块", CTNHMana.id("block/casings/arcane_laser_conduit"));
    public static final BlockEntry<ActiveBlock> MANA_COMPRESSED_CORE = createActiveCasing(
            "mana_compressed_core", "魔力压缩核心", "block/coil/mana_compressed_core");
    public static final BlockEntry<Block> ARCANE_ENERGY_LASER_TOWER = createCasingBlock(
            "arcane_energy_laser_tower", "奥能能量激光塔", CTNHMana.id("block/casings/arcane_energy_tower"));

    /** 恶意凋零菟葵（凋灵兔葵投掷物/追缉冲刺落点生成）：悬浮、挖掉不掉落、30 秒后爆炸 */
}
