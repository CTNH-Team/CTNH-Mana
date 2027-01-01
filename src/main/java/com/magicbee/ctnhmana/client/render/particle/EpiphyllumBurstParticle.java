package com.magicbee.ctnhmana.client.render.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;

public final class EpiphyllumBurstParticle extends TextureSheetParticle {

    public EpiphyllumBurstParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        lifetime = 32;
        quadSize = 1.5F;
        hasPhysics = false;
        pickSprite(sprites);
    }

    // 精灵图是 32 帧纵向条带。每朵花独立播放一次，不跟随图集的全局动画时间。
    @Override
    protected float getV0() {
        return Mth.lerp((float) age / lifetime, sprite.getV0(), sprite.getV1());
    }

    @Override
    protected float getV1() {
        return Mth.lerp((float) (age + 1) / lifetime, sprite.getV0(), sprite.getV1());
    }

    @Override
    protected int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
