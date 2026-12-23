package com.magicbee.ctnhmana.mixin.ae2;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.me.storage.NetworkStorage;
import appeng.parts.AEBasePart;
import com.magicbee.ctnhmana.common.item.equipment.CompressionOrbItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;

@Mixin(value = NetworkStorage.class, remap = false)
public abstract class NetworkStorageMixin {

    @Shadow
    private boolean mountsInUse;

    @Inject(method = "insert", at = @At("HEAD"), cancellable = true)
    private void ctnhmana$unpackOrb(AEKey what, long amount, Actionable mode, IActionSource source,
                                    CallbackInfoReturnable<Long> result) {
        if (mountsInUse || amount <= 0 || !(what instanceof AEItemKey item) ||
                !(item.getItem() instanceof CompressionOrbItem))
            return;

        var drops = CompressionOrbItem.contents(item.toStack());
        if (drops.isEmpty()) return;
        var storage = (NetworkStorage) (Object) this;
        // 每次只接收一颗。先检查每种掉落，模拟插入绝不消耗球或生成物品。
        for (var drop : drops) {
            if (storage.insert(AEItemKey.of(drop), drop.getCount(), Actionable.SIMULATE, source) < drop.getCount()) {
                result.setReturnValue(0L);
                return;
            }
        }

        var player = source.player().orElse(null);
        var host = source.machine().orElse(null);
        BlockEntity machine = host instanceof AEBasePart part ? part.getBlockEntity() :
                host instanceof BlockEntity be ? be : null;
        ServerLevel level = null;
        BlockPos pos = null;
        if (player != null && player.level() instanceof ServerLevel server) {
            level = server;
            pos = player.blockPosition();
        } else if (machine != null && machine.getLevel() instanceof ServerLevel server) {
            level = server;
            pos = machine.getBlockPos().above();
        }
        // 不同物品可能竞争最后一个存储类型槽。没有可退回的位置时暂不接收。
        if (level == null) {
            result.setReturnValue(0L);
            return;
        }
        if (mode == Actionable.MODULATE) {
            var remainder = new ArrayList<ItemStack>();
            for (var drop : drops) {
                long inserted = storage.insert(AEItemKey.of(drop), drop.getCount(), mode, source);
                if (inserted < drop.getCount()) remainder.add(drop.copyWithCount(drop.getCount() - (int) inserted));
            }
            if (!remainder.isEmpty()) {
                // 直接生成退回的压缩球，避免受方块掉落游戏规则影响。
                var orb = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        CompressionOrbItem.pack(remainder));
                if (player != null) orb.setTarget(player.getUUID());
                level.addFreshEntity(orb);
            }
        }
        result.setReturnValue(1L);
    }
}
