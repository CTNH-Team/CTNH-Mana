package com.magicbee.ctnhmana.common.aura;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;

import com.magicbee.ctnhmana.CMConfig;
import org.jetbrains.annotations.Nullable;

/** 一个区块的 16×16 水平列。公开查询一律使用世界坐标，写入只由维度管理器发起。 */
public final class ChunkAuraData {

    private static final int SIZE = 256;
    private static final AuraType[] TYPES = AuraType.values();

    private final long chunk;
    private final int[] strengths = new int[SIZE];
    private final byte[] types = new byte[SIZE];
    private final int[] typeCounts = new int[TYPES.length];
    private final int[][] levelCounts = new int[TYPES.length][AuraTier.values().length];
    private int coveredCount;
    private AuraType.Influence uniform;

    ChunkAuraData(long chunk) {
        this.chunk = chunk;
    }

    public int coveredCount() {
        return coveredCount;
    }

    public boolean isFullyCovered() {
        return coveredCount == SIZE;
    }

    public int coveredBy(AuraType type) {
        return typeCounts[type.ordinal()];
    }

    public int levelCount(AuraType type, AuraTier tier) {
        return levelCounts[type.ordinal()][tier.ordinal()];
    }

    public int levelOneCount(AuraType type) {
        return levelCount(type, AuraTier.I);
    }

    /** 先校验区块，再取局部坐标，防止相邻区块同一偏移被误判。0 级也算覆盖。 */
    public boolean isCovered(int x, int z) {
        return contains(x, z) && (isFullyCovered() || strengths[index(x, z)] > 0);
    }

    public int strengthAt(int x, int z) {
        return contains(x, z) ? strengths[index(x, z)] : 0;
    }

    @Nullable
    public AuraType.Influence influenceAt(int x, int z) {
        if (!contains(x, z)) return null;
        return uniform != null ? uniform : influence(index(x, z));
    }

    private boolean contains(int x, int z) {
        return ChunkPos.asLong(x >> 4, z >> 4) == chunk;
    }

    private static int index(int x, int z) {
        return (z & 15) * 16 + (x & 15);
    }

    @Nullable
    private AuraType.Influence influence(int i) {
        return strengths[i] == 0 ? null : TYPES[types[i] & 255].influence(strengths[i]);
    }

    boolean set(int x, int z, AuraType type, int strength) {
        return write(index(x, z), type, strength);
    }

    /** 返回是否需要刷新增益。强度始终独立保存，统一增益不会抹平各列强度差。 */
    private boolean write(int i, AuraType type, int strength) {
        var before = influence(i);
        strengths[i] = strength;
        types[i] = (byte) type.ordinal();
        var after = influence(i);
        if (before == after) return false;

        // 只有跨过零点才改变覆盖数；换主或升降级只改变对应的分类计数。
        if (before != null) count(before, -1);
        if (after != null) count(after, 1);
        // 整块必须同主、同级，混合高阶列不能共享同一增益。
        uniform = after != null && levelCounts[type.ordinal()][after.level()] == SIZE ? after : null;
        return true;
    }

    private void count(AuraType.Influence state, int delta) {
        coveredCount += delta;
        typeCounts[state.type().ordinal()] += delta;
        levelCounts[state.type().ordinal()][state.level()] += delta;
    }

    // 调谐和实际扣减共用此计算，跨级和最后一轮都只计入真正流失的强度。
    static int decayAmount(int strength, AuraType.Influence state, CMConfig.PsionicAura config) {
        return Math.min(strength, state.level() >= 1 ? config.levelOneDecay : config.levelZeroDecay);
    }

    boolean decay(CMConfig.PsionicAura config) {
        boolean changed = false;
        for (int i = 0; i < SIZE; i++) {
            var state = influence(i);
            if (state == null) continue;
            int loss = decayAmount(strengths[i], state, config);
            changed |= write(i, state.type(), strengths[i] - loss);
        }
        return changed;
    }

    /** 只持久化原始数据，加载时通过同一写入逻辑重建覆盖计数和统一增益。 */
    CompoundTag save() {
        var tag = new CompoundTag();
        var ids = new byte[SIZE];
        for (int i = 0; i < SIZE; i++) {
            if (strengths[i] > 0) ids[i] = TYPES[types[i] & 255].id;
        }
        tag.putLong("Chunk", chunk);
        tag.putByteArray("Types", ids);
        tag.putIntArray("Strengths", strengths.clone());
        return tag;
    }

    static ChunkAuraData load(CompoundTag tag) {
        var data = new ChunkAuraData(tag.getLong("Chunk"));
        var ids = tag.getByteArray("Types");
        var values = tag.getIntArray("Strengths");
        if (ids.length != SIZE || values.length != SIZE) return data;
        for (int i = 0; i < SIZE; i++) {
            if (values[i] <= 0) continue;
            for (var type : TYPES) {
                if (type.id == ids[i]) {
                    data.write(i, type, Math.min(values[i], AuraTier.OMEGA.maxStrength));
                    break;
                }
            }
        }
        return data;
    }
}
