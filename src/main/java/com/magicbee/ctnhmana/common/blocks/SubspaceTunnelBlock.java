package com.magicbee.ctnhmana.common.blocks;

import com.gregtechceu.gtceu.api.block.MetaMachineBlock;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.machine.MetaMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.common.item.equipment.ArcaneSkill;
import com.magicbee.ctnhmana.common.machine.SubspaceTunnelMachine;
import com.magicbee.ctnhmana.registry.CMMachines;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;

public class SubspaceTunnelBlock extends MetaMachineBlock {

    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");

    @CN("右键方块召唤亚空间应用隧道，持续 300 秒。提供 1000 AE/t 和 16 个频道，放入量子纠缠奇点连接 ME 量子桥")
    @EN("Summon a Subspace ME Tunnel for 300 s on a block face. Supplies 1,000 AE/t and 16 channels. Insert a Quantum Entangled Singularity to link to an ME Quantum Bridge")
    public static Lang summonInfo;

    public SubspaceTunnelBlock(Properties properties, MachineDefinition definition) {
        super(properties, definition);
        registerDefaultState(stateDefinition.any().setValue(OCCUPIED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OCCUPIED);
    }

    public static ArcaneSkill.Spell spell(@Nullable UseOnContext context) {
        return new ArcaneSkill.Spell(15000, 1200 * 20, player -> context != null && summon(player, context),
                () -> summonInfo.translate());
    }

    private static boolean summon(ServerPlayer player, UseOnContext context) {
        var level = player.serverLevel();
        var face = context.getClickedFace();
        var pos = context.getClickedPos().relative(face);
        var state = CMMachines.SUBSPACE_TUNNEL.getBlock().defaultBlockState();
        if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos) ||
                !level.hasChunkAt(pos) || !level.isEmptyBlock(pos) || !level.mayInteract(player, pos) ||
                !player.mayUseItemAt(pos, face, context.getItemInHand()) ||
                !level.isUnobstructed(state, pos, CollisionContext.empty())) return false;

        // onItemUseFirst 早于普通方块放置逻辑，主动通知领地保护，拒绝放置时不扣费。
        var snapshot = BlockSnapshot.create(level.dimension(), level, pos);
        if (!level.setBlock(pos, state, Block.UPDATE_ALL)) return false;
        if (ForgeEventFactory.onBlockPlace(player, snapshot, face) ||
                !(MetaMachine.getMachine(level, pos) instanceof SubspaceTunnelMachine tunnel)) {
            snapshot.restore(true, true);
            return false;
        }
        tunnel.summon(player);
        level.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.8F, 0.75F);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5,
                pos.getZ() + 0.5, 48, 0.55, 0.55, 0.55, 0.04);
        return true;
    }

    // GT 自动注册机器物品。临时隧道只能由法术生成，拆除也不产生机器物品。
    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return null;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return List.of();
    }
}
