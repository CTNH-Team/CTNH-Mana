package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;

import com.magicbee.ctnhmana.client.render.DreamTreeModel;
import com.magicbee.ctnhmana.common.world.Alfheim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BiomeColors.class)
public abstract class GlimmeringWaterMixin {

    // 按世界坐标给水面铺连续的青、蓝、紫、粉色光带。区块网格重建时颜色保持稳定。
    @Inject(method = "getAverageWaterColor", at = @At("RETURN"), cancellable = true)
    private static void ctnhmana$iridescence(BlockAndTintGetter view, BlockPos pos,
                                             CallbackInfoReturnable<Integer> cir) {
        var level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().equals(Alfheim.LEVEL)) return;
        // 毁灭季不叠加湖区虹彩，紫色来自不透明水纹与底色相乘。
        if (DreamTreeModel.inSeason()) {
            cir.setReturnValue(0x62A1DC);
            return;
        }
        int water = cir.getReturnValue();
        // 使用已混合的水色区分湖泊和平原，渲染线程无需额外访问区块。
        float strength = Mth.clamp(((water & 255) - 206) / 14F, 0F, 1F) * 0.38F;
        if (strength <= 0) return;
        float hue = 0.64F + 0.25F * Mth.sin(pos.getX() * 0.16F + pos.getZ() * 0.09F +
                1.6F * Mth.sin(pos.getZ() * 0.17F));
        int sheen = Mth.hsvToRgb(hue, 0.54F, 1F);
        cir.setReturnValue(FastColor.ARGB32.lerp(strength, water, sheen));
    }
}
