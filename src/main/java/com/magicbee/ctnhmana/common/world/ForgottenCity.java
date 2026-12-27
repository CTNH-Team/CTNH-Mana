package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.blocks.PsionicPowerTriggerBlock;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.multiblock.Botania;
import dev.shadowsoffire.apotheosis.adventure.Adventure;
import vazkii.botania.api.state.BotaniaStateProperties;
import vazkii.botania.common.block.BotaniaBlocks;
import vazkii.botania.common.block.block_entity.mana.ManaPoolBlockEntity;

/** 每个生成区块独立重建同一份城市布局，只写当前列，不加载相邻区块。 */
final class ForgottenCity {

    private static final int GROUND = 79;
    private static final int APRON = 24;
    private static final int LOT = 24;
    // 最大房型的屋檐占到距地块中心 10 格，剩下的地块边缘连成街巷。
    private static final int LOT_LANE = 11;
    private static final float HOUSE_CHEST_CHANCE = 0.5F;

    private record Plot(int centerX, int centerZ, int halfWidth, int halfDepth) {}

    private enum Industry {
        FORGE,
        MANA,
        BAKERY,
        TIMBER,
        TEXTILE,
        STONE
    }

    private record Workshop(int x, int z, int width, int depth, Industry type) {}

    // 王都南侧的三条货街。西南第二排留给跨三个区块的食品主厂和装卸场。
    private static final Workshop[] WORKSHOPS = {
            new Workshop(-307, 167, 38, 23, Industry.TIMBER),
            new Workshop(-198, 167, 42, 24, Industry.BAKERY),
            new Workshop(-83, 167, 37, 22, Industry.TEXTILE),
            new Workshop(83, 167, 37, 22, Industry.TIMBER),
            new Workshop(198, 167, 42, 24, Industry.STONE),
            new Workshop(307, 167, 38, 23, Industry.FORGE),
            new Workshop(-102, 240, 45, 19, Industry.BAKERY),
            new Workshop(94, 244, 40, 23, Industry.TEXTILE),
            new Workshop(230, 249, 53, 28, Industry.MANA),
            new Workshop(-192, 326, 56, 26, Industry.FORGE),
            new Workshop(-64, 326, 36, 23, Industry.STONE),
            new Workshop(79, 326, 39, 23, Industry.MANA),
            new Workshop(206, 326, 47, 24, Industry.TIMBER)
    };
    private final WorldGenLevel level;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final int cx, cz, radius, plaza, wallHeight;
    private final boolean capital, fountain, twinObservatory;
    private final long seed;
    private final FoodFactory factory;
    private final ForgottenPalace palace;
    private final ForgottenShelter shelter;
    private final Outbuilding outbuilding;
    private final Plot library;
    private final Block brick = CMBlocks.FADED_LIVINGROCK_BRICKS.get();
    private final Block carved = CMBlocks.CHISELED_FADED_LIVINGROCK_BRICKS.get();
    private final Block pillar = CMBlocks.FADED_LIVINGROCK_PILLAR.get();
    private final Block paving = CMBlocks.FADED_PAVING_STONE.get();
    private final Block starChart = CMBlocks.FADED_STAR_CHART_BRICK.get();
    private final Block stone = CMBlocks.FADED_STONE.get();
    private final Block planks = CMBlocks.FADED_DREAMWOOD_PLANKS.get();
    private final Block timber = CMBlocks.FADED_DREAMWOOD.get();
    private final Block glass = CMBlocks.FADED_GLASS.get();
    private final Block tiles = CMBlocks.FADED_TILES.get();

    ForgottenCity(WorldGenLevel level, int x, int z) {
        this.level = level;
        capital = ForgottenLand.nearCapital(x, z, 0);
        cx = capital ? ForgottenLand.CAPITAL : ForgottenLand.cellCenter(x);
        cz = capital ? ForgottenLand.CAPITAL : ForgottenLand.cellCenter(z);
        seed = level.getSeed() ^ Mth.getSeed(cx, 0, cz);
        var random = RandomSource.create(seed);
        int roll = random.nextInt(100);
        int originalRadius = capital ? 500 : roll < 50 ? random.nextInt(49) + 96 :
                roll < 85 ? random.nextInt(65) + 160 : random.nextInt(97) + 256;
        radius = Math.round(originalRadius * 0.79F);
        outbuilding = planOutbuilding(x, z);
        plaza = capital ? 62 : 16 + radius / 12;
        fountain = capital || random.nextBoolean();
        // 按城选型，不消耗房屋和广场的随机序列，也不受区块加载顺序影响。
        twinObservatory = RandomSource.create(seed ^ 0x57A2C41DL).nextBoolean();
        factory = new FoodFactory(level, cx, GROUND, cz, radius);
        palace = capital ? new ForgottenPalace(level, GROUND, seed) : null;
        shelter = capital ? new ForgottenShelter(level, GROUND, seed) : null;
        // 王都馆长宽各约翻倍，小城给北侧观星台、城墙削角及南侧住宅留出间距。
        int width = Mth.clamp(radius / 3 - 5, 20, 37);
        int depth = Mth.clamp(radius / 4 - 3, 16, 27);
        int court = Mth.clamp(radius / 6 + 2, 18, 29);
        library = capital ? new Plot(-271, -269, 61, 45) :
                new Plot(-Math.max(width + court + 2, radius * 53 / 100), -radius * 58 / 100, width, depth);
        wallHeight = capital ? 24 : 12 + radius / 48;
    }

    private void put(int y, BlockState state) {
        level.setBlock(pos.setY(GROUND + y), state, 2);
    }

    private void put(int y, Block block) {
        put(y, block.defaultBlockState());
    }

    private void fill(int low, int high, Block block) {
        for (int y = low; y <= high; y++) put(y, block);
    }

    private int wallDistance(int a, int b) {
        return Math.max(Math.max(a, b) - radius, Math.floorDiv((a + b - radius * 17 / 10) * 7, 10));
    }

    private enum RuralType {
        FARM,
        PASTURE,
        SHED,
        HUT
    }

    private record Outbuilding(int x, int z, Direction facing, RuralType type, int crop) {}

    private Outbuilding planOutbuilding(int worldX, int worldZ) {
        // 与城外旧街共用 64 格街区。每个街区独立抽签，跨区块时用同一种子还原整座建筑。
        int minX = worldX & ~63, minZ = worldZ & ~63;
        var random = RandomSource.create(seed ^ Mth.getSeed(minX, 37, minZ));
        if (random.nextInt(4) != 0) return null;
        var types = RuralType.values();
        var type = types[random.nextInt(types.length)];
        var facing = Direction.from2DDataValue(random.nextInt(4));
        int x = minX + 19 + random.nextInt(30);
        int z = minZ + 19 + random.nextInt(30);
        // 给旧地基、进城道路和削角城墙留出空地，缓坡也不越过群系的稳定边界。
        int buffer = type == RuralType.FARM || type == RuralType.PASTURE ? 14 : 11;
        if (x - minX <= 24 + buffer && z - minZ <= 21 + buffer) return null;
        int a = Math.abs(x - cx), b = Math.abs(z - cz);
        if (Math.min(a, b) < 23 || wallDistance(a, b) <= APRON + 19 ||
                !ForgottenLand.insidePlateau(a, b, capital, 22))
            return null;
        return new Outbuilding(x, z, facing, type, random.nextInt(4));
    }

    private boolean ruralColumn(int worldX, int worldZ) {
        if (outbuilding == null) return false;
        int dx = worldX - outbuilding.x, dz = worldZ - outbuilding.z;
        Direction facing = outbuilding.facing;
        boolean eastWest = facing.getAxis() == Direction.Axis.X;
        int u = eastWest ? dz : dx;
        int v = dx * facing.getStepX() + dz * facing.getStepZ();
        boolean shed = outbuilding.type == RuralType.SHED || outbuilding.type == RuralType.HUT;
        int margin = Math.max(Math.abs(u) - (shed ? 4 : 7), Math.abs(v) - (shed ? 4 : 5));
        if (margin >= 8 || !level.getBiome(pos.set(worldX, GROUND, worldZ)).is(Alfheim.FORGOTTEN_LAND)) {
            return false;
        }
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, worldX, worldZ) - 1;
        int height = Mth.floor(Mth.lerp(Math.max(0, margin) / 8.0, GROUND, surface) + 0.5);
        gradeColumn(surface, height, CMBlocks.FORGOTTEN_PATH.get());
        if (margin <= 0) {
            if (shed) {
                farmShed(u, v, facing, eastWest ? Direction.SOUTH : Direction.EAST, outbuilding.type == RuralType.HUT);
            } else {
                farmField(u, v, facing, outbuilding.type == RuralType.PASTURE, outbuilding.crop);
            }
        }
        return true;
    }

    private void gradeColumn(int surface, int height, Block top) {
        for (int y = surface; y > height; y--) put(y - GROUND, Blocks.AIR);
        for (int y = Math.max(surface, level.getMinBuildHeight()); y < height; y++) put(y - GROUND, stone);
        put(height - GROUND, top);
    }

    boolean buildColumn(int worldX, int worldZ) {
        if (ruralColumn(worldX, worldZ)) return true;
        int x = worldX - cx, z = worldZ - cz;
        int a = Math.abs(x), b = Math.abs(z);
        if (Math.max(a, b) > radius + APRON) return false;
        // 削角边的内外两层间距按对角线折算，四面城门对齐十字主街。
        int cut = radius * 17 / 10;
        int distance = wallDistance(a, b);
        if (distance > APRON || !level.getBiome(pos.set(worldX, GROUND, worldZ)).is(Alfheim.FORGOTTEN_LAND)) {
            return false;
        }
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, worldX, worldZ) - 1;
        int lane = Math.min(a, b);
        double blend = (distance - 6) / 18.0;
        int height = Mth.floor(Mth.lerp(Mth.clamp(blend, 0, 1), GROUND, surface) + 0.5);
        // 平整城内地基，城外逐渐接回旧地表。地基下方保留原有洞穴。
        int gate = capital ? 7 : 4;
        gradeColumn(surface, height, lane <= gate ? paving : CMBlocks.FORGOTTEN_PATH.get());
        if (distance > 6) return true;
        if (distance >= -5) {
            rampart(distance, lane, gate, a + b > cut - 8, Math.max(a, b));
        } else if (a * a + b * b <= plaza * plaza) {
            square(x, z);
        } else if (shelter != null && shelter.buildColumn(x, z, pos)) {
            return true;
        } else if (palace != null && palace.buildColumn(x, z, pos)) {
            return true;
        } else if (!libraryColumn(x, z) && !factory.buildColumn(worldX, worldZ) && !observatory(x, z) &&
                !marketColumn(x, z) && !(capital && industrialColumn(x, z))) {
                    residential(x, z);
                    if (lane == gate + 1 && Math.max(a, b) % 20 == 10 && distance < -10) lampPost();
                }
        return true;
    }

    private void farmField(int x, int v, Direction outward, boolean pasture, int cropType) {
        int a = Math.abs(x), b = Math.abs(v);
        if (a == 7 || b == 5) {
            if (x == 0 && v == -5) {
                put(1, CMBlocks.FADED_DREAMWOOD_FENCE_GATE.getDefaultState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, outward));
            } else if (a == 7 && b == 5) {
                put(1, timber);
            } else {
                boolean eastWest = (outward.getAxis() == Direction.Axis.X) == (a == 7);
                put(1, CMBlocks.FADED_DREAMWOOD_FENCE.getDefaultState()
                        .setValue(FenceBlock.EAST, eastWest).setValue(FenceBlock.WEST, eastWest)
                        .setValue(FenceBlock.NORTH, !eastWest).setValue(FenceBlock.SOUTH, !eastWest));
            }
            return;
        }
        if (!pasture) {
            if (x == 0) {
                if (v == 4) put(1, Blocks.COMPOSTER);
            } else if (a == 4 && b < 4) {
                put(-1, stone);
                put(0, Blocks.WATER);
            } else {
                put(0, Blocks.FARMLAND.defaultBlockState().setValue(BlockStateProperties.MOISTURE, 7));
                var crop = switch ((cropType + (x < 0 ? 0 : 1)) % 4) {
                    case 0 -> Blocks.WHEAT;
                    case 1 -> Blocks.CARROTS;
                    case 2 -> Blocks.POTATOES;
                    default -> CMBlocks.FADED_WHEAT_CROP.get();
                };
                put(1, crop.defaultBlockState().setValue(BlockStateProperties.AGE_7,
                        3 + Math.floorMod(Mth.getSeed(pos) ^ seed, 5)));
            }
        } else {
            // 空牧场只留下饮水槽、饲草和踩出的泥地。
            put(0, (Mth.getSeed(pos) & 7) == 0 ? Blocks.COARSE_DIRT : Blocks.GRASS_BLOCK);
            if (x == -5 && b <= 1) put(1, Blocks.WATER_CAULDRON.defaultBlockState()
                    .setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
            else if (x >= 4 && v >= 3) fill(1, x == 5 ? 2 : 1, Blocks.HAY_BLOCK);
            else if (a > 1 && (Mth.getSeed(pos) & 7) == 1) put(1, Blocks.GRASS);
        }
    }

    private void farmShed(int x, int z, Direction outward, Direction along, boolean enclosed) {
        int a = Math.abs(x), b = Math.abs(z);
        if (b > 4) return;
        if (a <= 3 && b <= 3) {
            put(0, enclosed ? planks : stone);
            if (a == 3 && b == 3) fill(1, 4, timber);
            else if (enclosed && (a == 3 || b == 3)) {
                if (x == 0 && z == -3) {
                    var door = CMBlocks.FADED_DOOR.getDefaultState().setValue(DoorBlock.FACING, outward);
                    put(1, door);
                    put(2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
                    fill(3, 4, planks);
                } else {
                    fill(1, 4, planks);
                    if (a == 3 && b <= 1) put(2, glass);
                }
            } else if (z == 2 && a <= 2) {
                put(1, x == 0 ? Blocks.CRAFTING_TABLE : Blocks.BARREL);
            } else if (a == 2 && b <= 1) fill(1, b == 0 ? 2 : 1, Blocks.HAY_BLOCK);
        }
        int roof = 7 - a;
        if (enclosed && b == 3 && a <= 2) fill(5, roof - 1, planks);
        if (a == 0) put(roof, tiles);
        else put(roof, CMBlocks.FADED_TILE_STAIRS.getDefaultState()
                .setValue(StairBlock.FACING, x < 0 ? along : along.getOpposite()));
    }

    void furnish(int minX, int minZ) {
        factory.furnish(minX, minZ);
    }

    private void lampPost() {
        put(1, carved);
        fill(2, 3, CMBlocks.FADED_LIVINGROCK_BRICK_WALL.get());
        put(4, pillar);
        put(5, CMBlocks.FORGOTTEN_LANTERN.get());
        // WorldGenRegion 不执行正常的玩家放置回调。
        level.scheduleTick(pos.immutable(), CMBlocks.FORGOTTEN_LANTERN.get(), 1 + Math.floorMod(pos.hashCode(), 20));
    }

    // 王都南门接宫前横街，普通馆东门经横街通往观星台。两种馆共用完整的三层内装。
    private boolean libraryColumn(int cityX, int cityZ) {
        int x = cityX - library.centerX, z = cityZ - library.centerZ;
        int a = Math.abs(x), b = Math.abs(z);
        int w = library.halfWidth, d = library.halfDepth;
        if (a > w || b > d) {
            if (capital && ((a <= 3 && z > d && cityZ <= -205) ||
                    (Math.abs(cityZ + 205) <= 3 && x >= 0 && cityX < 0))) {
                put(0, paving);
                return true;
            }
            if (!capital && x > w && b <= 2 && cityX < -Mth.clamp(radius / 6 + 2, 18, 29)) {
                put(0, paving);
                return true;
            }
            return false;
        }
        if (a <= 10 && b <= 10) archiveColumn(x, z);
        boolean wall = a == w || b == d;
        boolean pier = a == w && b == d || a == w && b % 5 == 3 || b == d && a % 5 == 3;
        boolean entrance = z == d && a <= 2 || x == w && b <= 2;
        // 首层挑高十二格，西侧折返梯第一跑十二级、第二跑七级，共用北端平台。
        int stairX = x + w - 1;
        boolean stairwell = stairX >= 0 && stairX < 4 && z >= -7 && z <= 8;
        boolean lower = stairwell && stairX < 2 && z >= -5 && z <= 6;
        boolean upper = stairwell && stairX >= 2 && z >= -5 && z <= 1;
        for (int floor = 0; floor < 3; floor++) {
            int y = floor == 0 ? 0 : floor == 1 ? 12 : 19;
            int ceiling = floor == 0 ? 11 : y + 6;
            // 中央井从阅览厅直达天窗。上层只在井口边缘保留楼板和护栏。
            if (floor > 0 && a <= 4 && b <= 4 && a + b <= 6) continue;
            if (!(lower && floor == 1 || upper && floor == 2)) {
                put(y, wall ? brick : a <= 1 || b <= 1 ? paving : planks);
            }
            if (wall) {
                if (pier) {
                    fill(y + 1, ceiling, pillar);
                } else if (floor == 0 && entrance) {
                    fill(10 - (z == d ? a : b), ceiling, carved);
                } else {
                    put(y + 1, brick);
                    fill(y + 2, ceiling - 1, glass);
                    if (floor == 0) put(6, timber);
                    put(ceiling, carved);
                }
            } else if (stairwell) {
                if (floor == 0 && (lower || upper)) {
                    put(upper ? 18 + z : 7 - z, CMBlocks.FADED_LIVINGROCK_BRICK_STAIRS.getDefaultState()
                            .setValue(StairBlock.FACING, upper ? Direction.SOUTH : Direction.NORTH));
                }
            } else {
                libraryInterior(x, z, y, w, d);
            }
        }
        if (a <= 5 && Math.abs(z + 10) <= 5) {
            libraryDome(x, z + 10);
            return true;
        }
        int edge = Math.min(w - a, d - b);
        int skylight = Math.max(Math.max(a, b), a + b - 4);
        if (edge == 0) {
            put(26, carved);
            put(27, pier ? pillar : CMBlocks.FADED_LIVINGROCK_BRICK_WALL.get());
            if (pier) put(28, starChart);
        } else {
            int rise = Math.min(4, edge);
            if (skylight >= 7) put(25 + rise, tiles);
            put(26 + rise, skylight < 7 ? glass : skylight == 7 ? starChart : tiles);
        }
        return true;
    }

    private void libraryInterior(int x, int z, int y, int w, int d) {
        int a = Math.abs(x), b = Math.abs(z);
        if (y == 0 && a <= 11 && b <= 11) {
            readingRoom(x, z);
            return;
        }
        if (y > 0 && a <= 5 && b <= 5 && a + b <= 7) {
            put(y, carved);
            put(y + 1, CMBlocks.FADED_LIVINGROCK_BRICK_WALL.get());
            return;
        }
        if (y == 12 && a >= 3 && a <= 15 && b >= 4 && b <= 14) {
            // 十字走廊的四间研习室，房门都朝向中央横廊。
            int dx = x - Integer.signum(x) * 9;
            int dz = z - Integer.signum(z) * 9;
            if (Math.abs(dx) == 6 || Math.abs(dz) == 5) {
                if (b == 4 && Math.abs(dx) <= 1) fill(17, 18, carved);
                else if (Math.abs(dx) == 6 && Math.abs(dz) <= 2) {
                    put(13, timber);
                    fill(14, 17, glass);
                    put(18, timber);
                } else fill(13, 18, Math.abs(dx) == 7 ? timber : CMBlocks.FADED_BOOKSHELF.get());
            } else if (x < 0 && z < 0) manaEnchanter(dx, dz);
            else if (x > 0 && z < 0) enchantmentWing(dx, dz);
            else if (x < 0) armory(dx, dz);
            else brewery(dx, dz);
            return;
        }
        if (y == 19 && a <= 5 && z <= -6 && z >= -15) {
            // 北侧星图廊留出登顶通道。
            put(19, x == 0 ? starChart : paving);
            return;
        }
        if (y == 19 && Math.abs(x - 11) <= 5 && b <= 6) {
            ritualHall(x - 11, z);
            return;
        }
        if (y == 19 && Math.abs(x + 10) <= 5 && b <= 5) {
            plateHall(x + 10, z);
            return;
        }
        if (z == d - (y == 12 ? 1 : 3) && (x == -3 || y == 0 && x == 3)) {
            libraryChest(y + 1, y == 0 ? "books" : y == 12 ? "enchanting" : "mana");
            return;
        }
        // 书架按列排布，中间通道和横向过道贯穿整层，书架端头用失色梦之木包边。
        if (a >= 4 && a <= w - 3 && a % 4 == 0 && b >= 3 && b <= d - 3 && b % 9 != 0) {
            boolean end = b == 3 || b == d - 3 || b % 9 == 1 || b % 9 == 8;
            int top = y == 0 ? 8 : y + 4;
            fill(y + 1, top, end ? timber : CMBlocks.FADED_BOOKSHELF.get());
            if (y == 0) put(5, timber);
            put(top + 1, CMBlocks.FADED_DREAMWOOD_SLAB.get());
        } else if (a == 2 && b % 7 == 4 && b < d - 2) {
            int lamp = y == 0 ? 8 : y + 5;
            fill(lamp + 1, y == 0 ? 11 : y == 19 ? 29 : 18, Blocks.CHAIN);
            put(lamp, CMBlocks.FORGOTTEN_LANTERN.getDefaultState().setValue(BlockStateProperties.HANGING, true));
            level.scheduleTick(pos.immutable(), CMBlocks.FORGOTTEN_LANTERN.get(),
                    1 + Math.floorMod(pos.hashCode(), 20));
        }
    }

    private void readingRoom(int x, int z) {
        int a = Math.abs(x), b = Math.abs(z);
        // 中心三格见方为整块星图封板，通往四侧书架的十字走道不放家具。
        put(0, (a <= 1 && b <= 1) || a == b || a + b == 6 ? starChart : paving);
        if (a == 9 && b == 9) {
            fill(1, 11, pillar);
        } else if (a == 6 && b >= 2 && b <= 7) {
            put(1, planks);
            if (b == 4) put(2, Blocks.LECTERN.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, x < 0 ? Direction.EAST : Direction.WEST));
            else if (b == 2 || b == 7) put(2, Blocks.WHITE_CANDLE);
        } else if ((a == 5 || a == 7) && (b == 3 || b == 5 || b == 7)) {
            boolean east = (x > 0) == (a == 7);
            put(1, CMBlocks.FADED_DREAMWOOD_STAIRS.getDefaultState()
                    .setValue(StairBlock.FACING, east ? Direction.EAST : Direction.WEST));
        } else if (a == 11 && b >= 3 && b <= 9 || b == 11 && a >= 3 && a <= 9) {
            fill(1, 7, CMBlocks.FADED_BOOKSHELF.get());
            put(8, CMBlocks.FADED_DREAMWOOD_SLAB.get());
        }
        // 层间悬挂十字吊灯，中心透过玻璃天窗可见。
        if (x == 0 && z == 0) {
            fill(17, 29, Blocks.CHAIN);
            put(16, starChart);
        } else if ((a == 0 || b == 0) && a + b <= 3) put(16, carved);
        if ((a == 0 || b == 0) && (a + b == 3 || a + b == 0)) {
            int y = a + b == 0 ? 12 : 14;
            fill(y + 1, 15, Blocks.CHAIN);
            put(y, CMBlocks.FORGOTTEN_LANTERN.getDefaultState().setValue(BlockStateProperties.HANGING, true));
            level.scheduleTick(pos.immutable(), CMBlocks.FORGOTTEN_LANTERN.get(), 1);
        }
    }

    private void archiveColumn(int x, int z) {
        int a = Math.abs(x), b = Math.abs(z);
        put(-9, a == b ? starChart : tiles);
        if (a == 10 || b == 10) {
            fill(-8, -1, brick);
            return;
        }
        fill(-8, -2, Blocks.AIR);
        if (a == 0 && b == 0) {
            // WorldGenRegion 不调用玩家放置回调，首个方块刻需显式排入队列。
            var trigger = CMBlocks.PSIONIC_POWER_TRIGGER.get();
            put(-1, trigger.defaultBlockState().setValue(PsionicPowerTriggerBlock.ARCHIVE, true));
            level.scheduleTick(pos.immutable(), trigger, 1);
        } else put(-1, carved);
        if (a <= 1 && b <= 1) {
            // 水池与地板齐平，避免入口开启时站在星图上的玩家摔伤。
            put(-10, starChart);
            put(-9, Blocks.WATER);
        }
        if (x == 0 && z == -2) fill(-8, -2, brick);
        if (x == 0 && z == -1) {
            var ladder = Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                    Direction.SOUTH);
            for (int h = -8; h <= -2; h++) put(h, ladder);
        }
        if ((a == 4 || a == 8) && b <= 7 && b != 1) {
            fill(-8, -3, b == 7 ? timber : CMBlocks.FADED_BOOKSHELF.get());
        } else if (a == 2 && z == 6) {
            libraryChest(-8, "forbidden");
        } else if (a == 2 && b == 4) {
            put(-8, carved);
            put(-7, Blocks.SOUL_LANTERN);
        } else if (a == 0 && z == 6) put(-8, Blocks.LECTERN);
    }

    // 三楼星图廊尽头沿梯进入屋顶观测室，天窗下的中央挑空保持完整。
    private void libraryDome(int x, int z) {
        int r2 = x * x + z * z;
        if (r2 > 25) {
            put(30, tiles);
            return;
        }
        if (x == 0 && z == -3) {
            var ladder = Blocks.LADDER.defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
            for (int y = 20; y <= 30; y++) put(y, ladder);
        } else {
            if (x == 0 && z == -4) fill(20, 29, pillar);
            put(30, x == 0 || z == 0 || Math.abs(x) == Math.abs(z) ? starChart : paving);
        }
        if (r2 > 16) {
            put(31, carved);
            put(32, glass);
        }
        if (r2 == 0) {
            put(31, pillar);
            put(32, BotaniaBlocks.manaPylon);
        } else if (x == 3 && z == 0) libraryChest(31, "astronomy");
        else if (x == -3 && z == 0) put(31, Blocks.CARTOGRAPHY_TABLE);
        for (int y = 0; y <= 5; y++) {
            int shell = r2 + y * y;
            // 天顶留一条南北向观测缝，使用望远镜时能直接看到类星体。
            if (shell > 16 && shell <= 25 && !(x == 0 && y >= 2)) {
                put(33 + y, y < 3 && (x == 0 || z == 0) ? pillar : glass);
            }
        }
    }

    static ItemStack book(String title, String author, String... text) {
        var book = new ItemStack(Items.WRITTEN_BOOK);
        var tag = book.getOrCreateTag();
        tag.putString("title", title);
        tag.putString("author", author);
        var pages = new ListTag();
        for (String page : text) pages.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(page))));
        tag.put("pages", pages);
        return book;
    }

    private void libraryChest(int y, String loot) {
        put(y, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
        RandomizableContainerBlockEntity.setLootTable(level, RandomSource.create(seed ^ pos.asLong()),
                pos.immutable(), CTNHMana.id("chests/forgotten_library_" + loot));
    }

    private void enchantmentWing(int x, int z) {
        if (x == 0 && z == 0) {
            put(12, starChart);
            put(13, Blocks.ENCHANTING_TABLE);
        } else if (Math.max(Math.abs(x), Math.abs(z)) == 2 && !(x == 0 && z == 2)) {
            // 朝向南侧房门开口，其余十五个书架和附魔台间留空。
            put(13, CMBlocks.FADED_BOOKSHELF.get());
        } else if (x == -4 && z == 1) put(13, Blocks.ANVIL);
        else if (x == -4 && z == -1) libraryChest(13, "enchanted_books");
        else if (x == 5 && Math.abs(z) <= 3 && z % 2 != 0) {
            Block station = switch (z) {
                case -3 -> Adventure.Blocks.REFORGING_TABLE.get();
                case -1 -> Adventure.Blocks.SALVAGING_TABLE.get();
                case 1 -> Adventure.Blocks.GEM_CUTTING_TABLE.get();
                default -> Blocks.ANVIL;
            };
            put(13, station);
        }
    }

    private void armory(int x, int z) {
        if (x == -5 && (z == 2 || z == 3)) {
            put(13, Blocks.WHITE_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.SOUTH)
                    .setValue(BedBlock.PART, z == 3 ? BedPart.HEAD : BedPart.FOOT));
        } else if (z == 3 && x >= -3 && x <= 3) {
            put(13, carved);
            // 仅在脚下这一列创建实体，跨区块时不会重复摆放。
            var stand = new ArmorStand(level.getLevel(), pos.getX() + 0.5, GROUND + 14, pos.getZ() + 0.5);
            stand.setYRot(180);
            level.addFreshEntity(stand);
        } else if (x == 5 && z == 3) libraryChest(13, "armory");
        else if (x == 5 && Math.abs(z) <= 1) {
            Block station = switch (z) {
                case -1 -> Adventure.Blocks.SIMPLE_REFORGING_TABLE.get();
                case 0 -> Adventure.Blocks.GEM_CUTTING_TABLE.get();
                default -> Adventure.Blocks.AUGMENTING_TABLE.get();
            };
            put(13, station);
        } else if (x == -5 && Math.abs(z) <= 1) {
            put(13, planks);
            put(14, z == 0 ? Blocks.GRINDSTONE : Blocks.ANVIL);
        }
    }

    // Botania 450 的长轴沿 X，两端水晶距中心五格，水晶下及内圈对角共十朵花。
    private void manaEnchanter(int x, int z) {
        int a = Math.abs(x), b = Math.abs(z);
        boolean pylon = a == 4 && b == 3 || a == 5 && b == 0;
        if (pylon || a == 1 && b == 1) {
            put(12, Blocks.DIRT);
            put(13, BotaniaBlocks.whiteFlower);
            if (pylon) put(14, BotaniaBlocks.manaPylon);
        } else if (a <= 2 && b <= 2 && a + b < 4) {
            put(12, Blocks.OBSIDIAN);
            if (a + b == 0) put(13, BotaniaBlocks.enchanter.defaultBlockState()
                    .setValue(BotaniaStateProperties.ENCHANTER_DIRECTION, Direction.Axis.X));
        }
    }

    private void brewery(int x, int z) {
        if (x == 0 && z == 0) {
            put(12, starChart);
            put(13, BotaniaBlocks.brewery);
        } else if (Math.abs(x) == 4 && Math.abs(z) <= 2 && z % 2 == 0) {
            if (z == 0) put(13, Blocks.CAULDRON);
            else put(13, Blocks.WATER_CAULDRON.defaultBlockState()
                    .setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        } else if (x == 0 && z == 4) libraryChest(13, "potions");
        else if (Math.abs(x) == 2 && z == 4) {
            put(13, planks);
            put(14, Blocks.BREWING_STAND);
        }
    }

    private void chargedPool(int y) {
        put(y, BotaniaBlocks.manaPool);
        if (level.getBlockEntity(pos) instanceof ManaPoolBlockEntity pool) {
            var data = pool.saveWithoutMetadata();
            data.putInt("mana", 250_000);
            pool.load(data);
        }
    }

    private void plateHall(int x, int z) {
        int a = Math.abs(x), b = Math.abs(z);
        if (a <= 1 && b <= 1) {
            // 四角及中央为活石，四条边的中点为青金石块。
            put(19, a == b ? BotaniaBlocks.livingrock : Blocks.LAPIS_BLOCK);
            if (a + b == 0) put(20, BotaniaBlocks.terraPlate);
        } else if (a == 3 && b == 0) chargedPool(20);
        else if (a == 4 && b == 4) fill(20, 24, pillar);
        else if (Math.max(a, b) == 4) put(19, starChart);
    }

    private void ritualHall(int x, int z) {
        int a = Math.abs(x), b = Math.abs(z);
        int ring = Math.max(a, b);
        put(19, ring == 5 || a == b ? starChart : paving);
        if (ring == 0) {
            // 世界生成不会调用玩家放置回调，必须显式放置上半部。
            put(20, Botania.ELEMENT_RITUAL_ALTAR.getBlock());
            put(21, CMBlocks.RITUAL_CROWN.get());
        } else if (a == 1 && b == 1) {
            put(20, CMBlocks.ELEMENT_RELAY.get());
        } else if (ring == 4 && (a == b || a == 0 || b == 0)) {
            put(20, CMBlocks.RUNE_STAND.get());
        } else if (a == 3 && b == 3) chargedPool(20);
        else if (x == 0 && z == -6) put(20, BotaniaBlocks.runeAltar);
    }

    private boolean industrialColumn(int x, int z) {
        if (z < 140 || z > 370 || Math.abs(x) <= 8) return false;
        int road = z < 218 ? 205 : z < 296 ? 286 : 365;
        int reach = road == 205 ? 340 : 275;
        if (Math.abs(x) <= reach && Math.abs(z - road) <= 5) {
            put(0, Math.abs(z - road) == 5 ? carved : paving);
            if (Math.abs(z - road) == 5 && Math.abs(x) % 24 == 12) {
                boolean driveway = false;
                for (Workshop shop : WORKSHOPS) {
                    if (Math.abs(x - shop.x) <= 4 && Math.abs(z - shop.z) <= 51) driveway = true;
                }
                if (!driveway) lampPost();
            }
            return true;
        }
        for (Workshop shop : WORKSHOPS) {
            int dx = x - shop.x, dz = z - shop.z;
            int a = Math.abs(dx), b = Math.abs(dz);
            if (a > shop.width + 3 || b > shop.depth + 3) {
                // 贯通正门和背门，北侧第一排由南门接入。
                if (a <= 3 && (z >= 205 || dz > 0 && shop.z == 167) &&
                        Math.abs(dz) <= 51 && (shop.z != 167 || z <= 205)) {
                    put(0, paving);
                    return true;
                }
                continue;
            }
            put(0, paving);
            if (a <= shop.width && b <= shop.depth) workshopColumn(shop, dx, dz);
            return true;
        }
        return false;
    }

    private void workshopColumn(Workshop shop, int x, int z) {
        int a = Math.abs(x), b = Math.abs(z);
        int height = switch (shop.type) {
            case FORGE, MANA -> 17;
            case BAKERY, STONE -> 14;
            default -> 11;
        };
        boolean hot = shop.type == Industry.FORGE || shop.type == Industry.BAKERY;
        boolean end = b == shop.depth;
        boolean side = a == shop.width;
        if (end || side) {
            if (end && a <= 4) {
                fill(9 - a / 2, height, carved);
            } else if (end && side || (end ? a : b) % 8 == 0) {
                fill(1, height, pillar);
            } else {
                fill(1, 3, brick);
                fill(4, height - 3, glass);
                fill(height - 2, height, brick);
            }
        } else {
            // 中间留九格货道，两侧按八格一组排布工位和分隔货架。
            if (a % 16 == 8 && b == shop.depth - 4) fill(1, height, pillar);
            if (b % 10 == 0) fill(height - 1, height, timber);
            if (a >= 6 && a <= shop.width - 4 && b <= shop.depth - 6) {
                if (b % 10 == 5 && a % 8 >= 2 && a % 8 <= 6) {
                    put(1, a % 8 == 4 ? workstation(shop.type) : planks);
                    if (a % 8 == 2) put(2, Blocks.BARREL);
                    if (a % 8 == 6) put(2, workshopGoods(shop.type));
                } else if (b % 10 == 0 && a % 8 == 0) {
                    fill(1, 3, brick);
                    fill(4, height - 2, pillar);
                }
            }
        }
        // 高低错落的天窗和炉房双烟囱，在空中也能区分厂种。
        int pitch = Math.floorMod(x, 12);
        int rise = Math.min(pitch, 12 - pitch) / 2;
        if (end || side) fill(height + 1, height + 1 + rise, brick);
        put(height + 1 + rise, !end && !side && pitch >= 4 && pitch <= 7 ? glass : tiles);
        if (hot && Math.abs(a - 16) <= 1 && Math.abs(z + shop.depth - 5) <= 1) {
            fill(1, height + 11, brick);
            put(height + 12, carved);
        }
    }

    private Block workstation(Industry type) {
        return switch (type) {
            case FORGE -> Blocks.BLAST_FURNACE;
            case MANA -> BotaniaBlocks.livingrockAltar;
            case BAKERY -> Blocks.SMOKER;
            case TIMBER -> Blocks.CRAFTING_TABLE;
            case TEXTILE -> Blocks.LOOM;
            case STONE -> Blocks.STONECUTTER;
        };
    }

    private Block workshopGoods(Industry type) {
        return switch (type) {
            case FORGE -> Blocks.ANVIL;
            case MANA -> CMBlocks.POTTED_FADED_MYSTICAL_FLOWER.get();
            case BAKERY -> Blocks.HAY_BLOCK;
            case TIMBER -> timber;
            case TEXTILE -> Blocks.WHITE_WOOL;
            case STONE -> carved;
        };
    }

    private enum Shop {
        SMITH,
        GROCER,
        SWEETS,
        POTIONS,
        BOOKS,
        FLOWERS,
        TAILOR,
        MAPS
    }

    private static final Shop[] SHOPS = Shop.values();

    // 普通城市在东南住宅外缘摆两排，王都东西市各有两条相向的商街。
    private boolean marketColumn(int x, int z) {
        int width = capital ? 19 : 13;
        int depth = capital ? 24 : 15;
        int startZ = capital ? -161 : Math.max(plaza + 2, Math.max(9 + LOT, radius * 3 / 10) + 1);
        int u = capital ? Math.abs(x) - 37 : x - 7;
        int v = z - startZ;
        if (v < 0 || v >= depth * (capital ? 4 : 2)) return false;
        if (u < 0) {
            if ((capital || x >= 0) && Math.abs(v % (2 * depth) - depth) <= 2) {
                put(0, paving);
                return true;
            }
            return false;
        }
        if (u >= width * 4) return false;
        int col = u / width, row = v / depth;
        int dx = (u % width - width / 2) * Integer.signum(x);
        int dz = v % depth - depth / 2;
        Direction front = row % 2 == 0 ? Direction.SOUTH : Direction.NORTH;
        int index = Math.floorMod(seed + row * 4L + col + (x < 0 ? 3 : 0) + row / 2, SHOPS.length);
        put(0, paving);
        if (capital && dx == 8 && dz == 0) lampPost();
        if (Math.abs(dx) <= 5 && Math.abs(dz) <= 6) {
            shopColumn(SHOPS[index], dx, dz * front.getStepZ(), front);
        }
        return true;
    }

    // 局部正 Z 朝向顾客。柜台旁留出通路，店内的货箱和工作台均能直接使用。
    private void shopColumn(Shop shop, int x, int z, Direction front) {
        int a = Math.abs(x);
        boolean forge = shop == Shop.SMITH;
        boolean gable = forge || shop == Shop.BOOKS || shop == Shop.MAPS;
        Block frame = forge ? pillar : timber;
        if (z >= -4 && z <= 3 && a <= 4) {
            put(0, forge ? brick : planks);
            if (a == 4 || z == -4) {
                if (a == 4 && (z == -4 || z == 3)) fill(1, 5, frame);
                else {
                    put(1, brick);
                    fill(2, 3, a == 4 && Math.abs(z) <= 1 ? glass : forge ? stone : planks);
                    put(4, frame);
                }
            } else if (z == 3) {
                if (x != -3) put(1, forge ? carved : planks);
                if (x == 1) put(2, merchandise(shop));
                put(4, frame);
            } else if (z == -3) {
                if (x == -3) {
                    put(1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, front));
                    RandomizableContainerBlockEntity.setLootTable(level, RandomSource.create(pos.asLong() ^ seed),
                            pos.immutable(), CTNHMana.id("chests/forgotten_shop_" +
                                    shop.name().toLowerCase(java.util.Locale.ROOT)));
                } else if (a <= 1) {
                    shopWorkstation(shop, x, front);
                }
            } else if (x == 3 && Math.abs(z) <= 1) {
                if (shop == Shop.BOOKS) fill(1, 3, CMBlocks.FADED_BOOKSHELF.get());
                else {
                    put(1, planks);
                    if (z != 0) put(2, merchandise(shop));
                }
            }
        }
        if (z == 4 && x == -3) {
            put(4, frame);
            put(3, CMBlocks.FORGOTTEN_LANTERN.getDefaultState().setValue(BlockStateProperties.HANGING, true));
            level.scheduleTick(pos.immutable(), CMBlocks.FORGOTTEN_LANTERN.get(),
                    1 + Math.floorMod(pos.hashCode(), 20));
        }
        if (z >= -5 && z <= 4) {
            int rise = gable ? (5 - a) / 2 : Math.min(5 - a, Math.min(z + 5, 4 - z)) / 2;
            if (rise > 0 && (z == -4 || z == 3)) fill(5, 4 + rise, frame);
            put(5 + rise, shop == Shop.FLOWERS && a <= 2 && Math.abs(z) <= 2 ? glass : tiles);
            if (forge && x == 1 && z == -3) {
                fill(2, 9, brick);
                put(10, carved);
            }
        } else if (z >= 5 && a <= 4) {
            if (a == 4 && z == 6) fill(1, 3, CMBlocks.FADED_DREAMWOOD_FENCE.get());
            Block stripe = switch (shop) {
                case SMITH, BOOKS -> Blocks.GRAY_WOOL;
                case GROCER, FLOWERS -> Blocks.GREEN_WOOL;
                case SWEETS, TAILOR -> Blocks.PINK_WOOL;
                case POTIONS, MAPS -> Blocks.BLUE_WOOL;
            };
            put(4, a % 2 == 0 ? stripe : Blocks.WHITE_WOOL);
        }
    }

    private Block merchandise(Shop shop) {
        return switch (shop) {
            case SMITH -> Blocks.ANVIL;
            case GROCER -> Blocks.PUMPKIN;
            case SWEETS -> Blocks.CAKE;
            case POTIONS -> Blocks.BREWING_STAND;
            case BOOKS -> Blocks.LECTERN;
            case FLOWERS -> CMBlocks.POTTED_FADED_MYSTICAL_FLOWER.get();
            case TAILOR -> Blocks.WHITE_WOOL;
            case MAPS -> Blocks.WHITE_CANDLE;
        };
    }

    private void shopWorkstation(Shop shop, int x, Direction front) {
        Block station = switch (shop) {
            case SMITH -> x == 1 ? Blocks.BLAST_FURNACE : x == 0 ? Blocks.SMITHING_TABLE : Blocks.ANVIL;
            case GROCER -> x == 0 ? Blocks.SMOKER : Blocks.BARREL;
            case SWEETS -> x == 0 ? Blocks.FURNACE : Blocks.CRAFTING_TABLE;
            case POTIONS -> x == 0 ? Blocks.CAULDRON : Blocks.BREWING_STAND;
            case BOOKS -> CMBlocks.FADED_BOOKSHELF.get();
            case FLOWERS -> x == 0 ? BotaniaBlocks.livingrockAltar : Blocks.COMPOSTER;
            case TAILOR -> x == 0 ? Blocks.LOOM : Blocks.WHITE_WOOL;
            case MAPS -> x == 0 ? Blocks.CARTOGRAPHY_TABLE : CMBlocks.FADED_BOOKSHELF.get();
        };
        var state = station.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, front);
        }
        put(1, state);
    }

    private void rampart(int d, int lane, int gate, boolean diagonal, int outer) {
        int along = diagonal ? outer - lane : lane;
        boolean tower = !diagonal && (Math.abs(lane - gate - 5) <= 3 ||
                (lane > gate + 12 && lane < radius * 7 / 10 - 8 && Math.abs((lane + 24) % 48 - 24) <= 4));
        int h = wallHeight;
        if (tower && d <= 3) {
            int offset = lane < gate + 12 ? Math.abs(lane - gate - 5) : Math.abs((lane + 24) % 48 - 24);
            fill(1, h + 4, offset == 0 ? pillar : brick);
            put(h + 5, carved);
            put(h + 6, tiles);
            if (offset <= 2 && Math.abs(d + 1) <= 2) put(h + 7, tiles);
            if (offset == 0 && d == -1) fill(h + 8, h + 10, CMBlocks.FADED_LIVINGROCK_BRICK_WALL.get());
        } else if (d >= -4 && d <= 0) {
            int arch = lane <= gate ? h - 4 - lane * lane / gate : 0;
            fill(arch + 1, h - 1, lane == gate + 1 ? pillar : brick);
            if (arch > 0) put(arch + 1, carved);
            put(h, paving);
            if (d == -4 || d == 0) {
                put(h + 1, brick);
                if (along % 4 < 2) put(h + 2, CMBlocks.FADED_LIVINGROCK_BRICK_WALL.get());
            }
        }
    }

    private void square(int x, int z) {
        int a = Math.abs(x), b = Math.abs(z);
        int r = Mth.floor(Math.hypot(x, z));
        put(0, r == plaza - 1 || r == plaza * 2 / 3 || a == b ? carved : paving);
        if (r > plaza / 2) decorateSquare(x, z);
        if (fountain) {
            int basin = capital ? 24 : Math.max(6, plaza / 3);
            if (r == basin) {
                put(1, brick);
                put(2, CMBlocks.FADED_LIVINGROCK_BRICK_SLAB.get());
            } else if (r < basin) {
                // 浅水边缘留四簇挺水芦苇。底部必须有可扎根的基质，且下半株保留水源。
                if (r == basin - 1 && Math.abs(a - b) <= 2) {
                    put(0, Blocks.CLAY);
                    put(1, CMBlocks.ELVEN_REED.getDefaultState().setValue(BlockStateProperties.WATERLOGGED, true));
                    put(2, CMBlocks.ELVEN_REED.getDefaultState()
                            .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
                } else put(1, Blocks.WATER);
                int tiers = capital ? 3 : 1;
                // 层层收窄的托盘，水从顶端沿石柱流向下层。最外圈水池封闭。
                for (int i = 1; i <= tiers; i++) {
                    int tray = (tiers - i + 1) * (capital ? 4 : 3);
                    if (r <= tray) put(i * 5, r == tray ? carved : brick);
                    if (r < (capital ? 3 : 1)) fill(i * 5 - 4, i * 5 - 1, pillar);
                }
                if (r == 0) {
                    fill(tiers * 5 + 1, tiers * 5 + 3, carved);
                    put(tiers * 5 + 4, Blocks.WATER);
                    level.scheduleTick(pos.immutable(), Fluids.WATER, 1);
                }
                if (capital && Math.min(a, b) == 0 && r == 18) {
                    fill(1, 4, pillar);
                    put(5, Blocks.WATER);
                    level.scheduleTick(pos.immutable(), Fluids.WATER, 1);
                }
            }
        } else {
            statue(x, z);
        }
    }

    // 四个象限各有一处仪式花园，王都沿外圈增加八处。长椅的高背朝外，主街保持畅通。
    private void decorateSquare(int x, int z) {
        int a = Math.abs(x), b = Math.abs(z);
        // 八处行道树沿街口成对布置，给灯柱和通往广场的道路留出净空。
        int along = Math.max(a, b) - (capital ? 43 : plaza - 5);
        int across = Math.min(a, b) - (capital ? 10 : 7);
        if (Math.abs(along) <= 3 && Math.abs(across) <= 2) {
            streetTree(along, across, x, z);
            return;
        }
        int corner = plaza * 11 / 20;
        int u = a - corner, v = b - corner;
        if (capital && (Math.abs(u) > 6 || Math.abs(v) > 6)) {
            u = a - (a > b ? 49 : 17);
            v = b - (a > b ? 17 : 49);
        }
        if (Math.abs(u) > 5 || Math.abs(v) > 4) return;
        if (u == 0 && v == 0) {
            put(0, starChart);
            put(1, (x > 0) == (z > 0) ? BotaniaBlocks.livingrockAltar : BotaniaBlocks.runeAltar);
        } else if (Math.abs(u) == 5 && v == 0) {
            lampPost();
        } else if (Math.abs(u) <= 2 && v == 2) {
            put(1, CMBlocks.FADED_DREAMWOOD_STAIRS.getDefaultState()
                    .setValue(StairBlock.FACING, z < 0 ? Direction.NORTH : Direction.SOUTH));
        } else if (Math.abs(u) == 3 && Math.abs(v) <= 2 || Math.abs(u) <= 3 && v == 3) {
            put(0, CMBlocks.FORGOTTEN_PATH.get());
            put(1, (a + 2 * b) % 3 == 0 ? CMBlocks.FADED_MYSTICAL_FLOWER.get() : CMBlocks.VOID_GRASS.get());
        }
    }

    private void streetTree(int u, int v, int x, int z) {
        // 按树心选高度，逐列生成时不依赖相邻区块。修剪过的绿篱也不随原木消失。
        int tx = x - Integer.signum(x) * (Math.abs(x) > Math.abs(z) ? u : v);
        int tz = z - Integer.signum(z) * (Math.abs(x) > Math.abs(z) ? v : u);
        int height = 5 + Math.floorMod(Mth.getSeed(tx, 0, tz) ^ seed, 3);
        var leaves = CMBlocks.FADED_DREAM_LEAVES.getDefaultState().setValue(LeavesBlock.PERSISTENT, true);
        int d = u * u + v * v;
        if (Math.abs(v) <= 1) {
            put(0, CMBlocks.FORGOTTEN_PATH.get());
            if (v == 0 && Math.abs(u) >= 2 || Math.abs(u) == 3) put(1, leaves);
            else if (v == 1 && Math.abs(u) == 1) put(1, CMBlocks.FADED_MYSTICAL_FLOWER.get());
        }
        if (d == 0) fill(1, height, timber);
        if (d <= 5) {
            int bottom = d == 0 ? height + 1 : height - (d <= 2 ? 2 : 1);
            int top = height + (d <= 1 ? 2 : d <= 2 ? 1 : 0);
            for (int y = bottom; y <= top; y++) put(y, leaves);
        }
    }

    // 面向南门的精灵守望者。长袍、尖耳、冠冕和右侧长杖在远处形成轮廓。
    private void statue(int x, int z) {
        int a = Math.abs(x), b = Math.abs(z);
        int r = Math.max(a, b);
        if (r <= 7) put(1, brick);
        if (r <= 6) fill(2, 3, carved);
        if (r <= 5) put(4, paving);
        if (a <= 4 && b <= 2) fill(5, 7, a == 3 ? pillar : stone);
        if (a <= 3 && b <= 2) fill(8, 11, stone);
        if (a <= 2 && b <= 1) fill(12, 16, stone);
        if (a <= 3 && b <= 1) put(16, carved);
        if (a <= 2 && b <= 2) fill(17, 21, stone);
        if (a == 1 && z == 2) put(19, tiles);
        if (b == 0 && a == 3) fill(19, 20, stone);
        if (b == 0 && a == 4) put(20, stone);
        if (a <= 2 && b <= 2) put(22, carved);
        if (b == 2 && a % 2 == 0 && a <= 2) put(23, pillar);
        if (x == -3 && b <= 1) fill(12, 15, pillar);
        if (x >= 3 && x <= 5 && z == 1) fill(14, 15, stone);
        if (x == 5 && z == 1) fill(5, 20, timber);
        if (Math.abs(x - 5) + Math.abs(z - 1) <= 1) put(21, carved);
        if (x == 5 && z == 1) fill(22, 23, glass);
    }

    // 普通城市占用北侧王宫地块，王都让出中轴，在东北侧单独建观星台。
    private boolean observatory(int cityX, int cityZ) {
        int x = cityX - (capital ? 271 : 0);
        int z = cityZ + (capital ? 269 : radius * 7 / 10);
        // 双塔中心相距 20 格，各有半径 8 格的平台。小城也要保留两侧外沿。
        int court = capital ? 32 : Mth.clamp(radius / 6 + 2, 18, 29);
        int a = Math.abs(x), b = Math.abs(z);
        if (a > court || b > court || a + b > court * 17 / 10) {
            // 王都从宫前横街转入观星区，避开南侧住宅和北侧王宫基址。
            if (capital && ((Math.abs(cityZ + 205) <= 4 && cityX >= 0 && x <= 4) ||
                    (a <= 4 && z >= 0 && cityZ <= -205))) {
                put(0, paving);
                return true;
            }
            return false;
        }

        int deck = 3 + 16 * (capital ? 5 : radius >= 220 ? 4 : 3);
        int edge = Math.max(Math.max(a, b), a + b - 5);
        put(0, a == b || a == court - 1 || b == court - 1 ? carved : paving);
        if (twinObservatory) {
            twinTowers(x, z, deck);
            return true;
        }
        // 南北门均可穿行。内收三层的八角基座在两侧铺设宽台阶。
        if (edge <= 13) {
            int steps = Math.min(3, 14 - edge);
            fill(1, steps, brick);
            if (a <= 3 && b >= 11) {
                put(steps, CMBlocks.FADED_LIVINGROCK_BRICK_STAIRS.getDefaultState()
                        .setValue(StairBlock.FACING, z > 0 ? Direction.NORTH : Direction.SOUTH));
            }
        }
        if (edge == 9) {
            boolean rib = a == 5 || b == 5 || a == b;
            for (int y = 4; y < deck; y++) {
                if (a <= 2 && b == 9 && y <= 9 - a) continue;
                int band = (y - 3) % 16;
                put(y, band == 0 ? carved : rib ? pillar : band < 4 || band > 13 ? brick : glass);
            }
        }
        if (edge >= 9 && edge <= 11) {
            for (int y = 19; y < deck; y += 16) put(y, edge == 11 ? tiles : carved);
        }
        if (edge <= 8) towerStairs(x, z, deck);
        if (edge > 13) {
            // 四角的测星台与主塔共用朝向，避开南北门和削角边界。
            int offset = court * 2 / 3;
            int dx = Math.abs(a - offset), dz = Math.abs(b - offset);
            int pad = Math.max(dx, dz);
            if (pad <= 3) {
                put(1, pad == 3 ? paving : pad == 2 && (dx == 0 || dz == 0) ? starChart : tiles);
                if (pad == 2 && dx == dz) put(2, carved);
                if (pad == 0) {
                    fill(2, 4, pillar);
                    put(5, glass);
                } else if (dx + dz == 1) {
                    put(2, carved);
                    put(4, CMBlocks.FADED_LIVINGROCK_BRICK_SLAB.get());
                }
            }
            return true;
        }

        // 最后一段楼梯从南侧出地面，星盘和仪器不占用梯井。
        boolean opening = z >= 4 && z <= 5 && x >= -3 && x <= 3;
        if (!opening) {
            int ring = Mth.floor(Math.hypot(x, z));
            // 星图嵌在两圈刻度与八条方位线的交点，保留深色底面和原有楼梯口。
            boolean spoke = a == b || x == 0 || z == 0;
            boolean dial = ring == 8 || ring == 4;
            if (spoke && dial) put(deck, starChart);
            else put(deck, edge == 13 || dial || spoke ? carved : tiles);
        }
        if (edge == 13) put(deck + 1, CMBlocks.FADED_LIVINGROCK_BRICK_WALL.get());
        if (edge == 11 && (a == 4 || b == 4)) fill(deck + 1, deck + 7, pillar);

        // 穹顶留出贯通南北的观测缝，两道交叉的星环环绕玻璃星核。
        int dome = x * x + z * z;
        if (dome >= 121 && dome <= 144) put(deck + 7, carved);
        if (a >= 2 && dome <= 144) {
            int top = Mth.floor(Math.sqrt(144 - dome));
            int bottom = Mth.floor(Math.sqrt(Math.max(0, 121 - dome)));
            fill(deck + 7 + Math.max(1, bottom), deck + 7 + top, a == 2 || a == b || z == 0 ? brick : glass);
        }
        if (Math.max(a, b) <= 1) fill(deck + 1, deck + 2, carved);
        if (a + b == 0) fill(deck + 3, deck + 6, pillar);
        if (a == 0 || b == 0) {
            for (int dy = -5; dy <= 5; dy++) {
                int radiusSq = dome + dy * dy;
                if (radiusSq >= 20 && radiusSq <= 30) put(deck + 8 + dy, carved);
                if (radiusSq <= 2) put(deck + 8 + dy, glass);
            }
        }
        return true;
    }

    // 双塔最宽 37 格，收掉平台四角后能放进最小庭院。两座塔的入口均向南北开放。
    private void twinTowers(int x, int z, int deck) {
        int a = Math.abs(x), b = Math.abs(z);
        int localX = x < 0 ? x + 10 : x - 10;
        int u = Math.abs(localX);
        int edge = Math.max(u, b);
        boolean platform = edge <= 8 && u + b <= 13;
        if (platform) {
            int steps = Math.min(3, 9 - edge);
            fill(1, steps, brick);
            if (u <= 2 && b >= 6) {
                put(steps, CMBlocks.FADED_LIVINGROCK_BRICK_STAIRS.getDefaultState()
                        .setValue(StairBlock.FACING, z > 0 ? Direction.NORTH : Direction.SOUTH));
            }
            if (edge < 6) {
                towerStairs(localX, z, deck);
            } else if (edge == 6) {
                boolean support = u == b || Math.min(u, b) == 3;
                for (int y = 4; y < deck; y++) {
                    if (b == 6 && u <= 2 && y <= 9 - u) continue;
                    int band = (y - 3) % 16;
                    put(y, support ? pillar : band == 0 ? starChart : band <= 3 ? brick : glass);
                }
            } else {
                for (int y = 19; y < deck; y += 16) {
                    put(y, edge == 7 ? carved : tiles);
                }
            }

            // 留出螺旋梯的最后一段。两座露天星盘中央分别镶嵌十字和对角线刻度。
            if (!(z >= 4 && z <= 5 && u <= 3)) {
                boolean spoke = x < 0 ? u == 0 || b == 0 : u == b;
                put(deck, spoke && edge % 3 == 0 ? starChart : spoke || edge == 6 ? carved : tiles);
            }
            if ((edge == 8 || u + b == 13) && !(a == 2 && b <= 3)) {
                put(deck + 1, CMBlocks.FADED_LIVINGROCK_BRICK_WALL.get());
            }
            // 外侧双尖塔围住观测面，中央留给星环。
            if (a >= 14 && a <= 16 && Math.abs(b - 5) <= 1) {
                int tip = deck + (a == 15 && b == 5 ? 13 : 8);
                fill(deck + 1, tip - 1, pillar);
                put(tip, starChart);
            }
        }

        // 连桥下缘向两侧逐级加厚，栏板在两端与塔顶相接。
        if (a <= 3 && b <= 3) {
            fill(deck - 1 - a, deck - 1, brick);
            put(deck, b == 0 ? starChart : paving);
            if (b == 3) put(deck + 1, glass);
        }
        // 竖直星环悬于连桥上空，最低点为桥面以上四格。
        if (b == 0 && a <= 7) {
            for (int dy = -7; dy <= 7; dy++) {
                int r2 = x * x + dy * dy;
                if (r2 >= 39 && r2 <= 55) put(deck + 11 + dy, x == 0 || dy == 0 ? starChart : carved);
            }
        }
        int center = a + b;
        if (center <= 2) {
            fill(deck + 9 + center, deck + 13 - center, glass);
            if (center == 0) put(deck + 11, starChart);
        }
    }

    // 双格宽方螺旋，每边四级、每圈升高十六格。四角为水平平台，分区块生成时无需读取邻列。
    private void towerStairs(int x, int z, int deck) {
        int a = Math.abs(x), b = Math.abs(z);
        if (Math.max(a, b) <= 2) {
            fill(4, deck - 1, a == 2 && b == 2 ? pillar : stone);
            return;
        }
        if (Math.max(a, b) < 4 || Math.max(a, b) > 5) return;
        boolean corner = Math.min(a, b) >= 4;
        int side = corner ? (x > 0 ? (z > 0 ? 0 : 1) : (z < 0 ? 2 : 3)) :
                a >= 4 ? (x > 0 ? 0 : 2) : (z < 0 ? 1 : 3);
        int progress = corner ? 0 : 4 + switch (side) {
            case 0 -> -z;
            case 1 -> -x;
            case 2 -> z;
            default -> x;
        };
        Direction facing = switch (side) {
            case 0 -> Direction.NORTH;
            case 1 -> Direction.WEST;
            case 2 -> Direction.SOUTH;
            default -> Direction.EAST;
        };
        var stair = CMBlocks.FADED_LIVINGROCK_BRICK_STAIRS.getDefaultState().setValue(StairBlock.FACING, facing);
        for (int y = 3 + side * 4 + (progress + 1) / 2; y <= deck; y += 16) {
            if (y > 3) put(y - 1, brick);
            put(y, progress % 2 == 0 ? paving.defaultBlockState() : stair);
        }
    }

    private void residential(int x, int z) {
        int a = Math.abs(x), b = Math.abs(z);
        // 北边留给王宫、图书馆和占卜区，南侧两角留给厂区。最小城镇也能在东西各放一排房屋。
        int start = Math.max(plaza + 1, radius / 3);
        int rowStart = capital ? 12 : 9;
        int u = a - start, v = b - rowStart;
        if (u < 0) return;
        int col = u / LOT, row = v / LOT;
        int centerX = start + col * LOT + LOT / 2;
        int centerZ = rowStart + row * LOT + LOT / 2;
        // 王都住宅集中在主街东西两段。小城仍给南北各留出至少一排完整地块。
        int limitX = capital ? start + 6 * LOT : radius - 6;
        int limitZ = capital ? rowStart + (z > 0 ? 2 : 3) * LOT :
                Math.max(rowStart + LOT, radius * (z > 0 ? 3 : 4) / 10);
        if (centerX + LOT / 2 > limitX || centerZ + LOT / 2 > limitZ ||
                centerX + centerZ + LOT > radius * 17 / 10 - 8)
            return;
        // 街区按绝对距离对称排布，但瓦梯和阳台栅栏使用世界方向。西区也要保持东为正。
        int signedCenterX = x < 0 ? -centerX : centerX;
        if (Math.abs(signedCenterX - library.centerX) <= library.halfWidth + LOT / 2 &&
                Math.abs(Integer.signum(z) * centerZ - library.centerZ) <= library.halfDepth + LOT / 2)
            return;
        if (z > 0 && factory.overlapsLot(cx + signedCenterX, cz + centerZ, LOT / 2)) return;
        int localX = x - signedCenterX;
        int localZ = b - centerZ;
        // 主街两侧的纵巷延伸至街沿，避免小城内的唯一一排住宅被空地隔开。
        if (v < 0) {
            if (Math.abs(localX) >= LOT_LANE || Math.abs(localX) <= 1) put(0, paving);
            return;
        }
        if (Math.abs(localX) >= LOT_LANE || Math.abs(localZ) >= LOT_LANE) {
            put(0, paving);
            if (localX == -LOT_LANE && localZ == -LOT_LANE) lampPost();
            return;
        }
        long lotSeed = seed ^ Mth.getSeed(signedCenterX, 17, Integer.signum(z) * centerZ);
        int type = (int) ((lotSeed ^ (lotSeed >>> 19)) & 3);
        Direction front = z > 0 ? Direction.NORTH : Direction.SOUTH;
        house(localX, localZ, type, front, lotSeed);
    }

    // 每层五格。局部坐标负 Z 为正门，楼梯贴西侧墙，给每层留出回转平台。
    private void house(int x, int z, int type, Direction front, long lotSeed) {
        int halfWidth = switch (type) {
            case 0 -> 5;
            case 1 -> 7;
            case 2 -> 8;
            default -> 9;
        };
        int depth = type == 0 ? 5 : type == 3 ? 8 : 6;
        int floors = type + 1;
        int a = Math.abs(x), b = Math.abs(z);
        int eaves = floors * 5;
        boolean porch = type != 0 && a <= 3 && z < -depth && z >= -depth - 2;
        if (a > halfWidth || b > depth) {
            if (a <= 1 && z < -depth) put(0, paving);
            if (porch) {
                put(0, brick);
                if (a == 3 && z == -depth - 2) fill(1, 4, pillar);
                put(5, type == 1 ? tiles : planks);
                if (type >= 2 && (a == 3 || z == -depth - 2)) {
                    // 外沿连接两侧，转角回接外墙。邻列可能尚未生成，不能依赖邻居更新。
                    boolean edge = z == -depth - 2;
                    boolean north = front == Direction.NORTH;
                    put(6, CMBlocks.FADED_DREAMWOOD_FENCE.getDefaultState()
                            .setValue(FenceBlock.WEST, edge && x > -3)
                            .setValue(FenceBlock.EAST, edge && x < 3)
                            .setValue(FenceBlock.NORTH, a == 3 && (!edge || !north))
                            .setValue(FenceBlock.SOUTH, a == 3 && (!edge || north)));
                }
            }
            if (a <= halfWidth + 1 && b <= depth + 1) roof(x, z, halfWidth, depth, eaves, type);
            return;
        }

        fill(-2, -1, brick);
        boolean exterior = a == halfWidth || b == depth;
        for (int floor = 0; floor < floors; floor++) {
            int y = floor * 5;
            // 梯段沿局部 Z 正向上行，下一层开口对应上四级，最低一级上方仍有三格净空。
            boolean stairs = x == -halfWidth + 2 && z >= -2 && z <= 2;
            if (floor == 0 || !stairs || z == -2) put(y, exterior ? brick : planks);
            if (exterior) {
                boolean corner = a == halfWidth && b == depth;
                boolean entrance = x == 0 && z == -depth && (floor == 0 || (floor == 1 && type >= 2));
                boolean window = b == depth ? a % 4 == 3 || a % 4 == 2 : b % 4 == 2 || b % 4 == 3;
                if (corner) {
                    fill(y + 1, y + 4, type >= 2 ? pillar : timber);
                } else if (entrance) {
                    var door = CMBlocks.FADED_DOOR.getDefaultState().setValue(DoorBlock.FACING, front.getOpposite());
                    put(y + 1, door);
                    put(y + 2, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
                    put(y + 3, glass);
                    put(y + 4, carved);
                } else {
                    put(y + 1, brick);
                    fill(y + 2, y + 3, window ? glass : type == 0 ? planks : stone);
                    put(y + 4, window ? carved : timber);
                }
            } else if (stairs && floor + 1 < floors) {
                put(y + z + 3, CMBlocks.FADED_DREAMWOOD_STAIRS.getDefaultState()
                        .setValue(StairBlock.FACING, front.getOpposite()));
            } else if (floor == floors - 1 && x == 2 && (z == 1 || z == 2)) {
                // 白床由群系滤镜统一褪色，沿用原版床的睡眠、重生与两半联动。
                put(y + 1, Blocks.WHITE_BED.defaultBlockState()
                        .setValue(BedBlock.FACING, front.getOpposite())
                        .setValue(BedBlock.PART, z == 2 ? BedPart.HEAD : BedPart.FOOT));
            } else if (floor == 0 && z == 1 - depth && x == 2) {
                put(1, Blocks.CRAFTING_TABLE);
            } else if (floor == 0 && z == 1 - depth && x == 3) {
                put(1, Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, front.getOpposite()));
            } else if (!stairs) {
                int style = (int) (Long.rotateRight(lotSeed, 24 + floor * 7) & 3);
                furnishRoom(x, y, z, halfWidth, depth, style, front);
            }
        }
        // 每栋只在后墙书架旁的唯一一列抽取一次，跨区块和多层住宅都不会重复放箱。
        if (x == 0 && z == depth - 1) {
            var random = RandomSource.create(lotSeed ^ 0xC4E57L);
            if (random.nextFloat() < HOUSE_CHEST_CHANCE) {
                int floor = random.nextInt(floors);
                put(floor * 5 + 1, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, front));
                RandomizableContainerBlockEntity.setLootTable(level, random, pos.immutable(),
                        CTNHMana.id("chests/forgotten_house"));
            }
        }
        put(eaves, planks);
        roof(x, z, halfWidth, depth, eaves, type);
    }

    // 后墙保留箱位，东窗下摆桌椅。每层独立选书房、餐室、裁缝间或花房。
    private void furnishRoom(int x, int y, int z, int width, int depth, int style, Direction front) {
        if (z == depth - 1 && x >= 1 && x <= 3) {
            if (style == 0 || x == 1 && style != 3) {
                fill(y + 1, y + (x == 2 ? 3 : 2), CMBlocks.FADED_BOOKSHELF.get());
            } else if (style == 1 && x == 2) {
                put(y + 1, Blocks.SMOKER.defaultBlockState().setValue(FurnaceBlock.FACING, front));
            } else if (style == 2 && x == 2) {
                put(y + 1, Blocks.LOOM.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, front));
            } else {
                put(y + 1, planks);
                put(y + 2, style == 1 ? Blocks.CAKE : style == 2 ? Blocks.WHITE_WOOL :
                        x == 2 ? Blocks.POTTED_FERN : CMBlocks.POTTED_FADED_MYSTICAL_FLOWER.get());
            }
        } else if (x == width - 1 && Math.abs(z) <= 1) {
            put(y + 1, planks);
            if (z == (style % 2 == 0 ? -1 : 1)) put(y + 2, CMBlocks.POTTED_FADED_MYSTICAL_FLOWER.get());
            else if (z == 0 && style == 0) put(y + 2, Blocks.WHITE_CANDLE);
        } else if (x == width - 2 && z == 0) {
            put(y + 1, CMBlocks.FADED_DREAMWOOD_STAIRS.getDefaultState().setValue(StairBlock.FACING, Direction.WEST));
        } else if (Math.abs(x) <= 1 && Math.abs(z) <= 1 && style != 3) {
            put(y + 1, style == 0 ? Blocks.GRAY_CARPET : style == 1 ? Blocks.WHITE_CARPET : Blocks.LIGHT_GRAY_CARPET);
        }
    }

    private void roof(int x, int z, int width, int depth, int eaves, int type) {
        int a = Math.abs(x), b = Math.abs(z);
        int slope = width + 1 - a;
        if (type == 1 || type == 3) {
            // 四坡洋房使用逐级内收的瓦檐，顶层留平台。
            int rise = Math.min(5, Math.min(slope, depth + 1 - b));
            put(eaves + rise, tiles);
            if (rise > 0 && rise < 5) put(eaves + rise - 1, tiles);
        } else {
            if (b == depth) fill(eaves, eaves + slope - 1, a == 0 ? timber : planks);
            if (a == 0) put(eaves + slope, tiles);
            else put(eaves + slope, CMBlocks.FADED_TILE_STAIRS.getDefaultState()
                    .setValue(StairBlock.FACING, x < 0 ? Direction.EAST : Direction.WEST));
        }
    }
}
