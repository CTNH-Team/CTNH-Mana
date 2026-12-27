package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.magicbee.ctnhmana.common.blockentity.PixieHomeBlockEntity;
import com.magicbee.ctnhmana.registry.CMBlockEntities;
import com.magicbee.ctnhmana.registry.CMBlocks;

public final class PixieHomeBlock extends BaseEntityBlock {

    private static final VoxelShape SHAPE = box(2, 1, 2, 14, 15, 14);
    private static final VoxelShape SAND_SHAPE = box(2, 0, 2, 14, 15, 14);
    private final boolean desert;

    public PixieHomeBlock(Properties properties) {
        this(properties, false);
    }

    public PixieHomeBlock(Properties properties, boolean desert) {
        super(properties);
        this.desert = desert;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return desert ? SAND_SHAPE : SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (desert) return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
        return level.getBlockState(pos.above()).isFaceSturdy(level, pos.above(), Direction.DOWN);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos other) {
        return side == (desert ? Direction.DOWN : Direction.UP) && !canSurvive(state, level, pos) ?
                Blocks.AIR.defaultBlockState() :
                super.updateShape(state, side, neighbor, level, pos, other);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        var held = player.getItemInHand(hand);
        if (!desert || (!held.isEmpty() && !held.is(CMBlocks.IRIDESCENT_CLUSTER.asItem())))
            return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PixieHomeBlockEntity home) {
            if (held.isEmpty()) player.setItemInHand(hand, home.takeCrystals());
            else if (home.storeCrystal() && !player.getAbilities().instabuild) held.shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CMBlockEntities.PIXIE_HOME.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CMBlockEntities.PIXIE_HOME.get(),
                PixieHomeBlockEntity::serverTick);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (!replacement.is(this) && level instanceof ServerLevel server &&
                level.getBlockEntity(pos) instanceof PixieHomeBlockEntity home) {
            home.evacuate(server);
            if (desert) popResource(server, pos, home.takeCrystals());
        }
        super.onRemove(state, level, pos, replacement, moving);
    }
}
