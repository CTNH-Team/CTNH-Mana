package com.magicbee.ctnhmana.common.world;

import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.common.data.GTBlocks;
import com.gregtechceu.gtceu.common.data.GTMaterialBlocks;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import com.magicbee.ctnhmana.registry.CMBlocks;
import vazkii.botania.common.block.BotaniaBlocks;

import java.util.List;

/** 世界树下的破损装置。每处遗址完全落在一个区块内，放置前先检查整座残骸的占地。 */
final class DamagedDeviceFeature extends Feature<NoneFeatureConfiguration> {

    private record Site(int x, int z, Rotation rotation) {}

    private static final List<Site> SITES = List.of(
            new Site(-88, -56, Rotation.NONE),
            new Site(72, -88, Rotation.CLOCKWISE_90),
            new Site(120, 40, Rotation.CLOCKWISE_180),
            new Site(-88, 72, Rotation.COUNTERCLOCKWISE_90));

    // 自下而上的各列。S 钢机械方块，F 钢框架，O 破损奥利哈框架，P 破损力场方块。
    private record Column(int x, int z, String parts) {}

    private static final List<Column> WRECK = List.of(
            new Column(-1, -1, "SFOO"), new Column(0, -1, "SP"), new Column(1, -1, "SF"),
            new Column(-1, 0, "FO"), new Column(0, 0, "SPP"), new Column(1, 0, "O"),
            new Column(0, 1, "S"), new Column(2, 1, "F"), new Column(3, 1, "P"),
            new Column(-2, 2, "O"));

    DamagedDeviceFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (!level.getLevel().dimension().equals(Alfheim.LEVEL)) return false;
        int x = context.origin().getX() >> 4;
        int z = context.origin().getZ() >> 4;
        var scattered = BurialSite.locate(level.getSeed(), x << 4, z << 4);
        if (scattered != null && scattered.kind() == BurialSite.Kind.DEVICE &&
                x == (scattered.x() >> 4) && z == (scattered.z() >> 4)) {
            return placeSite(level, new Site(scattered.x(), scattered.z(), scattered.rotation()));
        }
        for (var site : SITES) {
            // 同一片候选区域仅由中心区块负责，试放偏移不跨界。
            if (x != (site.x >> 4) || z != (site.z >> 4)) continue;
            return placeSite(level, site);
        }
        return false;
    }

    private static boolean placeSite(WorldGenLevel level, Site site) {
        for (int dx : new int[] { 0, -4, 4 }) {
            for (int dz : new int[] { 0, -4, 4 }) {
                if (tryPlace(level, new BlockPos(site.x + dx, 0, site.z + dz), site.rotation)) return true;
            }
        }
        return false;
    }

    private static boolean tryPlace(WorldGenLevel level, BlockPos center, Rotation rotation) {
        var bases = new BlockPos[WRECK.size()];
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int i = 0; i < WRECK.size(); i++) {
            var column = WRECK.get(i);
            var p = center.offset(new BlockPos(column.x, 0, column.z).rotate(rotation));
            if (!level.getBiome(p.atY(74)).is(Alfheim.BURIAL_WILDS)) return false;
            // 树冠会抬高高度图，逐列向下寻找实际土石表面，跳过所有木质部。
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, p.getX(), p.getZ()) - 1;
            while (y > level.getMinBuildHeight() && !ground(level.getBlockState(p.atY(y)))) y--;
            if (y <= level.getMinBuildHeight()) return false;
            low = Math.min(low, y);
            high = Math.max(high, y);
            if (high - low > 1) return false;
            var base = p.atY(y + 1);
            for (int h = 0; h < column.parts.length(); h++) {
                var state = level.getBlockState(base.above(h));
                if (!state.getFluidState().isEmpty() || !state.canBeReplaced() || state.hasBlockEntity()) return false;
            }
            bases[i] = base;
        }

        var steel = GTBlocks.CASING_STEEL_SOLID.get().defaultBlockState();
        var frame = GTMaterialBlocks.MATERIAL_BLOCKS.get(TagPrefix.frameGt, GTMaterials.Steel).get()
                .defaultBlockState();
        var broken = CMBlocks.DAMAGED_ORICHALCOS_FRAME.get().defaultBlockState();
        var panel = CMBlocks.DAMAGED_FIELD_RESTRICTION_CASING.get().defaultBlockState();
        for (int i = 0; i < WRECK.size(); i++) {
            String parts = WRECK.get(i).parts;
            for (int h = 0; h < parts.length(); h++) {
                var state = switch (parts.charAt(h)) {
                    case 'S' -> steel;
                    case 'F' -> frame;
                    case 'O' -> broken;
                    case 'P' -> panel;
                    default -> throw new IllegalStateException(parts);
                };
                level.setBlock(bases[i].above(h), state, 2);
            }
        }
        return true;
    }

    private static boolean ground(BlockState state) {
        return state.is(CMBlocks.ELVEN_GRASS_BLOCK.get()) || state.is(CMBlocks.WITHERED_ELVEN_GRASS_BLOCK.get()) ||
                state.is(CMBlocks.ERODED_ELVEN_GRASS_BLOCK.get()) || state.is(CMBlocks.ERODED_LIVINGROCK.get()) ||
                state.is(Blocks.DIRT) || state.is(BotaniaBlocks.livingrock) ||
                state.is(BotaniaBlocks.biomeStoneMountain);
    }
}
