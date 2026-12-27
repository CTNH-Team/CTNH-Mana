package com.magicbee.ctnhmana.client;

import com.lowdragmc.lowdraglib.networking.LDLNetworking;

import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.gui.EyeSurveyFactory.Mode;
import com.magicbee.ctnhmana.common.item.caduceus.CaduceusItem;
import com.magicbee.ctnhmana.common.item.equipment.ArcaneWandItem;
import com.magicbee.ctnhmana.common.item.equipment.PrescientEyeItem;
import com.magicbee.ctnhmana.networking.packets.EyeSurveyPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.joml.Matrix4f;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.ArrayList;
import java.util.List;

import static com.magicbee.ctnhmana.event.CMKeyBindings.*;

@Mod.EventBusSubscriber(modid = CTNHMana.MODID, value = Dist.CLIENT)
public final class EyeVision {

    @CN("保留第三只眼的能力，提供夜视与工程师护目镜效果")
    @EN("Retains the Third Eye's powers and grants night vision and engineer's goggles")
    public static Lang passive;
    @CN("器具共鸣 III 解锁")
    @EN("Unlocked at Instrument Resonance III")
    public static Lang unlock;
    @CN("透视矿石与生物")
    @EN("Reveal ores and creatures")
    public static Lang reveal;
    @CN("探矿视野")
    @EN("Ore survey")
    public static Lang minerals;
    @CN("光环指示视野")
    @EN("Aura survey")
    public static Lang auras;
    @CN("流体矿脉视野")
    @EN("Fluid vein survey")
    public static Lang fluids;
    @CN("透视已开启")
    @EN("True sight enabled")
    public static Lang enabled;
    @CN("透视已关闭")
    @EN("True sight disabled")
    public static Lang disabled;

    private static final int RANGE = 24;
    private static final List<AABB> ores = new ArrayList<>();
    private static ClientLevel activeLevel;
    private static int remaining;

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        if (!(event.getItemStack().getItem() instanceof PrescientEyeItem)) return;
        var lines = event.getToolTip();
        lines.add(passive.translate().withStyle(ChatFormatting.AQUA));
        lines.add(unlock.translate().withStyle(ChatFormatting.LIGHT_PURPLE));
        hint(lines, EYE_SIGHT, reveal);
        hint(lines, EYE_ORE, minerals);
        hint(lines, EYE_AURA, auras);
        hint(lines, EYE_FLUID, fluids);
    }

    private static void hint(List<Component> lines, KeyMapping key, Lang action) {
        lines.add(Component.literal("[").append(key.getTranslatedKeyMessage()).append("] ")
                .withStyle(ChatFormatting.GOLD).append(action.translate().withStyle(ChatFormatting.GRAY)));
    }

    private static boolean pressed(KeyMapping key) {
        boolean clicked = false;
        while (key.consumeClick()) clicked = true;
        return clicked;
    }

    private static void clear() {
        activeLevel = null;
        remaining = 0;
        ores.clear();
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() == activeLevel) clear();
    }

    public static void authorize(boolean allowed) {
        var mc = Minecraft.getInstance();
        if (!allowed || activeLevel == null || activeLevel != mc.level || mc.player == null) {
            clear();
            return;
        }
        if (remaining == 0) {
            mc.player.displayClientMessage(enabled.translate(), true);
            refresh(mc.level, mc.player.blockPosition());
        }
        remaining = 60;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        boolean sight = pressed(EYE_SIGHT);
        boolean ore = pressed(EYE_ORE);
        boolean aura = pressed(EYE_AURA);
        boolean fluid = pressed(EYE_FLUID);
        if (activeLevel == null && !(sight || ore || aura || fluid)) return;
        var player = mc.player;
        if (player == null || !player.isAlive() || player.isSpectator() || !PrescientEyeItem.worn(player) ||
                (activeLevel != null && activeLevel != mc.level)) {
            clear();
            return;
        }
        if (remaining > 0 && !mc.isPaused()) {
            if (--remaining == 0) clear();
            else {
                if (remaining == 20) LDLNetworking.NETWORK.sendToServer(new EyeSurveyPacket());
                if (remaining % 10 == 0) refresh(mc.level, player.blockPosition());
            }
        }
        if (mc.screen != null) return;
        var held = player.getMainHandItem().getItem();
        // 仅在按键实际相同时给手持工具让路，玩家改键后可以同时使用。
        if (held instanceof ArcaneWandItem) {
            sight &= !EYE_SIGHT.getKey().equals(SELECT_ARCANE_SKILL.getKey());
            aura &= !EYE_AURA.getKey().equals(CONFIGURE_ARCANE_WAND.getKey());
        }
        if (held instanceof CaduceusItem) aura &= !EYE_AURA.getKey().equals(OPEN_CADUCEUS.getKey());
        if (sight) {
            if (activeLevel != null) {
                clear();
                player.displayClientMessage(disabled.translate(), true);
            } else {
                activeLevel = mc.level;
                LDLNetworking.NETWORK.sendToServer(new EyeSurveyPacket());
            }
        } else if (ore || aura || fluid) {
            LDLNetworking.NETWORK.sendToServer(new EyeSurveyPacket(ore ? Mode.ORE : aura ? Mode.AURA : Mode.FLUID));
        }
    }

    // 与灵能牵引共用 Forge 矿石标签。先筛区段调色板，跳过空区段和不含矿石的区段。
    private static void refresh(ClientLevel level, BlockPos center) {
        ores.clear();
        int minY = Math.max(level.getMinBuildHeight(), center.getY() - RANGE);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, center.getY() + RANGE);
        var pos = new BlockPos.MutableBlockPos();
        for (int cx = (center.getX() - RANGE) >> 4; cx <= (center.getX() + RANGE) >> 4; cx++) {
            for (int cz = (center.getZ() - RANGE) >> 4; cz <= (center.getZ() + RANGE) >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                var chunk = level.getChunk(cx, cz);
                int minX = Math.max(cx << 4, center.getX() - RANGE);
                int maxX = Math.min((cx << 4) + 15, center.getX() + RANGE);
                int minZ = Math.max(cz << 4, center.getZ() - RANGE);
                int maxZ = Math.min((cz << 4) + 15, center.getZ() + RANGE);
                for (int bottom = minY & ~15; bottom <= maxY; bottom += 16) {
                    var section = chunk.getSection(level.getSectionIndex(bottom));
                    if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(Tags.Blocks.ORES))) continue;
                    for (int y = Math.max(bottom, minY); y <= Math.min(bottom + 15, maxY); y++) {
                        for (int z = minZ; z <= maxZ; z++) {
                            for (int x = minX; x <= maxX; x++) {
                                if (!section.getBlockState(x & 15, y & 15, z & 15).is(Tags.Blocks.ORES)) continue;
                                if (pos.set(x, y, z).distSqr(center) <= RANGE * RANGE) {
                                    ores.add(new AABB(pos).deflate(0.04));
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (remaining <= 0 || event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var mc = Minecraft.getInstance();
        if (mc.level != activeLevel || mc.player == null) return;
        var camera = event.getCamera().getPosition();
        var pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        try {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            var tess = Tesselator.getInstance();
            var buffer = tess.getBuilder();
            buffer.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
            var matrix = pose.last().pose();
            for (var box : ores) outline(buffer, matrix, box, 0xAF65DBFF);
            for (var entity : activeLevel.getEntitiesOfClass(LivingEntity.class,
                    mc.player.getBoundingBox().inflate(RANGE))) {
                if (entity == mc.player || entity.isSpectator() || !entity.isAlive()) continue;
                var offset = entity.getPosition(event.getPartialTick()).subtract(entity.position());
                outline(buffer, matrix, entity.getBoundingBox().move(offset), 0xE1FF88E5);
            }
            tess.end();
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
            pose.popPose();
        }
    }

    // 三位分别表示角点在 X/Y/Z 轴上的高低端，每条棱只从低端画一次。
    private static void outline(BufferBuilder buffer, Matrix4f matrix, AABB box, int color) {
        for (int corner = 0; corner < 8; corner++) {
            float x = (float) ((corner & 1) == 0 ? box.minX : box.maxX);
            float y = (float) ((corner & 2) == 0 ? box.minY : box.maxY);
            float z = (float) ((corner & 4) == 0 ? box.minZ : box.maxZ);
            for (int axis = 1; axis <= 4; axis <<= 1) {
                if ((corner & axis) != 0) continue;
                buffer.vertex(matrix, x, y, z).color(color).endVertex();
                buffer.vertex(matrix, axis == 1 ? (float) box.maxX : x, axis == 2 ? (float) box.maxY : y,
                        axis == 4 ? (float) box.maxZ : z).color(color).endVertex();
            }
        }
    }
}
