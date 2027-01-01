package com.magicbee.ctnhmana.common.multiblock;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.feature.IMachineLife;
import com.gregtechceu.gtceu.api.machine.feature.IUIMachine;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.MetaMachine;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.machine.multiblock.RecipeMultiblockMachine;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;
import com.gregtechceu.gtceu.api.recipe.ingredient.item.ItemIngredient;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.handler.RecipeHandlerGroup;
import com.gregtechceu.gtceu.api.recipe.modifier.RecipeModifier;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemStackHandler;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.client.render.WishMeteors;
import com.magicbee.ctnhmana.common.gui.WishPanel;
import com.magicbee.ctnhmana.utils.CTNHManaUtils;
import org.jetbrains.annotations.NotNull;

public class WishingWill extends RecipeMultiblockMachine implements IUIMachine, IMachineLife {

    @Persisted
    @DescSynced
    private String selectedPool = WishPool.RUNE_FEAST.id;
    @Persisted
    @DescSynced
    private CompoundTag draws = new CompoundTag();
    @Persisted
    @DescSynced
    private boolean tenfold;
    @Persisted
    @DescSynced
    private int stars;
    @DescSynced
    private long startTick;

    private static final String STAR_KEY = "WishStars";
    @Persisted
    private long drawSeed;

    public WishingWill(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
    }

    public boolean tenfold() {
        return tenfold;
    }

    public void setTenfold(boolean enabled) {
        if (isRemote() || enabled == tenfold || recipeLogic.getLastRecipe() != null) return;
        tenfold = enabled;
        recipeLogic.markLastRecipeDirty();
        recipeLogic.updateTickSubscription();
        markDirty();
    }

    // 先放大输入再由 GT 整批匹配，十连不足十枚时等待，绝不降为单抽或消耗部分许愿蜂。
    public static Component recipeModifier(MetaMachine machine, RecipeHandlerGroup group, GTRecipe recipe) {
        if (!(machine instanceof WishingWill well)) return RecipeModifier.nullWrongType(WishingWill.class, machine);
        recipe.data.putString(WishPool.KEY, well.selected().id);
        var extra = well.selected().extraCost();
        if (!extra.isEmpty()) recipe.inputs.add(ItemRecipeCapability.CAP, ItemIngredient.of(extra));
        if (well.tenfold) CTNHManaUtils.applyParallel(recipe, 10);
        recipe.duration = WishPool.DURATION;
        // 先确定整批产物，GT 在扣料前同时模拟输入和输出。堵塞、重试和重载不会重新抽奖。
        if (well.drawSeed == 0) {
            well.drawSeed = well.getLevel().random.nextLong();
            well.markDirty();
        }
        well.prepareRewards(recipe, 0);
        return null;
    }

    private void prepareRewards(GTRecipe recipe, int existingStars) {
        var pool = WishPool.byId(recipe.data.getString(WishPool.KEY));
        int count = recipe.parallels == 10 ? 10 : 1;
        var random = RandomSource.create(drawSeed);
        int batch = existingStars != 0 ? existingStars : pool.rollBatch(random, draws.getInt(pool.id), count);
        recipe.data.putInt(STAR_KEY, batch);
        for (int i = 0; i < count; i++) {
            for (var stack : pool.reward(random, WishPool.starGroup(batch, i))) {
                recipe.outputs.add(ItemRecipeCapability.CAP, ItemIngredient.of(stack));
            }
        }
    }

    public WishPool selected() {
        return WishPool.byId(selectedPool);
    }

    public int progress() {
        return draws.getInt(selected().id);
    }

    public void select(WishPool pool) {
        if (isRemote() || selected() == pool || recipeLogic.getLastRecipe() != null) return;
        selectedPool = pool.id;
        recipeLogic.markLastRecipeDirty();
        recipeLogic.updateTickSubscription();
        markDirty();
    }

    @Override
    public ModularUI createUI(Player player) {
        return new ModularUI(WishPanel.WIDTH, WishPanel.HEIGHT, this, player).widget(new WishPanel(this));
    }

    @Override
    protected RecipeLogic createRecipeLogic(Object... args) {
        return new RecipeLogic(this) {
            private long nextOutputCheck;

            @Override
            public void findAndHandleRecipe() {
                if (refundLegacyInventory()) super.findAndHandleRecipe();
            }

            @Override
            public void setupRecipe(@NotNull GTRecipe recipe) {
                super.setupRecipe(recipe);
                if (lastRecipe == recipe && isWorking()) {
                    stars = recipe.data.getInt(STAR_KEY);
                    startTick = getLevel().getGameTime();
                    nextOutputCheck = 0;
                    WishingWill.this.markDirty();
                }
            }

            @Override
            public void handleRecipeWorking() {
                // 区块重载时按实际进度校准流星时钟，不额外订阅机器 tick。
                long expected = getLevel().getGameTime() - progress;
                if (Math.abs(startTick - expected) > 2) startTick = expected;
                super.handleRecipeWorking();
            }

            @Override
            public void onRecipeFinish() {
                if (lastRecipe == null) return;
                if (getOffsetTimer() < nextOutputCheck) return;
                // 老存档里的在制配方只记录了星色，没有 GT 物品输出。
                if (lastRecipe.outputs.isEmpty()) {
                    prepareRewards(lastRecipe, stars);
                    WishingWill.this.markDirty();
                }
                var space = RecipeHelper.handleRecipe(getLastGroup(), lastRecipe, IO.OUT, lastRecipe.outputs, true);
                if (!space.isSuccess()) {
                    nextOutputCheck = getOffsetTimer() + 10;
                    setWaiting(space.reason());
                    return;
                }
                var pool = WishPool.byId(lastRecipe.data.getString(WishPool.KEY));
                int count = lastRecipe.parallels == 10 ? 10 : 1;
                // 每批都要重新生成奖励，不复用上一批的运行配方。实际输出交给 GT。
                markLastRecipeDirty();
                super.onRecipeFinish();
                var next = draws.copy();
                next.putInt(pool.id, (draws.getInt(pool.id) + count) % pool.cycle);
                draws = next;
                stars = 0;
                drawSeed = 0;
                WishingWill.this.markDirty();
            }
        };
    }

    // 旧版内部槽只做一次性退还，不挂载为可用的物品能力，也不参与配方匹配。
    private ItemStackHandler legacy;

    @Override
    public void loadCustomPersistedData(@NotNull CompoundTag tag) {
        super.loadCustomPersistedData(tag);
        if (tag.contains("WishRefund", Tag.TAG_COMPOUND)) {
            legacy = new ItemStackHandler();
            legacy.deserializeNBT(tag.getCompound("WishRefund"));
            return;
        }
        for (String key : new String[] { "machineStorage", "dummyOutputStorage" }) {
            var storage = tag.getCompound(key).getCompound("storage");
            for (var entry : storage.getList("Items", Tag.TAG_COMPOUND)) {
                var stack = ItemStack.of((CompoundTag) entry);
                if (stack.isEmpty()) continue;
                if (legacy == null) legacy = new ItemStackHandler(9 + 64);
                int slot = ((CompoundTag) entry).getInt("Slot");
                legacy.setStackInSlot(key.equals("machineStorage") ? slot : slot + 9, stack);
            }
        }
    }

    @Override
    public void saveCustomPersistedData(@NotNull CompoundTag tag, boolean forDrop) {
        super.saveCustomPersistedData(tag, forDrop);
        if (legacy != null && !forDrop) tag.put("WishRefund", legacy.serializeNBT());
    }

    private boolean refundLegacyInventory() {
        if (legacy == null) return true;
        var groups = getRecipeHandlerGroups();
        for (int i = 0; i < legacy.getSlots(); i++) {
            var stack = legacy.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            var refund = getRecipeType().recipeBuilder(CTNHMana.id("wish_refund"))
                    .outputItems(stack.copy()).duration(1).buildRuntime();
            boolean moved = false;
            for (var group : groups) {
                if (!RecipeHelper.handleRecipe(group, refund, IO.OUT, refund.outputs, true).isSuccess()) continue;
                RecipeHelper.handleRecipeIO(group, refund, IO.OUT);
                legacy.setStackInSlot(i, ItemStack.EMPTY);
                markDirty();
                moved = true;
                break;
            }
            if (!moved) return false;
        }
        legacy = null;
        return true;
    }

    @Override
    public void onMachineRemoved() {
        if (legacy != null) clearInventory(legacy);
    }

    public BlockPos getPoolPos() {
        // 图样第 10 排为主控，第 6 排的同层正中为水面。
        return getPos().relative(getFrontFacing().getOpposite(), 4);
    }

    @Override
    public void clientTick() {
        super.clientTick();
        if (stars != 0 && isFormed() && recipeLogic.isWorking()) {
            WishMeteors.emit(this, stars, startTick);
        }
    }
}
