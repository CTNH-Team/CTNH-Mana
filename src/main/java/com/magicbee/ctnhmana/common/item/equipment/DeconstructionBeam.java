package com.magicbee.ctnhmana.common.item.equipment;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.Tags;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.networking.packets.DeconstructionBeamPacket;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.ArrayList;
import java.util.List;

import static com.lowdragmc.lowdraglib.networking.LDLNetworking.NETWORK;

public final class DeconstructionBeam {

    private static final int RANGE = 256;
    private static final int MULTIPLIER = 3;

    @CN("发射一道可以加载沿途区块的光束，其命中时会挖掘 5×5×5 范围内的石头和矿石，将三倍掉落压缩进物质球，掉落在你身旁。光束最多持续 %s 格")
    @EN("Fire a beam that loads chunks along its path. On impact, it mines stone and ores in a 5×5×5 area and packs triple drops into a Matter Orb that lands beside you. The beam travels up to %s blocks.")
    public static Lang beamInfo;

    private DeconstructionBeam() {}

    static Component description() {
        return beamInfo.translate(RANGE);
    }

    static boolean cast(ServerPlayer player) {
        var level = player.serverLevel();
        var start = player.getEyePosition();
        var end = start.add(player.getLookAngle().scale(RANGE));
        // 服务端射线沿途读取方块时按需加载区块，遇到第一个碰撞面即停止，不保留强加载票。
        var hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        NETWORK.sendToTrackingChunk(new DeconstructionBeamPacket(start, hit.getLocation()),
                level.getChunkAt(player.blockPosition()));
        level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.8f);
        // 发射本身就会加载区块，未命中或没有可采方块时也正常结算能量和冷却。
        if (hit.getType() != HitResult.Type.BLOCK || !level.getWorldBorder().isWithinBounds(hit.getBlockPos())) {
            return true;
        }

        var drops = new ArrayList<ItemStack>();
        PsionicPull.harvest(player, hit.getBlockPos(), 5, true, DeconstructionBeam::canMine,
                (pos, drop) -> merge(drops, drop));
        if (drops.isEmpty()) return true;

        var orb = new ItemEntity(level, player.getX(), player.getY() + 0.5, player.getZ(),
                CompressionOrbItem.pack(drops), 0, 0.08, 0);
        orb.setTarget(player.getUUID());
        orb.setNoPickUpDelay();
        if (!level.addFreshEntity(orb)) player.getInventory().placeItemBackInInventory(orb.getItem());
        return true;
    }

    private static boolean canMine(BlockState state) {
        return state.is(Tags.Blocks.ORES) || state.is(Tags.Blocks.STONE) ||
                state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER) ||
                state.is(Tags.Blocks.END_STONES);
    }

    private static void merge(List<ItemStack> drops, ItemStack drop) {
        int count = drop.getCount() * MULTIPLIER;
        for (var stored : drops) {
            if (ItemStack.isSameItemSameTags(stored, drop)) {
                stored.grow(count);
                return;
            }
        }
        drops.add(drop.copyWithCount(count));
    }
}
