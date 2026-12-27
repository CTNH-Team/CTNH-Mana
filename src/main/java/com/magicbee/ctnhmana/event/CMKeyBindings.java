package com.magicbee.ctnhmana.event;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.item.equipment.ArcaneWandItem;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = CTNHMana.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class CMKeyBindings {

    private static final Minecraft MINECRAFT = Minecraft.getInstance();
    public static final String CATEGORY = "key.category.ctnhmana.general";

    public static final KeyMapping OPEN_CADUCEUS = new KeyMapping("key.ctnhmana.open_caduceus", GLFW.GLFW_KEY_N,
            CATEGORY);
    public static final KeyMapping FORTUNA = new KeyMapping("key.ctnhmana.fortuna", GLFW.GLFW_KEY_C, CATEGORY);

    // 与神谕终端共用默认 N，法杖按键只在主手持杖且未打开其他界面时生效。
    private static final IKeyConflictContext WAND_CONTEXT = new IKeyConflictContext() {

        @Override
        public boolean isActive() {
            return MINECRAFT.screen == null && MINECRAFT.player != null &&
                    MINECRAFT.player.getMainHandItem().getItem() instanceof ArcaneWandItem;
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return other == this;
        }
    };

    private static final String CONFIGURE_WAND_KEY = "key.ctnhmana.configure_arcane_wand";
    private static final String SELECT_SKILL_KEY = "key.ctnhmana.select_arcane_skill";

    @Key(CONFIGURE_WAND_KEY)
    @CN("配置奥术精灵法杖")
    @EN("Configure Arcane Elven Wand")
    public static Lang configureWandKey;
    @Key(SELECT_SKILL_KEY)
    @CN("按住并滚动选择主动技能")
    @EN("Hold and scroll to select spell")
    public static Lang selectSkillKey;

    public static final KeyMapping CONFIGURE_ARCANE_WAND = new KeyMapping(CONFIGURE_WAND_KEY,
            WAND_CONTEXT, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY);
    public static final KeyMapping SELECT_ARCANE_SKILL = new KeyMapping(SELECT_SKILL_KEY,
            WAND_CONTEXT, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);

    @Key("key.ctnhmana.eye.sight")
    @CN("预知的第三只眼 · 矿石与生物透视")
    @EN("Prescient Eye · Ore and creature vision")
    public static Lang sight;
    @Key("key.ctnhmana.eye.ore")
    @CN("预知的第三只眼 · 探矿视野")
    @EN("Prescient Eye · Ore survey")
    public static Lang ore;
    @Key("key.ctnhmana.eye.aura")
    @CN("预知的第三只眼 · 光环指示视野")
    @EN("Prescient Eye · Aura survey")
    public static Lang aura;
    @Key("key.ctnhmana.eye.fluid")
    @CN("预知的第三只眼 · 流体矿脉视野")
    @EN("Prescient Eye · Fluid survey")
    public static Lang fluid;

    public static final KeyMapping EYE_SIGHT = eyeKey("sight", GLFW.GLFW_KEY_V);
    public static final KeyMapping EYE_ORE = eyeKey("ore", GLFW.GLFW_KEY_B);
    public static final KeyMapping EYE_AURA = eyeKey("aura", GLFW.GLFW_KEY_N);
    public static final KeyMapping EYE_FLUID = eyeKey("fluid", GLFW.GLFW_KEY_M);

    private static KeyMapping eyeKey(String name, int key) {
        return new KeyMapping("key.ctnhmana.eye." + name, net.minecraftforge.client.settings.KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, key, CATEGORY);
    }

    @SubscribeEvent
    public static void registerKeyBindings(RegisterKeyMappingsEvent event) {
        event.register(FORTUNA);
        event.register(OPEN_CADUCEUS);
        event.register(CONFIGURE_ARCANE_WAND);
        event.register(SELECT_ARCANE_SKILL);
        event.register(EYE_SIGHT);
        event.register(EYE_ORE);
        event.register(EYE_AURA);
        event.register(EYE_FLUID);
    }
}
