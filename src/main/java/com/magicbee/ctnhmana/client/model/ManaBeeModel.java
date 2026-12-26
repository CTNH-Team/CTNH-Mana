package com.magicbee.ctnhmana.client.model;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;

import com.google.gson.JsonParser;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.entity.ManaBee;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/** 每次资源重载时从原始模型烘焙两套实体网格，保留逐面 UV、翼片转轴和毁灭季视界。 */
public final class ManaBeeModel extends EntityModel<ManaBee> {

    private record Mesh(List<BakedQuad> body, List<BakedQuad> left, List<BakedQuad> right, List<BakedQuad> glow) {

        static Mesh load(ResourceManager resources, String name) {
            var id = CTNHMana.id("models/block/" + name + ".json");
            var mesh = new Mesh(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
            var bakery = new FaceBakery();
            var atlas = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
            try (var reader = resources.openAsReader(id)) {
                var json = JsonParser.parseReader(reader).getAsJsonObject();
                var raw = json.getAsJsonArray("elements");
                var textures = json.getAsJsonObject("textures");
                var parts = BlockModel.fromString(json.toString()).getElements();
                for (int i = 0; i < parts.size(); i++) {
                    var part = parts.get(i);
                    String label = raw.get(i).getAsJsonObject().get("name").getAsString();
                    boolean wing = label.contains("Dawnwing") || label.contains("Petalwing");
                    for (var entry : part.faces.entrySet()) {
                        var face = entry.getValue();
                        String texture = textures.get(face.texture.substring(1)).getAsString();
                        var sprite = atlas.apply(CTNHMana.id(texture.substring(texture.indexOf(':') + 1)));
                        var target = wing ? (label.startsWith("L ") ? mesh.left : mesh.right) :
                                face.texture.equals("#horizon") ? mesh.glow : mesh.body;
                        target.add(bakery.bakeQuad(part.from, part.to, face, sprite, entry.getKey(),
                                BlockModelRotation.X0_Y0, part.rotation, false, id));
                    }
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return mesh;
        }
    }

    private final Mesh calm;
    private final Mesh ruined;
    private Mesh current;
    private float flap;
    private float bob;
    private float pitch;

    public ManaBeeModel(ResourceManager resources) {
        calm = Mesh.load(resources, "mana_bee");
        ruined = Mesh.load(resources, "ruin_mana_bee");
    }

    @Override
    public void setupAnim(ManaBee bee, float walk, float speed, float age, float yaw, float headPitch) {
        current = bee.ruined() ? ruined : calm;
        boolean landed = bee.onGround() && bee.getDeltaMovement().lengthSqr() < 0.001;
        flap = landed ? -25 : Mth.sin(age * 2.1F) * 28 - 14;
        bob = landed ? 0 : Mth.sin(age * 0.24F) * 0.038F;
        pitch = headPitch * 0.45F + bee.getRollAmount(age - bee.tickCount) * 65;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay,
                               float red, float green, float blue, float alpha) {
        pose.pushPose();
        // LivingEntityRenderer 使用倒置的实体坐标，模型原点则位于方块左下角。
        float scale = young ? 0.62F : 1.2F;
        pose.translate(0, 1.50F - scale * 0.37F - bob, 0);
        pose.scale(-scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(pitch));
        pose.translate(-0.5, -0.42, -0.5);
        draw(current.body, pose, buffer, light, overlay);
        draw(current.glow, pose, buffer, LightTexture.FULL_BRIGHT, overlay);
        wing(current.left, 9, flap, pose, buffer, light, overlay);
        wing(current.right, 7, -flap, pose, buffer, light, overlay);
        pose.popPose();
    }

    private static void wing(List<BakedQuad> quads, int x, float angle, PoseStack pose,
                             VertexConsumer buffer, int light, int overlay) {
        pose.pushPose();
        pose.translate(x / 16.0, 10.75 / 16, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        pose.translate(-x / 16.0, -10.75 / 16, 0);
        draw(quads, pose, buffer, light, overlay);
        pose.popPose();
    }

    private static void draw(List<BakedQuad> quads, PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        for (var quad : quads) buffer.putBulkData(pose.last(), quad, 1, 1, 1, light, overlay);
    }
}
