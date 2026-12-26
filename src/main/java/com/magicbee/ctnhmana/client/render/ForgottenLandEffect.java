package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.world.Alfheim;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/** 仅处理遗忘之地的世界画面。与天空和地表共用客户端入季时刻，避免转场前提前变紫。 */
@Mod.EventBusSubscriber(modid = CTNHMana.MODID, value = Dist.CLIENT)
public final class ForgottenLandEffect {

    private static final DustParticleOptions ASH = new DustParticleOptions(new Vector3f(0.95F, 0.95F, 0.96F), 0.8F);
    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.82F, 0.36F, 1), 0.8F);
    private static ShaderInstance shader;
    private static TextureTarget copy;
    private static ClientLevel activeLevel;
    private static float previous;
    private static float strength;

    public static void setShader(ShaderInstance instance) {
        shader = instance;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (activeLevel != level) {
            activeLevel = level;
            previous = strength = 0;
        }
        if (level == null || !level.dimension().equals(Alfheim.LEVEL) || mc.isPaused()) return;
        var camera = mc.gameRenderer.getMainCamera();
        boolean inside = level.getBiome(camera.getBlockPosition()).is(Alfheim.FORGOTTEN_LAND);
        previous = strength;
        strength = Mth.clamp(strength + (inside ? 0.05F : -0.05F), 0, 1);
        if (!inside) return;
        var eye = camera.getPosition();
        var random = level.random;
        var dust = DreamTreeModel.inSeason() ? VIOLET : ASH;
        for (int i = 0; i < 6; i++) {
            double x = eye.x + random.nextDouble() * 20 - 10;
            double y = eye.y + random.nextDouble() * 9 - 3;
            double z = eye.z + random.nextDouble() * 20 - 10;
            level.addParticle(dust, x, y, z, 0.035, -0.025, 0.01);
        }
    }

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        var mc = Minecraft.getInstance();
        if (shader == null || mc.level == null || mc.level != activeLevel || (previous == 0 && strength == 0)) {
            if (copy != null) {
                copy.destroyBuffers();
                copy = null;
                mc.getMainRenderTarget().bindWrite(true);
            }
            return;
        }
        // 独立颜色缓冲，避免同时读写主画面，不覆盖其他模组的后处理链和 HUD。
        var target = mc.getMainRenderTarget();
        int oldUnit = GlStateManager._getActiveTexture();
        RenderSystem.activeTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0);
        if (copy == null) copy = new TextureTarget(target.width, target.height, false, Minecraft.ON_OSX);
        else if (copy.width != target.width || copy.height != target.height) {
            copy.resize(target.width, target.height, Minecraft.ON_OSX);
        }
        target.bindWrite(true);
        var oldShader = RenderSystem.getShader();
        int oldTexture = RenderSystem.getShaderTexture(0);
        GlStateManager._bindTexture(copy.getColorTextureId());
        GlStateManager._glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, target.width, target.height);
        RenderSystem.setShaderTexture(0, copy.getColorTextureId());
        RenderSystem.setShader(() -> shader);
        shader.safeGetUniform("Strength").set(Mth.lerp(event.getPartialTick(), previous, strength));
        shader.safeGetUniform("Ruin").set(DreamTreeModel.inSeason() ? 1F : 0F);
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
            FieldBlackstoneEffect.restore(event);
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.setShaderTexture(0, oldTexture);
            RenderSystem.activeTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0);
            GlStateManager._bindTexture(oldTexture);
            RenderSystem.activeTexture(oldUnit);
            RenderSystem.setShader(() -> oldShader);
        }
    }
}
