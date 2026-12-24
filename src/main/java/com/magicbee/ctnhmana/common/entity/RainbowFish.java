package com.magicbee.ctnhmana.common.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cod;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import com.magicbee.ctnhmana.registry.CMItems;

/** 沿用鳕鱼的集群、避敌与捕捉逻辑，使用自己的鱼桶保留物种。 */
public class RainbowFish extends Cod {

    public RainbowFish(EntityType<? extends RainbowFish> type, Level level) {
        super(type, level);
    }

    @Override
    public ItemStack getBucketItemStack() {
        return CMItems.RAINBOW_FISH_BUCKET.asStack();
    }
}
