package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;

import com.magicbee.ctnhmana.common.aura.PsionicAuraManager;
import com.magicbee.ctnhmana.common.event.DestructionSeason;
import com.magicbee.ctnhmana.registry.CMBlocks;

/** 用方块状态缓存输出，红石网络查询时不反复结算光环。 */
public final class PsionicPowerTriggerBlock extends Block {

    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    // 仅遗忘之城生成时置位，玩家放置的触发器仍是可重复使用的红石信号源。
    public static final BooleanProperty ARCHIVE = BooleanProperty.create("archive");
    public static final BooleanProperty SHELTER = BooleanProperty.create("shelter");

    public PsionicPowerTriggerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(POWER, 0).setValue(ARCHIVE, false).setValue(SHELTER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWER, ARCHIVE, SHELTER);
    }

    // 入口机关也是封板的一部分，必须留在井口西侧才能按偏移量找到封板。
    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return state.getValue(SHELTER) ? 0 : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public PushReaction getPistonPushReaction(BlockState state) {
        return state.getValue(SHELTER) ? PushReaction.BLOCK : super.getPistonPushReaction(state);
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return state.getValue(SHELTER) ? 3600000.0F : super.getExplosionResistance(state, level, pos, explosion);
    }

    @Override
    public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
        return !state.getValue(SHELTER) && super.canEntityDestroy(state, level, pos, entity);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moving) {
        if (!previous.is(this) && level instanceof ServerLevel server) {
            server.scheduleTick(pos, this, 1);
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int power = 13;
        boolean ruin = DestructionSeason.isActive(level);
        if (!ruin) {
            var influence = PsionicAuraManager.get(level).influenceAt(pos);
            power = influence == null ? 0 : Math.min(15, influence.level());
        }
        if (state.getValue(SHELTER)) updateShelter(level, pos.east(2), ruin);
        if (power > 0 && state.getValue(ARCHIVE) && openArchive(level, pos)) return;
        if (state.getValue(POWER) != power) {
            level.setBlock(pos, state.setValue(POWER, power), Block.UPDATE_ALL);
        }
        level.scheduleTick(pos, this, 10);
    }

    private static void updateShelter(ServerLevel level, BlockPos center, boolean ruin) {
        if (!level.hasChunksAt(center.offset(-1, 0, -2), center.offset(1, 0, 1))) return;
        // 普通季允许从井内爬梯离开，也避免换季时封板夹住玩家。站在地面上不会触发。
        var exit = new AABB(center).inflate(1, 0, 1).expandTowards(0, -3, 0);
        boolean open = ruin || level.players().stream()
                .anyMatch(player -> !player.isSpectator() && player.getBoundingBox().intersects(exit));
        var top = center.north();
        var ladder = Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                Direction.SOUTH);
        var panel = CMBlocks.SHELTER_BLACKSTONE.get();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
            var current = level.getBlockState(p);
            if (open) {
                if (current.is(panel)) level.removeBlock(p, false);
            } else if (current.isAir() || p.equals(top) && current.equals(ladder)) {
                // 只收回井口的梯子，不覆盖玩家放置的其他方块。
                level.setBlockAndUpdate(p, panel.defaultBlockState());
            }
        }
        if (open && level.isEmptyBlock(top) && ladder.canSurvive(level, top)) level.setBlockAndUpdate(top, ladder);
    }

    private static boolean openArchive(ServerLevel level, BlockPos center) {
        // 封板可能横跨区块，等所有相关区块加载完毕再一次性开启。
        if (!level.hasChunksAt(center.offset(-1, 0, -2), center.offset(1, 1, 1))) return false;
        var floor = CMBlocks.FADED_STAR_CHART_BRICK.get();
        var ceiling = CMBlocks.CHISELED_FADED_LIVINGROCK_BRICKS.get();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
            // 只清除原有封板和机关，保留玩家改建的其他方块。
            if (level.getBlockState(p.above()).is(floor)) level.removeBlock(p.above(), false);
            if (p.equals(center) || level.getBlockState(p).is(ceiling)) level.removeBlock(p, false);
        }
        // 补齐井壁上端两节梯子，入口开启后可以从地下原路返回。
        var ladder = Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                Direction.SOUTH);
        for (int h = 0; h <= 1; h++) {
            var p = center.north().above(h);
            if (level.isEmptyBlock(p) && ladder.canSurvive(level, p)) level.setBlockAndUpdate(p, ladder);
        }
        return true;
    }

    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWER);
    }
}
