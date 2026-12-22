package com.magicbee.ctnhmana.mixin.minecraft;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BlockEntity.class)
public interface NullDeviceData {

    // Forge 的 getPersistentData 会分配并存档空标签，区块加载只读已有数据。
    @Nullable
    @Accessor(value = "customPersistentData", remap = false)
    CompoundTag ctnhmana$existingData();
}
