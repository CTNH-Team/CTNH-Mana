package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.ctnhlang.CN;
import com.ctnhlang.Key;
import com.magicbee.ctnhmana.registry.CMBlocks;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

/** 晶芽、幼簇、成熟晶簇。采集只退回晶芽，不移除生长点。 */
public final class IridescentClusterBlock extends BushBlock {

    @Key("item.ctnhmana.iridescent_cluster")
    @CN("虹彩晶体")
    public static Lang crystalName;

    public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
    private static final VoxelShape[] SHAPES = {
            box(4, 0, 4, 12, 5, 12), box(2, 0, 2, 14, 10, 14), box(1, 0, 1, 15, 15, 15)
    };

    public IridescentClusterBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected boolean mayPlaceOn(BlockState soil, BlockGetter level, BlockPos pos) {
        return soil.is(CMBlocks.IRIDESCENT_SAND.get());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(AGE)];
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (state.getValue(AGE) != 2) return InteractionResult.PASS;
        // 和小精灵采集一样保留生长点，破坏整株时则由原掉落表返还晶体。
        if (!level.isClientSide && level.setBlockAndUpdate(pos, defaultBlockState())) {
            popResource(level, pos, CMBlocks.IRIDESCENT_CLUSTER.asStack());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < 2;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(AGE) < 2 && random.nextBoolean()) level.setBlockAndUpdate(pos, state.cycle(AGE));
    }
}
