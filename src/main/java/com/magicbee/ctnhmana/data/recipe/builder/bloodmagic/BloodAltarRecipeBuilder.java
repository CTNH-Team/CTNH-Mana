package com.magicbee.ctnhmana.data.recipe.builder.bloodmagic;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.data.recipe.builder.GTRecipeBuilder;

import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

import com.google.gson.JsonObject;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.api.recipe.condition.BloodAltarCondition;
import com.magicbee.ctnhmana.registry.CMRecipeTypes;
import org.jetbrains.annotations.Nullable;
import wayoftime.bloodmagic.common.registries.BloodMagicRecipeSerializers;
import wayoftime.bloodmagic.recipe.helper.SerializerHelper;
import wayoftime.bloodmagic.util.Constants;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nonnull;

public class BloodAltarRecipeBuilder {

    private final List<Ingredient> inputs = new ArrayList<>();
    private ItemStack output;
    private int minimumTier = 1; // 默认最低祭坛等级1
    private int syphon = 0;      // 默认虹吸量0
    private int consumeRate = 0; // 默认消耗速率0
    private int drainRate = 0;   // 默认流失速率0
    private final ResourceLocation id;
    private int meta = -1;

    public BloodAltarRecipeBuilder(String name) {
        this(CTNHMana.id(name));
    }

    public BloodAltarRecipeBuilder(ResourceLocation id) {
        this.id = id;
    }

    public static BloodAltarRecipeBuilder builder(String name) {
        return new BloodAltarRecipeBuilder(name);
    }

    public static BloodAltarRecipeBuilder builder(ResourceLocation id) {
        return new BloodAltarRecipeBuilder(id);
    }

    // ========== 链式配置方法（核心参数） ==========
    public BloodAltarRecipeBuilder input(ItemStack itemStack) {
        inputs.add(Ingredient.of(itemStack));
        return this;
    }

    public BloodAltarRecipeBuilder input(TagKey<Item> tagKey) {
        inputs.add(Ingredient.of(tagKey));
        return this;
    }

    public BloodAltarRecipeBuilder input(Ingredient ingredient) {
        inputs.add(ingredient);
        return this;
    }

    public BloodAltarRecipeBuilder input(Ingredient... ingredients) {
        Arrays.stream(ingredients).forEach(this.inputs::add);
        return this;
    }

    public BloodAltarRecipeBuilder output(ItemStack itemStack) {
        this.output = itemStack;
        return this;
    }

    public BloodAltarRecipeBuilder circuitMeta(int meta) {
        this.meta = meta;
        return this;
    }

    // ========== 链式配置方法（非核心参数，可选） ==========
    public BloodAltarRecipeBuilder minimumTier(int minimumTier) {
        this.minimumTier = minimumTier;
        return this;
    }

    public BloodAltarRecipeBuilder syphon(int syphon) {
        this.syphon = syphon;
        return this;
    }

    public BloodAltarRecipeBuilder consumeRate(int consumeRate) {
        this.consumeRate = consumeRate;
        return this;
    }

    public BloodAltarRecipeBuilder drainRate(int drainRate) {
        this.drainRate = drainRate;
        return this;
    }

    // ========== JSON序列化（对齐Petal的toJson方法） ==========
    public void toJson(JsonObject json) {
        // 校验核心参数（避免空指针）
        if (output == null || inputs.isEmpty()) {
            throw new IllegalStateException("on no mammy");
        }

        // 序列化输出物品
        json.add(Constants.JSON.OUTPUT, SerializerHelper.serializeItemStack(this.output));

        JsonObject inputJson = (JsonObject) inputs.get(0).toJson(); // 保持原单输入逻辑，若需多输入可改为JsonArray
        json.add(Constants.JSON.INPUT, inputJson);

        // 序列化非核心参数（使用默认值或用户配置值）
        json.addProperty(Constants.JSON.ALTAR_TIER, this.minimumTier - 1);
        json.addProperty(Constants.JSON.ALTAR_SYPHON, this.syphon);
        json.addProperty(Constants.JSON.ALTAR_CONSUMPTION_RATE, this.consumeRate);
        json.addProperty(Constants.JSON.ALTAR_DRAIN_RATE, this.drainRate);
    }

    // ========== 构建FinishedRecipe（对齐Petal的build方法） ==========
    public FinishedRecipe build() {
        return new FinishedRecipe() {

            @Override
            public void serializeRecipeData(@Nonnull JsonObject pJson) {
                toJson(pJson); // 复用序列化逻辑
            }

            @Override
            public ResourceLocation getId() {
                return BloodAltarRecipeBuilder.this.id; // 返回构造器生成的ID
            }

            @Override
            public RecipeSerializer<?> getType() {
                return BloodMagicRecipeSerializers.ALTAR.getRecipeSerializer();
            }

            @Nullable
            @Override
            public JsonObject serializeAdvancement() {
                return null; // 暂不处理进度，对齐Petal的逻辑
            }

            @Nullable
            @Override
            public ResourceLocation getAdvancementId() {
                return null; // 暂不处理进度，对齐Petal的逻辑
            }
        };
    }

    public static GTRecipeBuilder industrialRecipe(String id, BloodAltarCondition condition) {
        // Tier 2 is the original 1 A baseline. Tier 1 also needs at least one whole amp.
        long amperage = 1L << Math.max(0, condition.altar_tier - 2);
        return CMRecipeTypes.BLOOD_ALTAR_RECIPES.recipeBuilder(id)
                .addCondition(condition)
                .EUt(GTValues.V[GTValues.MV], amperage);
    }

    private GTRecipeBuilder mapToGTBuilder() {
        if (this.output == null || this.inputs.isEmpty()) {
            throw new IllegalStateException("参数缺失是凉爽的夏夜");
        }

        GTRecipeBuilder gtBuilder = industrialRecipe("industrial_altar_" + id.getPath(),
                new BloodAltarCondition(minimumTier, drainRate, syphon));

        for (Ingredient ingredient : this.inputs) {
            gtBuilder.inputItems(ingredient);
        }
        gtBuilder.outputItems(this.output);

        int gtDuration = Math.max(syphon / consumeRate, 20);
        gtBuilder.duration(gtDuration);
        if (meta >= 0)
            gtBuilder.circuitMeta(meta);
        return gtBuilder;
    }

    public void save(Consumer<FinishedRecipe> consumer) {
        consumer.accept(this.build());
        GTRecipeBuilder gtBuilder = this.mapToGTBuilder();
        gtBuilder.save(consumer);
    }
}
