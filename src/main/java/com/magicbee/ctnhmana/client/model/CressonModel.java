package com.magicbee.ctnhmana.client.model;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import com.google.gson.Gson;
import com.magicbee.ctnhmana.CTNHMana;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import java.io.IOException;
import java.io.UncheckedIOException;

/** 从 cresson.bbmodel 导出的骨骼与等间隔关键帧。导弹飞行轨迹由服务端控制。 */
public final class CressonModel {

    public static final ResourceLocation TEXTURE = CTNHMana.id("textures/entity/cresson.png");
    private static final int[][] FACES = {
            { 2, 3, 1, 0, 0, 0, -1 }, { 7, 6, 4, 5, 0, 0, 1 },
            { 6, 2, 0, 4, -1, 0, 0 }, { 3, 7, 5, 1, 1, 0, 0 },
            { 6, 7, 3, 2, 0, 1, 0 }, { 0, 1, 5, 4, 0, -1, 0 }
    };
    private final Bone[] roots;

    public CressonModel() {
        try (var reader = Minecraft.getInstance().getResourceManager()
                .openAsReader(CTNHMana.id("geometry/cresson.json"))) {
            roots = new Gson().fromJson(reader, Bone[].class);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private static class Track {

        float[][] position;
        float[][] rotation;
        float[][] scale;
    }

    private static class Bone {

        String name;
        float[] origin;
        float[] rotation;
        float[][] boxes;
        Bone[] children;
        Track idle;
        Track attack;

        void draw(PoseStack pose, VertexConsumer out, int overlay, float cycle, float shot) {
            if (name.equals("eye_flash") && (shot <= 7 || shot >= 11)) return;
            pose.pushPose();
            boolean firing = shot >= 0 && shot <= 14;
            float t = shot / 40F;
            float[] o = origin;
            float x = sample(idle.position, cycle, 0, 0);
            float y = sample(idle.position, cycle, 1, 0);
            float z = sample(idle.position, cycle, 2, 0);
            if (firing) {
                x += sample(attack.position, t, 0, 0);
                y += sample(attack.position, t, 1, 0);
                z += sample(attack.position, t, 2, 0);
            }
            pose.translate(o[0] + x, o[1] + y, o[2] + z);
            for (int i = 2; i >= 0; i--) {
                float angle = rotation[i] + sample(idle.rotation, cycle, i, 0);
                if (firing) angle += sample(attack.rotation, t, i, 0);
                if (angle != 0) pose.mulPose((i == 2 ? Axis.ZP : i == 1 ? Axis.YP : Axis.XP).rotationDegrees(angle));
            }
            if (idle.scale != null || firing && attack.scale != null) {
                pose.scale(size(0, cycle, t, firing), size(1, cycle, t, firing), size(2, cycle, t, firing));
            }
            pose.translate(-o[0], -o[1], -o[2]);
            for (var box : boxes) cube(pose, out, overlay, box);
            for (var child : children) child.draw(pose, out, overlay, cycle, shot);
            pose.popPose();
        }

        private float size(int axis, float cycle, float t, boolean firing) {
            return sample(idle.scale, cycle, axis, 1) * (firing ? sample(attack.scale, t, axis, 1) : 1);
        }
    }

    private static float sample(float[][] values, float t, int axis, float fallback) {
        if (values == null) return fallback;
        float index = t * (values.length - 1);
        int first = Math.min((int) index, values.length - 2);
        return Mth.lerp(index - first, values[first][axis], values[first + 1][axis]);
    }

    // 所有面共用同一块像素纹理。每个盒子依次存储两角、绕 Z 轴的角度和 UV 矩形。
    private static void cube(PoseStack pose, VertexConsumer out, int overlay, float[] b) {
        if (b[6] != 0) {
            pose.pushPose();
            float x = (b[0] + b[3]) / 2;
            float y = (b[1] + b[4]) / 2;
            pose.translate(x, y, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(b[6]));
            pose.translate(-x, -y, 0);
        }
        var matrix = pose.last();
        for (int[] face : FACES) {
            for (int corner = 0; corner < 4; corner++) {
                int v = face[corner];
                out.vertex(matrix.pose(), b[(v & 1) == 0 ? 0 : 3], b[(v & 2) == 0 ? 1 : 4], b[(v & 4) == 0 ? 2 : 5])
                        .color(255, 255, 255, 255)
                        .uv(b[corner == 0 || corner == 3 ? 7 : 9] / 256F, b[corner < 2 ? 8 : 10] / 128F)
                        .overlayCoords(overlay).uv2(LightTexture.FULL_BRIGHT)
                        .normal(matrix.normal(), face[4], face[5], face[6]).endVertex();
            }
        }
        if (b[6] != 0) pose.popPose();
    }

    public void render(PoseStack pose, VertexConsumer out, int overlay, float age, float shot, boolean missile) {
        pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
        pose.translate(0, -48, 0);
        roots[missile ? 1 : 0].draw(pose, out, overlay, age % 100 / 100, missile ? -1 : shot);
    }
}
