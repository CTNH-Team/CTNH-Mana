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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.GlassBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.MossBlock;
import net.minecraft.world.level.block.WaterlilyBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.client.model.generators.ModelFile;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.blocks.CoilType;
import com.magicbee.ctnhmana.common.blocks.DreamSaplingBlock;
import com.magicbee.ctnhmana.common.blocks.ElementRelayBlock;
import com.magicbee.ctnhmana.common.blocks.ElvenBerriesBlock;
import com.magicbee.ctnhmana.common.blocks.ElvenPlateBlock;
import com.magicbee.ctnhmana.common.blocks.DoubleWaterPlantBlock;
import com.magicbee.ctnhmana.common.blocks.FlowerBoxBlock;
import com.magicbee.ctnhmana.common.blocks.FrameBlock;
import com.magicbee.ctnhmana.common.blocks.GlimmerGrassBlock;
import com.magicbee.ctnhmana.common.blocks.PixieHomeBlock;
import com.magicbee.ctnhmana.common.blocks.RuneBlock;
import com.magicbee.ctnhmana.common.blocks.RuneStandBlock;
import com.magicbee.ctnhmana.common.blocks.RitualCrownBlock;
import com.magicbee.ctnhmana.common.blocks.WitherAconiteTrapBlock;
import com.magicbee.ctnhmana.common.item.TooltipsBlockItem;
import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateBlockstateProvider;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullBiConsumer;
import com.tterrag.registrate.util.nullness.NonNullFunction;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import vazkii.botania.common.block.BotaniaBlocks;
import vazkii.botania.forge.block.ForgeSpecialFlowerBlock;

import static com.magicbee.ctnhmana.CTNHMana.REGISTRATE;
import static com.magicbee.ctnhmana.data.lang.ChineseLangHandler.*;

public class CMBlocks {

    // Forge 从烘焙模型读取渲染层，数据生成和服务端注册均无需加载客户端 RenderType。
    private static final String CUTOUT = "minecraft:cutout";
    private static final String CUTOUT_MIPPED = "minecraft:cutout_mipped";
    private static final String TRANSLUCENT = "minecraft:translucent";

    private static void crossModel(DataGenContext<Block, ? extends Block> ctx, RegistrateBlockstateProvider provider,
                                   String layer) {
        provider.simpleBlock(ctx.getEntry(), provider.models().cross(ctx.getName(), provider.blockTexture(ctx.getEntry()))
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
                    CTNHMana.id("block/pixie_home"))).build().register();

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
                    .modelFile(provider.models().cross(model, CTNHMana.id("block/" + model)).renderType(CUTOUT)).addModel();
        }
    }

    private static LootTable.Builder berryDrops(Block block) {
        return LootTable.lootTable().withPool(LootPool.lootPool()
                .add(LootItem.lootTableItem(ELVEN_BERRIES.get()))
                .when(ExplosionCondition.survivesExplosion())
                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block)
                        .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(CaveVines.BERRIES, true))));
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

    public static final BlockEntry<BushBlock> ELVEN_ALOE = REGISTRATE
            .block("elven_aloe", CMBlocks::decorativePlant)
            .cnlang("精灵芦荟")
            .lang("Elven Aloe")
            .initialProperties(() -> Blocks.BLUE_ORCHID)
            .blockstate((ctx, provider) -> crossModel(ctx, provider, CUTOUT))
            .item().model(GTModels::rubberTreeSaplingModel).build()
            .register();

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
                    ResourceLocation.fromNamespaceAndPath("botania", "block/hydroangeas"))).build()
            .register();

    private static BushBlock decorativePlant(BlockBehaviour.Properties properties) {
        return new BushBlock(properties) {};
    }

    private static void doublePlantModels(DataGenContext<Block, ? extends Block> ctx, RegistrateBlockstateProvider provider) {
        var builder = provider.getVariantBuilder(ctx.get());
        for (var half : DoubleBlockHalf.values()) {
            String name = ctx.getName() + "_" + half.getSerializedName();
            builder.partialState().with(DoublePlantBlock.HALF, half).modelForState()
                    .modelFile(provider.models().cross(name, CTNHMana.id("block/" + name)).renderType(CUTOUT)).addModel();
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
                    CTNHMana.id("block/elven_grass_block_ruin"))).build().register();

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

            // 侵蚀草地不属于普通泥土，单独允许空无草在其上扎根。
            @Override
            protected boolean mayPlaceOn(BlockState soil, BlockGetter level, BlockPos pos) {
                return soil.is(ERODED_ELVEN_GRASS_BLOCK.get()) || super.mayPlaceOn(soil, level, pos);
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
                    table.createLeavesDrops(block, DREAM_SAPLING.get(), new float[] { 0.05F, 0.0625F, 0.083333336F, 0.1F })))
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
