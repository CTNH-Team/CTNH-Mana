package com.magicbee.ctnhmana.common.blockentity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import org.jetbrains.annotations.Nullable;
import vazkii.botania.api.BotaniaForgeCapabilities;
import vazkii.botania.api.mana.ManaPool;
import vazkii.botania.api.mana.ManaReceiver;
import vazkii.botania.api.mana.spark.ManaSpark;
import vazkii.botania.api.mana.spark.SparkAttachable;
import vazkii.botania.api.mana.spark.SparkHelper;
import vazkii.botania.common.block.block_entity.BotaniaBlockEntity;
import vazkii.botania.common.crafting.BotaniaRecipeTypes;
import vazkii.botania.common.handler.BotaniaSounds;
import vazkii.botania.common.lib.BotaniaTags;

import java.util.List;

public class ElvenPlateBlockEntity extends BotaniaBlockEntity implements ManaReceiver, SparkAttachable {

    public static final int CAPACITY = 5_000_000;
    private LazyOptional<ElvenPlateBlockEntity> receiver = LazyOptional.of(() -> this);
    private int stored;
    // 已投入的魔力单独计量，允许古明地眼等超过储量上限的配方继续从外部补充。
    private int paid;
    private int required;
    private int lastSignal;

    public ElvenPlateBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ElvenPlateBlockEntity plate) {
        if (!(level instanceof ServerLevel server)) return;
        plate.craft(server, pos);
        if (!plate.isFull() && (level.getGameTime() + pos.asLong()) % 10 == 0) {
            plate.requestMana(level, pos);
        }
        int signal = plate.signal();
        if (signal != plate.lastSignal) {
            plate.lastSignal = signal;
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
    }

    // 基座与泰拉凝聚板一致。Botania 原多方块校验还限定了顶层方块，故这里只检查下层。
    private boolean validBase(Level level, BlockPos pos) {
        if (!level.hasChunksAt(pos.offset(-1, -1, -1), pos.offset(1, -1, 1))) return false;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                var tag = (x + z) % 2 == 0 ? BotaniaTags.Blocks.TERRA_PLATE_BASE : Tags.Blocks.STORAGE_BLOCKS_LAPIS;
                if (!level.getBlockState(pos.offset(x, -1, z)).is(tag)) return false;
            }
        }
        return true;
    }

    private void craft(ServerLevel level, BlockPos pos) {
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos),
                item -> item.isAlive() && !item.getItem().isEmpty());
        if (drops.isEmpty() || !validBase(level, pos)) {
            cancelCraft();
            return;
        }
        // 与泰拉凝聚板一样，每件材料占一个配方槽，整板最多 64 件。
        int count = 0;
        for (var drop : drops) {
            if (drop.getItem().getCount() > 64 - count) {
                cancelCraft();
                return;
            }
            count += drop.getItem().getCount();
        }
        var input = new SimpleContainer(count);
        int slot = 0;
        Player crafter = null;
        int youngest = Integer.MAX_VALUE;
        for (var drop : drops) {
            if (drop.getOwner() instanceof Player owner && drop.getAge() < youngest) {
                crafter = owner;
                youngest = drop.getAge();
            }
            for (int i = 0; i < drop.getItem().getCount(); i++) {
                input.setItem(slot++, drop.getItem().copyWithCount(1));
            }
        }
        var recipe = level.getRecipeManager().getRecipeFor(BotaniaRecipeTypes.TERRA_PLATE_TYPE, input, level)
                .orElse(null);
        if (recipe == null || recipe.getMana() < 0) {
            cancelCraft();
            return;
        }
        int cost = recipe.getMana();
        if (required != cost) {
            cancelCraft();
            required = cost;
            setChanged();
        }
        int used = Math.min(cost - paid, stored);
        if (used > 0) {
            stored -= used;
            paid += used;
            setChanged();
        }
        if (paid < cost) {
            if (paid > 0 && level.getGameTime() % 4 == 0) {
                double angle = level.getGameTime() * 0.12;
                double radius = 0.8 - 0.6 * paid / cost;
                for (int side : new int[] { -1, 1 }) {
                    level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5 + side * radius * Math.cos(angle),
                            pos.getY() + 0.3, pos.getZ() + 0.5 + side * radius * Math.sin(angle), 1, 0, 0, 0, 0.01);
                }
            }
            return;
        }

        var result = recipe.assemble(input, level.registryAccess());
        if (result.isEmpty()) return;
        var output = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, result);
        output.setDeltaMovement(Vec3.ZERO);
        if (!level.addFreshEntity(output)) return;
        drops.forEach(Entity::discard);
        // 只在产物成功生成后结算一次，返还额按配方总消耗向下取整。
        stored = Math.min(CAPACITY, stored + paid / 5);
        paid = required = 0;
        setChanged();
        if (crafter != null) {
            crafter.triggerRecipeCrafted(recipe, List.of(result));
            result.onCraftedBy(level, crafter, result.getCount());
        }
        level.sendParticles(ParticleTypes.WITCH, output.getX(), output.getY(), output.getZ(), 32, 0.35, 0.1, 0.35,
                0.08);
        level.playSound(null, pos, BotaniaSounds.terrasteelCraft, SoundSource.BLOCKS, 1, 1);
    }

    private void cancelCraft() {
        if (required == 0) return;
        // 取消时只回收已投入的本金，不触发完成返还，储备不得突破上限。
        stored += Math.min(CAPACITY - stored, paid);
        required = paid = 0;
        setChanged();
    }

    private void requestMana(Level level, BlockPos pos) {
        var spark = getAttachedSpark();
        if (spark == null) return;
        for (var source : SparkHelper.getSparksAround(level, pos.getX() + 0.5, pos.getY() + 0.5,
                pos.getZ() + 0.5, spark.getNetwork())) {
            if (source != spark && source.getAttachedManaReceiver() instanceof ManaPool) source.registerTransfer(spark);
        }
    }

    public int signal() {
        return (int) (15L * (required > 0 ? paid : stored) / (required > 0 ? required : CAPACITY));
    }

    public int paidMana() {
        return paid;
    }

    public int requiredMana() {
        return required;
    }

    @Override
    public void writePacketNBT(CompoundTag tag) {
        tag.putInt("Mana", stored);
        tag.putInt("Paid", paid);
        tag.putInt("Required", required);
    }

    @Override
    public void readPacketNBT(CompoundTag tag) {
        stored = Mth.clamp(tag.getInt("Mana"), 0, CAPACITY);
        required = Math.max(0, tag.getInt("Required"));
        paid = Mth.clamp(tag.getInt("Paid"), 0, required);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if (cap == BotaniaForgeCapabilities.MANA_RECEIVER || cap == BotaniaForgeCapabilities.SPARK_ATTACHABLE) {
            return receiver.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        receiver.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        receiver = LazyOptional.of(() -> this);
    }

    @Override
    public Level getManaReceiverLevel() {
        return level;
    }

    @Override
    public BlockPos getManaReceiverPos() {
        return worldPosition;
    }

    @Override
    public int getCurrentMana() {
        return stored;
    }

    @Override
    public void receiveMana(int mana) {
        int next = (int) Math.max(0, Math.min(CAPACITY, (long) stored + mana));
        if (next != stored) {
            stored = next;
            setChanged();
        }
    }

    @Override
    public boolean isFull() {
        return stored >= CAPACITY;
    }

    @Override
    public boolean canReceiveManaFromBursts() {
        return !isFull();
    }

    @Override
    public boolean canAttachSpark(ItemStack stack) {
        return true;
    }

    @Override
    public int getAvailableSpaceForMana() {
        return CAPACITY - stored;
    }

    @Override
    public boolean areIncomingTranfersDone() {
        return isFull();
    }

    @Nullable
    @Override
    public ManaSpark getAttachedSpark() {
        if (level == null) return null;
        var sparks = level.getEntitiesOfClass(Entity.class, new AABB(worldPosition.above()),
                entity -> entity instanceof ManaSpark && entity.isAlive());
        return sparks.size() == 1 ? (ManaSpark) sparks.get(0) : null;
    }
}
