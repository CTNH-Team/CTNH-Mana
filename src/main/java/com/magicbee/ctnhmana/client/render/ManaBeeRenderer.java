package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

import com.magicbee.ctnhmana.client.model.ManaBeeModel;
import com.magicbee.ctnhmana.common.entity.ManaBee;

public final class ManaBeeRenderer extends MobRenderer<ManaBee, ManaBeeModel> {

    public ManaBeeRenderer(EntityRendererProvider.Context context) {
        super(context, new ManaBeeModel(context.getResourceManager()), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(ManaBee bee) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
