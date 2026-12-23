package com.magicbee.ctnhmana.mixin.create;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;

import com.magicbee.ctnhmana.common.kinetics.SeerHandBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = DeployerBlockEntity.class, remap = false)
public abstract class DeployerBlockEntityMixin {

    // 只平移交互坐标与射线原点，保留 Create 的朝向、模拟玩家、权限和动作时序。
    @ModifyArg(method = "tick",
               index = 2,
               at = @At(value = "INVOKE",
                        target = "Lcom/simibubi/create/content/kinetics/deployer/DeployerHandler;shouldActivate(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"))
    private BlockPos ctnhmana$checkTarget(BlockPos original) {
        return (Object) this instanceof SeerHandBlockEntity hand ? hand.target() : original;
    }

    @ModifyVariable(method = "activate", at = @At("STORE"), ordinal = 0)
    private BlockPos ctnhmana$clickTarget(BlockPos original) {
        return (Object) this instanceof SeerHandBlockEntity hand ? hand.target() : original;
    }

    @ModifyArg(method = { "start", "activate" },
               index = 0,
               at = @At(value = "INVOKE",
                        target = "Lnet/createmod/catnip/math/VecHelper;getCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3i ctnhmana$shiftOrigin(Vec3i original) {
        return (Object) this instanceof SeerHandBlockEntity hand ? hand.getBlockPos().offset(hand.offset()) : original;
    }
}
