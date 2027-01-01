package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import com.magicbee.ctnhmana.common.multiblock.WishPool;
import com.magicbee.ctnhmana.common.multiblock.WishingWill;
import com.mojang.blaze3d.vertex.VertexConsumer;

/** 每 tick 每条轨道产生一个星核。上一刻的星核继续留在空中，逐渐收细为彩色尾迹。 */
public final class WishMeteors extends TextureSheetParticle {

    private static final int[] COLORS = { 0x15F6FF, 0xFFAA13, 0xC347FF, 0x337CFF, 0xFFFFFF };
    @SuppressWarnings("removal")
    private static final ResourceLocation GLOW = new ResourceLocation("minecraft", "flash");
    @SuppressWarnings("removal")
    private static final ResourceLocation STAR = new ResourceLocation("minecraft", "spark_0");
    private static final int IMPACT = WishPool.DURATION - 12;

    private final TextureAtlasSprite glow;
    private final TextureAtlasSprite star;
    private final float size;
    private final int color;
    private final boolean spark;

    private WishMeteors(ClientLevel level, TextureAtlas atlas, Vec3 pos, int color, float size, boolean spark) {
        super(level, pos.x, pos.y, pos.z);
        this.glow = atlas.getSprite(GLOW);
        this.star = atlas.getSprite(STAR);
        this.size = size;
        this.color = color;
        this.spark = spark;
        this.hasPhysics = false;
        this.friction = 1;
        this.lifetime = spark ? 12 : 24;
        setSize(size, size);
        setSprite(glow);
    }

    private static double height(long tick) {
        // 前段迅速进入视野，在亭顶附近减速，最后落到水面。
        double remaining = Math.max(0, 1 - tick / (double) IMPACT);
        return 28 * remaining * (0.45 + 0.55 * remaining);
    }

    public static void emit(WishingWill machine, int stars, long start) {
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || level != machine.getLevel()) return;
        long tick = level.getGameTime() - start;
        if (tick < 0 || tick > IMPACT) return;
        Vec3 center = Vec3.atBottomCenterOf(machine.getPoolPos()).add(0, 1.25, 0);
        if (center.distanceToSqr(mc.gameRenderer.getMainCamera().getPosition()) > 128 * 128) return;
        if (!(mc.getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES) instanceof TextureAtlas atlas)) return;

        int count = WishPool.starGroup(stars, 1) < 0 ? 1 : 10;
        var across = machine.getFrontFacing().getCounterClockWise();
        double y = height(tick);
        boolean impact = tick == IMPACT;
        for (int i = 0; i < count; i++) {
            int group = WishPool.starGroup(stars, i);
            // 棱彩星每刻改变星核颜色，已经生成的粒子沿途保留原色，形成彩虹尾迹。
            int color = group == WishPool.PRISMATIC ? Mth.hsvToRgb((tick % 24) / 24f, 0.85f, 1f) : COLORS[group];
            // 横坐标在整轮中固定。单抽对准池心，十连以池心为中点排成一条直线。
            double offset = (i - (count - 1) * 0.5) * 0.90;
            var pos = center.add(across.getStepX() * offset, y, across.getStepZ() * offset);
            float radius = (count == 1 ? 1.15f : 0.53f) * (impact ? 1.5f : 1);
            var head = new WishMeteors(level, atlas, pos, color, radius, false);
            head.setPos(pos.x, pos.y + height(tick + 1) - y, pos.z);
            head.yd = 0.12;
            mc.particleEngine.add(head);

            // 星屑向外散开，只有星屑偏离垂直轨道。触水时额外绽开一圈。
            int sparks = impact ? 12 : (tick + i) % 2 == 0 ? 1 : 0;
            for (int j = 0; j < sparks; j++) {
                double angle = impact ? j * Math.PI / 6 : level.random.nextDouble() * Math.PI * 2;
                double speed = impact ? 0.13 : 0.045;
                var mote = new WishMeteors(level, atlas, pos, color, impact ? 0.30f : 0.18f, true);
                mote.xd = Math.cos(angle) * speed;
                mote.zd = Math.sin(angle) * speed;
                mote.yd = 0.13 + level.random.nextDouble() * 0.13;
                mc.particleEngine.add(mote);
            }
        }
    }

    @Override
    public void render(VertexConsumer out, Camera camera, float partialTick) {
        float fade = Math.max(0, 1 - (age + partialTick) / lifetime);
        float radius = size * fade;
        setColor((color >> 16) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f);
        if (spark) {
            layer(out, camera, partialTick, star, radius, fade);
            return;
        }
        layer(out, camera, partialTick, glow, radius * 1.7f, fade * 0.65f);
        layer(out, camera, partialTick, glow, radius * 0.8f, fade);
        if (age == 0) {
            layer(out, camera, partialTick, star, radius, 1);
            setColor(1, 1, 1);
            layer(out, camera, partialTick, star, radius * 0.54f, 1);
        }
    }

    private void layer(VertexConsumer out, Camera camera, float partialTick, TextureAtlasSprite texture,
                       float radius, float opacity) {
        setSprite(texture);
        quadSize = radius;
        setAlpha(opacity);
        super.render(out, camera, partialTick);
    }

    @Override
    public int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
