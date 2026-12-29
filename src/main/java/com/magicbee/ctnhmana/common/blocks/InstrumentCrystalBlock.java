package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.magicbee.ctnhmana.common.aura.AuraTier;
import com.magicbee.ctnhmana.common.aura.PsionicAuraManager;
import com.magicbee.ctnhmana.registry.CMBlockEntities;

public class InstrumentCrystalBlock extends Block implements EntityBlock {

    public static final IntegerProperty LIGHT = BlockStateProperties.LEVEL;
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 21, 14);

    public InstrumentCrystalBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIGHT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIGHT);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CMBlockEntities.INSTRUMENT_CRYSTAL.get().create(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide && !old.is(this)) level.scheduleTick(pos, this, 1);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int light = brightness(PsionicAuraManager.get(level).strengthAt(pos));
        if (light != state.getValue(LIGHT)) level.setBlock(pos, state.setValue(LIGHT, light), UPDATE_CLIENTS);
        level.scheduleTick(pos, this, 10);
    }

    // 前三档各占三档亮度，III 级占五档。按对数插值让较弱的光环也能看出变化。
    static int brightness(int strength) {
        if (strength <= 0) return 0;
        AuraTier tier = AuraTier.fromStrength(strength);
        if (tier == AuraTier.OMEGA) return 15;
        int low = switch (tier) {
            case ZERO -> 1;
            case I -> AuraTier.ZERO.maxStrength + 1;
            case II -> AuraTier.I.maxStrength + 1;
            default -> AuraTier.II.maxStrength + 1;
        };
        double share = Math.log((double) strength / low) / Math.log((double) tier.maxStrength / low);
        int steps = tier == AuraTier.III ? 5 : 3;
        return 1 + tier.ordinal() * 3 + Math.min(steps - 1, (int) (steps * share));
    }
}
