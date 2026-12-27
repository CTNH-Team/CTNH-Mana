package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import com.magicbee.ctnhmana.CTNHMana;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpriteLoader.class)
public abstract class RuinSpriteMixin {

    // 图集别名会单独解码。只处理副本，保留资源包的轮廓、动画帧和原有贴图。
    @Inject(method = "loadSprite", at = @At("RETURN"))
    private static void ctnhmana$ruinSprite(ResourceLocation id, Resource resource,
                                            CallbackInfoReturnable<SpriteContents> cir) {
        if (!id.getNamespace().equals(CTNHMana.MODID) || !id.getPath().startsWith("ruin/")) return;
        var sprite = cir.getReturnValue();
        if (sprite == null) return;
        boolean water = id.getPath().startsWith("ruin/water_");
        boolean rock = id.getPath().equals("ruin/mountain_stone");
        boolean livingrock = id.getPath().equals("ruin/livingrock");
        boolean wood = id.getPath().startsWith("ruin/wood/");
        var image = sprite.getOriginalImage();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                // NativeImage 按 ABGR 排列。花朵保留透明剪影，水纹所有像素完全不透明。
                int pixel = image.getPixelRGBA(x, y);
                int gray = (54 * (pixel & 255) + 183 * (pixel >> 8 & 255) + 19 * (pixel >> 16 & 255)) >> 8;
                if (livingrock) {
                    // 单独染色天然活石副本，保留资源包石纹，不改变普通活石和矿石底图。
                    int light = Math.max(24, gray - 58);
                    image.setPixelRGBA(x, y, (pixel & 0xFF000000) | (light << 16) |
                            (light * 2 / 5 << 8) | (light * 3 / 4));
                    continue;
                }
                if (wood) {
                    // 原先的粉色微光纹路转为亮紫，年轮和树皮使用较暗的紫黑底。
                    int glow = Math.max(0, (pixel & 255) - (pixel >> 8 & 255));
                    int light = Math.min(255, Math.max(32, gray - 64) + glow);
                    image.setPixelRGBA(x, y, (pixel & 0xFF000000) | (light << 16) |
                            (light / 3 << 8) | (light * 2 / 3));
                    continue;
                }
                // 压暗原石纹，保留岩层的明暗差异。
                if (rock) gray = Math.max(12, gray * 2 / 3 - 28);
                int color = water ? 0xFF000000 | (gray * 9 / 16 << 16) | (gray / 5 << 8) | gray :
                        (pixel & 0xFF000000) | gray * 0x010101;
                image.setPixelRGBA(x, y, color);
            }
        }
    }
}
