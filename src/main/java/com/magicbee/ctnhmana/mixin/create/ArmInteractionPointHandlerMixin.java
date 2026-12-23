package com.magicbee.ctnhmana.mixin.create;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.item.ItemStack;

import com.magicbee.ctnhmana.common.kinetics.VoidArmBlock;
import com.magicbee.ctnhmana.registry.CMKinetics;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointHandler;
import com.tterrag.registrate.util.entry.BlockEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ArmInteractionPointHandler.class, remap = false)
public abstract class ArmInteractionPointHandlerMixin {

    @Unique
    private static boolean ctnhmana$selectingVoidArm;

    @Redirect(method = "tick",
              at = @At(value = "INVOKE",
                       target = "Lcom/tterrag/registrate/util/entry/BlockEntry;isIn(Lnet/minecraft/world/item/ItemStack;)Z"))
    private static boolean ctnhmana$selectVoidArm(BlockEntry<?> arm, ItemStack stack) {
        if (arm.isIn(stack)) {
            ctnhmana$selectingVoidArm = false;
            return true;
        }
        if (!CMKinetics.VOID_ARM.isIn(stack)) return false;
        ctnhmana$selectingVoidArm = true;
        return true;
    }

    @Redirect(method = "flushSettings",
              at = @At(value = "INVOKE",
                       remap = true,
                       target = "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z"))
    private static boolean ctnhmana$withinRange(BlockPos point, Vec3i center, double original) {
        // 放置最后一个物品后手中可能已经为空。若选点请求先于方块同步到达，沿用选点时的类型。
        var level = Minecraft.getInstance().level;
        if (level != null && center instanceof BlockPos pos) {
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof VoidArmBlock || (state.isAir() && ctnhmana$selectingVoidArm)) {
                return point.distSqr(pos) <= VoidArmBlock.RANGE * VoidArmBlock.RANGE;
            }
        }
        return point.closerThan(center, original);
    }
}
