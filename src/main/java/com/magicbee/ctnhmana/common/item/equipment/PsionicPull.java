package com.magicbee.ctnhmana.common.item.equipment;

import com.gregtechceu.gtceu.api.item.tool.GTToolType;
import com.gregtechceu.gtceu.common.data.GTMaterialItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.Tags;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.function.BiConsumer;
import java.util.function.Predicate;

/** 各级灵能牵引共用范围扫描、破坏和掉落结算。 */
public final class PsionicPull {

    @Key("ctnhmana.arcane_wand.psionic_pull_info")
    @CN("挖掘以自身为中心的 7×7×7 范围内所有矿石，获得 7 倍掉落。")
    @EN("Mine all ores in a 7×7×7 cube centered on you for 7× the usual drops.")
    public static Lang info;

    @Key("ctnhmana.arcane_wand.no_ores")
    @CN("周围没有可开采的矿石")
    @EN("No mineable ores nearby")
    public static Lang noOres;

    private PsionicPull() {}

    static Component description() {
        return info.translate();
    }

    static boolean mine(ServerPlayer player, int multiplier, int size) {
        var level = player.serverLevel();
        return harvest(player, player.blockPosition(), size, false, state -> state.is(Tags.Blocks.ORES),
                (pos, drop) -> {
                    long remaining = (long) drop.getCount() * multiplier;
                    while (remaining > 0) {
                        int count = (int) Math.min(remaining, drop.getMaxStackSize());
                        Block.popResource(level, pos, drop.copyWithCount(count));
                        remaining -= count;
                    }
                });
    }

    /** 两种法术共用破坏权限和掉落表，只在方块成功移除后交给各自的掉落处理器。 */
    static boolean harvest(ServerPlayer player, BlockPos center, int size, boolean loadChunks,
                           Predicate<BlockState> matches, BiConsumer<BlockPos, ItemStack> collect) {
        var level = player.serverLevel();
        var mode = player.gameMode.getGameModeForPlayer();
        // 与数字矿机使用相同的镐和矿石标签，不附加时运或精准采集。
        var pickaxe = GTMaterialItems.TOOL_ITEMS.get(GTMaterials.Neutronium, GTToolType.PICKAXE).get().get();
        boolean mined = false;
        // 偶数边长按玩家所在格的负方向多取一格，12 格对应 [-6, 5]。
        int min = -size / 2;
        int max = min + size - 1;
        for (var cursor : BlockPos.betweenClosed(center.offset(min, min, min), center.offset(max, max, max))) {
            if (level.isOutsideBuildHeight(cursor) || !level.getWorldBorder().isWithinBounds(cursor) ||
                    (!loadChunks && !level.hasChunkAt(cursor)))
                continue;
            var state = level.getBlockState(cursor);
            if (!matches.test(state) || state.getDestroySpeed(level, cursor) < 0 ||
                    state.hasBlockEntity() || level.getBlockEntity(cursor) != null)
                continue;

            // 迭代器复用坐标，交给领地保护等事件监听器前先固定位置。
            var pos = cursor.immutable();
            if (!level.mayInteract(player, pos) || player.blockActionRestricted(level, pos, mode) ||
                    ForgeHooks.onBlockBreakEvent(level, mode, player, pos) == -1 ||
                    level.getBlockState(pos) != state)
                continue;

            // 沿用大型数字矿机的掉落上下文。玩家采掘钩子可能在倍率结算前把原始掉落送入背包。
            var loot = new LootParams.Builder(level)
                    .withParameter(LootContextParams.BLOCK_STATE, state)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atLowerCornerOf(pos))
                    .withParameter(LootContextParams.TOOL, pickaxe);
            var drops = state.getDrops(loot);
            // 只抽取一次掉落表，不再触发原版掉落。
            if (drops.isEmpty() || !level.destroyBlock(pos, false, player)) continue;
            mined = true;
            for (var drop : drops) {
                if (!drop.isEmpty()) collect.accept(pos, drop);
            }
        }
        return mined;
    }
}
