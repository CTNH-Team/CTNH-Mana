package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.IQuadTransformer;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.registry.CMBlocks;
import org.jetbrains.annotations.Nullable;
import vazkii.botania.common.block.BotaniaBlocks;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 仅替换世界中的方块面，背包物品、原木朝向、树叶距离与含水状态保持不变。 */
public final class DreamTreeModel extends BakedModelWrapper<BakedModel> {

    private static final ResourceLocation PURPLE = CTNHMana.id("block/dream_leaves_ruin");
    private static final ResourceLocation GRASS = CTNHMana.id("block/elven_grass_block_ruin");
    private static final ResourceLocation SNOWY_GRASS = GRASS.withSuffix("_snow");
    private static final ResourceLocation SHORT_GRASS = CTNHMana.id("block/grass_ruin");
    private static final ResourceLocation TALL_GRASS = CTNHMana.id("block/tall_grass_ruin");
    private static final ResourceLocation GLIMMER_GRASS = CTNHMana.id("block/glimmer_grass_ruin");
    private static final ResourceLocation PETALS = CTNHMana.id("block/ruin_rainbow_petals");
    private static final ResourceLocation FLOWER = CTNHMana.id("block/ruin_flower");
    private static final ResourceLocation SHINY = CTNHMana.id("block/ruin_shiny_flower");
    private static final ResourceLocation TALL = CTNHMana.id("block/ruin_double_flower");
    private static final ResourceLocation POTTED = CTNHMana.id("block/ruin_potted_flower");
    private static final ResourceLocation POTTED_SHINY = CTNHMana.id("block/ruin_potted_shiny_flower");
    private static final ResourceLocation MUSHROOM = CTNHMana.id("block/ruin_mushroom");
    private static final ResourceLocation POTTED_MUSHROOM = CTNHMana.id("block/ruin_potted_mushroom");
    private static final ResourceLocation LIVINGROCK = CTNHMana.id("block/eroded_livingrock");
    private static final ResourceLocation SOIL = CTNHMana.id("block/ruin_enchanted_soil");
    private static final ResourceLocation MOUNTAIN = CTNHMana.id("block/ruin_mountain_stone");
    private static final ResourceLocation SAND = CTNHMana.id("block/ruin_iridescent_sand");
    private static final ResourceLocation SANDSTONE = CTNHMana.id("block/ruin_iridescent_sandstone");
    private static final ResourceLocation CACTUS = CTNHMana.id("block/ruin_camouflage_cactus");
    private static final ResourceLocation FADED_WOOD = CTNHMana.id("block/ruin_faded_dreamwood");
    private static final ResourceLocation FADED_STONE = CTNHMana.id("block/ruin_faded_stone");
    private static final ResourceLocation FADED_GLASS = CTNHMana.id("block/ruin_faded_glass");
    private static final ResourceLocation FADED_FLOWER = CTNHMana.id("block/ruin_faded_mystical_flower");
    private static final ResourceLocation SPARKLING_GRASS = CTNHMana.id("block/sparkling_grass_ruin");
    private static final ResourceLocation REED = CTNHMana.id("block/elven_reed_ruin");
    private static final ResourceLocation ALOE = CTNHMana.id("block/ruin_elven_aloe");
    private static final ResourceLocation MOSS = CTNHMana.id("block/ruin_glimmering_moss");
    private static final ResourceLocation LILY = CTNHMana.id("block/ruin_oasis_lily");
    private static final ResourceLocation BERRIES = CTNHMana.id("block/ruin_elven_berries");
    private static final ResourceLocation VINES = CTNHMana.id("block/ruin_elven_vines");
    private static final ModelProperty<Boolean> HAS_EYE = new ModelProperty<>();
    private static volatile WeakReference<ClientLevel> ruinedLevel = new WeakReference<>(null);

    private final BakedModel alternate;
    private final boolean log;
    private final Map<BakedQuad, List<BakedQuad>> purpleFaces;

    private final boolean retexture;

    private DreamTreeModel(BakedModel original, BakedModel alternate, boolean log, boolean retexture) {
        super(original);
        this.alternate = alternate;
        this.log = log;
        this.retexture = retexture;
        this.purpleFaces = log || retexture ? new ConcurrentHashMap<>() : Map.of();
    }

    private static ResourceLocation eye(Direction.Axis axis) {
        return CTNHMana.id("block/dream_log_eye_" + axis.getSerializedName());
    }

    public static void register(ModelEvent.RegisterAdditional event) {
        event.register(PURPLE);
        event.register(GRASS);
        event.register(SNOWY_GRASS);
        event.register(SHORT_GRASS);
        event.register(MOUNTAIN);
        event.register(SAND);
        event.register(SANDSTONE);
        event.register(CACTUS);
        event.register(FADED_WOOD);
        event.register(FADED_STONE);
        event.register(FADED_GLASS);
        event.register(FADED_FLOWER);
        event.register(SOIL);
        event.register(LIVINGROCK);
        event.register(ALOE);
        event.register(PETALS);
        event.register(MOSS);
        event.register(LILY);
        event.register(BERRIES);
        event.register(VINES);
        event.register(BERRIES.withSuffix("_bare"));
        event.register(VINES.withSuffix("_bare"));
        for (var model : List.of(FLOWER, SHINY, POTTED, POTTED_SHINY, MUSHROOM, POTTED_MUSHROOM,
                TALL, TALL.withSuffix("_top"))) {
            event.register(model);
        }
        for (var base : List.of(TALL_GRASS, GLIMMER_GRASS, REED, SPARKLING_GRASS)) {
            event.register(base.withSuffix("_upper"));
            event.register(base.withSuffix("_lower"));
        }
        for (var axis : Direction.Axis.values()) event.register(eye(axis));
    }

    public static void wrap(ModelEvent.ModifyBakingResult event) {
        // 仅替换世界模型，16 种颜色各自的物品、掉落和配方不变。
        for (var color : DyeColor.values()) {
            wrapSeasonal(event, BotaniaBlocks.getFlower(color), FLOWER);
            wrapSeasonal(event, BotaniaBlocks.getShinyFlower(color), SHINY);
            wrapSeasonal(event, BotaniaBlocks.getDoubleFlower(color), TALL);
            wrapSeasonal(event, BotaniaBlocks.getPottedFlower(color), POTTED);
            wrapSeasonal(event, BotaniaBlocks.getPottedShinyFlower(color), POTTED_SHINY);
            wrapSeasonal(event, BotaniaBlocks.getMushroom(color), MUSHROOM);
            wrapSeasonal(event, BotaniaBlocks.getPottedMushroom(color), POTTED_MUSHROOM);
        }
        wrapSeasonal(event, BotaniaBlocks.biomeStoneMountain, MOUNTAIN);
        wrapSeasonal(event, CMBlocks.IRIDESCENT_SAND.get(), SAND);
        wrapSeasonal(event, CMBlocks.IRIDESCENT_SANDSTONE.get(), SANDSTONE);
        // 每个生长阶段共用顶面眼睛，叠生时由仙人掌模型剔除被遮挡的顶面。
        wrapSeasonal(event, CMBlocks.CAMOUFLAGE_CACTUS.get(), CACTUS);
        wrapSeasonal(event, CMBlocks.FADED_DREAMWOOD.get(), FADED_WOOD);
        wrapSeasonal(event, CMBlocks.FADED_STONE.get(), FADED_STONE);
        wrapSeasonal(event, CMBlocks.FADED_GLASS.get(), FADED_GLASS);
        wrapSeasonal(event, CMBlocks.FADED_MYSTICAL_FLOWER.get(), FADED_FLOWER);
        // 玻璃板、墙和栅栏按连接状态拼装，保留原始模型及其所有部件，仅替换图集中的方块面。
        for (var block : List.of(CMBlocks.FADED_LIVINGROCK_BRICKS.get(), CMBlocks.CRACKED_FADED_LIVINGROCK_BRICKS.get(),
                CMBlocks.CHISELED_FADED_LIVINGROCK_BRICKS.get(), CMBlocks.FADED_LIVINGROCK_PILLAR.get(),
                CMBlocks.FADED_PAVING_STONE.get(), CMBlocks.FADED_STAR_CHART_BRICK.get(), CMBlocks.FADED_TILES.get(),
                CMBlocks.FORGOTTEN_PATH.get(), CMBlocks.FORGOTTEN_LANTERN.get(), CMBlocks.FADED_DREAMWOOD_PLANKS.get(),
                CMBlocks.STRIPPED_FADED_DREAMWOOD.get(), CMBlocks.FADED_DREAMWOOD_WOOD.get(),
                CMBlocks.STRIPPED_FADED_DREAMWOOD_WOOD.get(), CMBlocks.FADED_DREAMWOOD_FENCE_GATE.get(),
                CMBlocks.FADED_DREAMWOOD_TRAPDOOR.get(), CMBlocks.FADED_DREAMWOOD_BUTTON.get(),
                CMBlocks.FADED_DREAMWOOD_PRESSURE_PLATE.get(),
                CMBlocks.FADED_LIVINGROCK_BRICK_STAIRS.get(), CMBlocks.FADED_LIVINGROCK_BRICK_SLAB.get(),
                CMBlocks.FADED_LIVINGROCK_BRICK_WALL.get(), CMBlocks.FADED_DREAMWOOD_STAIRS.get(),
                CMBlocks.FADED_DREAMWOOD_SLAB.get(), CMBlocks.FADED_DREAMWOOD_FENCE.get(),
                CMBlocks.FADED_TILE_STAIRS.get(), CMBlocks.FADED_TILE_SLAB.get(), CMBlocks.FADED_GLASS_PANE.get(),
                CMBlocks.FADED_DOOR.get(), CMBlocks.FADED_BOOKSHELF.get(),
                CMBlocks.FADED_DREAM_LEAVES.get(), CMBlocks.POTTED_FADED_MYSTICAL_FLOWER.get())) {
            for (var state : block.getStateDefinition().getPossibleStates()) {
                event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                        (key, original) -> new DreamTreeModel(original, original, false, true));
            }
        }
        wrapSeasonal(event, BotaniaBlocks.enchantedSoil, SOIL);
        wrapSeasonal(event, BotaniaBlocks.livingrock, LIVINGROCK);
        wrapSeasonal(event, CMBlocks.WITHERED_ELVEN_GRASS_BLOCK.get(), GRASS);
        wrapSeasonal(event, CMBlocks.ELVEN_ALOE.get(), ALOE);
        wrapSeasonal(event, CMBlocks.RAINBOW_PETALS.get(), PETALS);
        wrapSeasonal(event, CMBlocks.GLIMMERING_MOSS.get(), MOSS);
        wrapSeasonal(event, CMBlocks.OASIS_LILY.get(), LILY);
        wrapSeasonal(event, CMBlocks.ELVEN_BERRIES.get(), BERRIES);
        wrapSeasonal(event, CMBlocks.ELVEN_VINES.get(), VINES);
        wrapSeasonal(event, Blocks.CAVE_VINES, BERRIES);
        wrapSeasonal(event, Blocks.CAVE_VINES_PLANT, VINES);
        for (Block block : List.of(BotaniaBlocks.dreamwoodLog, BotaniaBlocks.dreamwoodLogGlimmering,
                CMBlocks.DREAM_LEAVES.get(),
                CMBlocks.ELVEN_GRASS_BLOCK.get(), Blocks.GRASS, Blocks.TALL_GRASS, CMBlocks.GLIMMER_GRASS.get(),
                CMBlocks.ELVEN_REED.get(), CMBlocks.SPARKLING_GRASS.get())) {
            boolean log = block == BotaniaBlocks.dreamwoodLog || block == BotaniaBlocks.dreamwoodLogGlimmering;
            for (var state : block.getStateDefinition().getPossibleStates()) {
                ResourceLocation id;
                if (log) {
                    id = eye(state.getValue(RotatedPillarBlock.AXIS));
                } else if (block == Blocks.GRASS) {
                    id = SHORT_GRASS;
                } else if (block instanceof DoublePlantBlock) {
                    var base = block == Blocks.TALL_GRASS ? TALL_GRASS :
                            block == CMBlocks.ELVEN_REED.get() ? REED :
                                    block == CMBlocks.SPARKLING_GRASS.get() ? SPARKLING_GRASS : GLIMMER_GRASS;
                    id = base.withSuffix("_" + state.getValue(DoublePlantBlock.HALF).getSerializedName());
                } else if (block == CMBlocks.ELVEN_GRASS_BLOCK.get()) {
                    // 积雪只盖住腐化的草根，季节切换不改写世界中的方块状态。
                    id = state.getValue(GrassBlock.SNOWY) ? SNOWY_GRASS : GRASS;
                } else {
                    id = PURPLE;
                }
                var alternate = event.getModels().get(id);
                if (alternate != null) {
                    event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                            (key, original) -> new DreamTreeModel(original, alternate, log, false));
                }
            }
        }
    }

    private static void wrapSeasonal(ModelEvent.ModifyBakingResult event, Block block, ResourceLocation id) {
        for (var state : block.getStateDefinition().getPossibleStates()) {
            // 整株变紫，只有成熟的果实显示眼睛。采摘只切换对应的一节。
            boolean bare = state.hasProperty(CaveVines.BERRIES) && !state.getValue(CaveVines.BERRIES);
            boolean upper = state.hasProperty(DoublePlantBlock.HALF) &&
                    state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER;
            var alternate = event.getModels().get(id.withSuffix(bare ? "_bare" : upper ? "_top" : ""));
            if (alternate == null) continue;
            event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(state),
                    (key, original) -> new DreamTreeModel(original, alternate, false, FADED_WOOD.equals(id)));
        }
    }

    public static void update(ResourceLocation dimension, boolean active) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().location().equals(dimension)) return;
        if ((ruinedLevel.get() == mc.level) == active) return;
        ruinedLevel = new WeakReference<>(active ? mc.level : null);
        // 仅季节切换时刷新一次已缓存的区块网格。
        mc.levelRenderer.allChanged();
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        // 位置决定眼睛的分布，避免每节树干都重复同一张脸，重新加载后也不会漂移。
        data = originalModel.getModelData(level, pos, state, data);
        if (log && inSeason() && (state.getSeed(pos) & 3L) == 0) return data.derive().with(HAS_EYE, true).build();
        return data;
    }

    public static boolean inSeason() {
        var level = ruinedLevel.get();
        return level != null && level == Minecraft.getInstance().level;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource random, ModelData data) {
        var layers = originalModel.getRenderTypes(state, random, data);
        if (!log || !data.has(HAS_EYE)) return layers;
        return ChunkRenderTypeSet.union(layers, ChunkRenderTypeSet.of(RenderType.cutoutMipped()));
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                                    ModelData data, @Nullable RenderType layer) {
        if (!log && !retexture && inSeason()) {
            return alternate.getQuads(state, side, random, data, layer);
        }
        // 先按原模型抽取树纹和朝向，再单独叠加光棱眼。
        if (log && data.has(HAS_EYE)) {
            if (layer == RenderType.cutoutMipped()) return alternate.getQuads(state, side, random, data, layer);
            if (layer == null) {
                var quads = new ArrayList<>(baseFaces(state, side, random, data, null));
                quads.addAll(alternate.getQuads(state, side, random, data, null));
                return quads;
            }
        }
        return baseFaces(state, side, random, data, layer);
    }

    private List<BakedQuad> baseFaces(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
                                      ModelData data, @Nullable RenderType layer) {
        var faces = originalModel.getQuads(state, side, random, data, layer);
        if (faces.isEmpty() || !inSeason() ||
                !(retexture || (log && state != null && state.is(BotaniaBlocks.dreamwoodLogGlimmering))))
            return faces;
        if (faces.size() == 1) return purpleFaces.computeIfAbsent(faces.get(0), DreamTreeModel::purpleFace);
        var result = new ArrayList<BakedQuad>(faces.size());
        for (var face : faces) result.addAll(purpleFaces.computeIfAbsent(face, DreamTreeModel::purpleFace));
        return result;
    }

    // 每次模型烘焙后按面缓存，保留横倒的原木和树枝原有的 UV 旋转。
    private static List<BakedQuad> purpleFace(BakedQuad face) {
        var from = face.getSprite();
        var name = from.contents().name();
        ResourceLocation texture;
        if (name.getNamespace().equals(CTNHMana.MODID) &&
                (name.getPath().startsWith("block/faded_") || name.getPath().startsWith("block/forgotten_"))) {
            texture = CTNHMana.id("block/ruin_" + name.getPath().substring(6));
        } else if (name.getNamespace().equals("botania") && name.getPath().startsWith("block/")) {
            texture = CTNHMana.id("ruin/wood/" + name.getPath().substring(6));
        } else return List.of(face);
        var to = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(texture);
        if (to.contents().name()
                .equals(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation())) {
            return List.of(face);
        }
        int[] vertices = face.getVertices().clone();
        for (int i = IQuadTransformer.UV0; i < vertices.length; i += IQuadTransformer.STRIDE) {
            float u = from.getUOffset(Float.intBitsToFloat(vertices[i]));
            float v = from.getVOffset(Float.intBitsToFloat(vertices[i + 1]));
            vertices[i] = Float.floatToRawIntBits(to.getU(u));
            vertices[i + 1] = Float.floatToRawIntBits(to.getV(v));
        }
        return List.of(new BakedQuad(vertices, face.getTintIndex(), face.getDirection(), to,
                face.isShade(), face.hasAmbientOcclusion()));
    }
}
