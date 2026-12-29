package com.magicbee.ctnhmana.common.aura;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiController;
import com.gregtechceu.gtceu.api.machine.feature.multiblock.IMultiPart;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;

import com.magicbee.ctnhmana.CMConfig;
import com.magicbee.ctnhmana.common.item.SpiritRealmFragmentItem;
import com.magicbee.ctnhmana.common.machine.GemSublimatorMachine;
import com.magicbee.ctnhmana.data.ManaData;
import com.magicbee.ctnhmana.registry.CMItems;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/** 每个服务端维度独立持有一份。所有读写均在服务端主线程执行，不主动加载区块。 */
public final class PsionicAuraManager extends SavedData {

    private final ServerLevel level;
    private final ManaData manaData;
    private boolean machineSoulActive;
    private final EnumMap<AuraType, EnumSet<AuraTier>> unlocked = new EnumMap<>(AuraType.class);
    private final Long2ObjectOpenHashMap<ChunkAuraData> active = new Long2ObjectOpenHashMap<>();
    // 未加载区块冻结强度，只保留序列化数据，不参与每轮计算。
    private final Long2ObjectOpenHashMap<CompoundTag> dormant = new Long2ObjectOpenHashMap<>();
    private final Int2ObjectOpenHashMap<AuraType.Influence> affected = new Int2ObjectOpenHashMap<>();
    private final Set<ItemEntity> fragments = new HashSet<>();
    private final Set<GemSublimatorMachine> sublimators = new HashSet<>();
    private LongOpenHashSet dirtyChunks = new LongOpenHashSet();
    private LongOpenHashSet refreshing = new LongOpenHashSet();
    private long lastSurvey = Long.MIN_VALUE;
    private AscensionSurvey survey;

    private PsionicAuraManager(ServerLevel level) {
        this.level = level;
        this.manaData = ManaData.getOrCreate(level);
        this.machineSoulActive = manaData.hasAwakenedMachineSoul();
        for (var type : AuraType.values()) unlocked.put(type, EnumSet.of(AuraTier.ZERO));
        // 仅器具 I 级默认开启，GT II 的额外授权在查询时合并，不写入独立标记。
        unlocked.get(AuraType.INSTRUMENT_OF_DESIRE).add(AuraTier.I);
    }

    /** 器具共鸣额外开放 II、III 级，独立解锁标记仍然有效。 */
    public boolean isUnlocked(AuraType type, AuraTier tier) {
        if (type == AuraType.INSTRUMENT_OF_DESIRE && tier == AuraTier.III && manaData.getShroudContactLevel() >= 3) {
            return true;
        }
        if (type == AuraType.INSTRUMENT_OF_DESIRE && tier == AuraTier.II && manaData.hasInstrumentDiffuser()) {
            return true;
        }
        return unlocked.get(type).contains(tier);
    }

    /** 预留给各共鸣之主的独立解锁入口。0 级表示基础积累，始终可用。 */
    public void setUnlocked(AuraType type, AuraTier tier, boolean enabled) {
        if (tier == AuraTier.ZERO) return;
        var tiers = unlocked.get(type);
        boolean changed = enabled ? tiers.add(tier) : tiers.remove(tier);
        if (changed) setDirty();
    }

    /** 高阶可以先解锁，但注入不能越过第一个尚未解锁的门槛。 */
    public int strengthCap(AuraType type) {
        int cap = AuraTier.ZERO.maxStrength;
        for (var tier : AuraTier.values()) {
            if (!isUnlocked(type, tier)) break;
            cap = tier.maxStrength;
        }
        return cap;
    }

    public static PsionicAuraManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(tag -> {
            var manager = new PsionicAuraManager(level);
            var unlocks = tag.getCompound("AuraUnlocks");
            for (var type : AuraType.values()) {
                var flags = unlocks.getCompound(Byte.toString(type.id));
                var tiers = manager.unlocked.get(type);
                for (var tier : AuraTier.values()) {
                    if (tier == AuraTier.ZERO || !flags.contains(tier.name())) continue;
                    if (flags.getBoolean(tier.name())) tiers.add(tier);
                    else tiers.remove(tier);
                }
            }
            var list = tag.getList("Chunks", Tag.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                var entry = list.getCompound(i);
                manager.dormant.put(entry.getLong("Chunk"), entry);
            }
            return manager;
        }, () -> new PsionicAuraManager(level), "ctnhmana_psionic_aura");
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        var unlocks = new CompoundTag();
        unlocked.forEach((type, tiers) -> {
            var flags = new CompoundTag();
            for (var tier : AuraTier.values()) flags.putBoolean(tier.name(), tiers.contains(tier));
            unlocks.put(Byte.toString(type.id), flags);
        });
        tag.put("AuraUnlocks", unlocks);
        var chunks = new ListTag();
        for (var data : active.values()) chunks.add(data.save());
        for (var entry : dormant.values()) chunks.add(entry.copy());
        tag.put("Chunks", chunks);
        return tag;
    }

    public void onLoad(ChunkPos pos) {
        long key = pos.toLong();
        var entry = dormant.remove(key);
        if (entry == null) return;
        var data = ChunkAuraData.load(entry);
        if (data.coveredCount() > 0) {
            active.put(key, data);
            dirtyChunks.add(key);
        }
    }

    public void onUnload(ChunkPos pos) {
        long key = pos.toLong();
        var data = active.remove(key);
        if (data != null) dormant.put(key, data.save());
        dirtyChunks.remove(key);
    }

    @Nullable
    public ChunkAuraData getChunkData(ChunkPos pos) {
        return active.get(pos.toLong());
    }

    private static long chunkKey(BlockPos pos) {
        return ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
    }

    /** 按区块已有直方图统计达标的水平列。达到任务目标即停止，不扫描方块或加载休眠区块。 */
    public int countAtLeastTierOne(AuraType type, int goal) {
        int count = 0;
        for (var data : active.values()) {
            count += data.coveredBy(type) - data.levelCount(type, AuraTier.ZERO);
            if (count >= goal) return goal;
        }
        return count;
    }

    public record AscensionSurvey(int tierOne, int tierTwo, int machines) {

        public static final int TIER_ONE_GOAL = 10_000;
        public static final int TIER_TWO_GOAL = 5_000;
        public static final int MACHINE_GOAL = 100;

        public boolean satisfied() {
            return tierOne >= TIER_ONE_GOAL && tierTwo >= TIER_TWO_GOAL && machines >= MACHINE_GOAL;
        }
    }

    /** 同维度的矩阵共用一秒内的统计。覆盖量取区块直方图，机器只查已加载光环区块中的方块实体。 */
    public AscensionSurvey ascensionSurvey() {
        long now = level.getGameTime();
        if (survey != null && now - lastSurvey < 20) return survey;
        return refreshAscensionSurvey();
    }

    /** 提交升阶时跳过 UI 的一秒缓存，重新核实当前仍然有效的光环和机器。 */
    public AscensionSurvey refreshAscensionSurvey() {
        var type = AuraType.INSTRUMENT_OF_DESIRE;
        int one = 0;
        int two = 0;
        int machines = 0;
        var entries = active.long2ObjectEntrySet().fastIterator();
        while (entries.hasNext()) {
            var entry = entries.next();
            var data = entry.getValue();
            if (data.coveredBy(type) == 0) continue;
            int reachedOne = data.coveredBy(type) - data.levelCount(type, AuraTier.ZERO);
            one += reachedOne;
            two += reachedOne - data.levelOneCount(type);
            if (machines >= AscensionSurvey.MACHINE_GOAL) {
                if (one >= AscensionSurvey.TIER_ONE_GOAL && two >= AscensionSurvey.TIER_TWO_GOAL) break;
                continue;
            }
            var pos = new ChunkPos(entry.getLongKey());
            var chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk == null) continue;
            for (var entity : chunk.getBlockEntities().values()) {
                if (entity.isRemoved() || !(entity instanceof IMachineBlockEntity holder)) continue;
                var machine = holder.getMetaMachine();
                if (machine == null || machine instanceof IMultiPart ||
                        (machine instanceof IMultiController controller && !controller.isFormed()))
                    continue;
                var block = entity.getBlockPos();
                var aura = data.influenceAt(block.getX(), block.getZ());
                if (aura != null && aura.type() == type && ++machines >= AscensionSurvey.MACHINE_GOAL) break;
            }
        }
        lastSurvey = level.getGameTime();
        survey = new AscensionSurvey(Math.min(one, AscensionSurvey.TIER_ONE_GOAL),
                Math.min(two, AscensionSurvey.TIER_TWO_GOAL), machines);
        return survey;
    }

    public boolean isCovered(BlockPos pos) {
        var data = active.get(chunkKey(pos));
        return data != null && data.isCovered(pos.getX(), pos.getZ());
    }

    public int strengthAt(BlockPos pos) {
        var data = active.get(chunkKey(pos));
        return data == null ? 0 : data.strengthAt(pos.getX(), pos.getZ());
    }

    /** 生物、伤害事件和机器共用只读查询。null 表示无光环，0 级仍有支配类型。 */
    @Nullable
    public AuraType.Influence influenceAt(BlockPos pos) {
        var data = active.get(chunkKey(pos));
        return data == null ? null : data.influenceAt(pos.getX(), pos.getZ());
    }

    /** 机器提交单列增量。异种侵蚀未定义前拒绝异种注入，避免静默覆盖原有类型。 */
    public boolean inject(BlockPos pos, AuraType type, int amount) {
        if (type == null || amount <= 0 || !level.hasChunkAt(pos)) return false;
        int cap = strengthCap(type);
        return injectLoaded(chunkKey(pos), pos.getX(), pos.getZ(), type, amount, cap);
    }

    /** 按区块裁剪矩阵投影。每个区块只检查一次加载状态，不为每一列创建 BlockPos。 */
    public void injectSquare(BlockPos center, int radius, AuraType type, int amount) {
        if (radius < 0 || type == null || amount <= 0) return;
        // 一次矩阵注入共用同一解锁进度，避免逐列查询世界存档。
        int cap = strengthCap(type);
        int minX = center.getX() - radius;
        int maxX = center.getX() + radius;
        int minZ = center.getZ() - radius;
        int maxZ = center.getZ() + radius;
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                long key = ChunkPos.asLong(cx, cz);
                int startX = cx << 4;
                int startZ = cz << 4;
                for (int z = Math.max(minZ, startZ); z <= Math.min(maxZ, startZ + 15); z++) {
                    for (int x = Math.max(minX, startX); x <= Math.min(maxX, startX + 15); x++) {
                        injectLoaded(key, x, z, type, amount, cap);
                    }
                }
            }
        }
    }

    private boolean injectLoaded(long key, int x, int z, AuraType type, int amount, int cap) {
        var data = active.get(key);
        var current = data == null ? null : data.influenceAt(x, z);
        if (current != null && current.type() != type) return false;
        int old = data == null ? 0 : data.strengthAt(x, z);
        // 旧存档或进度回退可能留下超限强度。禁止继续增长，保留自然衰减，不因注入反向扣减。
        if (old >= cap) return false;
        int next = old + Math.min(amount, cap - old);
        if (data == null) {
            data = new ChunkAuraData(key);
            active.put(key, data);
        }
        if (data.set(x, z, type, next)) dirtyChunks.add(key);
        // 存档脏标记与增益刷新分离，即使没有跨级也要保存新强度。
        setDirty();
        return true;
    }

    public void trackFragment(ItemEntity entity) {
        fragments.add(entity);
    }

    public void removeFragment(ItemEntity entity) {
        fragments.remove(entity);
    }

    public void trackSublimator(GemSublimatorMachine machine, boolean loaded) {
        if (loaded) sublimators.add(machine);
        else sublimators.remove(machine);
    }

    private int instrumentLoss(BlockPos pos, CMConfig.PsionicAura config) {
        var data = active.get(chunkKey(pos));
        if (data == null) return 0;
        var state = data.influenceAt(pos.getX(), pos.getZ());
        if (state == null || state.type() != AuraType.INSTRUMENT_OF_DESIRE) return 0;
        return ChunkAuraData.decayAmount(data.strengthAt(pos.getX(), pos.getZ()), state, config);
    }

    /** 在自然衰减前统一结算，不扫描区块实体，也不因同列有多叠碎片而额外消耗强度。 */
    private void attuneFragments(CMConfig.PsionicAura config) {
        fragments.removeIf(entity -> {
            if (!entity.isAlive() || !entity.getItem().is(CMItems.SPIRIT_REALM_FRAGMENT.get())) return true;
            int loss = instrumentLoss(entity.blockPosition(), config);
            if (loss > 0) SpiritRealmFragmentItem.attuneDrop(entity, loss);
            return !entity.getItem().is(CMItems.SPIRIT_REALM_FRAGMENT.get());
        });
        for (var machine : sublimators) {
            if (!machine.isInValid()) machine.attuneFragment(instrumentLoss(machine.getPos(), config));
        }
    }

    /** 仅在世界刻开始时调用一次。刻末刷新和生物查询绝不触发衰减。 */
    public void tickDecay() {
        if (active.isEmpty()) return;
        var config = CMConfig.INSTANCE.psionicAura;
        if (level.getGameTime() % config.decayInterval != 0) return;
        attuneFragments(config);
        var iterator = active.long2ObjectEntrySet().fastIterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            var data = entry.getValue();
            if (data.decay(config)) dirtyChunks.add(entry.getLongKey());
            // 最后一列消失后仍保留本刻的刷新标记，以便撤销旧增益。
            if (data.coveredCount() == 0) iterator.remove();
        }
        setDirty();
    }

    public void tickLiving(LivingEntity entity) {
        if (active.isEmpty() && affected.isEmpty()) return;
        var state = reconcile(entity);
        if (state != null) state.type().onTick(entity, state.level());
    }

    public void removeLiving(LivingEntity entity) {
        var previous = affected.remove(entity.getId());
        if (previous != null) previous.type().onExit(entity, previous.level());
    }

    /** 只同步持续效果，不重复执行回血等周期行为。 */
    @Nullable
    private AuraType.Influence reconcile(LivingEntity entity) {
        int id = entity.getId();
        var previous = affected.get(id);
        var current = entity.isAlive() ? influenceAt(entity.blockPosition()) : null;
        if (previous == current) return current;
        if (current == null) {
            removeLiving(entity);
        } else if (previous != null && previous.type() == current.type()) {
            affected.put(id, current);
            current.type().onLevelChanged(entity, previous.level(), current.level());
        } else {
            removeLiving(entity);
            affected.put(id, current);
            current.type().onEnter(entity, current.level());
        }
        return current;
    }

    /** 交换两批集合，回调中发生的新注入留到下一批，不会被本次 clear 清掉。 */
    public void flushChanges() {
        // GT II「激活机魂」可能在 I 级列强度不变时解锁。只在资格切换时刷新活跃区块。
        boolean activeNow = manaData.hasAwakenedMachineSoul();
        if (machineSoulActive != activeNow) {
            machineSoulActive = activeNow;
            dirtyChunks.addAll(active.keySet());
        }
        if (dirtyChunks.isEmpty()) return;
        var batch = dirtyChunks;
        dirtyChunks = refreshing;
        refreshing = batch;
        var iterator = batch.iterator();
        while (iterator.hasNext()) {
            long key = iterator.nextLong();
            var pos = new ChunkPos(key);
            if (!level.hasChunk(pos.x, pos.z)) continue;
            var bounds = new AABB(pos.getMinBlockX(), level.getMinBuildHeight(), pos.getMinBlockZ(),
                    pos.getMaxBlockX() + 1, level.getMaxBuildHeight(), pos.getMaxBlockZ() + 1);
            // 实体碰撞箱可能跨区块，只由脚下所在区块处理。
            for (var entity : level.getEntitiesOfClass(LivingEntity.class, bounds,
                    living -> chunkKey(living.blockPosition()) == key)) {
                reconcile(entity);
            }
            MinecraftForge.EVENT_BUS.post(new ChunkChanged(level, pos));
        }
        batch.clear();
    }

    /** 机器可监听此事件并按控制器位置重新查询，避免逐刻枚举所有方块实体。 */
    public static final class ChunkChanged extends Event {

        public final ServerLevel level;
        public final ChunkPos pos;

        public ChunkChanged(ServerLevel level, ChunkPos pos) {
            this.level = level;
            this.pos = pos;
        }
    }
}
