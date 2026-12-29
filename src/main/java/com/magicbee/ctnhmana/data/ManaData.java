package com.magicbee.ctnhmana.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

public class ManaData extends SavedData {

    private static final String DATA_NAME = "ctnhmana_manadata";
    /** 虚境之门开启状态的 tag 键 */
    public static final String TAG_ZENITH_OPEN = "isZenithOpen";

    private final ServerLevel serverLevel;
    public final AbundanceProject abundance = new AbundanceProject(this::setDirty);
    // 旧维度存档里的 ManaInfo 原样保留，游戏逻辑只读写主世界的这张表。
    private final Map<String, Integer> storedLevels = new HashMap<>();
    private final Map<String, Integer> resonanceView = Collections.unmodifiableMap(storedLevels);
    public static final List<String> PATHS = List.of("BT", "BM", "ARS", "GT");

    /** 通用状态标签：布尔等标志统一存于此，避免散落的内置字段 */
    private final CompoundTag tags = new CompoundTag();

    public static ManaData getOrCreate(ServerLevel serverLevel) {
        return serverLevel.getDataStorage().computeIfAbsent(tag -> new ManaData(serverLevel, tag),
                () -> new ManaData(serverLevel), DATA_NAME);
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        var ManaList = new ListTag();

        storedLevels.forEach((key, value) -> {
            var tag = new CompoundTag();
            tag.putInt(key, value);
            ManaList.add(tag);
        });
        nbt.put("ManaInfo", ManaList);
        nbt.put("Abundance", abundance.save());
        // 将 tags 中的标志合并写入根 NBT（保持旧键兼容）
        nbt.putBoolean(TAG_ZENITH_OPEN, tags.getBoolean(TAG_ZENITH_OPEN));
        return nbt;
    }

    /** 从 tag 读取虚境之门是否开启 */
    public boolean isZenithOpen() {
        return tags.getBoolean(TAG_ZENITH_OPEN);
    }

    /** 以 tag 形式写入虚境之门开启状态 */
    public void setZenithOpen(boolean open) {
        tags.putBoolean(TAG_ZENITH_OPEN, open);
        setDirty();
    }

    /** 通用布尔 tag 读取 */
    public boolean getBooleanTag(String key) {
        return tags.getBoolean(key);
    }

    /** 通用布尔 tag 写入 */
    public void setBooleanTag(String key, boolean value) {
        tags.putBoolean(key, value);
        setDirty();
    }

    /** 共鸣跟随主世界，虚境之门与献祭进度仍属于各自维度。 */
    private ManaData resonanceOwner() {
        var overworld = serverLevel.getServer().overworld();
        return serverLevel == overworld ? this : getOrCreate(overworld);
    }

    public void ChangeLevel(String id, int level) {
        var owner = resonanceOwner();
        owner.storedLevels.put(id, level);
        owner.setDirty();
    }

    /** 负值表示没有记录。零级「无知」也是有效记录，不要用 getOrCreate 的返回值判断。 */
    public int getShroudContactLevel() {
        var levels = get();
        if (levels.isEmpty()) return -1;
        // 天顶矩阵展示 GT 路线，其余路线的等级不叠加到 GT。
        return Math.max(0, Math.min(5, levels.getOrDefault("GT", 0)));
    }

    public boolean hasInstrumentDiffuser() {
        return getShroudContactLevel() >= 2;
    }

    public boolean hasIndustrialBroadcaster() {
        return getShroudContactLevel() >= 4;
    }

    public boolean hasAwakenedMachineSoul() {
        return getShroudContactLevel() >= 2;
    }

    public Map<String, Integer> get() {
        return resonanceOwner().resonanceView;
    }

    public ManaData(ServerLevel serverLevel, CompoundTag tag) {
        this.serverLevel = serverLevel;
        abundance.load(tag.getCompound("Abundance"));
        var list = tag.getList("ManaInfo", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); ++i) {
            CompoundTag compoundTag = list.getCompound(i);
            String key = compoundTag.getAllKeys().stream()
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "I HATE STREAM AND LAMABDA WHY JAVA HAVE ALL THESE THINGS"));
            storedLevels.put(key, compoundTag.getInt(key));
        }
        // 从 tag 读取虚境之门状态
        tags.putBoolean(TAG_ZENITH_OPEN, tag.getBoolean(TAG_ZENITH_OPEN));
    }

    public ManaData(ServerLevel serverLevel) {
        this.serverLevel = serverLevel;
        // 创建其他维度的数据时不能通过 ChangeLevel 把主世界进度重置为零。
        if (serverLevel.dimension() == Level.OVERWORLD) {
            PATHS.forEach(code -> storedLevels.put(code, 0));
            setDirty();
        }
        tags.putBoolean(TAG_ZENITH_OPEN, false);
    }
}
