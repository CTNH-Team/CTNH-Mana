package com.magicbee.ctnhmana.common.blocks;

import com.gregtechceu.gtceu.api.machine.MetaMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.common.multiblock.ElementRitualAltar;

public class RitualCrownBlock extends Block {

    public RitualCrownBlock(Properties properties) {
        super(properties);
    }

    // 所有交互和库存只归底座管理，上半部分没有独立物品。
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        var base = pos.below();
        if (!(MetaMachine.getMachine(level, base) instanceof ElementRitualAltar)) return InteractionResult.PASS;
        return level.getBlockState(base).use(level, player, hand,
                new BlockHitResult(Vec3.atCenterOf(base), hit.getDirection(), base, hit.isInside()));
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !next.is(this) &&
                MetaMachine.getMachine(level, pos.below()) instanceof ElementRitualAltar altar &&
                level.getBlockState(pos.below()).is(altar.getDefinition().getBlock())) {
            level.destroyBlock(pos.below(), true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
