package com.magicbee.ctnhmana.common.entity;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.IRecipeLogicMachine;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import appeng.api.networking.IInWorldGridNodeHost;
import appeng.blockentity.crafting.PatternProviderBlockEntity;
import appeng.blockentity.networking.ControllerBlockEntity;
import appeng.me.InWorldGridNode;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.mixin.ae2.GridNodeAccessor;
import com.magicbee.ctnhmana.mixin.minecraft.NullDeviceData;
import com.magicbee.ctnhmana.networking.packets.NullSignalPacket;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static com.lowdragmc.lowdraglib.networking.LDLNetworking.NETWORK;

@Mod.EventBusSubscriber(modid = CTNHMana.MODID)
public final class NullInterference {

    public static final int RADIUS = 8;
    private static final String UNTIL = "ctnhmana:overwrite_until";
    private static final Map<ServerLevel, Map<BlockPos, Effect>> ACTIVE = new HashMap<>();
    private static final Map<ServerLevel, HashSet<LevelChunk>> LOADED = new HashMap<>();
    // 同一 tick 多片国度可能覆盖同一批设备，在世界 tick 末尾合并眼睛标记同步。
    private static final HashSet<ServerLevel> DIRTY = new HashSet<>();

    private record Effect(BlockEntity device, long until, long nextPulse) {}

    record Candidate(BlockEntity device, int reward) {

        BlockPos pos() {
            return device.getBlockPos();
        }
    }

    public static boolean blocked(InWorldGridNode node) {
        return active(node.getLevel(), node.getLocation());
    }

    public static boolean active(ServerLevel level, BlockPos pos) {
        var effects = ACTIVE.get(level);
        return effects != null && effects.containsKey(pos);
    }

    private static IRecipeLogicMachine working(BlockEntity device) {
        if (device instanceof IMachineBlockEntity holder &&
                holder.getMetaMachine() instanceof IRecipeLogicMachine machine &&
                machine.getRecipeLogic().isWorking() && machine.getRecipeLogic().getLastRecipe() != null) {
            return machine;
        }
        return null;
    }

    // 只查看已加载区块内的方块实体。GT 与 AE 双重身份的设备也只记一次。
    static List<Candidate> scan(ServerLevel level, BlockPos center, int radius) {
        return scan(level, center, radius, false);
    }

    private static List<Candidate> scan(ServerLevel level, BlockPos center, int radius, boolean kingdom) {
        List<Candidate> result = new ArrayList<>();
        for (int x = (center.getX() - radius) >> 4; x <= (center.getX() + radius) >> 4; x++) {
            for (int z = (center.getZ() - radius) >> 4; z <= (center.getZ() + radius) >> 4; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var device : chunk.getBlockEntities().values()) {
                    if (device.isRemoved()) continue;
                    if (kingdom ? !Kingdom.covers(center, radius, device.getBlockPos()) :
                            device.getBlockPos().distSqr(center) > radius * radius)
                        continue;
                    var machine = working(device);
                    int reward = device instanceof ControllerBlockEntity ? 100 :
                            machine instanceof IMultiController ? 80 :
                                    device instanceof PatternProviderBlockEntity ? 60 :
                                            machine != null ? 40 : device instanceof IInWorldGridNodeHost ? 20 : 0;
                    if (reward > 0) result.add(new Candidate(device, reward));
                }
            }
        }
        return result;
    }

    private static HashSet<GridNodeAccessor> nodes(BlockEntity device) {
        var nodes = new HashSet<GridNodeAccessor>();
        if (device instanceof IInWorldGridNodeHost host) {
            for (Direction side : Direction.values()) {
                if (host.getGridNode(side) instanceof InWorldGridNode node) nodes.add((GridNodeAccessor) node);
            }
        }
        return nodes;
    }

    static boolean cast(ServerLevel level, BlockPos center) {
        return interfere(level, scan(level, center, RADIUS), level.getGameTime() + 600);
    }

    static void kingdom(ServerLevel level, BlockPos center, int radius, long until) {
        interfere(level, scan(level, center, radius, true), until);
    }

    private static boolean interfere(ServerLevel level, List<Candidate> targets, long until) {
        if (targets.isEmpty()) return false;
        long now = level.getGameTime();
        var effects = ACTIVE.computeIfAbsent(level, key -> new HashMap<>());
        var refresh = new HashSet<GridNodeAccessor>();
        for (var candidate : targets) {
            var device = candidate.device();
            var old = effects.get(candidate.pos());
            boolean extend = old != null && old.device == device;
            if (!extend) refresh.addAll(nodes(device));
            // 刷新时不重置脉冲，避免多个空值体连续施法反而推迟回退。
            if (extend && old.until >= until) continue;
            DIRTY.add(level);
            effects.put(candidate.pos(), new Effect(device, until, extend ? old.nextPulse : now + 20));
            device.getPersistentData().putLong(UNTIL, until);
            device.setChanged();
        }
        refresh.forEach(GridNodeAccessor::ctnhmana$refreshConnections);
        return true;
    }

    @SubscribeEvent
    public static void load(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        // Load 事件可能早于 FULL，等到世界 tick 末尾再访问设备及其网络。
        LOADED.computeIfAbsent(level, key -> new HashSet<>()).add(chunk);
    }

    private static void restore(ServerLevel level, LevelChunk chunk) {
        long now = level.getGameTime();
        var refresh = new HashSet<GridNodeAccessor>();
        for (var device : chunk.getBlockEntities().values()) {
            var data = ((NullDeviceData) device).ctnhmana$existingData();
            if (data == null || !data.contains(UNTIL)) continue;
            long until = data.getLong(UNTIL);
            if (until > now) {
                if (active(level, device.getBlockPos())) continue;
                refresh.addAll(nodes(device));
                ACTIVE.computeIfAbsent(level, key -> new HashMap<>()).put(device.getBlockPos(),
                        new Effect(device, until, now + 20));
            } else {
                data.remove(UNTIL);
                device.setChanged();
            }
        }
        refresh.forEach(GridNodeAccessor::ctnhmana$refreshConnections);
    }

    @SubscribeEvent
    public static void unload(ChunkEvent.Unload event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var pending = LOADED.get(level);
        if (pending != null) pending.remove(event.getChunk());
        var effects = ACTIVE.get(level);
        if (effects != null) event.getChunk().getBlockEntitiesPos().forEach(effects::remove);
    }

    @SubscribeEvent
    public static void clear(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            ACTIVE.remove(level);
            LOADED.remove(level);
            DIRTY.remove(level);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        var pending = LOADED.remove(level);
        if (pending != null) pending.forEach(chunk -> restore(level, chunk));
        var effects = ACTIVE.get(level);
        if (effects == null) return;
        long now = level.getGameTime();
        var refresh = new HashSet<GridNodeAccessor>();
        var iterator = effects.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            var effect = entry.getValue();
            var device = effect.device;
            if (device.isRemoved() || !level.hasChunkAt(entry.getKey()) ||
                    level.getBlockEntity(entry.getKey()) != device) {
                iterator.remove();
                continue;
            }
            if (now >= effect.nextPulse) {
                var machine = working(device);
                if (machine != null) {
                    var logic = machine.getRecipeLogic();
                    logic.setProgress(Math.max(0, logic.getProgress() - 40));
                    device.setChanged();
                }
                entry.setValue(new Effect(device, effect.until, now + 20));
            }
            if (now >= effect.until) {
                iterator.remove();
                device.getPersistentData().remove(UNTIL);
                device.setChanged();
                refresh.addAll(nodes(device));
            }
        }
        refresh.forEach(GridNodeAccessor::ctnhmana$refreshConnections);
        if (DIRTY.remove(level) || effects.isEmpty() || now % 20 == 0) sync(level, effects);
        if (effects.isEmpty()) ACTIVE.remove(level);
    }

    private static void sync(ServerLevel level, Map<BlockPos, Effect> effects) {
        for (var player : level.players()) {
            Map<BlockPos, Long> eyes = new HashMap<>();
            effects.forEach((pos, effect) -> {
                if (pos.closerToCenterThan(player.position(), 64)) eyes.put(pos, effect.until);
            });
            NETWORK.sendToPlayer(new NullSignalPacket(eyes), player);
        }
    }
}
