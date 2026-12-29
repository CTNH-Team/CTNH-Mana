package com.magicbee.ctnhmana.common.multiblock;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.capability.GTCapabilityHelper;
import com.gregtechceu.gtceu.api.capability.ICleanroomReceiver;
import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.api.data.tag.TagPrefix;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.fancy.TabsWidget;
import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;
import com.gregtechceu.gtceu.api.machine.feature.ICleanroomProvider;
import com.gregtechceu.gtceu.api.machine.feature.IMachineLife;
import com.gregtechceu.gtceu.api.machine.multiblock.CleanroomType;
import com.gregtechceu.gtceu.api.machine.multiblock.PartAbility;
import com.gregtechceu.gtceu.api.machine.trait.RecipeLogic;
import com.gregtechceu.gtceu.api.pattern.BlockPattern;
import com.gregtechceu.gtceu.api.pattern.FactoryBlockPattern;
import com.gregtechceu.gtceu.api.pattern.Predicates;
import com.gregtechceu.gtceu.api.pattern.TraceabilityPredicate;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;
import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;

import com.lowdragmc.lowdraglib.gui.modular.ModularUI;
import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.texture.ResourceBorderTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.*;
import com.lowdragmc.lowdraglib.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib.syncdata.annotation.Persisted;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Sets;
import com.magicbee.ctnhmana.client.render.ZenithMatrixRender;
import com.magicbee.ctnhmana.common.aura.AuraType;
import com.magicbee.ctnhmana.common.aura.PsionicAuraManager;
import com.magicbee.ctnhmana.common.event.zenith.ZenithInvadeEvent;
import com.magicbee.ctnhmana.common.event.zenith.ZenithInvadeManager;
import com.magicbee.ctnhmana.common.gui.ShroudUi;
import com.magicbee.ctnhmana.common.parts.CMPartsAbility;
import com.magicbee.ctnhmana.data.ArcaneWandData;
import com.magicbee.ctnhmana.data.ManaData;
import com.magicbee.ctnhmana.registry.CMGuiTextures;
import com.magicbee.ctnhmana.registry.CMItems;
import com.magicbee.ctnhmana.registry.CMMaterials;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;
import vazkii.botania.common.block.BotaniaBlocks;
import vazkii.botania.common.item.BotaniaItems;

import java.util.Collection;
import java.util.List;
import java.util.Set;

import static com.gregtechceu.gtceu.api.pattern.Predicates.abilities;
import static com.gregtechceu.gtceu.common.data.GTBlocks.CLEANROOM_GLASS;
import static com.magicbee.ctnhmana.registry.CMBlocks.*;

/**
 * 天顶矩阵：通过主 UI 启动「打开虚境之门扉」配方，
 * 完成后写入 isZenithOpen 并触发虚境入侵（zenithinvade）事件。
 */
public class ZenithMatrixMachine extends ManaMultiBlockMachine implements ICleanroomProvider, IMachineLife {

    // 标记随 GT 配方持久化并同步，避免把探索当成开门配方。
    private static final String EXPLORATION = "ctnhmana_explore_desire";
    public static final int EXPLORE_TICKS = 100 * 20;
    public static final long EXPLORE_EUT = GTValues.V[GTValues.UV];

    private static final int ZENITH_EYE_BACK_OFFSET = 24;
    /** 开扉过程中每秒消耗的魔力能量 */
    public static final int DOOR_MANA_PER_SECOND = 100_000;
    /** 开扉龙息最终底面半径（覆盖整个天顶矩阵） */
    public static final float DOOR_BREATH_RADIUS_MAX = 21.0F;
    /** 开扉龙息最终覆盖高度 */
    public static final float DOOR_BREATH_HEIGHT_MAX = 7.0F;

    /** 开扉进度 0~1，客户端用于震动与粒子表现同步 */
    @DescSynced
    @Persisted
    public float doorProgressRatio = 0.0F;

    @Nullable
    private CleanroomType cleanroomType = CleanroomType.CLEANROOM;
    @Getter
    @Nullable
    private Collection<ICleanroomReceiver> cleanroomReceivers;
    @Getter
    @Nullable
    private Collection<ManaMultiBlockMachine> ManaReceivers;

    @CN("开启虚境之门")
    @EN("Open the Zenith Door")
    public static Lang openDoorButtonLang;
    @CN("虚境之门已然洞开")
    @EN("The Zenith Door is already open")
    public static Lang zenithAlreadyOpenLang;
    @CN("需要且必须装配一个魔力凝聚仓")
    @EN("Requires exactly one Mana Condenser hatch")
    public static Lang zenithNeedManaHatchLang;
    @CN("材料或能源不足，无法开启虚境之门")
    @EN("Insufficient materials or power to open the Zenith Door")
    public static Lang zenithStartFailedLang;
    @CN("虚境之门开启中……")
    @EN("Opening the Zenith Door...")
    public static Lang zenithOpeningLang;
    @CN("点击启动：消耗材料与魔力以开启虚境之门")
    @EN("Click to start: consume materials and mana to open the Zenith Door")
    public static Lang zenithStartHintLang;

    /** 0 为探索供品，1～6 为升华材料。独立于配方输入，不参与自动抽取。 */
    @Getter
    @Persisted
    private final CustomItemStackHandler shroudItems = new CustomItemStackHandler(7);

    /** 世界数据的只读显示副本，不在机器中重复存档。 */
    @Getter
    @DescSynced
    private int contactLevel = -1;

    public static final int ASCENSION_COLUMNS = 50;
    public static final int ASCENSION_AMOUNT = 64;
    @Getter
    @DescSynced
    private int ascensionColumns;

    public static Item thirdTierMaterial() {
        return CMItems.HORIZEN_RUNE.get();
    }

    /** 注册完成后再解析 GT 宝石，升华界面和服务端使用同一份材料定义。 */
    public static List<Item> ascensionMaterials() {
        return List.of(ChemicalHelper.get(TagPrefix.gem, CMMaterials.Psionic_Medulla).getItem(),
                CMItems.HORIZEN_RUNE.get(), BotaniaItems.runeMana);
    }

    public int submittedAmount(Item item) {
        int total = 0;
        for (int slot = 1; slot < shroudItems.getSlots(); slot++) {
            var stack = shroudItems.getStackInSlot(slot);
            if (stack.is(item)) total += stack.getCount();
        }
        return total;
    }

    /** 第一次准备时只发图纸。完成项目后仍需玩家再次确认，服务端重新核验所有条件。 */
    public void abundanceAction(ServerPlayer player, boolean confirm) {
        if (!(getLevel() instanceof ServerLevel level) || player.level() != level || !isFormed()) return;
        var data = ManaData.getOrCreate(level);
        if (!data.isZenithOpen() || data.getShroudContactLevel() != 2) return;
        var project = data.abundance;
        if (!confirm) {
            if (project.started()) return;
            project.start();
            player.getInventory().placeItemBackInInventory(CMItems.ABUNDANT_DESIRE_PLAN.asStack());
            return;
        }
        if (!project.complete() || submittedAmount(thirdTierMaterial()) < ASCENSION_AMOUNT) return;
        var survey = PsionicAuraManager.get(level).refreshAscensionSurvey();
        if (!survey.satisfied()) return;
        consumeAscensionMaterial(thirdTierMaterial());
        data.ChangeLevel("GT", 3);
        SyncManaData();
    }

    private void consumeAscensionMaterial(Item item) {
        int remaining = ASCENSION_AMOUNT;
        for (int slot = 1; slot < shroudItems.getSlots() && remaining > 0; slot++) {
            if (!shroudItems.getStackInSlot(slot).is(item)) continue;
            remaining -= shroudItems.extractItem(slot, remaining, false).getCount();
        }
    }

    public void tryAscend(int target) {
        if (target != 2 || !(getLevel() instanceof ServerLevel level) || !isFormed()) return;
        // 世界进度由所有矩阵共享，点击时重新读取，避免过期的界面进度导致重复扣料。
        SyncManaData();
        if (!isZenithOpen || contactLevel != 1 || ascensionColumns < ASCENSION_COLUMNS) return;

        var materials = ascensionMaterials();
        for (var item : materials) {
            if (submittedAmount(item) < ASCENSION_AMOUNT) return;
        }
        // 同一服务端刻内先全量校验，再按槽扣除。保留探索槽、多余材料和无关物品。
        for (var item : materials) consumeAscensionMaterial(item);
        ManaData.getOrCreate(level).ChangeLevel("GT", 2);
        ArcaneWandData.get(level).unlockAllWands();
        SyncManaData();
    }

    public ZenithMatrixMachine(IMachineBlockEntity holder, Object... args) {
        super(holder, args);
        shroudItems.setOnContentsChanged(this::onChanged);
    }

    @Override
    protected @NotNull RecipeLogic createRecipeLogic(Object... args) {
        return new ZenithMatrixRecipeLogic(this);
    }

    @NotNull
    protected TraceabilityPredicate innerPredicate() {
        return new TraceabilityPredicate(blockWorldState -> {
            Set<ICleanroomReceiver> receivers = blockWorldState.getMatchContext().getOrCreate("cleanroomReceiver",
                    Sets::newHashSet);
            Set<ManaMultiBlockMachine> ManaReceivers = blockWorldState.getMatchContext().getOrCreate("zenithreceiver",
                    Sets::newHashSet);
            // 内部允许非 GT 机器；魔力机器会被登记为洁净室/天顶接收者
            BlockEntity blockEntity = blockWorldState.getTileEntity();
            if (blockEntity instanceof IMachineBlockEntity machineBlockEntity) {
                var machine = machineBlockEntity.getMetaMachine();
                if (machine instanceof ManaMultiBlockMachine) {
                    var receiver = GTCapabilityHelper.getCleanroomReceiver(blockWorldState.getWorld(),
                            blockWorldState.getPos(), null);
                    if (receiver != null) {
                        receivers.add(receiver);
                        ManaReceivers.add((ManaMultiBlockMachine) machine);
                    }
                }
            }
            return true;
        }, null) {

            @Override
            public boolean isAny() {
                return true;
            }

            @Override
            public boolean addCache() {
                return true;
            }
        };
    }

    @Override
    public void clientTick() {
        super.clientTick();
        // 天空裂缝 / 形成开场动画仅由虚境入侵 Event 驱动，结构成型不再触发
        if (isFormed() && getRecipeLogic().isWorking() && !isExploring()) {
            // 开扉过程震动 / 泛紫强度随进度上升（工作反馈，非成型动画）
            ZenithMatrixRender.doorOpenShakeIntensity = Math.max(
                    ZenithMatrixRender.doorOpenShakeIntensity, doorProgressRatio);
            ZenithMatrixRender.doorOpenProgress = doorProgressRatio;
        }
    }

    public BlockPos getZenithEyePos() {
        return getPos().relative(getFrontFacing().getOpposite(), ZENITH_EYE_BACK_OFFSET);
    }

    /** 查询世界级虚境开启状态 */
    public boolean isWorldZenithOpen() {
        if (getLevel() instanceof ServerLevel serverLevel) {
            return ManaData.getOrCreate(serverLevel).isZenithOpen();
        }
        return isZenithOpen;
    }

    /**
     * UI 按钮回调：检查状态后尝试启动 open_the_door 配方。
     */
    public void tryStartOpenDoor() {
        if (getLevel() == null || getLevel().isClientSide) return;
        if (!(getLevel() instanceof ServerLevel serverLevel)) return;

        if (ManaData.getOrCreate(serverLevel).isZenithOpen()) {
            return;
        }
        if (!isFormed()) return;
        if (hatch == null) {
            hatch = getHatch();
        }
        if (hatch == null) return;
        if (getRecipeLogic().isWorking()) return;

        // 手动搜菜并启动（自动搜菜已被 RecipeLogic 禁用）
        if (getRecipeLogic() instanceof ZenithMatrixRecipeLogic logic) {
            logic.startManually();
        }
    }

    private static boolean isExploration(@Nullable GTRecipe recipe) {
        return recipe != null && recipe.data.getBoolean(EXPLORATION);
    }

    public boolean isExploring() {
        return !getRecipeLogic().isIdle() && isExploration(getRecipeLogic().getLastRecipe());
    }

    /** 服务端重新核对世界进度、供品和供电。只有配方确实启动后才扣除一个普通金苹果。 */
    public void tryExplore() {
        if (!(getLevel() instanceof ServerLevel level) || !isFormed()) return;
        var data = ManaData.getOrCreate(level);
        if (!data.isZenithOpen() || data.getShroudContactLevel() >= 1) return;
        if (!shroudItems.getStackInSlot(0).is(Items.GOLDEN_APPLE) || getOverclockVoltage() < EXPLORE_EUT) return;
        if (getRecipeLogic() instanceof ZenithMatrixRecipeLogic logic && logic.startExploration()) {
            shroudItems.extractItem(0, 1, false);
        }
    }

    @Override
    public Component beforeWorking(@Nullable GTRecipe recipe) {
        if (isExploration(recipe)) return super.beforeWorking(recipe);
        if (hatch == null) {
            hatch = getHatch();
        }
        if (hatch == null) {
            return zenithNeedManaHatchLang.translate();
        }
        // 开局先扣一秒魔力，不足则拒绝启动
        if (!hatch.consumeManaIfEnough(DOOR_MANA_PER_SECOND)) {
            return BaseManaMultiBlockMachine.failureManaLang_NoEnoughMana.translate();
        }
        return super.beforeWorking(recipe);
    }

    @Override
    public boolean onWorking() {
        // 探索耗电由 GT 逐 tick 处理，不消耗开门魔力，也不触发开门特效。
        if (isExploring()) return super.onWorking();
        if (hatch == null) {
            hatch = getHatch();
        }
        int max = Math.max(1, getRecipeLogic().getMaxProgress());
        int progress = getRecipeLogic().getProgress();
        doorProgressRatio = Mth.clamp((float) progress / max, 0.0F, 1.0F);

        // 每秒消耗魔力；不足则本 tick 进度净倒退 1
        if (getOffsetTimer() % 20 == 0) {
            if (hatch == null || !hatch.consumeManaIfEnough(DOOR_MANA_PER_SECOND)) {
                // onWorking 返回后 RecipeLogic 仍会 progress++，故这里 -2 实现净 -1
                getRecipeLogic().setProgress(Math.max(-1, progress - 2));
            }
        }

        spawnDoorParticles(doorProgressRatio);
        return super.onWorking();
    }

    /**
     * 以天顶之眼为中心散布龙息粒子云：圆柱覆盖，最终底面半径 21、高 7，随开扉进度放大。
     */
    private void spawnDoorParticles(float progressRatio) {
        if (!(getLevel() instanceof ServerLevel serverLevel)) return;
        BlockPos eye = getZenithEyePos();
        RandomSource random = serverLevel.getRandom();
        float t = Mth.clamp(progressRatio, 0.0F, 1.0F);
        float radius = DOOR_BREATH_RADIUS_MAX * Math.max(0.05F, t);
        float height = DOOR_BREATH_HEIGHT_MAX * Math.max(0.05F, t);
        // 粒子数随面积增大，保证末期仍能铺满圆柱截面
        int count = 12 + (int) (72 * t * t);
        double eyeX = eye.getX() + 0.5D;
        double eyeY = eye.getY() + 0.5D;
        double eyeZ = eye.getZ() + 0.5D;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double r = Math.sqrt(random.nextDouble()) * radius;
            double ox = Math.cos(angle) * r;
            double oz = Math.sin(angle) * r;
            double oy = random.nextDouble() * height;
            serverLevel.sendParticles(
                    ParticleTypes.DRAGON_BREATH,
                    eyeX + ox,
                    eyeY + oy,
                    eyeZ + oz,
                    1,
                    0.0D, 0.02D, 0.0D,
                    0.01D);
        }
    }

    @Override
    public void afterWorking() {
        // 防止配方完成后自动重跑
        getRecipeLogic().markLastRecipeDirty();
        // 中断也会进入 afterWorking，只有 onRecipeFinish 能授予接触等级。
        if (isExploration(getRecipeLogic().getLastRecipe())) {
            super.afterWorking();
            return;
        }
        doorProgressRatio = 1.0F;

        if (getLevel() instanceof ServerLevel serverLevel) {
            ManaData.getOrCreate(serverLevel).setZenithOpen(true);
            SyncManaData();
            // 启动虚境入侵：锚点取天顶之眼，持续 10 分钟，播放开场动画
            ZenithInvadeManager.get(serverLevel).start(
                    getZenithEyePos(),
                    ZenithInvadeEvent.DEFAULT_DURATION_TICKS,
                    true);
        }
        super.afterWorking();
    }

    //////////////////////////////////////
    // ******** UI ********//
    //////////////////////////////////////

    @Override
    public ModularUI createUI(Player entityPlayer) {
        return new ModularUI(198, 208, this, entityPlayer).widget(new ShroudUi.MatrixWindow(this));
    }

    @Override
    public @NotNull Widget createUIWidget() {
        int width = 190;
        int height = 125;
        WidgetGroup root = new WidgetGroup(0, 0, width, height);
        root.setBackground(CMGuiTextures.SHROUND_BACKGROUND);

        // 状态文本
        root.addWidget(new ComponentPanelWidget(8, 8, list -> {
            list.clear();
            if (isWorldZenithOpen()) {
                list.add(zenithAlreadyOpenLang.translate());
            } else if (getRecipeLogic().isWorking()) {
                list.add(zenithOpeningLang.translate());
                list.add(Component.literal(String.format("%.0f%%", doorProgressRatio * 100)));
            } else {
                list.add(zenithStartHintLang.translate());
            }
        }).setMaxWidthLimit(width - 16));

        // 中心启动按钮
        int btnSize = 48;
        int btnX = (width - btnSize) / 2;
        int btnY = (height - btnSize) / 2 + 8;
        ButtonWidget startButton = new ButtonWidget(btnX, btnY, btnSize, btnSize,
                new GuiTextureGroup(
                        ResourceBorderTexture.BUTTON_COMMON,
                        new TextTexture(openDoorButtonLang.translate().getString()).setWidth(btnSize - 4)),
                clickData -> {
                    if (!clickData.isRemote) {
                        tryStartOpenDoor();
                    }
                });
        startButton.setHoverTooltips(List.of(zenithStartHintLang.translate()));
        root.addWidget(startButton);

        // 简易进度条
        root.addWidget(new ProgressWidget(
                () -> doorProgressRatio,
                20, height - 22, width - 40, 10,
                GuiTextures.PROGRESS_BAR_ARROW));

        return root;
    }

    @Override
    protected void SyncManaData() {
        super.SyncManaData();
        if (getLevel() instanceof ServerLevel level) {
            contactLevel = ManaData.getOrCreate(level).getShroudContactLevel();
            ascensionColumns = contactLevel == 1 && isZenithOpen && isFormed() ?
                    PsionicAuraManager.get(level).countAtLeastTierOne(AuraType.INSTRUMENT_OF_DESIRE,
                            ASCENSION_COLUMNS) :
                    0;
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        // 其他矩阵和调试工具也能改变世界状态，低频更新下次打开时的页签。
        subscribeServerTick(() -> {
            if (getOffsetTimer() % 20 != 0) return;
            SyncManaData();
            if (isFormed() && isZenithOpen && contactLevel >= 1 && getLevel() instanceof ServerLevel level) {
                spreadDesireAura(level);
            }
        });
    }

    /** 以天顶之眼为中心覆盖矩阵的 49×49 水平投影。每列只注入一次，不强制加载邻区块。 */
    private void spreadDesireAura(ServerLevel level) {
        PsionicAuraManager.get(level).injectSquare(getZenithEyePos(), ZENITH_EYE_BACK_OFFSET,
                AuraType.INSTRUMENT_OF_DESIRE, 5);
    }

    @Override
    public void attachSideTabs(TabsWidget tabs) {
        super.attachSideTabs(tabs);
        if (!isZenithOpen) return;
        tabs.attachSubTab(new ShroudUi(this, false));
        // 等级页签始终可见，GT 接触前只显示锁定提示。
        tabs.attachSubTab(new ShroudUi(this, true));
    }

    @Override
    public void onMachineRemoved() {
        clearInventory(shroudItems);
    }

    @Override
    public void onStructureFormed() {
        super.onStructureFormed();
        this.cleanroomType = CleanroomType.CLEANROOM;
        // 绑定魔力凝聚仓：必须存在
        this.hatch = getHatch();
        if (this.hatch == null) {
            onStructureInvalid();
            return;
        }
        this.hatchPos = hatch.getPos();

        // 绑定洁净室接收者
        if (cleanroomReceivers != null) {
            this.cleanroomReceivers.forEach(receiver -> receiver.setCleanroom(null));
            this.cleanroomReceivers = null;
        }
        Set<ICleanroomReceiver> receivers = getMultiblockState().getMatchContext().getOrCreate("cleanroomReceiver",
                Sets::newHashSet);
        Set<ManaMultiBlockMachine> ManaReceivers = getMultiblockState().getMatchContext().getOrCreate("zenithreceiver",
                Sets::newHashSet);
        this.cleanroomReceivers = ImmutableSet.copyOf(receivers);
        this.ManaReceivers = ImmutableSet.copyOf(ManaReceivers);
        this.cleanroomReceivers.forEach(receiver -> receiver.setCleanroom(this));
        this.ManaReceivers.forEach(Manamachine -> Manamachine.setZenith_Enhanced(this));
        SyncManaData();
    }

    @Override
    public void onStructureInvalid() {
        super.onStructureInvalid();
        this.hatch = null;
        this.hatchPos = null;
        doorProgressRatio = 0.0F;
        if (ManaReceivers != null) {
            this.cleanroomReceivers.forEach(receiver -> receiver.setCleanroom(null));
            this.cleanroomReceivers = null;
            this.ManaReceivers.forEach(Manamachine -> Manamachine.setZenith_Enhanced(null));
            this.ManaReceivers = null;
        }
    }

    /**
     * 仅允许按钮手动启动配方，禁止空闲时自动搜菜。
     */
    public static class ZenithMatrixRecipeLogic extends RecipeLogic {

        public ZenithMatrixRecipeLogic(ZenithMatrixMachine machine) {
            super(machine);
        }

        @Override
        public void findAndHandleRecipe() {
            // 禁止自动搜菜
        }

        /** 独立的手动运行配方。不参与开门配方搜索，也不接受超频或并行修改。 */
        private boolean startExploration() {
            if (!isIdle() || !isWorkingEnabled() || !machine.isWorkLogicAvailable()) return false;
            var recipe = machine.getRecipeType().recipeBuilder(EXPLORATION)
                    .addData(EXPLORATION, true)
                    .duration(EXPLORE_TICKS)
                    .EUt(EXPLORE_EUT, 1)
                    .buildRuntime();
            for (var group : machine.getRecipeHandlerGroups()) {
                if (!checkRecipe(recipe, group).isSuccess()) continue;
                lastGroup = group;
                lastGroupColor = group.getColor();
                lastOriginRecipe = null;
                setupRecipe(recipe);
                return isWorking() && lastRecipe == recipe;
            }
            return false;
        }

        @Override
        public void onRecipeFinish() {
            // 父类结算时会清空 lastRecipe，先记住是否正常跑完全部探索进度。
            boolean completed = isExploration(lastRecipe) && progress >= EXPLORE_TICKS;
            super.onRecipeFinish();
            if (completed && machine instanceof ZenithMatrixMachine matrix &&
                    matrix.getLevel() instanceof ServerLevel level) {
                var data = ManaData.getOrCreate(level);
                // 多座矩阵同时完成时，不能覆盖已经取得的高等级。
                if (data.getShroudContactLevel() < 1) data.ChangeLevel("GT", 1);
                matrix.SyncManaData();
            }
        }

        /** 由 UI 按钮触发的手动搜菜启动 */
        public void startManually() {
            super.findAndHandleRecipe();
        }
    }

    @NotNull
    @Override
    public BlockPattern getPattern() {
        return FactoryBlockPattern.start()
                .aisle("A####BBB##############BBBBB##############BBB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BCB##############BBBBB##############BDB#####")
                .aisle("###BBBCBBB###########BCCBDDB###########BBBDBBB###",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####################EEEEEEE#####################",
                        "#####################EEEEEEE#####################",
                        "#####################EEEEEEE#####################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "###BBBCBBB###########BCCBDDB###########BBBDBBB###")
                .aisle("##BBBBCBBBB########BBCBBEBBDBB########BBBBDBBBB##",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "################EEEEE#######EEEEE################",
                        "################EEEEE#######EEEEE################",
                        "################EEEEE#######EEEEE################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "##BBBBCBBBB########BBCBBBBBDBB########BBBBDBBBB##")
                .aisle("#BBBBBCBBBBB#####BBCCBFFEFFBDDBB#####BBBBBDBBBBB#",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#############EEE#################EEE#############",
                        "#############EEE#################EEE#############",
                        "#############EEE#################EEE#############",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "#BBBBBCBBBBB#####BBCCB#####BDDBB#####BBBBBDBBBBB#")
                .aisle("#BBBBBCBBBBB###BBCCBBFFFEFFFBBDDBB###BBBBBDBBBBB#",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#################################################",
                        "###########EE#######################EE###########",
                        "###########EE#######################EE###########",
                        "###########EE#######################EE###########",
                        "#################################################",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "#BBBBBCBBBBB###BBCCBB#######BBDDBB###BBBBBDBBBBB#")
                .aisle("BBBBBBCBBBBBBBBCCBBFFFFFEFFFFFBBDDBBBBBBBBDBBBBBB",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#EE###########################EE#BDB#####",
                        "#####BCB#EE###########################EE#BDB#####",
                        "#####BCB#EE###########################EE#BDB#####",
                        "#####BCB#################################BDB#####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "BBBBBBCBBBBBBBBCCBB###########BBDDBBBBBBBBDBBBBBB")
                .aisle("BCCCCCCCCCCCCCCBBFFFFFFFEFFFFFFFBBDDDDDDDDDDDDDDB",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "##C###C###C###########################D###D###D##",
                        "##C###C###C###########################D###D###D##",
                        "##C###C###C###########################D###D###D##",
                        "##C###C###C###########################D###D###D##",
                        "##C###C###C###########################D###D###D##",
                        "##C###C###C###########################D###D###D##",
                        "##C###C###C###########################D###D###D##",
                        "###C##C##C#############################D##D##D###",
                        "###C##C##C#############################D##D##D###",
                        "###C##C##C#############################D##D##D###",
                        "###C##C##C#############################D##D##D###",
                        "###C##C##C#############################D##D##D###",
                        "####C#C#C###############################D#D#D####",
                        "####C#C#C###############################D#D#D####",
                        "####C#C#C###############################D#D#D####",
                        "#####CCC#################################DDD#####",
                        "#####CCCE###############################EDDD#####",
                        "#####CCCE###############################EDDD#####",
                        "#####CCCE###############################EDDD#####",
                        "#####CCC#################################DDD#####",
                        "####C#C#C###############################D#D#D####",
                        "####C#C#C###############################D#D#D####",
                        "####C#C#C###############################D#D#D####",
                        "###C##C##C#############################D##D##D###",
                        "###C##C##C#############################D##D##D###",
                        "###C##C##C#############################D##D##D###",
                        "###C##C##C#############################D##D##D###",
                        "###C##C##C#############################D##D##D###",
                        "##C###C###C###########################D###D###D##",
                        "##C###C###C###########################D###D###D##",
                        "##C###C###C###########################D###D###D##",
                        "##C###C###C###########################D###D###D##",
                        "##C###C###C###########################D###D###D##",
                        "##C###C###C###########################D###D###D##",
                        "##C###C###C###########################D###D###D##",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "#C####C####C#########################D####D####D#",
                        "CCCCCCCCCCCCCCCBB###############BBDDDDDDDDDDDDDDD")
                .aisle("BBBBBBCBBBBBBBBFFFFFFFFFEFFFFFFFFFBBBBBBBBDBBBBBB",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "BBBBBBCBBBBBBBB###################BBBBBBBBDBBBBBB")
                .aisle("#BBBBBCBBBBBFFFFFFFFFFFFEFFFFFFFFFFFFBBBBBDBBBBB#",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#################################################",
                        "######G###################################H######",
                        "######G###################################H######",
                        "######G###################################H######",
                        "#################################################",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "#BBBBBCBBBBB#########################BBBBBDBBBBB#")
                .aisle("#BBBBBCBBBBBFFFFFFFFFFFFEFFFFFFFFFFFFBBBBBDBBBBB#",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####G#####################################H#####",
                        "#####G#####################################H#####",
                        "#####G#####################################H#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "#BBBBBCBBBBB#########################BBBBBDBBBBB#")
                .aisle("##BBBBCBBBBFFFFFFFFFFFFFEFFFFFFFFFFFFFBBBBDBBBB##",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####G#####################################H#####",
                        "#####G#####################################H#####",
                        "#####G#####################################H#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "##BBBBCBBBB###########################BBBBDBBBB##")
                .aisle("###BBBCBBBFFFFFFFFFFFFFFEFFFFFFFFFFFFFFBBBDBBB###",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "####G#######################################H####",
                        "####G#######################################H####",
                        "####G#######################################H####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "#####BCB#################################BDB#####",
                        "###BBBCBBB#############################BBBDBBB###")
                .aisle("#####BCBFFFFFFFFFFFFFFFFEFFFFFFFFFFFFFFFFBDB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "####G#######################################H####",
                        "####G#######################################H####",
                        "####G#######################################H####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BCB#################################BDB#####")
                .aisle("#####BCBFFFFFFFFFFFFFFFFEFFFFFFFFFFFFFFFFBDB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "###G#########################################H###",
                        "###G#########################################H###",
                        "###G#########################################H###",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BCB#################################BDB#####")
                .aisle("#####BCBFFFFFFFFFFFFFFFFEFFFFFFFFFFFFFFFFBDB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "###G#########################################H###",
                        "###G#########################################H###",
                        "###G#########################################H###",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BCB#################################BDB#####")
                .aisle("####BCBFFFFFFFFFFFFFFFFFEFFFFFFFFFFFFFFFFFBDB####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "###G#########################################H###",
                        "###G#########################################H###",
                        "###G#########################################H###",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "####BCB###################################BDB####")
                .aisle("####BCBFFFFFFFFFFFFFFFFFEFFFFFFFFFFFFFFFFFBDB####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "####BCB###################################BDB####")
                .aisle("###BCBFFFFFFFFFFFFFFFFFFEFFFFFFFFFFFFFFFFFFBDB###",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "###BCB#####################################BDB###")
                .aisle("###BCBFFFFFFFFFFFFFFFFFFEFFFFFFFFFFFFFFFFFFBDB###",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "###BCB#####################################BDB###")
                .aisle("##BCBFFFFFFFFFFFFFFFFFFFEFFFFFFFFFFFFFFFFFFFBDB##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##BCB#######################################BDB##")
                .aisle("##BCBFFFFFFFFFFFFFFFFFFFEFFFFFFFFFFFFFFFFFFFBDB##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##BCB#######################################BDB##")
                .aisle("#BCBFFFFFFFFFFFFFFFFFFFFEFFFFFFFFFFFFFFFFFFFFBDB#",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#BCB#########################################BDB#")
                .aisle("BCBFFFFFFFFFFFFFFFFFFFFFEFFFFFFFFFFFFFFFFFFFFFBDB",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "BCB###########################################BDB")
                .aisle("BCBFFFFFFFFFFFFFFFFFFFFFEFFFFFFFFFFFFFFFFFFFFFBDB",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "BCB###########################################BDB")
                .aisle("BBGGGGGGGGGGGGGGGGGGGGGGIHHHHHHHHHHHHHHHHHHHHHHBB",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "BBB###########################################BBB")
                .aisle("BJBFFFFFFFFFFFFFFFFFFFFFKFFFFFFFFFFFFFFFFFFFFFBJB",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "BJB###########################################BJB")
                .aisle("BJBFFFFFFFFFFFFFFFFFFFFFKFFFFFFFFFFFFFFFFFFFFFBJB",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "BJB###########################################BJB")
                .aisle("#BJBFFFFFFFFFFFFFFFFFFFFKFFFFFFFFFFFFFFFFFFFFBJB#",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#G#############################################H#",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#BJB#########################################BJB#")
                .aisle("##BJBFFFFFFFFFFFFFFFFFFFKFFFFFFFFFFFFFFFFFFFBJB##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##BJB#######################################BJB##")
                .aisle("##BJBFFFFFFFFFFFFFFFFFFFKFFFFFFFFFFFFFFFFFFFBJB##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##BJB#######################################BJB##")
                .aisle("###BJBFFFFFFFFFFFFFFFFFFKFFFFFFFFFFFFFFFFFFBJB###",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "###BJB#####################################BJB###")
                .aisle("###BJBFFFFFFFFFFFFFFFFFFKFFFFFFFFFFFFFFFFFFBJB###",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "###BJB#####################################BJB###")
                .aisle("####BJBFFFFFFFFFFFFFFFFFKFFFFFFFFFFFFFFFFFBJB####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "##G###########################################H##",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "####BJB###################################BJB####")
                .aisle("####BJBFFFFFFFFFFFFFFFFFKFFFFFFFFFFFFFFFFFBJB####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "###G#########################################H###",
                        "###G#########################################H###",
                        "###G#########################################H###",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "####BJB###################################BJB####")
                .aisle("#####BJBFFFFFFFFFFFFFFFFKFFFFFFFFFFFFFFFFBJB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "###G#########################################H###",
                        "###G#########################################H###",
                        "###G#########################################H###",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BJB#################################BJB#####")
                .aisle("#####BJBFFFFFFFFFFFFFFFFKFFFFFFFFFFFFFFFFBJB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "###G#########################################H###",
                        "###G#########################################H###",
                        "###G#########################################H###",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BJB#################################BJB#####")
                .aisle("#####BJBFFFFFFFFFFFFFFFFKFFFFFFFFFFFFFFFFBJB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "####G#######################################H####",
                        "####G#######################################H####",
                        "####G#######################################H####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BJB#################################BJB#####")
                .aisle("###BBBJBBBFFFFFFFFFFFFFFKFFFFFFFFFFFFFFBBBJBBB###",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "####G#######################################H####",
                        "####G#######################################H####",
                        "####G#######################################H####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "###BBBJBBB#############################BBBJBBB###")
                .aisle("##BBBBJBBBBFFFFFFFFFFFFFKFFFFFFFFFFFFFBBBBJBBBB##",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####G#####################################H#####",
                        "#####G#####################################H#####",
                        "#####G#####################################H#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "##BBBBJBBBB###########################BBBBJBBBB##")
                .aisle("#BBBBBJBBBBBFFFFFFFFFFFFKFFFFFFFFFFFFBBBBBJBBBBB#",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####G#####################################H#####",
                        "#####G#####################################H#####",
                        "#####G#####################################H#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "#BBBBBJBBBBB#########################BBBBBJBBBBB#")
                .aisle("#BBBBBJBBBBBFFFFFFFFFFFFKFFFFFFFFFFFFBBBBBJBBBBB#",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#################################################",
                        "######G###################################H######",
                        "######G###################################H######",
                        "######G###################################H######",
                        "#################################################",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "#BBBBBJBBBBB#########################BBBBBJBBBBB#")
                .aisle("BBBBBBJBBBBBBBBFFFFFFFFFKFFFFFFFFFBBBBBBBBJBBBBBB",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "BBBBBBJBBBBBBBB###################BBBBBBBBJBBBBBB")
                .aisle("BJJJJJJJJJJJJJJBBFFFFFFFKFFFFFFFBBJJJJJJJJJJJJJJB",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "##J###J###J###########################J###J###J##",
                        "##J###J###J###########################J###J###J##",
                        "##J###J###J###########################J###J###J##",
                        "##J###J###J###########################J###J###J##",
                        "##J###J###J###########################J###J###J##",
                        "##J###J###J###########################J###J###J##",
                        "##J###J###J###########################J###J###J##",
                        "###J##J##J#############################J##J##J###",
                        "###J##J##J#############################J##J##J###",
                        "###J##J##J#############################J##J##J###",
                        "###J##J##J#############################J##J##J###",
                        "###J##J##J#############################J##J##J###",
                        "####J#J#J###############################J#J#J####",
                        "####J#J#J###############################J#J#J####",
                        "####J#J#J###############################J#J#J####",
                        "#####JJJ#################################JJJ#####",
                        "#####JJJK###############################KJJJ#####",
                        "#####JJJK###############################KJJJ#####",
                        "#####JJJK###############################KJJJ#####",
                        "#####JJJ#################################JJJ#####",
                        "####J#J#J###############################J#J#J####",
                        "####J#J#J###############################J#J#J####",
                        "####J#J#J###############################J#J#J####",
                        "###J##J##J#############################J##J##J###",
                        "###J##J##J#############################J##J##J###",
                        "###J##J##J#############################J##J##J###",
                        "###J##J##J#############################J##J##J###",
                        "###J##J##J#############################J##J##J###",
                        "##J###J###J###########################J###J###J##",
                        "##J###J###J###########################J###J###J##",
                        "##J###J###J###########################J###J###J##",
                        "##J###J###J###########################J###J###J##",
                        "##J###J###J###########################J###J###J##",
                        "##J###J###J###########################J###J###J##",
                        "##J###J###J###########################J###J###J##",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "#J####J####J#########################J####J####J#",
                        "JJJJJJJJJJJJJJJBB###############BBJJJJJJJJJJJJJJJ")
                .aisle("BBBBBBJBBBBBBBBJJBBFFFFFKFFFFFBBJJBBBBBBBBJBBBBBB",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#KK###########################KK#BJB#####",
                        "#####BJB#KK###########################KK#BJB#####",
                        "#####BJB#KK###########################KK#BJB#####",
                        "#####BJB#################################BJB#####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "#B#########B#########################B#########B#",
                        "BBBBBBJBBBBBBBBJJBB###########BBJJBBBBBBBBJBBBBBB")
                .aisle("#BBBBBJBBBBB###BBJJBBFFFKFFFBBJJBB###BBBBBJBBBBB#",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#################################################",
                        "###########KK#######################KK###########",
                        "###########KK#######################KK###########",
                        "###########KK#######################KK###########",
                        "#################################################",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "####B###B###############################B###B####",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "###B#####B#############################B#####B###",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "#BBBBBJBBBBB###BBJJBB#######BBJJBB###BBBBBJBBBBB#")
                .aisle("#BBBBBJBBBBB#####BBJJBFFKFFBJJBB#####BBBBBJBBBBB#",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#############KKK#################KKK#############",
                        "#############KKK#################KKK#############",
                        "#############KKK#################KKK#############",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "##B#######B###########################B#######B##",
                        "#BBBBBJBBBBB#####BBJJB#####BJJBB#####BBBBBJBBBBB#")
                .aisle("##BBBBJBBBB########BBJBBKBBJBB########BBBBJBBBB##",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "################KKKKK#######KKKKK################",
                        "################KKKKK#######KKKKK################",
                        "################KKKKK#######KKKKK################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "###BB###BB#############################BB###BB###",
                        "##BBBBJBBBB########BBJBBBBBJBB########BBBBJBBBB##")
                .aisle("###BBBJBBB###########BJJBJJB###########BBBJBBB###",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####################KKKKKKK#####################",
                        "#####################KKKKKKK#####################",
                        "#####################KKKKKKK#####################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "#####BJB#################################BJB#####",
                        "###BBBBBBB###########BJJBJJB###########BBBBBBB###")
                .aisle("#####BBB##############BBLBB##############BBB#####",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#################################################",
                        "#####BBB##############BBBBB##############BBB####A")
                .where("D", Predicates.blocks(BotaniaBlocks.manaGlass))
                .where("H", Predicates.blocks(ALF_STEEL_CASING.get()))
                .where("A", Predicates.any())
                .where("J", Predicates.blocks(ZENITH_CASING_BLOCK.get())
                        .or(abilities(CMPartsAbility.ABUNDANCE))
                        .or(Predicates.autoAbilities(this.getDefinition().getRecipeTypes()))
                        .or(abilities(PartAbility.INPUT_LASER, PartAbility.SUBSTATION_INPUT_ENERGY))
                        .or(abilities(CMPartsAbility.MANAHATCH).setExactLimit(1)))
                .where("F", Predicates.blocks(CLEANROOM_GLASS.get()))
                .where("C", Predicates.blocks(BotaniaBlocks.elfGlass)

                )
                .where("G", Predicates.blocks(MANA_STEEL_CASING.get()))
                .where("I", Predicates.blocks(ZENITH_EYE.get()))
                .where("#", innerPredicate())
                .where("K", Predicates.blocks(TERRA_STEEL_CASING.get()))
                .where("B", Predicates.blocks(FIELD_RESTRICTION_CASING.get()))
                .where("L", Predicates.controller(Predicates.blocks(this.getDefinition().get())))
                .where("E", Predicates.blocks(ELEMENTIUM_CASING.get()))
                .build();
    }

    @Override
    public Set<CleanroomType> getTypes() {
        return Set.of(this.cleanroomType);
    }

    @Override
    public boolean isClean() {
        return true;
    }
}
