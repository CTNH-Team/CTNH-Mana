package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import com.magicbee.ctnhmana.client.render.DreamTreeModel;
import org.joml.Vector3f;
import vazkii.botania.common.block.BotaniaBlocks;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED;

/** 两格水生植物分别保留上下两格的水源。芦苇可以挺出水面，闪光草必须整株沉水。 */
public final class DoubleWaterPlantBlock extends DoublePlantBlock implements SimpleWaterloggedBlock {

    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.79F, 0.31F, 1F), 0.75F);
    private final boolean submerged;

    public DoubleWaterPlantBlock(Properties properties, boolean submerged) {
        super(properties);
        this.submerged = submerged;
        registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WATERLOGGED);
    }

    @Override
    protected boolean mayPlaceOn(BlockState soil, BlockGetter level, BlockPos pos) {
        return super.mayPlaceOn(soil, level, pos) || soil.is(BlockTags.SAND) || soil.is(Blocks.CLAY) ||
                soil.is(BotaniaBlocks.livingrock);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (!hasWater(context.getLevel(), context.getClickedPos())) return null;
        var state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(WATERLOGGED,
                context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
    }

    private boolean hasWater(BlockGetter level, BlockPos bottom) {
        boolean lower = level.getFluidState(bottom).getType() == Fluids.WATER;
        boolean upper = level.getFluidState(bottom.above()).getType() == Fluids.WATER;
        return submerged ? lower && upper : lower || upper;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        var bottom = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        return hasWater(level, bottom) && super.canSurvive(state, level, pos);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!submerged || state.getValue(HALF) != DoubleBlockHalf.UPPER || random.nextInt(4) != 0) return;
        level.addParticle(DreamTreeModel.inSeason() ? VIOLET : ParticleTypes.GLOW,
                pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                pos.getZ() + random.nextDouble(), 0, 0.025, 0);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos other) {
        var updated = super.updateShape(state, side, neighbor, level, pos, other);
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            if (updated.isAir()) return Blocks.WATER.defaultBlockState();
        }
        return updated;
    }
}
