package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.entity.NullBody;
import com.magicbee.ctnhmana.event.NullDisguise;
import com.mojang.blaze3d.vertex.PoseStack;

import java.util.stream.IntStream;

@Mod.EventBusSubscriber(modid = CTNHMana.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class NullStaticLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {

    private static final ResourceLocation[] FRAMES = IntStream.range(0, 12)
            .mapToObj(i -> CTNHMana.id("textures/entity/null_body/static_" + i + ".png"))
            .toArray(ResourceLocation[]::new);

    public NullStaticLayer(LivingEntityRenderer<T, M> parent) {
        super(parent);
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers event) {
        for (var type : NullDisguise.HOSTS) {
            if (event.getEntityRenderer(type) instanceof LivingEntityRenderer<?, ?> renderer) attach(renderer);
        }
    }

    private static <T extends LivingEntity, M extends EntityModel<T>> void attach(LivingEntityRenderer<T, M> renderer) {
        renderer.addLayer(new NullStaticLayer<>(renderer));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float stride, float speed,
                       float partialTick, float age, float yaw, float pitch) {
        if (!(entity instanceof NullBody) && !NullDisguise.masked(entity)) return;
        int frame = Math.floorMod(entity.tickCount / 2 + entity.getId(), FRAMES.length);
        float alpha = entity instanceof NullBody body && body.castEnd() > 0 ? 1 : 0.78F;
        // 重用宿主已经完成姿态计算的模型，保留翅膀、潜影壳和肢体动作。
        getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(FRAMES[frame])),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1, 0.89F, 1, alpha);
    }
}
