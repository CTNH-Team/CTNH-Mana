package com.magicbee.ctnhmana.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import com.magicbee.ctnhmana.CTNHMana;

public final class RuinWater {

    private static final ResourceLocation STILL = CTNHMana.id("ruin/water_still");
    private static final ResourceLocation FLOW = CTNHMana.id("ruin/water_flow");
    private static final ResourceLocation OVERLAY = CTNHMana.id("ruin/water_overlay");

    private RuinWater() {}

    // Forge 与 Embeddium 每次都会重新填充三张水纹。只换世界中的水，不影响储罐和其他流体。
    public static void apply(FluidState state, TextureAtlasSprite[] sprites) {
        if (!DreamTreeModel.inSeason() || !Fluids.WATER.isSame(state.getType())) return;
        var atlas = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
        sprites[0] = atlas.apply(STILL);
        sprites[1] = atlas.apply(FLOW);
        sprites[2] = atlas.apply(OVERLAY);
    }
}
