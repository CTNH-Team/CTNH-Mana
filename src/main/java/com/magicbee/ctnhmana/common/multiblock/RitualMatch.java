package com.magicbee.ctnhmana.common.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

import com.magicbee.ctnhmana.common.blockentity.RuneStandBlockEntity;
import com.magicbee.ctnhmana.data.recipe.ElementRitualRecipes;
import com.magicbee.ctnhmana.data.recipe.ElementRitualRecipes.Ritual;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public record RitualMatch(Ritual recipe, Map<RuneStandBlockEntity, Integer> sources, Map<Ingredient, Integer> missing) {

    // 同一核心可对应多种仪式。共用一次支架扫描，优先选择材料、元素都齐全的配方。
    @Nullable
    public static RitualMatch find(Level level, BlockPos center, ItemStack core, Predicate<Ritual> powered) {
        var candidates = ElementRitualRecipes.ALL.stream()
                .filter(r -> core.is(r.core().getItem()) && core.getCount() >= r.core().getCount())
                .toList();
        if (candidates.isEmpty()) return null;
        var stands = new ArrayList<RuneStandBlockEntity>();
        for (var pos : BlockPos.betweenClosed(center.offset(-4, -4, -4), center.offset(4, 4, 4))) {
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof RuneStandBlockEntity stand &&
                    !stand.rune().isEmpty())
                stands.add(stand);
        }
        RitualMatch best = null;
        double bestRatio = -1;
        for (var recipe : candidates) {
            var match = matchItems(stands, recipe);
            if (match.missing.isEmpty() && powered.test(recipe)) return match;
            // 未满足时按备料比例决定连线和缺料提示，平局沿用注册顺序。
            int total = recipe.offerings().stream().mapToInt(ElementRitualRecipes.Offering::count).sum();
            double ratio = total == 0 ? 1 :
                    (double) match.sources.values().stream().mapToInt(Integer::intValue).sum() / total;
            if (ratio > bestRatio) {
                best = match;
                bestRatio = ratio;
            }
        }
        return best;
    }

    private static RitualMatch matchItems(List<RuneStandBlockEntity> stands, Ritual recipe) {
        Map<Ingredient, Integer> remaining = new LinkedHashMap<>();
        Map<RuneStandBlockEntity, Integer> sources = new LinkedHashMap<>();
        // 具体物品优先于标签材料。同一支架供给多个需求时扣除已分配数量。
        for (var entry : recipe.offerings()) {
            int need = entry.count();
            for (var stand : stands) {
                if (!entry.ingredient().test(stand.rune())) continue;
                int used = sources.getOrDefault(stand, 0);
                int amount = stand.extract(used + need, true).getCount() - used;
                if (amount <= 0) continue;
                sources.put(stand, used + amount);
                need -= amount;
                if (need == 0) break;
            }
            if (need > 0) remaining.put(entry.ingredient(), need);
        }
        return new RitualMatch(recipe, sources, remaining);
    }
}
