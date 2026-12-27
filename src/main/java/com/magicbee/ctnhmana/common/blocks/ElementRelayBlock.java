package com.magicbee.ctnhmana.common.blocks;

import com.gregtechceu.gtceu.api.machine.MetaMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.magicbee.ctnhmana.common.blockentity.ElementRelayBlockEntity;
import com.magicbee.ctnhmana.common.multiblock.ElementRitualAltar;
import com.magicbee.ctnhmana.registry.CMBlockEntities;
import org.jetbrains.annotations.Nullable;
import vazkii.botania.common.item.WandOfTheForestItem;

import java.util.List;

public class ElementRelayBlock extends Block implements EntityBlock {

    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 3, 15),
            box(4, 3, 4, 12, 9, 12), box(2, 9, 2, 14, 12, 14));

    public ElementRelayBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CMBlockEntities.ELEMENT_RELAY.get().create(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        if (level.isClientSide || type != CMBlockEntities.ELEMENT_RELAY.get()) return null;
        return (world, pos, block, entity) -> {
            if (world.getGameTime() % 5 == 0 && entity instanceof ElementRelayBlockEntity relay) relay.transfer();
        };
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // 多个花格箱同时写入时，只同步一次最终储量。
        level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (player.isShiftKeyDown() && player.getItemInHand(hand).getItem() instanceof WandOfTheForestItem) {
            return FlowerBoxBlock.useBindingWand(level, pos, player, hand, hit);
        }
        if (player.isShiftKeyDown() || !player.getItemInHand(hand).isEmpty() ||
                !(level.getBlockEntity(pos) instanceof ElementRelayBlockEntity relay))
            return InteractionResult.PASS;
        if (!level.isClientSide) {
            relay.cycleFilter();
            player.displayClientMessage(ElementRelayBlockEntity.status(relay.element(), relay.stored()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !next.is(this)) {
            for (var corner : ElementRitualAltar.CORNERS) {
                var base = pos.subtract(corner);
                if (level.hasChunkAt(base) && MetaMachine.getMachine(level, base) instanceof ElementRitualAltar altar)
                    altar.detonate();
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        var drops = super.getDrops(state, builder);
        // 沿用正常采掘条件，只在节点本身掉落时让库存随物品移动。
        if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof ElementRelayBlockEntity relay &&
                relay.element() != null) {
            for (var stack : drops) {
                if (stack.is(asItem())) {
                    var data = stack.getOrCreateTagElement("BlockEntityTag");
                    relay.writePacketNBT(data);
                    // 搬动节点只携带库存与锁定类型，旧坐标的线路不随物品迁移。
                    data.remove("RelayOutput");
                    break;
                }
            }
        }
        return drops;
    }
}
