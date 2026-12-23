package com.magicbee.ctnhmana.mixin.create;

import net.minecraft.world.level.LevelAccessor;

import com.magicbee.ctnhmana.client.render.VoidArmRenderer;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = ArmRenderer.class, remap = false)
public abstract class ArmRendererMixin {

    // 复用 Create 的关节变换、夹持物和跳舞动画，只替换虚空动力臂的分件。
    @ModifyArg(method = "renderArm",
               index = 0,
               at = @At(value = "INVOKE",
                        target = "Lnet/createmod/catnip/render/CachedBuffers;partial(Ldev/engine_room/flywheel/lib/model/baked/PartialModel;Lnet/minecraft/world/level/block/state/BlockState;)Lnet/createmod/catnip/render/SuperByteBuffer;"))
    private PartialModel ctnhmana$armPart(PartialModel original) {
        return (Object) this instanceof VoidArmRenderer ? VoidArmRenderer.replacePart(original) : original;
    }

    @Redirect(method = "renderSafe",
              at = @At(value = "INVOKE",
                       target = "Ldev/engine_room/flywheel/api/visualization/VisualizationManager;supportsVisualization(Lnet/minecraft/world/level/LevelAccessor;)Z"))
    private boolean ctnhmana$useArmVisual(LevelAccessor level) {
        return !((Object) this instanceof VoidArmRenderer) && VisualizationManager.supportsVisualization(level);
    }
}
