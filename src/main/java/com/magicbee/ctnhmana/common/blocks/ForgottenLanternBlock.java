package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import com.magicbee.ctnhmana.common.event.DestructionSeason;
import org.joml.Vector3f;

public final class ForgottenLanternBlock extends LanternBlock {

    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.85F, 0.24F, 1F), 0.8F);

    public ForgottenLanternBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        super.onPlace(state, level, pos, old, moving);
        if (!level.isClientSide && !old.is(this)) level.scheduleTick(pos, this, 1);
    }

    // 只有加载中的灯笼自行跟随季节。只在亮灭改变时触发光照更新，不扫描城市或区块。
    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean lit = DestructionSeason.isActive(level);
        if (state.getValue(LIT) != lit) level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, this, 20);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        level.addParticle(VIOLET, pos.getX() + 0.1 + random.nextDouble() * 0.8,
                pos.getY() + (state.getValue(HANGING) ? 0.45 : 0.25) + random.nextDouble() * 0.25,
                pos.getZ() + 0.1 + random.nextDouble() * 0.8, 0, 0.025, 0);
    }
}
