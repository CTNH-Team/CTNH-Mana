package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CaveVinesBlock;
import net.minecraft.world.level.block.CaveVinesPlantBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;

import com.magicbee.ctnhmana.common.event.DestructionSeason;
import com.magicbee.ctnhmana.registry.CMBlocks;
import com.magicbee.ctnhmana.registry.CMItems;

import java.util.List;

/** 沿用洞穴藤蔓的生长、骨粉和果实发光逻辑。生长和断藤时始终在精灵藤的两种方块间转换。 */
public final class ElvenBerriesBlock extends CaveVinesBlock {

    public ElvenBerriesBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected Block getBodyBlock() {
        return CMBlocks.ELVEN_VINES.get();
    }

    // 先由战利品表判断是否结果和掉落数量，再替换产物，避免空藤也掉落浆果。
    private static List<ItemStack> seasonalDrops(List<ItemStack> drops, LootParams.Builder builder) {
        return DestructionSeason.harvest(builder.getLevel(), drops, CMBlocks.ELVEN_BERRIES.asItem(),
                CMItems.COLLAPSE_BERRIES.get());
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return seasonalDrops(super.getDrops(state, builder), builder);
    }

    private static InteractionResult harvest(BlockState state, Level level, BlockPos pos, Player player) {
        if (!state.getValue(CaveVines.BERRIES)) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            Block.popResource(level, pos, DestructionSeason.isActive(server) ?
                    CMItems.COLLAPSE_BERRIES.asStack() : CMBlocks.ELVEN_BERRIES.asStack());
            var picked = state.setValue(CaveVines.BERRIES, false);
            level.setBlock(pos, picked, Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1F, 1F);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        return harvest(state, level, pos, player);
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return CMBlocks.ELVEN_BERRIES.asStack();
    }

    public static final class Vine extends CaveVinesPlantBlock {

        public Vine(Properties properties) {
            super(properties);
        }

        @Override
        protected GrowingPlantHeadBlock getHeadBlock() {
            return CMBlocks.ELVEN_BERRIES.get();
        }

        @Override
        public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
            return seasonalDrops(super.getDrops(state, builder), builder);
        }

        @Override
        public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                     BlockHitResult hit) {
            return harvest(state, level, pos, player);
        }

        @Override
        public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
            return CMBlocks.ELVEN_BERRIES.asStack();
        }
    }
}
