package com.magicbee.ctnhmana.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/** 所有维度只读写主世界这一份记录。同一玩家的同一技能跨法杖共享冷却。 */
public final class ArcaneWandData extends SavedData {

    private final CompoundTag players;
    private final CompoundTag personalUnlocks;
    private long globalUnlocks;

    private ArcaneWandData(CompoundTag tag) {
        players = tag.getCompound("Players");
        personalUnlocks = tag.getCompound("PersonalUnlocks");
        globalUnlocks = tag.getLong("GlobalUnlocks");
    }

    public static ArcaneWandData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(ArcaneWandData::new,
                () -> new ArcaneWandData(new CompoundTag()), "ctnhmana_arcane_wands");
    }

    /** 绑定新杖时保留旧杖已经写入的冷却截止时间。 */
    public void bind(UUID owner) {
        String key = owner.toString();
        if (!players.contains(key)) {
            players.put(key, new CompoundTag());
            setDirty();
        }
    }

    /** 使用游戏总时间，不受睡觉和调整昼夜影响。 */
    public long remaining(UUID owner, String skill, long now) {
        return Math.max(0L, players.getCompound(owner.toString()).getLong(skill) - now);
    }

    public void startCooldown(UUID owner, String skill, long until) {
        bind(owner);
        players.getCompound(owner.toString()).putLong(skill, until);
        setDirty();
    }

    /** 玩家条目只保存技能冷却。清空时保留绑定记录及独立的配置解锁次数。 */
    public void finishCooldowns(UUID owner) {
        players.put(owner.toString(), new CompoundTag());
        setDirty();
    }

    // 每把杖在确认时记住当前次数。箱内、离线和跨维度的法杖无需遍历即可在取出后解锁。
    public long unlockVersion(UUID owner) {
        return globalUnlocks + personalUnlocks.getLong(owner.toString());
    }

    public void unlockWands(UUID owner) {
        String key = owner.toString();
        personalUnlocks.putLong(key, personalUnlocks.getLong(key) + 1);
        setDirty();
    }

    public void unlockAllWands() {
        globalUnlocks++;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("Players", players.copy());
        tag.put("PersonalUnlocks", personalUnlocks.copy());
        tag.putLong("GlobalUnlocks", globalUnlocks);
        return tag;
    }
}
