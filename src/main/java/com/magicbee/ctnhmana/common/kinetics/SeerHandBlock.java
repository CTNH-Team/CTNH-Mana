package com.magicbee.ctnhmana.common.kinetics;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.common.item.equipment.SaberWandItem;
import com.magicbee.ctnhmana.registry.CMKinetics;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.deployer.DeployerBlock;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;

public class SeerHandBlock extends DeployerBlock {

    @CN("用电子精灵法杖右键绑定 5×5×5 内的目标，潜行右键重置")
    @EN("Use the Electronic Elven Wand to select a target within 5×5×5. Sneak-use to reset.")
    public static Lang seerTargetHint;
    @CN("拾取本体周围 1 格的掉落物，按过滤器补充工作物品")
    @EN("Collects drops within one block and restocks the hand according to its filter.")
    public static Lang seerCollectionHint;
    @CN("右键臂壳存入物品，空手查看库存，仅可通过 AE 或拆除取出")
    @EN("Use the casing to deposit items or inspect with an empty hand. Retrieve via ME storage or dismantling.")
    public static Lang seerStorageHint;
    @CN("臂壳仓储：%s / 64 格，共 %s 件")
    @EN("Arm storage: %s / 64 slots, %s items")
    public static Lang seerContents;

    public SeerHandBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntityType<? extends DeployerBlockEntity> getBlockEntityType() {
        return CMKinetics.SEER_HAND_ENTITY.get();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        var stack = player.getItemInHand(hand);
        if (AllItems.WRENCH.isIn(stack) || stack.getItem() instanceof SaberWandItem ||
                !player.mayBuild() || player.isSpectator())
            return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof SeerHandBlockEntity arm)) return InteractionResult.PASS;
        if (hit.getDirection() == state.getValue(FACING)) {
            if (!level.isClientSide && arm.getPlayer() == null) return InteractionResult.PASS;
            return super.use(state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide) {
            if (!stack.isEmpty()) {
                var left = arm.deposit(stack);
                if (!player.isCreative()) player.setItemInHand(hand, left);
            }
            player.displayClientMessage(arm.contentsText(), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !moving && !state.is(next.getBlock()) &&
                level.getBlockEntity(pos) instanceof SeerHandBlockEntity hand) {
            hand.dropStorage();
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(seerTargetHint.translate().withStyle(ChatFormatting.LIGHT_PURPLE));
        lines.add(seerCollectionHint.translate().withStyle(ChatFormatting.GRAY));
        lines.add(seerStorageHint.translate().withStyle(ChatFormatting.GRAY));
    }
}
