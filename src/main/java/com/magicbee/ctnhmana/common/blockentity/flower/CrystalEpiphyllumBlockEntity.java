package com.magicbee.ctnhmana.common.blockentity.flower;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import com.magicbee.ctnhmana.common.blockentity.FlowerBoxBlockEntity;
import com.magicbee.ctnhmana.registry.CMItems;
import com.magicbee.ctnhmana.registry.CMParticleTypes;
import org.jetbrains.annotations.Nullable;
import vazkii.botania.api.block_entity.GeneratingFlowerBlockEntity;
import vazkii.botania.api.block_entity.RadiusDescriptor;
import vazkii.botania.api.mana.ManaPool;

public final class CrystalEpiphyllumBlockEntity extends GeneratingFlowerBlockEntity {

    private static final int DURATION = 20 * 20;
    private static final int RADIUS = 2;
    private int ticksLeft;
    private boolean activeCrystal;

    public CrystalEpiphyllumBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public int getMaxMana() {
        return 1_200_000;
    }

    @Override
    public int getColor() {
        return 0x85F3FF;
    }

    @Override
    public RadiusDescriptor getRadius() {
        return RadiusDescriptor.Rectangle.square(getBlockPos(), RADIUS);
    }

    @Override
    public boolean isOvergrowthAffected() {
        return false;
    }

    @Override
    public @Nullable BlockPos findClosestTarget() {
        return null;
    }

    @Override
    public boolean wouldBeValidBinding(@Nullable BlockPos pos) {
        return false;
    }

    @Override
    public void emptyManaIntoCollector() {
        // 只在碎裂时向一个魔力池释放，产魔期间不向发射器输送。
    }

    @Override
    public void tickFlower() {
        super.tickFlower();
        if (!(level instanceof ServerLevel server) || isRemoved()) return;
        if (ticksLeft == 0) {
            if (ticksExisted % 5 != 1 || !consumeCrystal(server)) return;
            ticksLeft = DURATION;
        }

        addMana((activeCrystal ? 640_000 : 480_000) / DURATION);
        if (--ticksLeft == 0) {
            shatter(server);
        } else if (ticksLeft == DURATION - 1 || ticksLeft % 20 == 0) {
            sync();
        }
    }

    private boolean consumeCrystal(ServerLevel server) {
        var area = new AABB(getBlockPos()).inflate(1);
        for (var entity : server.getEntitiesOfClass(ItemEntity.class, area, ItemEntity::isAlive)) {
            ItemStack stack = entity.getItem();
            if (!stack.is(CMItems.GLIMMERING_MANA_CRYSTAL.get()) &&
                    !stack.is(CMItems.ACTIVE_GLIMMERING_MANA_CRYSTAL.get()))
                continue;

            activeCrystal = stack.is(CMItems.ACTIVE_GLIMMERING_MANA_CRYSTAL.get());
            if (stack.getCount() == 1) entity.discard();
            else entity.setItem(stack.copyWithCount(stack.getCount() - 1));
            return true;
        }
        return false;
    }

    private void shatter(ServerLevel server) {
        BlockPos center = getBlockPos();
        var box = FlowerBoxBlockEntity.host(this);
        if (box != null) {
            // 花格箱会在本次 tick 结束时吸收最后一份魔力，再移除花朵。
            box.wither(ItemStack.EMPTY);
        } else {
            fillPool(server, center);
            server.removeBlock(center, false);
        }
        server.sendParticles(CMParticleTypes.CRYSTAL_EPIPHYLLUM_BURST.get(),
                center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5, 1, 0, 0, 0, 0);
        server.playSound(null, center, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 1, 1);
    }

    private void fillPool(ServerLevel server, BlockPos center) {
        ManaPool target = null;
        int mostSpace = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -RADIUS, -RADIUS),
                center.offset(RADIUS, RADIUS, RADIUS))) {
            if (!server.hasChunkAt(pos) || !(server.getBlockEntity(pos) instanceof ManaPool pool) || pool.isFull()) {
                continue;
            }
            int space = pool.getMaxMana() - pool.getCurrentMana();
            if (space > mostSpace) {
                target = pool;
                mostSpace = space;
            }
        }
        if (target != null) target.receiveMana(Math.min(getMana(), mostSpace));
    }

    @Override
    public void writeToPacketNBT(CompoundTag tag) {
        super.writeToPacketNBT(tag);
        tag.putInt("ticksLeft", ticksLeft);
        tag.putBoolean("activeCrystal", activeCrystal);
    }

    @Override
    public void readFromPacketNBT(CompoundTag tag) {
        super.readFromPacketNBT(tag);
        ticksLeft = tag.getInt("ticksLeft");
        activeCrystal = tag.getBoolean("activeCrystal");
    }
}
