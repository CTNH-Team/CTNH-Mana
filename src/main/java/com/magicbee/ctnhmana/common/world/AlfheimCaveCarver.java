package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import net.minecraft.world.level.levelgen.carver.CaveCarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CaveWorldCarver;

import org.apache.commons.lang3.mutable.MutableBoolean;

import java.util.function.Function;

/** 沿用原版洞穴的分叉、房间与跨区块随机种子。这里关闭了含水层，直接使用原版填充会淹没海平面以下的洞。 */
final class AlfheimCaveCarver extends CaveWorldCarver {

    AlfheimCaveCarver() {
        super(CaveCarverConfiguration.CODEC);
    }

    @Override
    protected boolean carveBlock(CarvingContext context, CaveCarverConfiguration config, ChunkAccess chunk,
                                 Function<BlockPos, Holder<Biome>> biomes, CarvingMask mask,
                                 BlockPos.MutableBlockPos pos, BlockPos.MutableBlockPos below, Aquifer aquifer,
                                 MutableBoolean reachedSurface) {
        // 陆地下仍允许高洞顶。深水区按本列湖床限高，给湖床泥土和金矿留出空间。
        if (pos.getY() < 6 || pos.getY() > 44 || !canReplaceBlock(config, chunk.getBlockState(pos))) return false;
        if (pos.getY() >= 30 && pos.getY() + 12 > chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,
                pos.getX() & 15, pos.getZ() & 15))
            return false;
        chunk.setBlockState(pos, Blocks.CAVE_AIR.defaultBlockState(), false);
        return true;
    }
}
