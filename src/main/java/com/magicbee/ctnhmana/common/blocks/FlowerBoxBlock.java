package com.magicbee.ctnhmana.common.blocks;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.blockentity.ElementRelayBlockEntity;
import com.magicbee.ctnhmana.common.blockentity.FlowerBoxBlockEntity;
import com.magicbee.ctnhmana.common.flowerbox.FlowerElements;
import com.magicbee.ctnhmana.registry.CMBlockEntities;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;
import vazkii.botania.api.block.Bound;
import vazkii.botania.api.block.WandBindable;
import vazkii.botania.common.block.BotaniaBlock;
import vazkii.botania.common.item.WandOfTheForestItem;

import java.util.List;

@Mod.EventBusSubscriber(modid = CTNHMana.MODID)
public class FlowerBoxBlock extends BotaniaBlock implements EntityBlock {

    @CN("从你的花朵中凝聚自然之力")
    @EN("Draw the power of nature from your flowers")
    public static Lang flowerPower;

    @CN("已清空花格箱中的元素")
    @EN("Stored element discarded")
    public static Lang drained;

    @CN("已选中花格箱 [%s, %s, %s]，潜行右键 8 格内的中继节点")
    @EN("Flower box selected [%s, %s, %s]. Sneak-use a relay within 8 blocks.")
    public static Lang selected;

    @CN("已取消选择传输起点")
    @EN("Transfer source selection cleared")
    public static Lang cancelled;

    @CN("已选中输出节点 [%s, %s, %s]，潜行右键 15 格内的接收节点")
    @EN("Output relay selected [%s, %s, %s]. Sneak-use a receiving relay within 15 blocks.")
    public static Lang selectedRelay;

    @CN("请先潜行右键空气，将森林法杖切换到绑定模式")
    @EN("Sneak-use the Wand of the Forest in the air to enter bind mode.")
    public static Lang bindMode;

    // 中空低框，物品可以从上方落入花心，周围四格留给流体、魔力池和燃料。
    private static final VoxelShape SHAPE = Shapes.or(box(1, 0, 1, 15, 2, 15),
            box(1, 2, 1, 3, 8, 15), box(13, 2, 1, 15, 8, 15),
            box(3, 2, 1, 13, 8, 3), box(3, 2, 13, 13, 8, 15));
    private static final VoxelShape PLANTED = Shapes.or(SHAPE, box(3, 2, 3, 13, 16, 13));

    public FlowerBoxBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CMBlockEntities.FLOWER_BOX.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> type) {
        return level.isClientSide ? null :
                createTickerHelper(type, CMBlockEntities.FLOWER_BOX.get(), FlowerBoxBlockEntity::serverTick);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return level.getBlockEntity(pos) instanceof FlowerBoxBlockEntity box && !box.flower().isEmpty() ?
                PLANTED : SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // 花朵只参与准星选取，投喂的物品仍能落入箱内。
        return SHAPE;
    }

    @SubscribeEvent
    public static void onSneakUse(PlayerInteractEvent.RightClickBlock event) {
        // Forge 潜行持物默认可能跳过方块交互。仅接管花格箱和中继，其他目标仍由植物魔法处理。
        if (event.getEntity().isShiftKeyDown() && !event.getEntity().isSpectator() &&
                event.getItemStack().getItem() instanceof WandOfTheForestItem &&
                event.getUseBlock() != Event.Result.DENY && event.getUseItem() != Event.Result.DENY) {
            var target = event.getLevel().getBlockEntity(event.getPos());
            if (target instanceof FlowerBoxBlockEntity || target instanceof ElementRelayBlockEntity) {
                event.setUseBlock(Event.Result.ALLOW);
            }
            return;
        }
        if (usingWand(event.getEntity())) return;
        // Forge 潜行时检查双手，副手持物也可能跳过 Block.use。只为主手取花放行。
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getEntity().isShiftKeyDown() ||
                event.getUseBlock() == Event.Result.DENY || event.getEntity().isSpectator())
            return;
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof FlowerBoxBlockEntity box &&
                !box.flower().isEmpty()) {
            event.setUseBlock(Event.Result.ALLOW);
            event.setUseItem(Event.Result.DENY);
        }
    }

    private static boolean usingWand(Player player) {
        return player.getMainHandItem().getItem() instanceof WandOfTheForestItem ||
                player.getOffhandItem().getItem() instanceof WandOfTheForestItem;
    }

    // 复用森林法杖的选点记录，避免重复处理同一次右键。无效的中继不清除起点。
    static InteractionResult useBindingWand(Level level, BlockPos pos, Player player, InteractionHand hand,
                                            BlockHitResult hit) {
        var wand = player.getItemInHand(hand);
        var source = WandOfTheForestItem.getBindingAttempt(wand).orElse(null);
        var origin = source != null && level.hasChunkAt(source) ? level.getBlockEntity(source) : null;
        if (source != null && !(origin instanceof FlowerBoxBlockEntity) &&
                !(origin instanceof ElementRelayBlockEntity))
            return InteractionResult.PASS;
        var target = level.getBlockEntity(pos);
        if (!WandOfTheForestItem.getBindMode(wand)) {
            if (!level.isClientSide) player.displayClientMessage(bindMode.translate(), true);
        } else if (source == null || pos.equals(source) || target instanceof FlowerBoxBlockEntity) {
            if (!(target instanceof WandBindable bindable) ||
                    !bindable.canSelect(player, wand, pos, hit.getDirection()))
                return InteractionResult.FAIL;
            boolean clear = pos.equals(source);
            WandOfTheForestItem.setBindingAttempt(wand, clear ? Bound.UNBOUND_POS : pos);
            var message = target instanceof ElementRelayBlockEntity ? selectedRelay : selected;
            if (!level.isClientSide) player.displayClientMessage(clear ? cancelled.translate() :
                    message.translate(pos.getX(), pos.getY(), pos.getZ()), true);
        } else if (origin instanceof WandBindable bindable &&
                player.mayUseItemAt(pos, hit.getDirection(), wand) && level.mayInteract(player, source) &&
                bindable.bindTo(player, wand, pos, hit.getDirection())) {
                    WandOfTheForestItem.setBindingAttempt(wand, Bound.UNBOUND_POS);
                    WandOfTheForestItem.doParticleBeamWithOffset(level, source, pos);
                }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FlowerBoxBlockEntity box)) return InteractionResult.PASS;
        var stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && stack.getItem() instanceof WandOfTheForestItem) {
            return useBindingWand(level, pos, player, hand, hit);
        }
        if (stack.getItem() instanceof WandOfTheForestItem || (player.isShiftKeyDown() && usingWand(player))) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!box.flower().isEmpty()) {
                if (!level.isClientSide) {
                    var flower = box.removeFlower();
                    if (stack.isEmpty()) player.setItemInHand(hand, flower);
                    else player.getInventory().placeItemBackInInventory(flower);
                }
            } else if (!stack.isEmpty() || !player.getOffhandItem().isEmpty()) {
                return InteractionResult.PASS;
            } else if (!level.isClientSide && box.extract(box.element(), box.stored(), false) > 0) {
                player.displayClientMessage(drained.translate(), true);
            }
        } else if (!stack.isEmpty()) {
            var choices = FlowerElements.of(stack);
            if (choices.isEmpty()) return InteractionResult.PASS;
            if (!level.isClientSide) box.insert(player, stack, choices);
        } else if (!level.isClientSide) {
            box.cycle(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide &&
                level.getBlockEntity(pos) instanceof FlowerBoxBlockEntity box) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), box.removeFlower());
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(flowerPower.translate().copy().withStyle(ChatFormatting.BLUE));
    }
}
