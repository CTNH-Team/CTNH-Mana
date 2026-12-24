package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.renderer.entity.CodRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Cod;

import com.magicbee.ctnhmana.CTNHMana;

public final class RainbowFishRenderer extends CodRenderer {

    private static final ResourceLocation TEXTURE = CTNHMana.id("textures/entity/rainbow_fish.png");

    public RainbowFishRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Cod fish) {
        return TEXTURE;
    }
}
