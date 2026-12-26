package com.magicbee.ctnhmana.common.event;

import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.world.Alfheim;
import com.magicbee.ctnhmana.networking.packets.DreamSeasonPacket;
import com.mojang.brigadier.arguments.BoolArgumentType;

import java.util.List;

import static com.lowdragmc.lowdraglib.networking.LDLNetworking.NETWORK;

/** 每个维度只存一份季节状态。后续众神之月可以直接调用 set，无需逐棵扫描或替换方块。 */
@Mod.EventBusSubscriber(modid = CTNHMana.MODID)
public final class DestructionSeason extends SavedData {

    private boolean active;

    private static DestructionSeason get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(tag -> {
            var season = new DestructionSeason();
            season.active = tag.getBoolean("Active");
            return season;
        }, DestructionSeason::new, "ctnhmana_destruction_season");
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putBoolean("Active", active);
        return tag;
    }

    public static boolean isActive(ServerLevel level) {
        return get(level).active;
    }

    // 仅替换战利品表实际给出的植物，保留成熟条件、掉落数量和其他附加掉落。
    public static List<ItemStack> harvest(ServerLevel level, List<ItemStack> drops, Item plant, Item food) {
        if (!drops.isEmpty() && isActive(level)) {
            drops.replaceAll(stack -> stack.is(plant) ? new ItemStack(food, stack.getCount()) : stack);
        }
        return drops;
    }

    public static void set(ServerLevel level, boolean active) {
        var season = get(level);
        if (season.active == active) return;
        season.active = active;
        season.setDirty();
        // 入季演出只发给此刻身处亚尔夫海姆的玩家。登录、重生和跨维度只同步最终状态。
        boolean animate = active && level.dimension().equals(Alfheim.LEVEL);
        for (var player : level.players()) {
            NETWORK.sendToPlayer(new DreamSeasonPacket(level.dimension().location(), active, animate), player);
        }
    }

    private static void sync(ServerPlayer player) {
        var level = player.serverLevel();
        NETWORK.sendToPlayer(new DreamSeasonPacket(level.dimension().location(), isActive(level), false), player);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onTravel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    // 仅供管理员预览当前维度。月相周期确定前不会自动触发。
    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ctnhmana_destruction_season")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("active", BoolArgumentType.bool()).executes(context -> {
                    set(context.getSource().getLevel(), BoolArgumentType.getBool(context, "active"));
                    return 1;
                })));
    }
}
