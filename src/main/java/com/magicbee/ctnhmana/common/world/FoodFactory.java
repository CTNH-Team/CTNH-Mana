package com.magicbee.ctnhmana.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.ItemStackHandler;

import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.CMItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock;
import com.simibubi.create.content.logistics.funnel.BeltFunnelBlock;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.simibubi.create.content.logistics.stockTicker.StockTickerBlockEntity;
import com.simibubi.create.content.logistics.vault.ItemVaultBlock;
import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import vazkii.botania.common.block.BotaniaBlocks;
import vazkii.botania.common.item.BotaniaItems;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.IntFunction;

/** 西南食品厂。三跨各占一个区块，每条皮带和每座保险库都在自己的区块内装配。 */
final class FoodFactory {

    private static final int HALF_WIDTH = 24;
    private static final int HALF_DEPTH = 17;
    private int bayX;
    private final WorldGenLevel level;
    private final BlockPos origin;
    private final int cityCenterX;
    private final Block brick = CMBlocks.FADED_LIVINGROCK_BRICKS.get();
    private final Block pillar = CMBlocks.FADED_LIVINGROCK_PILLAR.get();
    private final Block tile = CMBlocks.FADED_TILES.get();
    private final Block paving = CMBlocks.FADED_PAVING_STONE.get();

    FoodFactory(WorldGenLevel level, int cx, int ground, int cz, int radius) {
        this.level = level;
        cityCenterX = cx;
        int offset = Math.min(radius * 65 / 100, radius - HALF_WIDTH - 6);
        int x = Math.floorDiv(cx - offset + 7, 16) * 16;
        int z = Math.floorDiv(cz + offset - 8, 16) * 16;
        // 西南角避开削角城墙，横移时保持生产线与区块边界对齐。
        int cornerDistance = cx - x + z - cz + HALF_WIDTH + HALF_DEPTH;
        while (cornerDistance > radius * 17 / 10 - 8) {
            x += 16;
            cornerDistance -= 16;
        }
        origin = new BlockPos(x, ground, z);
    }

    boolean overlapsLot(int x, int z, int halfLot) {
        return Math.abs(x - origin.getX() - 8) <= HALF_WIDTH + halfLot &&
                Math.abs(z - origin.getZ() - 8) <= HALF_DEPTH + halfLot + 1;
    }

    private BlockPos put(int x, int y, int z, BlockState state) {
        var pos = origin.offset(bayX + x, y, z);
        level.setBlock(pos, state, 2);
        return pos;
    }

    private void put(int x, int y, int z, Block block) {
        put(x, y, z, block.defaultBlockState());
    }

    boolean buildColumn(int worldX, int worldZ) {
        int x = worldX - origin.getX(), z = worldZ - origin.getZ();
        int a = Math.abs(x - 8), b = Math.abs(z - 8);
        if (a > HALF_WIDTH || b > HALF_DEPTH) {
            // 南货门外转向城中大道，绕开北侧的住宅。门外两侧设界灯。
            if (a == 3 && (z == -10 || z == 26)) {
                put(x, 1, z, brick);
                put(x, 2, z, pillar);
                var lamp = put(x, 3, z, CMBlocks.FORGOTTEN_LANTERN.getDefaultState());
                level.scheduleTick(lamp, CMBlocks.FORGOTTEN_LANTERN.get(), 1);
                return true;
            }
            if ((a <= 2 && z >= 26 && z <= 31) || (x >= 8 && worldX <= cityCenterX && Math.abs(z - 29) <= 2)) {
                put(x, 0, z, paving);
                return true;
            }
            return false;
        }
        boolean outside = a == HALF_WIDTH || b == HALF_DEPTH;
        boolean beam = b == HALF_DEPTH && a % 8 == 0 || a == HALF_WIDTH && b % 6 == 0;
        boolean loadingDoor = b == HALF_DEPTH && Math.abs(a - 16) <= 2;
        put(x, 0, z, paving);
        for (int y = 1; y <= 30; y++) {
            int row = y % 10;
            if ((b == HALF_DEPTH && a <= 2 && y <= 6 - a) || (loadingDoor && y <= 4)) continue;
            if (row == 9 && a < HALF_WIDTH && (z == -2 || z == 16)) {
                put(x, y, z, pillar);
                continue;
            }
            if (beam) {
                put(x, y, z, row == 0 ? CMBlocks.CHISELED_FADED_LIVINGROCK_BRICKS.get() : pillar);
            } else if (outside) {
                boolean window = row >= 3 && row <= 7;
                put(x, y, z, window ? CMBlocks.FADED_GLASS.get() : row == 9 ? tile : brick);
            } else if (row == 0) {
                if (x >= -4 && x <= 5 && (y == 10 && (z == 18 || z == 19) ||
                        y == 20 && (z == 20 || z == 21)))
                    continue;
                put(x, y, z, y == 30 ? tile : paving);
            }
        }
        // 南面双跑楼梯。两段共用东侧平台，保留完整的梯井净空。
        if (x >= -4 && x <= 5 && z >= 18 && z <= 21) {
            boolean upper = z >= 20;
            put(x, upper ? 16 - x : x + 5, z, CMBlocks.FADED_LIVINGROCK_BRICK_STAIRS.getDefaultState()
                    .setValue(StairBlock.FACING, upper ? Direction.WEST : Direction.EAST));
        }
        if (outside) put(x, 31, z, CMBlocks.FADED_LIVINGROCK_BRICK_WALL.get());
        // 双烟道和锯齿形玻璃采光顶让厂房在居民区的瓦顶之间容易辨认。
        if (x == -4 && (z == 0 || z == 5)) {
            for (int y = 31; y <= 39; y++) put(x, y, z, y % 4 == 0 ? tile : brick);
            put(x, 40, z, CMBlocks.CHISELED_FADED_LIVINGROCK_BRICKS.get());
        }
        if (a <= 20 && b <= 13 && !(x == -4 && (z == 0 || z == 5))) {
            int slope = Math.min((x + 12) % 5, 5 - (x + 12) % 5);
            put(x, 31 + slope, z, b == 13 || slope == 0 ? tile : CMBlocks.FADED_GLASS.get());
        }
        return true;
    }

    void furnish(int minX, int minZ) {
        int offset = minX - origin.getX();
        if (Math.abs(offset) > 16 || minZ != origin.getZ() ||
                !level.getBiome(origin.offset(offset + 8, 0, 8)).is(Alfheim.FORGOTTEN_LAND))
            return;
        bayX = offset;
        bakery();
        if (bayX == 0) tradingFloor();
        else dispatchFloor();
        warehouse();
        bayX = 0;
    }

    // 不调用玩家放置时的跨区块搜索。首 tick 由 Create 根据 START / END 重建控制器和带长。
    private void belt(int x, int y, int fromZ, int toZ) {
        int step = Integer.signum(toZ - fromZ);
        var state = AllBlocks.BELT.getDefaultState()
                .setValue(BeltBlock.HORIZONTAL_FACING, step > 0 ? Direction.SOUTH : Direction.NORTH)
                .setValue(BeltBlock.SLOPE, BeltSlope.HORIZONTAL);
        for (int z = fromZ; z != toZ + step; z += step) {
            BeltPart part = z == fromZ ? BeltPart.START : z == toZ ? BeltPart.END : BeltPart.MIDDLE;
            put(x, y, z, state.setValue(BeltBlock.PART, part));
        }
    }

    private void cog(int x, int y, int z, Axis axis) {
        put(x, y, z, AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, axis));
    }

    private void shaft(int x, int y, int z, Axis axis) {
        put(x, y, z, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, axis));
    }

    private void hopper(int x, int y, int z, Direction direction) {
        put(x, y, z, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, direction));
    }

    // 世界生成不会走 ItemVaultBlock.onPlace。按 Create 6 的存档格式写入控制器和成员，
    // 避免在 WorldGenRegion 内触发跨区块搜索或向尚未挂接的世界发送数据包。
    private void coldStore(int x, int y, int z, Axis axis, int length, IntFunction<ItemStack> stock) {
        var controller = origin.offset(bayX + x, y, z);
        var state = AllBlocks.ITEM_VAULT.getDefaultState()
                .setValue(ItemVaultBlock.HORIZONTAL_AXIS, axis).setValue(ItemVaultBlock.LARGE, true);
        int slot = 0;
        for (int dx = 0; dx < (axis == Axis.X ? length : 3); dx++) {
            for (int dz = 0; dz < (axis == Axis.Z ? length : 3); dz++) {
                for (int dy = 0; dy < 3; dy++) {
                    var pos = put(x + dx, y + dy, z + dz, state);
                    if (!(level.getBlockEntity(pos) instanceof ItemVaultBlockEntity vault)) continue;
                    var tag = vault.saveWithoutMetadata();
                    tag.remove("Uninitialized");
                    if (pos.equals(controller)) {
                        tag.putInt("Size", 3);
                        tag.putInt("Length", length);
                    } else {
                        tag.put("Controller", NbtUtils.writeBlockPos(controller));
                    }
                    var contents = vault.getInventoryOfBlock();
                    ItemStackHandler initial = null;
                    for (int i = 0; i < contents.getSlots(); i++) {
                        ItemStack stack = stock.apply(slot++);
                        if (stack.isEmpty()) continue;
                        if (initial == null) initial = new ItemStackHandler(contents.getSlots());
                        initial.setStackInSlot(i, stack);
                    }
                    if (initial != null) tag.put("Inventory", initial.serializeNBT());
                    vault.load(tag);
                }
            }
        }
    }

    private void funnel(int x, int y, int z, Direction facing, BeltFunnelBlock.Shape shape) {
        put(x, y, z, AllBlocks.ANDESITE_BELT_FUNNEL.getDefaultState()
                .setValue(BeltFunnelBlock.HORIZONTAL_FACING, facing).setValue(BeltFunnelBlock.SHAPE, shape));
    }

    private void ingredientBarrel(int x, int y, int z, ItemStack ingredient, int stacks) {
        var pos = put(x, y, z,
                Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
        if (level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) {
            for (int i = 0; i < Math.min(stacks, barrel.getContainerSize()); i++) {
                barrel.setItem(i, ingredient.copy());
            }
        }
    }

    private void crafter(int x, int y, Direction target) {
        var base = AllBlocks.MECHANICAL_CRAFTER.getDefaultState()
                .setValue(MechanicalCrafterBlock.HORIZONTAL_FACING, Direction.SOUTH);
        for (var pointing : MechanicalCrafterBlock.POINTING.getPossibleValues()) {
            var state = base.setValue(MechanicalCrafterBlock.POINTING, pointing);
            if (MechanicalCrafterBlock.getTargetDirection(state) == target) {
                put(x, y, 11, state);
                return;
            }
        }
    }

    private void bakery() {
        // 牛奶桶在十字形合成网格顶端。空桶经注液器后，由带尾漏斗送入最上方的合成器。
        belt(8, 3, 2, 10);
        hopper(8, 4, 2, Direction.DOWN);
        coldStore(7, 5, 1, Axis.Z, 3, slot -> slot < 4 ? new ItemStack(Items.BUCKET, 16) : ItemStack.EMPTY);
        put(8, 5, 6, AllBlocks.SPOUT.get());
        put(7, 5, 6, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(PumpBlock.FACING, Direction.EAST));
        var tankPos = put(6, 5, 6, AllBlocks.FLUID_TANK.getDefaultState());
        if (level.getBlockEntity(tankPos) instanceof FluidTankBlockEntity tank) {
            var storage = tank.getTankInventory();
            storage.readFromNBT(new FluidStack(ForgeMod.MILK.get(), Math.min(8000, storage.getCapacity()))
                    .writeToNBT(new CompoundTag()));
        }
        funnel(8, 4, 10, Direction.NORTH, BeltFunnelBlock.Shape.RETRACTED);

        // create:crafting/curiosities/cake：牛奶桶 / 糖、蛋、糖 / 面团。成品和空桶一起输出。
        crafter(8, 4, Direction.DOWN);
        crafter(7, 3, Direction.EAST);
        crafter(9, 3, Direction.WEST);
        crafter(8, 3, Direction.DOWN);
        crafter(8, 2, Direction.DOWN);
        put(8, 1, 11, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
        hopper(6, 3, 11, Direction.EAST);
        hopper(10, 3, 11, Direction.WEST);
        // 两座长料仓各给一条糖线供货，三条带共用北端横轴，带尾向内汇入合成器两侧。
        for (int side : new int[] { -1, 1 }) {
            int lane = 8 + 3 * side;
            int store = side < 0 ? 2 : 12;
            Direction inward = side < 0 ? Direction.EAST : Direction.WEST;
            for (int z = 4; z <= 12; z += 4) {
                for (int dx = 0; dx < 3; dx++) {
                    put(store + dx, 3, z, brick);
                    if (dx != 1) {
                        put(store + dx, 1, z, pillar);
                        put(store + dx, 2, z, pillar);
                    }
                }
            }
            coldStore(store, 4, 4, Axis.Z, 9, slot -> slot < 4 ? new ItemStack(Items.SUGAR, 64) : ItemStack.EMPTY);
            belt(lane, 3, 2, 10);
            funnel(lane, 4, 4, inward, BeltFunnelBlock.Shape.PUSHING);
            funnel(lane, 4, 10, Direction.NORTH, BeltFunnelBlock.Shape.RETRACTED);
            hopper(lane, 4, 11, inward);
            hopper(lane - side, 4, 11, Direction.DOWN);
        }
        hopper(8, 3, 12, Direction.NORTH);
        ingredientBarrel(8, 4, 12, new ItemStack(Items.EGG, 16), 16);
        hopper(7, 2, 12, Direction.NORTH);
        hopper(7, 2, 11, Direction.EAST);
        ingredientBarrel(7, 3, 12, new ItemStack(AllItems.DOUGH.get(), 64), 4);
        // 备用牛奶桶独立存放，避免混入空桶仓后堵住注液器。
        ingredientBarrel(9, 1, 12, new ItemStack(Items.MILK_BUCKET), 24);

        // 西端 X 轴正转带动朝南的输送带。断口背后的雕砖是维修标记，两个缺口均需小齿轮。
        for (int x : new int[] { 3, 4, 6, 9, 10, 12, 13 }) shaft(x, 3, 2, Axis.X);
        for (int z = 2; z <= 9; z++) {
            if (z == 4 || z == 8) put(6, 3, z, CMBlocks.CHISELED_FADED_LIVINGROCK_BRICKS.get());
            else cog(7, 3, z, Axis.X);
        }
        cog(7, 4, 6, Axis.X);
        cog(7, 4, 9, Axis.X);
        cog(7, 5, 9, Axis.X);
        put(6, 5, 9, AllBlocks.GEARBOX.getDefaultState().setValue(BlockStateProperties.AXIS, Axis.Y));
        shaft(6, 5, 10, Axis.Z);
        for (int x = 6; x <= 8; x++) cog(x, 5, 11, Axis.Z);
        for (int z = 2; z <= 10; z += 4) {
            put(8, 1, z, pillar);
            put(8, 2, z, brick);
        }
        put(3, 1, 2, pillar);
        put(3, 2, 2, brick);

        // 检修走道通往带尾和灌装机。
        for (int z = 2; z <= 10; z++) {
            for (int x = 9; x <= 10; x++) put(x, 2, z, paving);
        }
        for (int x = 9; x <= 10; x++) {
            for (int y = 1; y <= 2; y++) put(x, y, y - 1, CMBlocks.FADED_LIVINGROCK_BRICK_STAIRS.getDefaultState()
                    .setValue(StairBlock.FACING, Direction.SOUTH));
        }
        if (bayX != 0) return;
        var records = put(2, 1, 5, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST));
        if (level.getBlockEntity(records) instanceof ChestBlockEntity chest) {
            chest.setItem(0, ForgottenCity.book("停机检修记录", "食品厂机修班",
                    "三条蛋糕线各缺两只小齿轮。把齿轮安在两块雕刻砖的东面，轮轴朝东西。\n\n动力源已拆走。修复后从西侧横轴供能，让空桶和两侧的糖一起向南。",
                    "合成器下方的木桶收蛋糕和空桶。\n\n二楼先给两座魔力池供魔，再用森林法杖开门。接通南侧横轴，让十五条带朝北送货。两翼负责转仓，中央三条带通向精灵门。\n\n三楼下单后，请到打包机前的木桶领取包裹。"));
        }
    }

    // 二层两翼各有两组并行的三带转运线。端轮以横轴并联，进出库漏斗随皮带转向切换。
    private void dispatchFloor() {
        for (int start : new int[] { 3, 10 }) {
            int storeX = start == 3 ? 1 : 9;
            // 只有东翼最东侧的北向收货库保存精灵交易品，所有发货库均为面包。
            boolean elven = bayX > 0 && start == 10;
            tradeStore(storeX, 1, 6, elven);
            tradeStore(storeX, 12, 6, false);
            for (int x = start; x < start + 3; x++) {
                // 精灵货库前单独设面包收货桶，避免启机后返货混入交易品。
                int end = elven ? 5 : 4;
                if (elven) {
                    put(x, 11, 4, brick);
                    put(x, 12, 4, paving);
                    put(x, 13, 4, Blocks.BARREL);
                }
                belt(x, 12, 11, end);
                funnel(x, 13, 11, Direction.NORTH, BeltFunnelBlock.Shape.RETRACTED);
                funnel(x, 13, end, Direction.SOUTH, BeltFunnelBlock.Shape.RETRACTED);
                for (int z = end; z <= 11; z++) put(x, 11, z, paving);
            }
        }
        for (int x : new int[] { 1, 2, 6, 7, 8, 9, 13, 14 }) shaft(x, 12, 11, Axis.X);
        shaft(bayX < 0 ? 15 : 0, 12, 11, Axis.X);
    }

    private void tradeStore(int x, int z, int length, boolean elven) {
        for (int dx = 0; dx < length; dx++) {
            for (int dz = 0; dz < 3; dz++) {
                put(x + dx, 11, z + dz, dx == 1 ? brick : pillar);
                put(x + dx, 12, z + dz, paving);
            }
        }
        coldStore(x, 13, z, Axis.X, length, elven ? FoodFactory::elvenGoods : FoodFactory::bread);
    }

    // 按整座保险库的实际槽数填充，每二十格预留一格，兼容自定义保险库容量。
    private static ItemStack bread(int slot) {
        return slot % 20 == 19 ? ItemStack.EMPTY : new ItemStack(Items.BREAD, 64);
    }

    private static ItemStack elvenGoods(int slot) {
        if (slot >= 24) return ItemStack.EMPTY;
        return switch (slot % 6) {
            case 0 -> new ItemStack(BotaniaItems.dragonstone, 4);
            case 1 -> new ItemStack(BotaniaItems.elementium, 8);
            case 2 -> new ItemStack(BotaniaBlocks.elfGlass, 16);
            case 3 -> new ItemStack(Items.QUARTZ, 32);
            case 4 -> new ItemStack(BotaniaItems.elfQuartz, 12);
            default -> new ItemStack(BotaniaItems.manaQuartz, 16);
        };
    }

    private void tradingFloor() {
        tradeStore(7, 12, 3, false);
        // Botania 的门框省略四角。两侧中央和顶梁中央为微光活木，门洞的 3×3 必须留空。
        for (int dx = -1; dx <= 1; dx++) {
            put(8 + dx, 11, 5, dx == 0 ? BotaniaBlocks.alfPortal.defaultBlockState() : log(false, Axis.X));
            put(8 + dx, 15, 5, log(dx == 0, Axis.X));
            belt(8 + dx, 12, 11, 6);
            funnel(8 + dx, 13, 11, Direction.NORTH, BeltFunnelBlock.Shape.RETRACTED);
            for (int z = 6; z <= 11; z++) put(8 + dx, 11, z, paving);
        }
        for (int side : new int[] { -1, 1 }) {
            for (int y = 12; y <= 14; y++) put(8 + side * 2, y, 5, log(y == 13, Axis.Y));
            put(8 + side * 4, 11, 4, BotaniaBlocks.manaPool);
            put(8 + side * 4, 12, 4, BotaniaBlocks.naturaPylon);
        }
        // 两翼的端轮同样在 z=11，跨区块处只拼接传动轴。整层从任意外端供能即可。
        for (int x = 0; x < 16; x++) {
            if (x < 7 || x > 9) shaft(x, 12, 11, Axis.X);
        }
        var chestPos = put(12, 11, 10, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.WEST));
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            for (int slot = 0; slot < 25; slot++) chest.setItem(slot, new ItemStack(Items.BREAD, 64));
            chest.setItem(25, ForgottenCity.book("退货通知", "食品厂交易处",
                    "面包 面包，我都说了我们不买面包了，下次它们再送面包，我就给它们送TNT"));
        }
    }

    private static BlockState log(boolean glimmering, Axis axis) {
        return (glimmering ? BotaniaBlocks.livingwoodLogGlimmering : BotaniaBlocks.livingwoodLog)
                .defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private void warehouse() {
        // 每跨两列双层库架。单库遵守 Create 的截面与长度限制，跨间留出两格检修通道。
        var network = UUID.nameUUIDFromBytes(("ctnhmana:food_factory/" + level.getSeed() + "/" + origin.asLong())
                .getBytes(StandardCharsets.UTF_8));
        var random = RandomSource.create(level.getSeed() ^ origin.offset(bayX, 0, 0).asLong());
        for (int side : new int[] { -1, 1 }) {
            int storeZ = side < 0 ? 0 : 12;
            int outletZ = side < 0 ? 3 : 11;
            Direction outward = side < 0 ? Direction.SOUTH : Direction.NORTH;
            // 原来的每座库拆成四座，共用一次幸运蜜蜂抽取，食物从 48 组降为 40 组。
            int beeStore = random.nextInt(5) == 0 ? random.nextInt(4) : -1;
            for (int col = 0; col < 2; col++) {
                int x = 1 + col * 8;
                for (int dx = 0; dx < 6; dx++) {
                    for (int dz = 0; dz < 3; dz++) put(x + dx, 24, storeZ + dz, dx == 0 || dx == 5 ? pillar : tile);
                }
                for (int tier = 0; tier < 2; tier++) {
                    int y = 21 + tier * 4;
                    boolean hasBee = beeStore == col * 2 + tier;
                    coldStore(x, y, storeZ, Axis.X, 6, slot -> {
                        if (slot < 10) return foodStack(random);
                        return slot == 10 && hasBee ? new ItemStack(CMItems.WISH_BEE.get()) : ItemStack.EMPTY;
                    });
                    // 上下层出货口错开，防止上层落料管占用下层物流链接。
                    warehouseOutlet(x + 1 + tier * 3, y, outletZ, outward, network);
                }
            }
        }
        if (bayX != 0) return;
        put(7, 21, 15, pillar);
        var ticker = put(7, 22, 15, AllBlocks.STOCK_TICKER.getDefaultState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        if (level.getBlockEntity(ticker) instanceof StockTickerBlockEntity be) be.behaviour.freqId = network;
    }

    private void warehouseOutlet(int x, int y, int z, Direction outward, UUID network) {
        put(x, y + 1, z, AllBlocks.PACKAGER.getDefaultState()
                .setValue(PackagerBlock.FACING, outward).setValue(PackagerBlock.LINKED, true));
        var link = put(x, y + 2, z, AllBlocks.STOCK_LINK.getDefaultState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, outward));
        if (level.getBlockEntity(link) instanceof PackagerLinkBlockEntity be) be.behaviour.freqId = network;
        for (int h = y; h > 21; h--) hopper(x, h, z, Direction.DOWN);
        hopper(x, 21, z, outward);
        put(x, 21, z + outward.getStepZ(), Blocks.BARREL.defaultBlockState()
                .setValue(BlockStateProperties.FACING, outward));
    }

    private static ItemStack foodStack(RandomSource random) {
        var food = switch (random.nextInt(10)) {
            case 0 -> Items.APPLE;
            case 1 -> Items.BAKED_POTATO;
            case 2 -> Items.COOKED_CHICKEN;
            case 3 -> Items.COOKED_SALMON;
            case 4 -> Items.PUMPKIN_PIE;
            case 5 -> Items.HONEY_BOTTLE;
            case 6 -> BotaniaItems.manaCookie;
            case 7 -> Items.COOKED_BEEF;
            case 8 -> Items.COOKIE;
            default -> CMBlocks.ELVEN_BERRIES.get().asItem();
        };
        var stack = new ItemStack(food);
        stack.setCount(Math.min(stack.getMaxStackSize(), 12 + random.nextInt(21)));
        return stack;
    }
}
