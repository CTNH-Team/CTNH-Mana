package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import com.magicbee.ctnhmana.event.CressonCurse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphics.class)
public abstract class CurseEyeMixin {

    // 模组武器类型不固定，从物品自身的诅咒时间绘制，切换槽位也能保留眼睛。
    @Inject(method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
            at = @At("TAIL"))
    private void ctnhmana$curseEye(Font font, ItemStack stack, int x, int y, String count, CallbackInfo ci) {
        if (!stack.hasTag()) return;
        var level = Minecraft.getInstance().level;
        if (level == null || CressonCurse.penalty(stack, level.getGameTime()) <= 0) return;
        var gui = (GuiGraphics) (Object) this;
        int frame = (int) (level.getGameTime() % 24);
        int h = Math.min(2, Math.abs(frame - 12));
        int purple = frame < 12 ? 0xFFBA5BFF : 0xFF8734EA;
        gui.pose().pushPose();
        gui.pose().translate(0, 0, 220);
        gui.fill(x, y + 3, x + 11, y + 4, purple);
        if (h > 0) {
            gui.fill(x + 2, y + 3 - h, x + 9, y + 4 + h, 0xFF260C48);
            gui.fill(x + 3, y + 3 - h, x + 8, y + 4 - h, purple);
            gui.fill(x + 3, y + 3 + h, x + 8, y + 4 + h, purple);
            gui.fill(x + 4, y + 4 - h, x + 7, y + 3 + h, 0xFFF1C8FF);
            gui.fill(x + 5, y + 3, x + 6, y + 4, 0xFF440460);
        }
        gui.pose().popPose();
    }
}
