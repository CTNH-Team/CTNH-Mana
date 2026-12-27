package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.registry.CMBlocks;

/** 王都北宫。按城内坐标逐列施工，所有镜像和房间选型都与区块生成顺序无关。 */
final class ForgottenPalace {

    private final WorldGenLevel level;
    private final int ground;
    private final long seed;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final Block stone = CMBlocks.FADED_LIVINGROCK_BRICKS.get();
    private final Block pillar = CMBlocks.FADED_LIVINGROCK_PILLAR.get();
    private final Block trim = CMBlocks.CHISELED_FADED_LIVINGROCK_BRICKS.get();
    private final Block star = CMBlocks.FADED_STAR_CHART_BRICK.get();
    private final Block path = CMBlocks.FADED_PAVING_STONE.get();
    private final Block tiles = CMBlocks.FADED_TILES.get();
    private final Block glass = CMBlocks.FADED_GLASS.get();
    private final Block wood = CMBlocks.FADED_DREAMWOOD_PLANKS.get();
    private final Block beam = CMBlocks.FADED_DREAMWOOD.get();
    private final Block books = CMBlocks.FADED_BOOKSHELF.get();
    private final Block pot = CMBlocks.POTTED_FADED_MYSTICAL_FLOWER.get();
    private final Block rail = CMBlocks.FADED_LIVINGROCK_BRICK_WALL.get();

    ForgottenPalace(WorldGenLevel level, int ground, long seed) {
        this.level = level;
        this.ground = ground;
        this.seed = seed;
    }

    private void put(int h, BlockState state) {
        level.setBlock(pos.setY(ground + h), state, 2);
    }

    private void put(int h, Block block) {
        put(h, block.defaultBlockState());
    }

    private void fill(int bottom, int top, Block block) {
        for (int h = bottom; h <= top; h++) put(h, block);
    }

    private void lamp(int h, boolean hanging) {
        put(h, CMBlocks.FORGOTTEN_LANTERN.getDefaultState().setValue(BlockStateProperties.HANGING, hanging));
        level.scheduleTick(pos.immutable(), CMBlocks.FORGOTTEN_LANTERN.get(), 1 + Math.floorMod(pos.hashCode(), 20));
    }

    private void chest(int h, String loot) {
        put(h, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
        RandomizableContainerBlockEntity.setLootTable(level, RandomSource.create(seed ^ pos.asLong()),
                pos.immutable(), CTNHMana.id("chests/forgotten_palace_" + loot));
    }

    boolean buildColumn(int x, int cityZ, BlockPos world) {
        int z = cityZ + 298;
        int a = Math.abs(x), b = Math.abs(z);
        if (a > 126 || b > 80) return false;
        pos.set(world);
        put(0, path);
        int tower = octagon(a - 108, b - 63, 8);
        if (tower <= 14) {
            tower(a - 108, b - 63, tower);
        } else if (a >= 68 && a <= 108 && b <= 48) {
            wing(x, z);
        } else if (a <= 32 && z >= -56 && z <= 36) {
            throneHall(x, z);
        } else if (a > 32 && a < 68 && (Math.abs(z - 8) <= 5 || Math.abs(z + 24) <= 5)) {
            gallery(a, Math.min(Math.abs(z - 8), Math.abs(z + 24)));
        } else if (a <= 30 && z >= 60 && z <= 77) {
            gatehouse(a, z);
        } else if (a == 126 || b == 80) {
            int along = a == 126 ? b : a;
            if (along > 7) {
                fill(1, 5, along % 9 == 0 ? pillar : stone);
                put(6, tiles);
                if (along % 9 == 0) put(7, star);
            }
        } else {
            garden(a, z);
        }
        return true;
    }

    private static int octagon(int x, int z, int cut) {
        int a = Math.abs(x), b = Math.abs(z);
        return Math.max(Math.max(a, b), a + b - cut);
    }

    private void gatehouse(int a, int z) {
        int arch = a <= 7 ? 17 - a / 2 : Math.abs(a - 19) <= 4 ? 11 - Math.abs(a - 19) : 0;
        int height = a <= 10 ? 25 : 18;
        if (z == 60 || z == 77 || a == 30 || a == 10) {
            fill(arch + 1, height, a % 5 == 0 ? pillar : stone);
            put(height, star);
        }
        int edge = Math.min(30 - a, Math.min(z - 60, 77 - z));
        fill(height + 1 + edge / 2, height + 2 + edge / 2, tiles);
        if (a == 10) fill(19, 25 + edge / 2, trim);
        if (z == 69 && (a == 0 || a == 19)) {
            fill(height - 3, height + edge / 2, Blocks.CHAIN);
            lamp(height - 4, true);
        }
    }

    private void gallery(int a, int b) {
        put(0, b == 3 ? star : path);
        if (b == 4 && (a - 35) % 6 == 0) fill(1, 12, pillar);
        if (b == 4) {
            fill(11, 12, trim);
            if (a >= 36 && a <= 64 && (a - 35) % 6 != 0) put(1, rail);
        }
        fill(13 + (5 - b) / 2, 14 + (5 - b) / 2, tiles);
        if (b == 0 && a % 12 == 2) {
            fill(11, 14, Blocks.CHAIN);
            lamp(10, true);
        }
    }

    private void garden(int a, int z) {
        // 镜池与内院花园均避开通向正殿和翼楼的轴线。
        if (a >= 12 && a <= 43 && z >= 41 && z <= 55) {
            if (a == 12 || a == 43 || z == 41 || z == 55) put(0, trim);
            else {
                put(-1, star);
                put(0, Blocks.WATER);
                if (a == 27 && z == 48) {
                    fill(0, 3, pillar);
                    put(4, star);
                    lamp(5, false);
                }
            }
            return;
        }
        if (a <= 9 || Math.abs(z) <= 3 || Math.abs(a - 88) <= 4 || Math.abs(z) >= 75) {
            if (a == 8 && z % 12 == 0) {
                fill(1, 3, pillar);
                lamp(4, false);
            }
            return;
        }
        // 以完整花坛为单位选址，不让廊道、塔基或水池切掉树干。
        int u = Math.floorMod(a, 18) - 9, v = Math.floorMod(z, 18) - 9;
        int tx = a - u, tz = z - v;
        if (tx < 18 || tx > 117 || Math.abs(tz) > 68 ||
                tx <= 38 && tz >= -62 || tx <= 49 && tz >= 35 && tz <= 61 ||
                tx < 68 && (Math.abs(tz - 8) <= 11 || Math.abs(tz + 24) <= 11) ||
                tx >= 62 && tx <= 114 && Math.abs(tz) <= 54 ||
                tx >= 81 && Math.abs(tz) >= 42)
            return;
        if (Math.max(Math.abs(u), Math.abs(v)) > 6) return;
        put(0, CMBlocks.FORGOTTEN_PATH.get());
        var leaf = CMBlocks.FADED_DREAM_LEAVES.getDefaultState().setValue(LeavesBlock.PERSISTENT, true);
        int d = u * u + v * v;
        if (d == 0) fill(1, 6, beam);
        if (d <= 10) {
            for (int h = d == 0 ? 7 : 5; h <= (d <= 2 ? 9 : d <= 5 ? 8 : 7); h++) put(h, leaf);
        } else if (Math.max(Math.abs(u), Math.abs(v)) == 6 && u * v != 0) put(1, leaf);
        else if (d % 5 == 0) put(1, CMBlocks.FADED_MYSTICAL_FLOWER.get());
    }

    private void throneHall(int x, int z) {
        int a = Math.abs(x), b = Math.abs(z + 10);
        int edge = Math.min(32 - a, 46 - b);
        int r2 = x * x + (z + 10) * (z + 10);
        put(0, a == 5 || a == 25 || b == 40 || Math.abs(r2 - 324) < 17 ? star : path);
        if (edge == 0) {
            boolean side = a == 32;
            int line = side ? b : a;
            int gap = side ? Math.min(Math.abs(z - 8), Math.abs(z + 24)) : a;
            if (gap <= (side ? 4 : 7)) {
                fill((side ? 12 : 23) - gap / 2, 34, trim);
            } else if (line % 8 == 0 || a == 32 && b == 46) {
                fill(1, 34, pillar);
            } else {
                fill(1, 5, stone);
                fill(6, 29, glass);
                put(18, trim);
                fill(30, 34, stone);
            }
        } else if (Math.abs(a - 23) <= 1 && Math.abs(Math.floorMod(z + 14, 12) - 6) <= 1 && b <= 40) {
            fill(1, 3, trim);
            fill(4, 30, pillar);
            fill(31, 34, trim);
            if (a == 22) put(6, star);
        } else if (z >= -48 && z <= -32 && a <= 13) {
            dais(a, z);
        } else if (z >= -28 && z <= 26 && a >= 9 && a <= 17 && Math.floorMod(z, 6) == 0) {
            put(1, CMBlocks.FADED_DREAMWOOD_STAIRS.getDefaultState().setValue(StairBlock.FACING, Direction.SOUTH));
        } else if (a <= 4 && z >= -31) {
            put(1, a == 4 ? Blocks.LIGHT_GRAY_CARPET : Blocks.WHITE_CARPET);
        }
        // 正殿肩部逐级收窄，中央玻璃穹顶由十字与斜向拱肋托起。
        if (r2 > 400) {
            int h = 35 + Math.min(8, edge / 2);
            fill(h, h + 1, tiles);
            if (r2 <= 450) fill(h, 45, trim);
        } else {
            int h = 45 + (int) Math.sqrt(400 - r2);
            int outer = (a + 1) * (a + 1) + (b + 1) * (b + 1);
            int base = 45 + (int) Math.sqrt(Math.max(0, 400 - outer));
            fill(base, h, a == 0 || b == 0 || a == b || r2 >= 380 ? trim : glass);
            if (r2 <= 4) fill(65, 68, star);
            if (r2 == 0) {
                fill(69, 75, pillar);
                put(76, star);
                lamp(77, false);
                fill(31, base - 1, Blocks.CHAIN);
                put(30, star);
            }
            if ((a == 0 || b == 0) && a + b <= 7) {
                put(30, trim);
                if ((a + b) % 3 == 1) {
                    fill(27, 29, Blocks.CHAIN);
                    lamp(26, true);
                }
            }
        }
    }

    private void dais(int a, int z) {
        int step = Math.min(5, -31 - z);
        fill(1, step, a == 12 ? star : trim);
        if (step < 5 || z == -36) {
            put(step, CMBlocks.FADED_LIVINGROCK_BRICK_STAIRS.getDefaultState()
                    .setValue(StairBlock.FACING, Direction.NORTH));
        } else if (a <= 3 && z == -45) {
            fill(6, 16 - a * 2, a == 0 || a == 3 ? star : pillar);
        } else if (a <= 3 && z >= -44 && z <= -41) {
            fill(6, a == 3 ? 9 : 7, a == 3 ? trim : Blocks.WHITE_WOOL);
            if (a == 3 && z == -41) lamp(10, false);
        } else if (a == 9 && (z == -40 || z == -46)) {
            fill(6, 19, pillar);
            put(20, star);
            lamp(21, false);
        }
    }

    private enum Room {
        BEDROOM,
        ARCHIVE,
        DINING,
        GUARD,
        ALCHEMY,
        MAPS,
        CHAPEL,
        STUDY,
        KITCHEN,
        TREASURY
    }

    private static final Room[] ROOMS = Room.values();

    private void wing(int x, int z) {
        int u = Math.abs(x) - 88, a = Math.abs(u), b = Math.abs(z);
        int row = Math.floorDiv(z + 48, 16);
        int v = Math.floorMod(z + 48, 16) - 8;
        boolean passage = u < 0 && (row == 1 || row == 3);
        // 楼梯各宽两格，中间保留纵向走道，两端同层折返。
        boolean run = a >= 2 && a <= 3 && z >= -8 && z <= 0;
        for (int floor = 0; floor < 3; floor++) {
            int y = floor * 9;
            if (!(run && floor == (u < 0 ? 1 : 2))) put(y, a <= 4 ? path : wood);
            if (a == 20 || b == 48) {
                int offset = b == 48 ? a : Math.abs(v);
                boolean door = floor == 0 && (b == 48 && a <= 3 || passage && Math.abs(v) <= 3);
                if (door) fill(y + 7, y + 8, trim);
                else if (offset % 4 == 0 || b == 48 && a == 20) fill(y + 1, y + 8, pillar);
                else {
                    fill(y + 1, y + 2, stone);
                    fill(y + 3, y + 7, glass);
                    put(y + 8, trim);
                }
            } else if (a == 4 || a > 4 && v == -8) {
                if (a == 4 && Math.abs(v) <= (passage ? 3 : 1)) fill(y + 6, y + 8, trim);
                else fill(y + 1, y + 8, a == 4 ? beam : stone);
            } else if (a < 4) {
                if (run && floor == 0) {
                    put(u < 0 ? 1 - z : 18 + z, CMBlocks.FADED_LIVINGROCK_BRICK_STAIRS.getDefaultState()
                            .setValue(StairBlock.FACING, u < 0 ? Direction.NORTH : Direction.SOUTH));
                } else if (a == 0 && v == 0) {
                    fill(y + 7, y + 8, Blocks.CHAIN);
                    lamp(y + 6, true);
                }
            } else if (passage && floor == 0) {
                put(0, Math.abs(v) == 4 ? star : path);
                if (Math.abs(v) == 6 && a % 4 == 0) fill(1, 8, pillar);
            } else {
                int id = (x < 0 ? 0 : 5) + floor * 3 + row + (u < 0 ? 0 : 6);
                room(ROOMS[id % ROOMS.length], (a - 12) * Integer.signum(x * u), v, y);
            }
        }
        int edge = Math.min(20 - a, 48 - b);
        int roof = 27 + edge / 2;
        fill(roof, roof + 1, a <= 1 && b < 40 ? glass : tiles);
        // 顶层没有上一层的楼板，吊灯和隔墙需要一直连接到斜屋面。
        if ((a == 0 || a == 12) && v == 0 || a == 4 || a > 4 && v == -8)
            fill(27, roof, beam);
    }

    private void room(Room type, int x, int z, int y) {
        int a = Math.abs(x), b = Math.abs(z);
        if (a == 0 && b == 0) {
            fill(y + 6, y + 8, Blocks.CHAIN);
            lamp(y + 5, true);
        }
        if (a == 6 && b == 6) {
            fill(y + 1, y + 8, beam);
            return;
        }
        if (x == 4 && z == -6 && (type == Room.TREASURY || type == Room.GUARD)) {
            chest(y + 1, type == Room.TREASURY ? "treasury" : "guard");
            return;
        }
        if (a <= 3 && b <= 3) put(y, a == 3 || b == 3 ? trim : wood);
        switch (type) {
            case BEDROOM -> {
                if (a <= 1 && (z == -5 || z == -4)) {
                    put(y + 1, Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH)
                            .setValue(BedBlock.PART, z == -5 ? BedPart.HEAD : BedPart.FOOT));
                } else if (a == 3 && z == -5) {
                    put(y + 1, wood);
                    lamp(y + 2, false);
                } else if (z == 5 && a <= 4) fill(y + 1, y + 3, a == 0 ? books : wood);
                else if (b <= 2 && a <= 3) put(y + 1, Blocks.WHITE_CARPET);
            }
            case ARCHIVE, STUDY -> {
                if (b == 6 && a <= 5 || type == Room.ARCHIVE && a == 4 && b >= 2 && b <= 4)
                    fill(y + 1, y + 5, books);
                else if (z == -2 && a <= 2) {
                    put(y + 1, wood);
                    if (a == 2) put(y + 2, pot);
                } else if (a == 0 && z == -3) chair(y + 1, Direction.NORTH);
                else if (x == 3 && z == 3) put(y + 1, Blocks.LECTERN);
            }
            case DINING, MAPS -> {
                if (a <= 1 && b <= 4) {
                    put(y + 1, type == Room.MAPS && a == 0 ? Blocks.CARTOGRAPHY_TABLE : wood);
                    if (a == 0 && b == 3) put(y + 2, type == Room.DINING ? Blocks.CAKE : Blocks.WHITE_CANDLE);
                } else if (a == 2 && b <= 4 && z % 2 == 0)
                    chair(y + 1, x < 0 ? Direction.WEST : Direction.EAST);
                else if (type == Room.MAPS && z == -6 && a <= 4) fill(y + 1, y + 4, star);
            }
            case GUARD, TREASURY -> {
                if (a == 5 && b >= 2 && b <= 5) {
                    put(y + 1, stone);
                    if (type == Room.GUARD) put(y + 2, b == 3 ? Blocks.ANVIL : Blocks.GRINDSTONE);
                    else fill(y + 2, y + 5, Blocks.IRON_BARS);
                } else if (a <= 2 && z == -5) {
                    put(y + 1, type == Room.GUARD ? Blocks.SMITHING_TABLE : trim);
                    if (a == 2) lamp(y + 2, false);
                }
            }
            case ALCHEMY, KITCHEN -> {
                if (b == 5 && a <= 5) {
                    put(y + 1, a == 3 ? Blocks.CAULDRON : wood);
                    if (a == 1) put(y + 2, type == Room.ALCHEMY ? Blocks.BREWING_STAND : Blocks.CAKE);
                } else if (z == -2 && a <= 2) put(y + 1, type == Room.KITCHEN ? Blocks.SMOKER : books);
            }
            case CHAPEL -> {
                if (b == 4 && a == 4) fill(y + 1, y + 8, pillar);
                else if (z == -5 && a <= 2) {
                    fill(y + 1, y + 4 - a, star);
                    if (a == 0) lamp(y + 5, false);
                } else if (a >= 2 && a <= 4 && (z == -2 || z == 2)) chair(y + 1, Direction.SOUTH);
            }
        }
    }

    private void chair(int h, Direction facing) {
        put(h, CMBlocks.FADED_DREAMWOOD_STAIRS.getDefaultState().setValue(StairBlock.FACING, facing));
    }

    private void tower(int x, int z, int r) {
        int a = Math.abs(x), b = Math.abs(z);
        if (r == 14) {
            boolean entrance = x == -14 && b <= 2;
            for (int y = entrance ? 8 : 1; y <= 42; y++) {
                boolean window = (a <= 2 || b <= 2) && y % 10 >= 3 && y % 10 <= 8;
                put(y, window ? glass : y % 10 == 0 ? trim : stone);
            }
        } else if (x == 0 && z == 0) fill(1, 62, pillar);
        else if (x == -1 && z == 0) {
            var ladder = Blocks.LADDER.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, pos.getX() < ForgottenLand.CAPITAL ?
                            Direction.EAST : Direction.WEST);
            for (int h = 1; h <= 40; h++) put(h, ladder);
        } else {
            for (int h = 10; h <= 40; h += 10) put(h, r == 9 ? star : wood);
            if (a == 6 && b == 6) fill(1, 54, pillar);
            if (a == 8 && b == 0) {
                for (int y = 1; y < 40; y += 10) {
                    put(y, trim);
                    lamp(y + 1, false);
                }
            }
        }
        int roof = 43 + (14 - r) * 3 / 2;
        fill(roof, roof + 2, a == b || a == 0 || b == 0 ? trim : tiles);
        if (r == 0) {
            fill(roof + 3, roof + 8, star);
            lamp(roof + 9, false);
        }
    }
}
