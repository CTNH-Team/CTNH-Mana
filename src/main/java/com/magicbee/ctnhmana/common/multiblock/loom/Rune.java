package com.magicbee.ctnhmana.common.multiblock.loom;

import net.minecraft.world.item.Item;

import com.magicbee.ctnhmana.common.item.rune.RuneElementType;

import java.util.function.ObjIntConsumer;

/**
 * 普通编织的单枚成本表。列顺序固定为火、水、风、地、罪，和 UI 一致。
 * 注意风、地顺序与 RuneElementType 的声明不同，仓室通过 LoomItems 显式映射。
 * 同一阶的总成本相同，所以直接用成本作亲和度权重，归一化时公共分母会消掉。
 */
public enum Rune {

    FIRE(1, 1000, 0, 0, 0, 0),
    WATER(1, 0, 1000, 0, 0, 0),
    AIR(1, 0, 0, 1000, 0, 0),
    EARTH(1, 0, 0, 0, 1000, 0),

    SPRING(2, 0, 3000, 2000, 0, 0),
    SUMMER(2, 3500, 0, 1500, 0, 0),
    AUTUMN(2, 0, 0, 2000, 3000, 0),
    WINTER(2, 0, 3500, 0, 1500, 0),
    MANA(2, 1000, 1000, 1000, 1000, 1000),

    LUST(3, 0, 0, 20000, 0, 30000),
    GLUTTONY(3, 0, 0, 0, 20000, 30000),
    GREED(3, 0, 20000, 0, 0, 30000),
    SLOTH(3, 0, 15000, 0, 5000, 30000),
    WRATH(3, 20000, 0, 0, 0, 30000),
    ENVY(3, 0, 15000, 5000, 0, 30000),
    PRIDE(3, 15000, 0, 5000, 0, 30000),

    ASGARD(4, 300000, 0, 200000, 0, 0),
    VANAHEIM(4, 0, 300000, 0, 200000, 0),
    ALFHEIM(4, 0, 200000, 300000, 0, 0),
    MIDGARD(4, 0, 0, 200000, 300000, 0),
    JOETUNHEIM(4, 0, 200000, 0, 300000, 0),
    MUSPELHEIM(4, 350000, 0, 0, 150000, 0),
    NIFLHEIM(4, 0, 350000, 150000, 0, 0),
    NIDAVELLIR(4, 150000, 0, 0, 350000, 0),
    HELHEIM(4, 0, 150000, 0, 0, 350000);

    final int tier;
    final int[] cost;

    Rune(int tier, int fire, int water, int wind, int earth, int sin) {
        this.tier = tier;
        this.cost = new int[] { fire, water, wind, earth, sin };
    }

    public Item result() {
        return LoomItems.result(this);
    }

    public Item essence() {
        return LoomItems.essence(tier);
    }

    /** 只公开抵扣前的非零消耗，展示端无法修改抽取使用的成本数组。 */
    public void forEachCost(ObjIntConsumer<RuneElementType> consumer) {
        for (int i = 0; i < cost.length; i++) {
            if (cost[i] > 0) consumer.accept(LoomItems.ELEMENTS[i], cost[i]);
        }
    }
}
