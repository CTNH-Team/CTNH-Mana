package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.client.model.NullBodyModel;
import com.magicbee.ctnhmana.common.entity.NullBody;
import com.magicbee.ctnhmana.registry.CMModelLayers;

public class NullBodyRenderer extends MobRenderer<NullBody, NullBodyModel> {

    private static final ResourceLocation BODY = CTNHMana.id("textures/entity/null_body/body.png");

    public NullBodyRenderer(EntityRendererProvider.Context context) {
        super(context, new NullBodyModel(context.bakeLayer(CMModelLayers.NULL_BODY.LAYER_LOCATION)), 0.35F);
        addLayer(new NullStaticLayer<>(this));
    }

    @Override
    public ResourceLocation getTextureLocation(NullBody entity) {
        return BODY;
    }
}
