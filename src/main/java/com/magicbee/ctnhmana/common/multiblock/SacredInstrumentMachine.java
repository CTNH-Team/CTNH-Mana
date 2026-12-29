package com.magicbee.ctnhmana.common.multiblock;

import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.ICleanroomProvider;
import com.gregtechceu.gtceu.api.machine.multiblock.CleanroomType;
import com.gregtechceu.gtceu.api.machine.trait.CatalystItemHandler;
import com.gregtechceu.gtceu.api.machine.trait.CleanroomReceiverTrait;
import com.gregtechceu.gtceu.api.machine.trait.WorkLogic;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.common.aura.AuraTier;
import com.magicbee.ctnhmana.common.aura.AuraType;
import com.magicbee.ctnhmana.common.aura.PsionicAuraManager;
import com.magicbee.ctnhmana.data.ManaData;
import com.magicbee.ctnhmana.registry.CMBlocks;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 器具圣械。扩散按水平列计算，环境供给按机器主方块之间的三维距离计算。 */
public class SacredInstrumentMachine extends BaseManaMultiBlockMachine implements ICleanroomProvider {

    private static final int RADIUS = 6;
    private static final int BASE_STRENGTH = 66;
    private static final int FALL_OFF = 7;
    public static final int PERIOD = 6 * 20;
    private static final AuraType TYPE = AuraType.INSTRUMENT_OF_DESIRE;
    // 扩散与客户端预览共享不可变的水平列清单，避免边界取整不一致。
    public static final List<Pulse> PULSES = buildPulses();

    @CN({
            "扩散繁荣与渴求",
            "需要 GT II 级「器具扩散者」及一个魔力凝聚仓",
            "在祭坛中央的§5天顶之眼§r上放置§e器具水晶§r，水晶四周留空",
            "每秒消耗 32 魔力能量，每 6 秒向水平半径 6 格内扩散器具光环",
            "中心注入 66 点强度，每远离一格减少 7 点",
            "运行时主方块所在列的器具光环达到 II 级，为半径 6 格内的机器提供超净间和虚境环境"
    })
    @EN({
            "Spread prosperity and desire",
            "Requires GT II Instrument Diffuser and one Mana Condenser hatch",
            "Place the §eInstrument Crystal§r atop the central §5Zenith Eye§r and leave the surrounding eight spaces clear",
            "Consumes 32 mana per second and spreads the aura every 6 seconds within a horizontal radius of 6",
            "Adds 66 strength at the controller, falling by 7 per block",
            "While running in a tier II or higher Instrument aura, supplies a cleanroom and Shroud within 6 blocks"
    })
    public static Lang[] instrumentTips;

    @CN("需要 GT II 级「器具扩散者」")
    @EN("Requires GT II Instrument Diffuser")
    public static Lang diffuserRequired;

    @CN("正在提供超净间和虚境环境")
    @EN("Providing a cleanroom and Shroud environment")
    public static Lang providingEnvironment;

    @CN("扩散范围  §b水平半径 %s 格§r（%s 列）")
    @EN("Range  §b%s blocks horizontally§r (%s columns)")
    public static Lang diffusionRange;

    @CN("扩散强度  §6中心 +%s§r，每格衰减 §e%s§r")
    @EN("Pulse  §6+%s at center§r, §e−%s§r per block")
    public static Lang diffusionStrength;

    public record Pulse(int x, int z, int strength) {}

    private static List<Pulse> buildPulses() {
        List<Pulse> pulses = new ArrayList<>();
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                int squared = x * x + z * z;
                if (squared > RADIUS * RADIUS) continue;
                pulses.add(new Pulse(x, z, (int) Math.round(BASE_STRENGTH - FALL_OFF * Math.sqrt(squared))));
            }
        }
        return List.copyOf(pulses);
    }

    public SacredInstrumentMachine(IMachineBlockEntity holder) {
        super(holder, 32);
        // 结构中心的天顶之眼作为 GT 搜方依据，不对外开放物品输入输出。
        var eye = attachTrait(new CatalystItemHandler(this, 1, IO.IN, IO.NONE));
        eye.setStackInSlot(0, CMBlocks.ZENITH_EYE.asStack());
    }

    @Override
    public Component beforeWorking(GTRecipe recipe) {
        if (!(getLevel() instanceof ServerLevel level) || !ManaData.getOrCreate(level).hasInstrumentDiffuser()) {
            return diffuserRequired.translate();
        }
        return super.beforeWorking(recipe);
    }

    @Override
    protected boolean isManaPaymentDue() {
        // 基类启动时已扣第一秒，剩余五次按配方进度结算。
        return getProgress() > 0 && getProgress() % 20 == 0;
    }

    @Override
    public void updateMetric() {
        super.updateMetric();
        // 魔力补充和 GT 升阶不会触发物品输入通知。
        if (isFormed() && getOffsetTimer() % 20 == 0 && getRecipeLogic().isIdle()) {
            getRecipeLogic().updateTickSubscription();
        }
    }

    @Override
    public boolean onWorking() {
        if (!super.onWorking()) return false;
        if (getLevel() instanceof ServerLevel level) updateEnvironment(level, getProgress() % 20 == 0);
        return true;
    }

    @Override
    public void afterWorking() {
        // 中断也会进入此回调，只有正常完成的配方才扩散。
        if (getProgress() >= PERIOD && getLevel() instanceof ServerLevel level) {
            var manager = PsionicAuraManager.get(level);
            var center = getPos();
            for (var pulse : PULSES) {
                manager.inject(center.offset(pulse.x(), 0, pulse.z()), TYPE, pulse.strength());
            }
            updateEnvironment(level, false);
        }
        super.afterWorking();
    }

    @Override
    public void notifyWorkStatusChanged(WorkLogic.Status oldStatus, WorkLogic.Status newStatus) {
        super.notifyWorkStatusChanged(oldStatus, newStatus);
        if (newStatus != WorkLogic.Status.WORKING) stopEnvironment();
    }

    // GT 接收器只能绑定一个提供者。记录重叠来源，撤销时仅移交本机拥有的绑定。
    private static final Map<CleanroomReceiverTrait, Set<SacredInstrumentMachine>> SOURCES = new HashMap<>();
    private Set<CleanroomReceiverTrait> receivers = Set.of();
    @DescSynced
    private boolean supplying;

    private void updateEnvironment(ServerLevel level, boolean rescan) {
        var center = getPos();
        // 每工作刻只查一次主方块所在列，降级时无需等待下一轮扩散。
        var influence = PsionicAuraManager.get(level).influenceAt(center);
        if (influence == null || influence.type() != TYPE || influence.level() < AuraTier.II.ordinal()) {
            stopEnvironment();
            return;
        }
        if (supplying && !rescan) return;
        supplying = true;

        // 最多访问四个已加载区块，只检查现有方块实体，不遍历球体内所有方块。
        Set<CleanroomReceiverTrait> nearby = new HashSet<>();
        for (int x = (center.getX() - RADIUS) >> 4; x <= (center.getX() + RADIUS) >> 4; x++) {
            for (int z = (center.getZ() - RADIUS) >> 4; z <= (center.getZ() + RADIUS) >> 4; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (var entity : chunk.getBlockEntities().values()) {
                    if (entity.isRemoved() || !(entity instanceof IMachineBlockEntity holder) ||
                            center.distSqr(entity.getBlockPos()) > RADIUS * RADIUS)
                        continue;
                    var target = holder.getMetaMachine();
                    if (target == null || target == this) continue;
                    var receiver = target.getTrait(CleanroomReceiverTrait.class);
                    if (receiver == null) continue;
                    nearby.add(receiver);
                    SOURCES.computeIfAbsent(receiver, ignored -> new HashSet<>()).add(this);
                    if (receiver.getCleanroom() == null) receiver.setCleanroom(this);
                    if (target instanceof ManaMultiBlockMachine mana) mana.setInstrumentEnvironment(true);
                }
            }
        }
        for (var receiver : receivers) {
            if (!nearby.contains(receiver)) release(receiver);
        }
        receivers = nearby;
    }

    private void release(CleanroomReceiverTrait receiver) {
        var sources = SOURCES.get(receiver);
        if (sources == null || !sources.remove(this)) return;
        if (receiver.getCleanroom() == this) {
            receiver.setCleanroom(sources.isEmpty() ? null : sources.iterator().next());
        }
        if (sources.isEmpty()) {
            SOURCES.remove(receiver);
            if (receiver.getMachine() instanceof ManaMultiBlockMachine mana) mana.setInstrumentEnvironment(false);
        }
    }

    private void stopEnvironment() {
        if (!supplying) return;
        supplying = false;
        receivers.forEach(this::release);
        receivers = Set.of();
    }

    @Override
    public void onStructureInvalid() {
        stopEnvironment();
        super.onStructureInvalid();
    }

    @Override
    public void onPartUnload() {
        stopEnvironment();
        hatch = null;
        super.onPartUnload();
    }

    @Override
    public void onUnload() {
        stopEnvironment();
        super.onUnload();
    }

    @Override
    public Set<CleanroomType> getTypes() {
        return Set.of(CleanroomType.CLEANROOM);
    }

    @Override
    public boolean isClean() {
        return supplying;
    }

    @Override
    protected void buildDisplayText(List<Component> textList) {
        super.buildDisplayText(textList);
        textList.add(diffusionRange.translate(RADIUS, PULSES.size()));
        textList.add(diffusionStrength.translate(BASE_STRENGTH, FALL_OFF));
        if (supplying) textList.add(providingEnvironment.translate());
    }
}
