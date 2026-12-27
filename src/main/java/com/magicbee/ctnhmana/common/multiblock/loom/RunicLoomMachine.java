package com.magicbee.ctnhmana.common.multiblock.loom;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.gui.fancy.FancyMachineUIWidget;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.multiblock.RecipeElectricMultiblockMachine;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.recipe.RecipeHelper;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;

import net.minecraft.world.entity.player.Player;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.registry.CMItems;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** 万象符文锻刻者。只有抽取和特殊扣费需要定制，GT 负责空无符文、供电、进度与成品存档。 */
public final class RunicLoomMachine extends RecipeElectricMultiblockMachine {

    @Persisted
    int parallelLimit = RuneDraw.MAX;
    // 默认不消耗灵魄。五项分别是整批投入上限，不随并行数相乘。
    @Persisted
    int[] catalystLimits = new int[5];
    // 输出堵塞时重试同一随机序列。只有成功提交一批后才更新种子。
    @Persisted
    private long drawSeed;

    public RunicLoomMachine(IMachineBlockEntity holder) {
        super(holder);
    }

    @Override
    protected RecipeLogic createRecipeLogic(Object... args) {
        return new LoomLogic(this);
    }

    @Override
    public boolean keepSubscribing() {
        // 中介仓通过森林法杖网络充能，不一定触发普通输入总线通知。空闲时低频轮询。
        return true;
    }

    int parallel() {
        // 机器等级设定每级并行倍率，输入功率是实际硬上限。配方本身永远按 ULV 的 7 EU/t/并行运行。
        int voltageLimit = 4 << Math.min(9, tier);
        return (int) Math.min(Math.min(parallelLimit, voltageLimit), energyContainer.getTotalEUt() / 7);
    }

    private GTRecipe blankProbe() {
        return getRecipeType().recipeBuilder(CTNHMana.id("loom_blank"))
                .inputItems(CMItems.EMPTY_RUNE.get()).duration(100).EUt(7).buildRuntime();
    }

    int previewLimit() {
        int max = parallel();
        if (max == 0) return 0;
        var probe = blankProbe();
        for (var group : getRecipeHandlerGroups()) {
            int blanks = ItemRecipeCapability.CAP.getMaxParallelByInput(group, probe, max, false);
            if (blanks > 0) return blanks;
        }
        return 0;
    }

    record Stock(List<SpiritCatalystHatch> hatches, List<ElementEnergyHatch> sources, int[] items, long[] energy,
                 int[] catalysts) {

        void commit(RuneDraw draw) {
            // 预扣时已经校验了五个总余额。真实扣款按仓室逐个扣，避免同类多仓重复付款。
            long[] remaining = draw.debit.clone();
            for (var source : sources) source.drain(remaining);
            // 精魄与灵魄各只有一张全机账单。每个仓扣掉它能提供的部分，余量交给下一个仓。
            int[] remainingItems = new int[9];
            System.arraycopy(draw.used, 0, remainingItems, 0, 4);
            System.arraycopy(draw.catalysts, 0, remainingItems, 4, 5);
            for (var hatch : hatches) hatch.consume(remainingItems);
        }
    }

    void adjustCatalystLimit(int element, int delta) {
        // 只有调节按钮需要计算仓容。拆仓时保留原设定，减号仍可逐步调低。
        int current = catalystLimits[element];
        int capacity = 0;
        for (var part : getParts()) {
            if (part instanceof SpiritCatalystHatch hatch) capacity += hatch.capacity();
        }
        catalystLimits[element] = Math.max(0, Math.min(current + delta, Math.max(current, capacity)));
    }

    Stock snapshot() {
        List<SpiritCatalystHatch> hatches = new ArrayList<>();
        int[] items = new int[9];
        List<ElementEnergyHatch> sources = new ArrayList<>();
        long[] energy = new long[5];
        if (isFormed()) {
            for (var part : getParts()) {
                if (part instanceof SpiritCatalystHatch inventory) {
                    inventory.collect(items);
                    hatches.add(inventory);
                }
                if (part instanceof ElementEnergyHatch source) {
                    source.collect(energy);
                    sources.add(source);
                }
            }
        }
        // 面板设置的是全机每轮上限，先汇总再截断，避免仓数改变灵魄配比。
        int[] catalysts = new int[5];
        for (int e = 0; e < 5; e++) catalysts[e] = Math.min(items[4 + e], catalystLimits[e]);
        return new Stock(hatches, sources, items, energy, catalysts);
    }

    @Override
    public ModularUI createUI(Player player) {
        int width = LoomPanel.WIDTH + 14;
        int height = LoomPanel.HEIGHT + 100;
        return new ModularUI(width, height, this, player).widget(new FancyMachineUIWidget(this, width, height));
    }

    @Override
    public Widget createUIWidget() {
        return new LoomPanel(this);
    }

    private static final class LoomLogic extends RecipeLogic {

        private final RunicLoomMachine loom;
        private long nextSearch;

        LoomLogic(RunicLoomMachine loom) {
            super(loom);
            this.loom = loom;
        }

        @Override
        public void findAndHandleRecipe() {
            if (!isIdle() || !loom.isWorkLogicAvailable() || loom.getOffsetTimer() < nextSearch) return;
            nextSearch = loom.getOffsetTimer() + 10;
            failureReasonsMap.clear();
            int limit = loom.parallel();
            if (limit <= 0) return;
            var stock = loom.snapshot();
            if (stock.hatches.isEmpty()) return;
            int[] items = stock.items;
            limit = Math.min(limit, items[0] + items[1] + items[2] + items[3]);
            if (limit == 0) return;

            // 使用 GT 的输入模拟统计空无符文，兼容 ME 总线和分组输入。催化仓不参加普通配方匹配。
            var blank = CMItems.EMPTY_RUNE.get();
            var probe = loom.blankProbe();
            for (var group : loom.getRecipeHandlerGroups()) {
                int slots = ItemRecipeCapability.CAP.getMaxParallelByInput(group, probe, limit, false);
                if (slots <= 0) continue;
                if (loom.drawSeed == 0) {
                    loom.drawSeed = loom.getLevel().getRandom().nextLong();
                    loom.markDirty();
                }
                var draw = new RuneDraw(stock.energy, stock.catalysts);
                draw.run(items, slots, new Random(loom.drawSeed));
                if (draw.count == 0) return;

                // 动态配方包含已经选定的全部产物。绝不再套用普通超频或 GT 并行修改器。
                var builder = loom.getRecipeType().recipeBuilder(CTNHMana.id("mixed_runes"))
                        .inputItems(blank, draw.count).duration(draw.ticks).EUt(7, draw.count);
                draw.outputs.forEach((r, n) -> builder.outputItems(LoomItems.result(r), n));
                var recipe = builder.buildRuntime();
                recipe.parallels = draw.count;
                recipe.data.putIntArray("RuneTiers", draw.used);
                var check = checkRecipe(recipe, group);
                if (!check.isSuccess()) {
                    failureReasonsMap.put(recipe.id, check.reason());
                    continue;
                }
                lastGroup = group;
                lastGroupColor = group.getColor();
                lastOriginRecipe = null;
                setupRecipe(recipe);
                // 只有 GT 确认普通输入成功且进入运行状态，才提交同一服务端调用中的仓室快照。
                if (lastRecipe == recipe && isWorking()) {
                    stock.commit(draw);
                    loom.drawSeed = loom.getLevel().getRandom().nextLong();
                    loom.markDirty();
                }
                return;
            }
        }

        @Override
        public void onRecipeFinish() {
            // 开工后输出总线可能被填满。保留完成的配方，不重新抽取，也不继续扣电。
            if (lastRecipe != null) {
                if (loom.getOffsetTimer() < nextSearch) return;
                var space = RecipeHelper.handleRecipe(getLastGroup(), lastRecipe, IO.OUT, lastRecipe.outputs, true);
                if (!space.isSuccess()) {
                    nextSearch = loom.getOffsetTimer() + 10;
                    setWaiting(space.reason());
                    return;
                }
            }
            // 禁止 GT 直接复用上一批产物，否则第二轮会跳过抽取和催化仓扣费。读档后亦生效。
            markLastRecipeDirty();
            super.onRecipeFinish();
        }
    }
}
