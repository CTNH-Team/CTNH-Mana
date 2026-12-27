package com.magicbee.ctnhmana.common.world;

import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.common.data.GTMaterialBlocks;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.registry.CMBlocks;

/** 荒野中的损坏瞭望站。平台和外侧台阶全部在选址中心所在区块内。 */
final class DamagedWatchtowerFeature extends Feature<NoneFeatureConfiguration> {

    DamagedWatchtowerFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (!level.getLevel().dimension().equals(Alfheim.LEVEL)) return false;
        var origin = context.origin();
        var site = BurialSite.locate(level.getSeed(), origin.getX(), origin.getZ());
        if (site == null || site.kind() != BurialSite.Kind.WATCHTOWER ||
                (origin.getX() >> 4) != (site.x() >> 4) || (origin.getZ() >> 4) != (site.z() >> 4))
            return false;

        var rotation = site.rotation();
        var center = new BlockPos(site.x(), 0, site.z());
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        // 先检查整片地基，避让树冠、断枝和陡坡，支柱按各自地面高度补齐。
        int[][] ground = new int[5][6];
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 3; z++) {
                var p = center.offset(new BlockPos(x, 0, z).rotate(rotation));
                int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, p.getX(), p.getZ()) - 1;
                var soil = level.getBlockState(p.atY(y));
                if (!level.getBiome(p.atY(y)).is(Alfheim.BURIAL_WILDS) ||
                        !(soil.is(CMBlocks.WITHERED_ELVEN_GRASS_BLOCK.get()) ||
                                soil.is(CMBlocks.ERODED_ELVEN_GRASS_BLOCK.get())))
                    return false;
                low = Math.min(low, y);
                high = Math.max(high, y);
                if (high - low > 2) return false;
                ground[x + 2][z + 2] = y;
            }
        }

        var random = context.random();
        var steel = GTMaterialBlocks.MATERIAL_BLOCKS.get(TagPrefix.frameGt, GTMaterials.Steel).get()
                .defaultBlockState();
        var broken = CMBlocks.DAMAGED_ORICHALCOS_FRAME.get().defaultBlockState();
        var casing = CMBlocks.MANA_STEEL_CASING.get().defaultBlockState();
        int deck = ground[0][5] + 6;
        int ruinedCorner = random.nextInt(4);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                var p = center.atY(deck).offset(new BlockPos(x, 0, z).rotate(rotation));
                boolean corner = Math.abs(x) == 2 && Math.abs(z) == 2;
                if (corner) {
                    int index = (x > 0 ? 2 : 0) + (z > 0 ? 1 : 0);
                    boolean ruined = index == ruinedCorner;
                    int base = ground[x + 2][z + 2] + 1;
                    int end = ruined ? Math.min(deck - 1, base + 1 + random.nextInt(3)) : deck;
                    level.setBlock(p.atY(base), casing, 2);
                    for (int y = base + 1; y < end; y++) {
                        level.setBlock(p.atY(y), y == end - 1 ? broken : steel, 2);
                    }
                    // 右前角是台阶入口，即使下方支柱断裂也保留落脚点。
                    if (x == 2 && z == 2) {
                        level.setBlock(p, steel, 2);
                    } else if (!ruined) {
                        level.setBlock(p, steel, 2);
                        int height = 1 + random.nextInt(3);
                        for (int h = 1; h <= height; h++) level.setBlock(p.above(h), h == height ? broken : steel, 2);
                    }
                } else if (Math.abs(x) < 2 && Math.abs(z) < 2) {
                    level.setBlock(p, casing, 2);
                } else if (z == 2 || random.nextInt(5) != 0) {
                    level.setBlock(p, steel, 2);
                    if (z != 2 && random.nextBoolean()) level.setBlock(p.above(), broken, 2);
                }
            }
        }

        // 外侧钢架从地面逐格爬升，台阶下沿和平台相接。
        for (int i = 0; i < 5; i++) {
            var step = center.offset(new BlockPos(i - 2, 0, 3).rotate(rotation));
            for (int y = ground[i][5] + 1; y <= deck - 5 + i; y++) level.setBlock(step.atY(y), steel, 2);
        }
        var chest = center.atY(deck + 1).offset(new BlockPos(0, 0, -1).rotate(rotation));
        level.setBlock(chest, Blocks.CHEST.defaultBlockState()
                .setValue(ChestBlock.FACING, rotation.rotate(Direction.SOUTH)), 2);
        RandomizableContainerBlockEntity.setLootTable(level, random, chest, CTNHMana.id("chests/damaged_watchtower"));
        return true;
    }
}
