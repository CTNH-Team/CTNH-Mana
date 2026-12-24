package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class AlfheimSky extends DimensionSpecialEffects {

    private static ShaderInstance shader;

    public AlfheimSky() {
        super(Float.NaN, true, SkyType.NORMAL, false, false);
    }

    public static void setShader(ShaderInstance instance) {
        shader = instance;
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        if (DreamTreeModel.inSeason()) return new Vec3(0.235, 0.091, 0.355);
        return color;
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    private static float phase(ClientLevel level, float partialTick) {
        return (Math.floorMod(level.getGameTime(), 2400) + partialTick) / 2400F;
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float flicker,
                                     float skyLight, int block, int sky, Vector3f colors) {
        // 只让天光占主导的地方染上虹色。树荫过渡更弱，地下和人工光源保持原色。
        if (sky <= block) return;
        if (DreamTreeModel.inSeason()) {
            float tint = (sky - block) / 15F;
            colors.mul(1 - 0.32F * tint, 1 - 0.56F * tint, 1 - 0.15F * tint);
            return;
        }
        float strength = 0.105F * (sky - block) / 15F * sky / 15F;
        float angle = -3F * Mth.TWO_PI * phase(level, partialTicks);
        float shift = Mth.TWO_PI / 3F;
        colors.mul(1F - strength * (1F - Mth.cos(angle)),
                1F - strength * (1F - Mth.cos(angle - shift)),
                1F - strength * (1F - Mth.cos(angle + shift)));
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, PoseStack poses, Camera camera,
                             Matrix4f projection, boolean foggy, Runnable setupFog) {
        if (shader == null) return false;
        setupFog.run();
        if (foggy || camera.getFluidInCamera() != FogType.NONE) return true;

        // 视角摇晃的平移也会写入投影矩阵，顶点着色器通过两点之差消去它，保留与地形一致的旋转和视场角。
        var view = new Matrix4f(poses.last().pose()).setTranslation(0, 0, 0);
        shader.safeGetUniform("InverseSky").set(new Matrix4f(projection).mul(view).invert());
        // 永昼只锁定太阳角度，喷流和虹光使用独立的两分钟循环。
        shader.safeGetUniform("Phase").set(phase(level, partialTick));
        shader.safeGetUniform("Ruin").set(DreamTreeModel.inSeason() ? 1F : 0F);
        shader.safeGetUniform("Look").set(camera.getLookVector());
        RenderSystem.setShader(() -> shader);
        RenderSystem.depthMask(false);
        try {
            var buffer = Tesselator.getInstance().getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
            buffer.vertex(-1, -1, 0).endVertex();
            buffer.vertex(1, -1, 0).endVertex();
            buffer.vertex(1, 1, 0).endVertex();
            buffer.vertex(-1, 1, 0).endVertex();
            BufferUploader.drawWithShader(buffer.end());
        } finally {
            RenderSystem.depthMask(true);
        }
        return true;
    }
}
