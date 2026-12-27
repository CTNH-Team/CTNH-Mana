package com.magicbee.ctnhmana.common.blockentity;

import com.gregtechceu.gtceu.api.machine.MetaMachine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.hollingsworth.arsnouveau.api.client.ITooltipProvider;
import com.magicbee.ctnhmana.common.flowerbox.FlowerElements;
import com.magicbee.ctnhmana.common.item.rune.RuneElementType;
import com.magicbee.ctnhmana.common.multiblock.ElementRitualAltar;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;
import vazkii.botania.api.block.WandBindable;
import vazkii.botania.common.block.block_entity.BotaniaBlockEntity;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;

public class ElementRelayBlockEntity extends BotaniaBlockEntity
                                     implements ITooltipProvider, WandBindable, ElementReceiver {

    public static final int CAPACITY = 100_000_000;
    private static final int LINK_RANGE = 15;
    @CN("未储存元素")
    @EN("No element stored")
    public static Lang empty;

    @CN("输出至 [%s, %s, %s]")
    @EN("Output to [%s, %s, %s]")
    public static Lang destination;
    @CN("请选择 15 格以内的中继节点或元素能量中介仓")
    @EN("Select a relay or elemental energy hatch within 15 blocks.")
    public static Lang invalidTarget;
    @CN("无法绑定，元素传输会形成回路")
    @EN("Cannot bind relays in a loop.")
    public static Lang loop;
    @CN("下游区块未加载，暂时无法检查传输回路")
    @EN("Load the downstream relays before linking so the route can be checked.")
    public static Lang unloaded;

    private BlockPos output;
    private RuneElementType element;
    private int stored;
    private RuneElementType filter;

    // 自动模式按首笔输入定型，锁定模式即使耗尽也保留指定属性。
    public void cycleFilter() {
        if (stored != 0 || level == null || level.isClientSide) return;
        var types = RuneElementType.values();
        int next = filter == null ? 0 : filter.ordinal() + 1;
        element = filter = next == types.length ? null : types[next];
        changed();
    }

    public ElementRelayBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Nullable
    public RuneElementType element() {
        return element;
    }

    public int stored() {
        return stored;
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, 0.5, 0);
    }

    private static boolean inRange(BlockPos from, BlockPos to) {
        return !from.equals(to) && from.distSqr(to) <= LINK_RANGE * LINK_RANGE;
    }

    @Override
    public boolean canSelect(Player player, ItemStack wand, BlockPos pos, Direction side) {
        return player.mayUseItemAt(pos, side, wand);
    }

    @Override
    @Nullable
    public BlockPos getBinding() {
        return output;
    }

    @Override
    public boolean bindTo(Player player, ItemStack wand, BlockPos pos, Direction side) {
        if (level == null) return false;
        var receiver = inRange(worldPosition, pos) ? ElementReceiver.at(level, pos) : null;
        if (receiver == null) {
            if (!level.isClientSide) player.displayClientMessage(invalidTarget.translate(), true);
            return false;
        }
        if (!pos.equals(output) && receiver instanceof ElementRelayBlockEntity target) {
            // 只在新建连接时沿下游检查，正常传输每次只访问相邻一跳。
            var visited = new HashSet<BlockPos>();
            visited.add(worldPosition);
            var node = target;
            while (true) {
                if (!visited.add(node.worldPosition)) {
                    if (!level.isClientSide) player.displayClientMessage(loop.translate(), true);
                    return false;
                }
                var next = node.output;
                if (next == null) break;
                if (!level.hasChunkAt(next)) {
                    if (!level.isClientSide) player.displayClientMessage(unloaded.translate(), true);
                    return false;
                }
                if (!(level.getBlockEntity(next) instanceof ElementRelayBlockEntity relay)) break;
                node = relay;
            }
        }
        if (!level.isClientSide) {
            output = pos.equals(output) ? null : pos.immutable();
            changed();
            player.displayClientMessage(output == null ? FlowerBoxBlockEntity.disconnected.translate() :
                    destination.translate(pos.getX(), pos.getY(), pos.getZ()), true);
        }
        return true;
    }

    public void transfer() {
        if (level == null || level.isClientSide || output == null || !level.hasChunkAt(output)) return;
        var target = ElementReceiver.at(level, output);
        if (target == null) {
            output = null;
            changed();
            return;
        }
        if (stored == 0) return;
        // 仪式启动时已校验全部库存，运行期间不能把四角的储备转走。
        for (var corner : ElementRitualAltar.CORNERS) {
            var base = worldPosition.subtract(corner);
            if (level.hasChunkAt(base) && MetaMachine.getMachine(level, base) instanceof ElementRitualAltar altar &&
                    altar.running())
                return;
        }
        int moved = target.receive(element, stored);
        if (moved > 0) extract(element, moved, false);
    }

    // 花格箱与上游节点共用同一入口，按实际接收量结算。
    @Override
    public int receive(RuneElementType type, int amount) {
        if (level == null || level.isClientSide || type == null || amount <= 0 ||
                (element != null && type != element))
            return 0;
        int moved = Math.min(amount, CAPACITY - stored);
        if (moved > 0) {
            element = type;
            stored += moved;
            changed();
        }
        return moved;
    }

    public int extract(RuneElementType type, int amount, boolean simulate) {
        if (level == null || level.isClientSide || type != element || amount <= 0) return 0;
        int taken = Math.min(amount, stored);
        if (!simulate && taken > 0) {
            stored -= taken;
            if (stored == 0) element = filter;
            changed();
        }
        return taken;
    }

    private void changed() {
        setChanged();
        level.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
    }

    @Override
    public void writePacketNBT(CompoundTag tag) {
        if (output != null) tag.putLong("RelayOutput", output.asLong());
        tag.putBoolean("Locked", filter != null);
        if (element != null) tag.putString("Element", element.getSerializedName());
        tag.putInt("Stored", stored);
    }

    private static RuneElementType readType(CompoundTag tag) {
        for (var type : RuneElementType.values()) {
            if (type.getSerializedName().equals(tag.getString("Element"))) return type;
        }
        return null;
    }

    @Override
    public void readPacketNBT(CompoundTag tag) {
        output = tag.contains("RelayOutput") ? BlockPos.of(tag.getLong("RelayOutput")) : null;
        if (output != null && !inRange(worldPosition, output)) output = null;
        stored = Mth.clamp(tag.getInt("Stored"), 0, CAPACITY);
        filter = tag.getBoolean("Locked") ? readType(tag) : null;
        element = stored == 0 ? filter : readType(tag);
        if (element == null) stored = 0;
    }

    public static Component status(@Nullable RuneElementType element, int stored) {
        var name = element == null ? empty.translate() : FlowerElements.name(element);
        return name.append(String.format(Locale.ROOT, "  %,d / %,d", stored, CAPACITY));
    }

    @Override
    public void getTooltip(List<Component> tooltip) {
        tooltip.add(status(element, stored));
        if (output != null) tooltip.add(destination.translate(output.getX(), output.getY(), output.getZ()));
    }
}
