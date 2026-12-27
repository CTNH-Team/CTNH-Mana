package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.blocks.PsionicPowerTriggerBlock;
import com.magicbee.ctnhmana.registry.CMBlocks;

/** 王都南部避难所。建筑以地下街面为零点，只有井口及其引道占用地表。 */
final class ForgottenShelter {

    private static final int DEPTH = 22;
    private static final int ROOF = 12;
    private final WorldGenLevel level;
    private final int floor;
    private final long seed;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final Block shell = CMBlocks.SHELTER_BLACKSTONE.get();

    private enum Use {
        HOME,
        PANTRY,
        LIBRARY,
        DINING,
        CLINIC,
        WATER,
        WORKSHOP,
        KITCHEN,
        DISPATCH
    }

    private record House(int x, int z, int width, Use use) {}

    // 住宅围绕中央竖井，南北两排公共建筑的门都朝向内街。
    private static final House[] HOUSES = {
            new House(-31, -17, 5, Use.CLINIC),
            new House(-17, -17, 5, Use.WATER),
            new House(0, -17, 8, Use.LIBRARY),
            new House(17, -17, 5, Use.WORKSHOP),
            new House(31, -17, 5, Use.DISPATCH),
            new House(-31, 0, 5, Use.HOME),
            new House(-17, 0, 5, Use.HOME),
            new House(17, 0, 5, Use.HOME),
            new House(31, 0, 5, Use.HOME),
            new House(-31, 17, 5, Use.HOME),
            new House(-17, 17, 5, Use.PANTRY),
            new House(0, 17, 8, Use.DINING),
            new House(17, 17, 5, Use.KITCHEN),
            new House(31, 17, 5, Use.HOME)
    };

    ForgottenShelter(WorldGenLevel level, int ground, long seed) {
        this.level = level;
        this.floor = ground - DEPTH;
        this.seed = seed;
    }

    private void put(int y, BlockState state) {
        level.setBlock(pos.setY(floor + y), state, Block.UPDATE_CLIENTS);
    }

    private void put(int y, Block block) {
        put(y, block.defaultBlockState());
    }

    private void fill(int from, int to, Block block) {
        for (int y = from; y <= to; y++) put(y, block);
    }

    boolean buildColumn(int cityX, int cityZ, BlockPos world) {
        int x = cityX + 65, z = cityZ - 112;
        int a = Math.abs(x), b = Math.abs(z);
        pos.set(world);
        if (a <= 40 && b <= 26) {
            underground(x, z, a, b);
        }
        if (a <= 6 && b <= 6) {
            entrance(x, z);
            return true;
        }
        if (x > 6 && cityX < 0 && b <= 2) {
            put(DEPTH, CMBlocks.FADED_PAVING_STONE.get());
            return true;
        }
        return false;
    }

    private void underground(int x, int z, int a, int b) {
        if (a == 40 || b == 26) {
            fill(0, ROOF, shell);
            return;
        }
        put(0, shell);
        fill(1, ROOF - 1, Blocks.AIR);
        put(ROOF, shell);
        if (a <= 2 && b <= 2) {
            // 竖井底部朝三侧开口，北面保持完整，供梯子附着。
            if (a == 2 || b == 2) {
                fill(z == -2 || a == 2 && b == 2 ? 1 : 5, DEPTH - 1, shell);
            } else {
                put(-1, shell);
                put(0, Blocks.WATER);
                fill(ROOF, DEPTH - 1, Blocks.AIR);
                if (x == 0 && z == -1) {
                    var ladder = Blocks.LADDER.defaultBlockState()
                            .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
                    for (int y = 1; y < DEPTH; y++) put(y, ladder);
                }
            }
            return;
        }
        if ((a == 9 || a == 24 || a == 38) && b == 8) {
            fill(1, ROOF - 1, shell);
            return;
        }
        if (b == 9 && a % 6 == 0 || a == 6 && b % 7 == 0) {
            fill(8, ROOF - 1, Blocks.CHAIN);
            put(7, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
        for (var house : HOUSES) {
            int dx = x - house.x, dz = z - house.z;
            if (Math.abs(dx) > house.width || Math.abs(dz) > 5) continue;
            int front = house.z > 0 ? -1 : 1;
            house(house, dx, dz * front, front > 0 ? Direction.SOUTH : Direction.NORTH);
            return;
        }
    }

    private void entrance(int x, int z) {
        int a = Math.abs(x), b = Math.abs(z);
        put(DEPTH, shell);
        if (x == -2 && z == 0) {
            var trigger = CMBlocks.PSIONIC_POWER_TRIGGER.get();
            put(DEPTH, trigger.defaultBlockState().setValue(PsionicPowerTriggerBlock.SHELTER, true));
            level.scheduleTick(pos.immutable(), trigger, 1);
        }
        // 四面都可步入，尖顶围绕封板留出天井。
        if (a == 4 && b == 4) fill(DEPTH + 1, DEPTH + 7, shell);
        int edge = Math.max(a, b);
        if (edge == 4 || edge == 5) put(DEPTH + 6, shell);
        if (edge == 3 || edge == 4) put(DEPTH + 7, shell);
        if (edge == 3) put(DEPTH + 8, shell);
        if (a == 4 && b == 0) {
            put(DEPTH + 5, CMBlocks.FORGOTTEN_LANTERN.getDefaultState().setValue(BlockStateProperties.HANGING, true));
            level.scheduleTick(pos.immutable(), CMBlocks.FORGOTTEN_LANTERN.get(), 1);
        }
    }

    private void house(House house, int x, int z, Direction front) {
        int a = Math.abs(x), b = Math.abs(z);
        boolean wide = house.width > 5;
        int height = wide ? 7 : 5;
        int edge = Math.min(house.width - a, 5 - b);
        int rise = Math.min(3, (edge + 1) / 2);
        if (edge == 0) {
            if (z == 5 && a <= (wide ? 2 : 1)) fill(4, height, shell);
            else if (a == house.width && b <= 1) {
                fill(1, 2, shell);
                fill(4, height, shell);
            } else fill(1, height, shell);
        }
        fill(height + rise, height + rise + 1, shell);
        if (edge == 0) return;
        if (a == 2 && b == 2) {
            fill(height - 1, height + rise - 1, Blocks.CHAIN);
            put(height - 2, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
        if (x == -house.width + 1 && z == -4) {
            String loot = switch (house.use) {
                case PANTRY, KITCHEN -> "shop_grocer";
                case LIBRARY -> "library_books";
                case CLINIC -> "library_potions";
                case WORKSHOP -> "shop_smith";
                case DISPATCH -> "shop_maps";
                default -> "house";
            };
            put(1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, front));
            supplies(loot);
            return;
        }
        furniture(house.use, x, z, front);
    }

    private void supplies(String loot) {
        RandomizableContainerBlockEntity.setLootTable(level, RandomSource.create(seed ^ pos.asLong()),
                pos.immutable(), CTNHMana.id("chests/forgotten_" + loot));
    }

    private void furniture(Use use, int x, int z, Direction front) {
        int a = Math.abs(x), b = Math.abs(z);
        switch (use) {
            case HOME, CLINIC -> {
                if (a == 3 && (z == -2 || z == -1 || use == Use.CLINIC && (z == 1 || z == 2))) {
                    put(1, Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, front.getOpposite())
                            .setValue(BedBlock.PART, z == -2 || z == 1 ? BedPart.HEAD : BedPart.FOOT));
                } else if (z == -4 && a <= 1) {
                    if (use == Use.CLINIC) {
                        put(1, shell);
                        put(2, a == 0 ? Blocks.BREWING_STAND : Blocks.WHITE_CANDLE);
                    } else put(1, x == 0 ? Blocks.CRAFTING_TABLE : x < 0 ? Blocks.BARREL : Blocks.FURNACE);
                } else if (use == Use.HOME && x == 3 && z == 2) {
                    put(1, shell);
                    put(2, CMBlocks.POTTED_FADED_MYSTICAL_FLOWER.get());
                }
            }
            case PANTRY -> {
                if (a == 3 && b <= 3) {
                    put(1, Blocks.BARREL);
                    if (b == 2) supplies("shop_grocer");
                    put(2, Blocks.BARREL);
                    if (z == 0) supplies("shop_sweets");
                } else if (a == 1 && b <= 1) put(1, z == 0 ? Blocks.PUMPKIN : Blocks.HAY_BLOCK);
            }
            case LIBRARY -> {
                if (z == -4 || (a == 3 || a == 6) && b <= 2) fill(1, 4, CMBlocks.FADED_BOOKSHELF.get());
                else if (a == 1 && z == 0)
                    put(1, Blocks.LECTERN.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, front));
            }
            case DINING -> {
                if (a == 3 && b <= 3) {
                    put(1, shell);
                    if (b == 2) put(2, Blocks.CAKE);
                } else if ((a == 2 || a == 4) && z % 2 == 0 && b <= 2) {
                    boolean east = (x > 0) == (a == 4);
                    put(1, CMBlocks.FADED_DREAMWOOD_STAIRS.getDefaultState()
                            .setValue(StairBlock.FACING, east ? Direction.EAST : Direction.WEST));
                }
            }
            case KITCHEN -> {
                if (z == -4 && a <= 3) put(1, a == 0 ? Blocks.CRAFTING_TABLE : Blocks.SMOKER);
                else if (a == 3 && b <= 2) put(1, z == 0 ? Blocks.CAULDRON : Blocks.BARREL);
            }
            case WATER -> {
                if (a >= 2 && b <= 3) {
                    if (a == 3 && b <= 2) put(1, Blocks.WATER);
                    else put(1, shell);
                } else if (a == 0 && z == -4) put(1, Blocks.WATER_CAULDRON.defaultBlockState()
                        .setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
            }
            case WORKSHOP -> {
                if (z == -4 && a <= 3) put(1, a == 0 ? Blocks.SMITHING_TABLE : Blocks.BLAST_FURNACE);
                else if (a == 3 && b == 1) put(1, z < 0 ? Blocks.ANVIL : Blocks.STONECUTTER);
            }
            case DISPATCH -> {
                if (a <= 1 && z == 0) put(1, x == 0 ? Blocks.CARTOGRAPHY_TABLE : shell);
                else if (a <= 3 && z == -4) fill(1, 3, CMBlocks.FADED_BOOKSHELF.get());
                else if (x == 0 && z == -1) put(1, CMBlocks.FADED_DREAMWOOD_STAIRS.getDefaultState()
                        .setValue(StairBlock.FACING, front.getOpposite()));
            }
        }
    }
}
