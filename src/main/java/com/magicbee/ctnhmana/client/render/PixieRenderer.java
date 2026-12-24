package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.renderer.entity.AllayRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.allay.Allay;

import com.magicbee.ctnhmana.CTNHMana;

public class PixieRenderer extends AllayRenderer {

    private static final ResourceLocation TEXTURE = CTNHMana.id("textures/entity/pixie.png");

    public PixieRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Allay entity) {
        return TEXTURE;
    }
}
