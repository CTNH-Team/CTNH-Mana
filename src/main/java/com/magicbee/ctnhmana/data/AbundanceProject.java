package com.magicbee.ctnhmana.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** 与器具共鸣共用维度存档。按注册物品统计，改名、附魔等 NBT 差异不产生新种类。 */
public final class AbundanceProject {

    public static final int TYPES = 20;
    public static final int PER_TYPE = 100_000;
    public static final int GOAL = 2_000_000;

    private final Map<Item, Integer> amounts = new LinkedHashMap<>();
    private final Runnable dirty;
    private boolean started;
    private int total;

    AbundanceProject(Runnable dirty) {
        this.dirty = dirty;
    }

    public void start() {
        started = true;
        dirty.run();
    }

    public boolean started() {
        return started;
    }

    public int total() {
        return total;
    }

    public Map<Item, Integer> amounts() {
        return Collections.unmodifiableMap(amounts);
    }

    public boolean complete() {
        return total >= GOAL && amounts.size() >= TYPES;
    }

    // 模拟插入和实际结算共用限额。只计入本次确实能收下的部分，跨仓室同步生效。
    public int offer(Item item, int count, boolean simulate) {
        if (!started || count <= 0) return 0;
        int accepted = Math.min(count, Math.min(GOAL - total, PER_TYPE - amounts.getOrDefault(item, 0)));
        if (!simulate && accepted > 0) {
            amounts.merge(item, accepted, Integer::sum);
            total += accepted;
            dirty.run();
        }
        return accepted;
    }

    CompoundTag save() {
        var tag = new CompoundTag();
        tag.putBoolean("Started", started);
        var entries = new ListTag();
        amounts.forEach((item, count) -> {
            var entry = new ItemStack(item).save(new CompoundTag());
            entry.putInt("Offered", count);
            entries.add(entry);
        });
        tag.put("Ingots", entries);
        return tag;
    }

    void load(CompoundTag tag) {
        started = tag.getBoolean("Started");
        for (var element : tag.getList("Ingots", Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) element;
            var stack = ItemStack.of(entry);
            if (stack.isEmpty()) continue;
            int count = Math.min(entry.getInt("Offered"), Math.min(PER_TYPE, GOAL - total));
            if (count > 0 && amounts.putIfAbsent(stack.getItem(), count) == null) total += count;
        }
    }
}
