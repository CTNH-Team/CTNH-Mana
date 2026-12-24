package com.magicbee.ctnhmana.event;

import com.gregtechceu.gtceu.api.blockentity.MetaMachineBlockEntity;

import com.lowdragmc.lowdraglib.networking.LDLNetworking;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.flowerbox.FlowerElements;
import com.magicbee.ctnhmana.client.gui.radial.CaduceusRadialMenu;
import com.magicbee.ctnhmana.client.gui.radial.RadialMenuScreen;
import com.magicbee.ctnhmana.common.capability.DamageClampCapability;
import com.magicbee.ctnhmana.common.item.caduceus.CaduceusItem;
import com.magicbee.ctnhmana.common.item.rune.IRuneItem;
import com.magicbee.ctnhmana.common.item.rune.RuneElementType;
import com.magicbee.ctnhmana.common.multiblock.HellForgeMachine;
import com.magicbee.ctnhmana.networking.packets.IndexFortunaPacket;
import com.magicbee.ctnhmana.registry.CMTags;
import com.magicbee.ctnhmana.registry.multiblock.Botania;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;
import vazkii.botania.common.item.equipment.bauble.ThirdEyeItem;
import vazkii.botania.common.lib.BotaniaTags;
import wayoftime.bloodmagic.common.fluid.BloodMagicFluids;

import java.util.List;

import static com.magicbee.ctnhmana.data.lang.ChineseLangHandler.*;
import static com.magicbee.ctnhmana.event.CMKeyBindings.FORTUNA;
import static com.magicbee.ctnhmana.event.CMKeyBindings.OPEN_CADUCEUS;

@Mod.EventBusSubscriber(modid = CTNHMana.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ForgeEventHandler {

    /** 给玩家挂载"护甲前原始伤害"能力，供中央减伤钳制器使用。 */
    @SubscribeEvent
    public static void attachDamageClamp(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(CTNHMana.id("damage_clamp"), new DamageClampCapability());
        }
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();

        // 仅移除 GT 自动追加的多方块尺寸，保留思索入口以及高级物品信息。
        if (stack.is(Botania.ELEMENT_RITUAL_ALTAR.getItem())) {
            event.getToolTip().removeIf(line -> line.getContents() instanceof TranslatableContents text &&
                    text.getKey().equals("gtceu.multiblock.dimension"));
            return;
        }

        if (stack.getItem() instanceof ThirdEyeItem) {
            var tooltips = event.getToolTip();
            tooltips = itemTooltipsAdd(satori_thirdeye_tooltip, tooltips);
        }
        var flowerElements = FlowerElements.of(stack);
        if (!flowerElements.isEmpty()) {
            event.getToolTip().add(FlowerElements.choices(flowerElements));
        }
        IRuneItem localRune = stack.getItem() instanceof IRuneItem rune && rune.tier == 4 ? rune : null;
        if (localRune != null || stack.is(BotaniaTags.Items.RUNES) || stack.is(CMTags.MANA_FUEL_STACK)) {
            var tooltips = event.getToolTip();

            int tier = 0;
            if (localRune != null) {
                tier = localRune.tier;
            } else if (stack.is(CMTags.TIER1_RUNES)) {
                tier = 1;
            } else if (stack.is(CMTags.TIER2_RUNES)) {
                tier = 2;
            } else if (stack.is(CMTags.TIER3_RUNES)) {
                tier = 3;
            } else if (stack.is(CMTags.TIER4_RUNES)) {
                tier = 4;
            } else if (stack.is(CMTags.TIER5_RUNES)) {
                tier = 5;
            }

            if (tier > 0) {
                ChatFormatting tierColor = ChatFormatting.WHITE;
                if (tier == 2) {
                    tierColor = ChatFormatting.YELLOW;
                } else if (tier == 3) {
                    tierColor = ChatFormatting.AQUA;
                } else if (tier == 4) {
                    tierColor = ChatFormatting.LIGHT_PURPLE;
                } else if (tier == 5) {
                    tierColor = ChatFormatting.DARK_PURPLE;
                }
                tooltips.add(runeTierTags.translate(tier).withStyle(tierColor));
            }

            List<RuneElementType> elements = localRune != null ? localRune.element : List.of();
            boolean isFire = elements.contains(RuneElementType.FIRE) || stack.is(CMTags.ELEMENT_FIRE);
            boolean isWater = elements.contains(RuneElementType.WATER) || stack.is(CMTags.ELEMENT_WATER);
            boolean isWind = elements.contains(RuneElementType.WIND) || stack.is(CMTags.ELEMENT_WIND);
            boolean isEarth = elements.contains(RuneElementType.EARTH) || stack.is(CMTags.ELEMENT_EARTH);
            boolean isSin = elements.contains(RuneElementType.SIN) || stack.is(CMTags.ELEMENT_SIN);

            boolean hasElement = isFire || isWater || isWind || isEarth || isSin;

            if (hasElement) {
                tooltips.add(runeElementTags[0].translate());
                if (isFire) {
                    tooltips.add(runeElementTags[1].translate().withStyle(ChatFormatting.RED));
                }
                if (isWater) {
                    tooltips.add(runeElementTags[2].translate().withStyle(ChatFormatting.AQUA));
                }
                if (isWind) {
                    tooltips.add(runeElementTags[3].translate().withStyle(ChatFormatting.GREEN));
                }
                if (isEarth) {
                    tooltips.add(runeElementTags[4].translate().withStyle(ChatFormatting.GOLD));
                }
                if (isSin) {
                    tooltips.add(runeElementTags[5].translate().withStyle(ChatFormatting.DARK_PURPLE));
                }
            }
        }
    }

    public static List<Component> itemTooltipsAdd(Lang[] langs,
                                                  List<Component> list) {
        for (Lang lang : langs) {
            list.add(lang.translate());
        }
        return list;
    }

    @SubscribeEvent
    public static void LivingDeathEvent(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        Level level = entity.level();
        if (entity instanceof Player) {
            return;
        }
        BlockPos entityPos = entity.blockPosition();
        BlockState blockState = level.getBlockState(entityPos);
        var chunk = level.getChunk(entityPos.getX() >> 4, entityPos.getZ() >> 4);
        if (!chunk.getBlockEntities().isEmpty()) {
            for (BlockEntity machine : chunk.getBlockEntities().values()) {
                if (machine instanceof MetaMachineBlockEntity mme &&
                        mme.getMetaMachine() instanceof HellForgeMachine hmachine && hmachine.isFormed() &&
                        hmachine.hatch != null) {
                    hmachine.hatch.rawWill = Math.min(hmachine.hatch.maxDemonWill,
                            hmachine.hatch.rawWill + entity.getMaxHealth() / 20);
                }
            }
        }
        if (blockState.is(BloodMagicFluids.LIFE_ESSENCE_BLOCK.get())) {
            level.setBlockAndUpdate(entityPos, BloodMagicFluids.DOUBT_BLOCK.get().defaultBlockState());
        }
    }

    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public static void keyEvent(final InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;

        if (player == null || event.getAction() != 1) {
            return;
        }

        boolean isMPressed = event.getKey() == OPEN_CADUCEUS.getKey().getValue(); // N
        if (player.getMainHandItem().getItem() instanceof CaduceusItem && isMPressed) {
            mc.setScreen(new RadialMenuScreen<>(CaduceusRadialMenu.create()));
        }
        if (player.getMainHandItem().getItem() instanceof CaduceusItem &&
                event.getKey() == FORTUNA.getKey().getValue()) {
            LDLNetworking.NETWORK.sendToServer(
                    new IndexFortunaPacket(1));
        }
    }
}
