package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.world.Alfheim;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

/** 入季时只延迟本地显示。服务端仍只有一个持久化开关，退季包可立即取消演出。 */
@Mod.EventBusSubscriber(modid = CTNHMana.MODID, value = Dist.CLIENT)
public final class DestructionTransition {

    private static final int CLOSED = 32;
    private static final int REOPEN = 44;
    private static final int END = 64;
    private static ClientLevel target;
    private static int age;
    private static ShaderInstance shader;

    public static void setShader(ShaderInstance instance) {
        shader = instance;
    }

    public static void sync(ResourceLocation dimension, boolean active, boolean animate) {
        var level = Minecraft.getInstance().level;
        if (level == null || !level.dimension().location().equals(dimension)) return;
        target = null;
        if (active && animate && shader != null && level.dimension().equals(Alfheim.LEVEL) &&
                !DreamTreeModel.inSeason()) {
            target = level;
            age = 0;
        } else {
            DreamTreeModel.update(dimension, active);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || target == null) return;
        var mc = Minecraft.getInstance();
        if (mc.level != target) {
            target = null;
            return;
        }
        if (mc.isPaused()) return;
        // 全黑期间切换天空、地表、树冠和树皮，并给区块网格留出重建时间。
        if (++age == CLOSED) DreamTreeModel.update(target.dimension().location(), true);
        if (age >= END) target = null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void draw(RenderGuiEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (target == null || target != mc.level || shader == null) return;
        event.getGuiGraphics().flush();
        float t = age + event.getPartialTick();
        float aperture = age < CLOSED ? 1 - clamp((t - 26) / (CLOSED - 26)) :
                clamp((t - REOPEN) / (END - REOPEN));
        var window = mc.getWindow();
        shader.safeGetUniform("Aspect").set(window.getWidth() / (float) Math.max(1, window.getHeight()));
        shader.safeGetUniform("Age").set(t);
        shader.safeGetUniform("Aperture").set(aperture);
        var previous = RenderSystem.getShader();
        RenderSystem.setShader(() -> shader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        try {
            var quad = Tesselator.getInstance().getBuilder();
            quad.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            quad.vertex(-1, -1, 0).endVertex();
            quad.vertex(1, -1, 0).endVertex();
            quad.vertex(1, 1, 0).endVertex();
            quad.vertex(-1, 1, 0).endVertex();
            BufferUploader.drawWithShader(quad.end());
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
            RenderSystem.setShader(() -> previous);
        }
    }

    private static float clamp(float value) {
        return Math.max(0, Math.min(1, value));
    }
}
