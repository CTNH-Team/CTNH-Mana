package com.magicbee.ctnhmana.client.render;

import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.common.data.GTMaterialItems;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.client.resources.model.SimpleBakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraftforge.client.RenderTypeGroup;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.model.QuadTransformers;
import net.minecraftforge.client.model.data.ModelData;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.registry.CMMaterials;

/** 将星晕平面与 GT 生成的锭模型一起烘焙，两张贴图由图集同步播放。 */
public final class UltraManaMistModel {

    public static final ResourceLocation HALO = CTNHMana.id("item/ultra_mana_halo");

    private UltraManaMistModel() {}

    public static void wrap(ModelEvent.ModifyBakingResult event) {
        var ingot = GTMaterialItems.MATERIAL_ITEMS.get(TagPrefix.ingot, CMMaterials.Ultra_Mana);
        if (ingot == null) return;

        var location = new ModelResourceLocation(ingot.getId(), "inventory");
        BakedModel base = event.getModels().get(location);
        BakedModel halo = event.getModels().get(HALO);
        if (base == null || halo == null) {
            CTNHMana.LOGGER.warn("未找到 {} 的锭身或星晕模型", location);
            return;
        }

        var builder = new SimpleBakedModel.Builder(base.useAmbientOcclusion(), base.usesBlockLight(), base.isGui3d(),
                base.getTransforms(), base.getOverrides()).particle(base.getParticleIcon(ModelData.EMPTY));
        addLayer(builder, base);
        addLayer(builder, halo);
        event.getModels().put(location, builder.build(RenderTypeGroup.EMPTY));
    }

    private static void addLayer(SimpleBakedModel.Builder builder, BakedModel layer) {
        for (var quad : layer.getQuads(null, null, RandomSource.create(42L), ModelData.EMPTY, null)) {
            // 两层均已着色，取消 GT 材质染色。复制顶点以免修改共享的烘焙模型。
            var untinted = new BakedQuad(quad.getVertices().clone(), -1, quad.getDirection(), quad.getSprite(), false);
            QuadTransformers.settingMaxEmissivity().processInPlace(untinted);
            builder.addUnculledFace(untinted);
        }
    }
}
