package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import com.magicbee.ctnhmana.CTNHMana;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import java.util.Optional;

/** 觉恋野餐共用一个结构 ID，但有四个独立的 StructureStart，避免超出原版八区块引用半径。 */
public final class PicnicStructure extends Structure {

    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE,
            CTNHMana.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister
            .create(Registries.STRUCTURE_PIECE, CTNHMana.MODID);
    private static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS = DeferredRegister
            .create(Registries.STRUCTURE_PLACEMENT, CTNHMana.MODID);
    private static final Codec<PicnicStructure> CODEC = simpleCodec(PicnicStructure::new);
    private static final RegistryObject<StructureType<PicnicStructure>> TYPE = TYPES.register("picnic",
            () -> () -> CODEC);
    private static final RegistryObject<StructurePieceType> PIECE = PIECES.register("picnic",
            () -> (context, tag) -> new Quarter(tag));
    private static final RegistryObject<StructurePlacementType<FixedPlacement>> PLACEMENT = PLACEMENTS
            .register("picnic", () -> () -> FixedPlacement.CODEC);

    // 先把包含缓坡的矩形扩到完整区块，再平分。每块只属于一个分区，接缝处不会重复清场。
    private static final Axis EAST_WEST = Axis.of(Picnic.X, Picnic.WIDTH);
    private static final Axis NORTH_SOUTH = Axis.of(Picnic.Z, Picnic.DEPTH);

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
        PLACEMENTS.register(bus);
    }

    private PicnicStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos pos = context.chunkPos();
        if (!EAST_WEST.isStart(pos.x) || !NORTH_SOUTH.isStart(pos.z) ||
                context.heightAccessor().getMinBuildHeight() > Picnic.Y ||
                context.heightAccessor().getMaxBuildHeight() < Picnic.Y + Picnic.HEIGHT)
            return Optional.empty();

        var box = new BoundingBox(EAST_WEST.firstBlock(pos.x), context.heightAccessor().getMinBuildHeight(),
                NORTH_SOUTH.firstBlock(pos.z), EAST_WEST.lastBlock(pos.x),
                context.heightAccessor().getMaxBuildHeight() - 1, NORTH_SOUTH.lastBlock(pos.z));
        return Optional.of(new GenerationStub(pos.getMiddleBlockPosition(Picnic.Y),
                pieces -> pieces.addPiece(new Quarter(box))));
    }

    private record Axis(int first, int split, int last, int low, int high) {

        // split 是后半段首个区块；两段的起点都在各自中间。
        static Axis of(int origin, int width) {
            int first = (origin - Picnic.BORDER) >> 4;
            int last = (origin + width + Picnic.BORDER - 1) >> 4;
            int split = (first + last + 1) >> 1;
            return new Axis(first, split, last, (first + split - 1) >> 1, (split + last) >> 1);
        }

        boolean isStart(int chunk) {
            return chunk == low || chunk == high;
        }

        int nearest(int chunk) {
            return chunk <= (low + high) / 2 ? low : high;
        }

        int firstBlock(int start) {
            return (start == low ? first : split) << 4;
        }

        int lastBlock(int start) {
            return ((start == low ? split : last + 1) << 4) - 1;
        }
    }

    // 原版 /locate 识别 RandomSpread。候选位置始终取四个固定起点之一，与种子无关。
    private static final class FixedPlacement extends RandomSpreadStructurePlacement {

        static final Codec<FixedPlacement> CODEC = MapCodec.unit(new FixedPlacement()).codec();

        private FixedPlacement() {
            super(13, 0, RandomSpreadType.LINEAR, 51451);
        }

        @Override
        protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
            return EAST_WEST.isStart(x) && NORTH_SOUTH.isStart(z);
        }

        @Override
        public ChunkPos getPotentialStructureChunk(long seed, int x, int z) {
            return new ChunkPos(EAST_WEST.nearest(x), NORTH_SOUTH.nearest(z));
        }

        @Override
        public BlockPos getLocatePos(ChunkPos chunkPos) {
            // 四个起点都指向同一个北侧观景点，避免将玩家引入中心雕塑内部。
            return new BlockPos(Picnic.X + Picnic.WIDTH / 2, Picnic.Y + 3, Picnic.Z + 15);
        }

        @Override
        public StructurePlacementType<?> type() {
            return PLACEMENT.get();
        }
    }

    private static final class Quarter extends StructurePiece {

        Quarter(BoundingBox box) {
            super(PIECE.get(), 0, box);
        }

        Quarter(CompoundTag tag) {
            super(PIECE.get(), tag);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            // 原版保存包围盒。区块位置即可确定蓝图片段，无需将蓝图写入存档。
        }

        @Override
        public void postProcess(WorldGenLevel level, StructureManager manager, ChunkGenerator generator,
                                RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos pivot) {
            if (level.getLevel().dimension() != Level.OVERWORLD) return;
            Picnic.place(level.getChunk(chunk.x, chunk.z));
        }
    }
}
