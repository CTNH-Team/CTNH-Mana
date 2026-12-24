package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.magicbee.ctnhmana.common.blockentity.RuneStandBlockEntity;
import com.magicbee.ctnhmana.registry.CMBlockEntities;

public class RuneStandBlock extends Block implements EntityBlock {

    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 2, 15),
            box(3, 2, 3, 13, 12, 13), box(1, 12, 1, 15, 15, 15));

    public RuneStandBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CMBlockEntities.RUNE_STAND.get().create(pos, state);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof RuneStandBlockEntity stand)) return InteractionResult.PASS;
        var held = player.getItemInHand(hand);
        if (held.isEmpty()) {
            if (stand.rune().isEmpty()) return InteractionResult.PASS;
            if (!level.isClientSide) player.getInventory().placeItemBackInInventory(stand.take());
        } else {
            if (!stand.accepts(held)) return InteractionResult.PASS;
            if (!level.isClientSide) held.shrink(stand.insert(held));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide &&
                level.getBlockEntity(pos) instanceof RuneStandBlockEntity stand) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stand.take());
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
