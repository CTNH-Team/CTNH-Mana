package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.advancements.critereon.EnchantmentPredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyBlockState;
import net.minecraft.world.level.storage.loot.functions.CopyNbtFunction;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.level.storage.loot.providers.nbt.ContextNbtProvider;
import net.minecraftforge.registries.DeferredRegister;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.event.DestructionSeason;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.CMEntities;
import com.magicbee.ctnhmana.registry.CMItems;

import java.util.Set;

public final class ManaHiveBlock extends BeehiveBlock {

    public static final BooleanProperty RUINED = BooleanProperty.create("ruined");

    // 蜂蜜以装瓶时的季节为准，毁灭季也能采收之前存满的蜂蜜。
    public static Item bottledHoney(boolean ruined) {
        return ruined ? CMItems.ABYSSAL_MANA_HONEY.get() : CMItems.MANA_HONEY_BOTTLE.get();
    }

    public static final DefaultDispenseItemBehavior BOTTLE_OUTPUT = new DefaultDispenseItemBehavior() {

        @Override
        protected ItemStack execute(BlockSource source, ItemStack stack) {
            var bottle = new ItemStack(bottledHoney(DestructionSeason.isActive(source.getLevel())));
            stack.shrink(1);
            if (stack.isEmpty()) return bottle;
            if (source.<DispenserBlockEntity>getEntity().addItem(bottle) < 0) super.execute(source, bottle);
            return stack;
        }
    };

    public static final DeferredRegister<PoiType> POIS = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE,
            CTNHMana.MODID);

    static {
        POIS.register("mana_hive", () -> new PoiType(
                Set.copyOf(CMBlocks.MANA_HIVE.get().getStateDefinition().getPossibleStates()), 0, 1));
    }

    public ManaHiveBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(RUINED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RUINED);
    }

    public static boolean generate(WorldGenLevel level, BlockPos pos, RandomSource random) {
        var state = CMBlocks.MANA_HIVE.get().defaultBlockState().setValue(FACING, Direction.SOUTH);
        if (!level.setBlock(pos, state, 2) || !(level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive)) {
            return false;
        }
        int count = 2 + random.nextInt(2);
        for (int i = 0; i < count; i++) {
            CompoundTag bee = new CompoundTag();
            bee.putString("id", CMEntities.MANA_BEE.getId().toString());
            hive.storeBee(bee, random.nextInt(600), false);
        }
        hive.setChanged();
        return true;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, BlockEntityType.BEEHIVE, (world, pos, current, hive) -> {
            // 入季立即放蜂，不结算未交付的花蜜，也不会因雨夜延迟转化。
            boolean ruined = DestructionSeason.isActive((ServerLevel) world);
            if (current.getValue(RUINED) != ruined) {
                current = current.setValue(RUINED, ruined);
                world.setBlock(pos, current, 2);
            }
            if (!hive.isEmpty() && ruined) {
                hive.emptyAllLivingFromHive(null, current, BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);
            } else {
                BeehiveBlockEntity.serverTick(world, pos, current, hive);
            }
        });
    }

    // 精准采集保留入住者与蜜量，普通采集由 BeehiveBlock 先放蜂再掉落空巢。
    public static LootTable.Builder drops(Block block) {
        var silk = MatchTool.toolMatches(ItemPredicate.Builder.item().hasEnchantment(
                new EnchantmentPredicate(Enchantments.SILK_TOUCH, MinMaxBounds.Ints.atLeast(1))));
        return LootTable.lootTable().withPool(LootPool.lootPool().add(LootItem.lootTableItem(block)
                .when(silk)
                .apply(CopyNbtFunction.copyData(ContextNbtProvider.BLOCK_ENTITY).copy("Bees", "BlockEntityTag.Bees"))
                .apply(CopyBlockState.copyState(block).copy(HONEY_LEVEL))
                .otherwise(LootItem.lootTableItem(block))));
    }
}
