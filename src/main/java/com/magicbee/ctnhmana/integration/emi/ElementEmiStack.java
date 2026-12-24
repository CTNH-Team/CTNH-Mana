package com.magicbee.ctnhmana.integration.emi;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.flowerbox.FlowerElements;
import com.magicbee.ctnhmana.common.item.rune.RuneElementType;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.serializer.EmiStackSerializer;

import java.util.List;

/** 抽象元素资源，不注册占位物品。后续仪式可用同一个枚举键作为 EMI 输入。 */
public final class ElementEmiStack extends EmiStack {

    private final RuneElementType type;
    private final ResourceLocation icon;

    public ElementEmiStack(RuneElementType type) {
        this.type = type;
        amount = 1;
        icon = CTNHMana.id("textures/gui/element/" + type.getSerializedName() + ".png");
    }

    @Override
    public ElementEmiStack copy() {
        var result = new ElementEmiStack(type);
        result.amount = amount;
        result.chance = chance;
        result.comparison = comparison;
        result.setRemainder(getRemainder().copy());
        return result;
    }

    @Override
    public boolean isEmpty() {
        return amount <= 0;
    }

    @Override
    public CompoundTag getNbt() {
        return null;
    }

    @Override
    public Object getKey() {
        return type;
    }

    @Override
    public ResourceLocation getId() {
        return CTNHMana.id("element/" + type.getSerializedName());
    }

    @Override
    public Component getName() {
        return FlowerElements.name(type);
    }

    @Override
    public List<Component> getTooltipText() {
        return List.of(getName());
    }

    @Override
    public List<ClientTooltipComponent> getTooltip() {
        var tooltip = super.getTooltip();
        tooltip.add(0, ClientTooltipComponent.create(getName().getVisualOrderText()));
        return tooltip;
    }

    @Override
    public void render(GuiGraphics gui, int x, int y, float partial, int flags) {
        if ((flags & RENDER_ICON) != 0) gui.blit(icon, x, y, 0, 0, 16, 16, 16, 16);
    }

    /** 使元素可以收藏，重进游戏后仍能还原 EMI 条目。 */
    public static final class Serializer implements EmiStackSerializer<ElementEmiStack> {

        @Override
        public String getType() {
            return "ctnhmana_element";
        }

        @Override
        public EmiStack create(ResourceLocation id, CompoundTag nbt, long amount) {
            for (var type : RuneElementType.values()) {
                var element = new ElementEmiStack(type);
                if (element.getId().equals(id)) return element.setAmount(amount);
            }
            return EmiStack.EMPTY;
        }
    }
}
