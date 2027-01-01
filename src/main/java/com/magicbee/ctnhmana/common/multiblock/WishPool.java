package com.magicbee.ctnhmana.common.multiblock;

import com.gregtechceu.gtceu.api.data.chemical.ChemicalHelper;
import com.gregtechceu.gtceu.common.data.GTMaterials;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.multiblock.loom.Rune;
import com.magicbee.ctnhmana.registry.CMItems;
import com.magicbee.ctnhmana.registry.CMMaterials;
import io.github.lounode.extrabotany.common.item.ExtraBotanyItems;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;
import vazkii.botania.common.item.BotaniaItems;
import wayoftime.bloodmagic.common.item.BloodMagicItems;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

import static com.gregtechceu.gtceu.api.data.tag.TagPrefix.dust;
import static com.gregtechceu.gtceu.api.data.tag.TagPrefix.ingot;

/** 每池独立的消耗、图、概率和保底计数。延迟取物品，避免提前初始化注册表。 */
public enum WishPool {

    RUNE_FEAST("rune_feast", 120, new int[] { 2, 8, 10, 30, 50 }, new int[] { 0, 100, 0, 0, 0 },
            List.of(List.of(() -> CMItems.HORIZEN_RUNE.asStack()),
            runes(Rune.ASGARD, Rune.VANAHEIM, Rune.ALFHEIM, Rune.MIDGARD, Rune.JOETUNHEIM,
                    Rune.MUSPELHEIM, Rune.NIFLHEIM, Rune.NIDAVELLIR, Rune.HELHEIM),
            runes(Rune.LUST, Rune.GLUTTONY, Rune.GREED, Rune.SLOTH, Rune.WRATH, Rune.ENVY, Rune.PRIDE),
            runes(Rune.SPRING, Rune.SUMMER, Rune.AUTUMN, Rune.WINTER, Rune.MANA),
            runes(Rune.FIRE, Rune.WATER, Rune.AIR, Rune.EARTH))),

    ORE_MYSTERY("ore_mystery", 80, new int[] { 1, 9, 15, 35, 40 }, new int[] { 4, 36, 60, 0, 0 },
            List.of(List.of(() -> new ItemStack(ExtraBotanyItems.orichalcos, 32)),
                    List.of(() -> ChemicalHelper.get(ingot, CMMaterials.AlfSteel, 8),
                            () -> new ItemStack(ExtraBotanyItems.orichalcos)),
                    List.of(() -> new ItemStack(BotaniaItems.terrasteel, 12),
                            () -> ChemicalHelper.get(ingot, GTMaterials.Chromium, 12),
                            () -> ChemicalHelper.get(ingot, GTMaterials.Platinum, 12),
                            () -> ChemicalHelper.get(ingot, GTMaterials.Palladium, 12)),
                    List.of(() -> new ItemStack(BotaniaItems.elementium, 16),
                            () -> new ItemStack(BotaniaItems.dragonstone, 16),
                            () -> ChemicalHelper.get(ingot, GTMaterials.Aluminium, 16),
                            () -> ChemicalHelper.get(ingot, GTMaterials.Manganese, 16),
                            () -> ChemicalHelper.get(dust, GTMaterials.Calcium, 16),
                            () -> ChemicalHelper.get(dust, GTMaterials.Sulfur, 16)),
                    List.of(() -> new ItemStack(Items.IRON_INGOT, 32), () -> new ItemStack(Items.GOLD_INGOT, 32),
                            () -> new ItemStack(Items.COPPER_INGOT, 32), () -> new ItemStack(BotaniaItems.manaSteel, 32),
                            () -> new ItemStack(Items.DIAMOND, 32), () -> new ItemStack(Items.AMETHYST_SHARD, 32),
                            () -> new ItemStack(Items.EMERALD, 32), () -> ChemicalHelper.get(ingot, GTMaterials.Tin, 32)))),

    // 保持旧存档的五种星色编号不变。第六档为棱彩，恶魔池使用千分权重。
    DEMON_FEAST("demon_feast", 120, new int[] { 19, 80, 100, 300, 500, 1 },
            new int[] { 38, 160, 200, 600, 0, 2 },
            List.of(List.of(() -> CMItems.MIXIN_WILL_PROCESSOR_MAINFRAME.asStack(8)),
                    List.of(() -> CMItems.BLOODY_NANO_PROCESSOR_MAINFRAME.asStack(4),
                            () -> CMItems.PERFECT_MINE_KEY.asStack()),
                    List.of(() -> CMItems.WILL_RESISTOR.asStack(8), () -> CMItems.WILL_CAPACITOR.asStack(8),
                            () -> CMItems.WILL_INDUCTOR.asStack(8), () -> CMItems.WILL_DIODE.asStack(8),
                            () -> CMItems.WILL_TRANSISTOR.asStack(8), () -> CMItems.WILL_SOC.asStack(8),
                            () -> new ItemStack(BloodMagicItems.DEMONIC_SLATE.get(), 4),
                            () -> new ItemStack(BloodMagicItems.ETHEREAL_SLATE.get(), 8)),
                    List.of(() -> new ItemStack(BloodMagicItems.HELLFORGED_INGOT.get(), 16),
                            () -> CMItems.BROKEN_MINE_KEY.asStack(),
                            () -> new ItemStack(BloodMagicItems.DUNGEON_MINE_KEY.get(), 2),
                            () -> CMItems.BLOOD_RESISTOR.asStack(12), () -> CMItems.BLOOD_CAPACITOR.asStack(12),
                            () -> CMItems.BLOOD_INDUCTOR.asStack(12), () -> CMItems.BLOOD_DIODE.asStack(12),
                            () -> CMItems.BLOOD_TRANSISTOR.asStack(12), () -> CMItems.BLOODY_CHIP.asStack(12)),
                    // 选自 bloodmagic:chests/standard_dungeon/poor_loot，固定份量方便 EMI 查阅。
                    List.of(() -> new ItemStack(BloodMagicItems.COPPER_FRAGMENT.get(), 10),
                            () -> new ItemStack(BloodMagicItems.IRON_FRAGMENT.get(), 6),
                            () -> new ItemStack(BloodMagicItems.GOLD_FRAGMENT.get(), 5),
                            () -> new ItemStack(Items.FEATHER, 5), () -> new ItemStack(Items.ROTTEN_FLESH, 6),
                            () -> new ItemStack(Items.GUNPOWDER, 5), () -> new ItemStack(Items.STICK, 12)),
                    List.of(() -> CMItems.ULTRA_PRECISION_DEMONIC_COMPONENT.asStack())));

    public static final int PRISMATIC = 5;
    private static final int WILL_PARTS = 6;

    public static final String KEY = "WishPool";
    public static final int DURATION = 200;
    public final int cycle;
    public final String id;
    public final ResourceLocation banner;
    public static final Supplier<Item> COST = () -> CMItems.WISH_BEE.get();
    // 与流星颜色顺序一致，钻石、金、紫、蓝、白。每次取全新的栈，数量也是奖励的一部分。
    private final List<List<Supplier<ItemStack>>> groups;
    private final int[] weights;
    private final int[] tenth;

    private static List<Supplier<ItemStack>> runes(Rune... runes) {
        List<Supplier<ItemStack>> result = new ArrayList<>();
        for (var rune : runes) result.add(() -> new ItemStack(rune.result()));
        return List.copyOf(result);
    }

    @CN("符文盛宴")
    @EN("Rune Feast")
    public static Lang feast;
    @CN("恶魔盛宴")
    @EN("Demonic Feast")
    public static Lang demon;
    @CN({ "每 10 抽必得蓝色及以上奖励", "第 120 抽 · 钻石 90%%，棱彩 10%%",
            "棱彩 · 0.1%% · 超精密恶魔组件", "钻石 · 1.9%% · 注元意志处理器主机 ×8",
            "金色 · 8%% · 血染微处理主机 ×4、万能钥匙 ×1 或意志组件全套",
            "全套含电阻、电容、电感、二极管、晶体管、意志 SoC 各 ×8",
            "紫色 · 10%% · 意志组件 ×8、恶魔石板 ×4 或幽冥石板 ×8",
            "蓝色 · 30%% · 恶魔锭 ×16、钥匙碎片、矿工钥匙 ×2 或血染组件 ×12",
            "白色 · 50%% · 恶魔领域杂物", "每抽消耗 1 枚许愿蜂和 1 个恶魔钢块",
            "十抽保底 · 蓝 60%%、紫 20%%、金 16%%、钻石 3.8%%、棱彩 0.2%%" })
    @EN({ "Every 10th wish grants blue or better", "120th wish · 90%% diamond, 10%% prismatic",
            "Prismatic · 0.1%% · Ultra-Precision Demonic Component", "Diamond · 1.9%% · 8 Will Processor Mainframes",
            "Gold · 8%% · 4 Bloody Mainframes, a Perfect Foreman's Key or a full Will set",
            "Set · 8 each of resistors, capacitors, inductors, diodes, transistors and Will SoCs",
            "Purple · 10%% · 8 Will parts, 4 Demonic Slates or 8 Ethereal Slates",
            "Blue · 30%% · 16 Hellforged Ingots, a key fragment, 2 Miner's Keys or 12 Bloody parts",
            "White · 50%% · Demon Realm supplies", "1 Wish Bee and 1 Hellforged Block per wish",
            "10th · 60%% blue, 20%% purple, 16%% gold, 3.8%% diamond, 0.2%% prismatic" })
    public static Lang[] demonRules;
    @CN("健康游戏，谨慎赌博")
    @EN("Play responsibly. Gamble with caution.")
    public static Lang reminder;
    @CN("矿石奥秘")
    @EN("Ore Mysteries")
    public static Lang ore;
    @CN({ "每 10 抽必得紫色或以上奖励", "每 80 抽必得奥利哈钢 ×32",
            "十抽保底 · 紫色 %s%%，金色 %s%%，钻石 %s%%",
            "金色 · %s%% · 精灵钢 ×8 或奥利哈钢 ×1", "紫色 · %s%% · %s 种，各 ×%s",
            "蓝色 · %s%% · %s 种，各 ×%s", "白色 · %s%% · %s 种，各 ×%s" })
    @EN({ "Every 10th draw grants purple or better", "Every 80th draw grants 32 Orichalcos",
            "10th · Purple %s%%, gold %s%%, diamond %s%%",
            "Gold · %s%% · 8 Alfsteel or 1 Orichalcos", "Purple · %s%% · %s types, %s each",
            "Blue · %s%% · %s types, %s each", "White · %s%% · %s types, %s each" })
    public static Lang[] minerals;
    @CN({ "每 10 抽必得四级符文", "每 120 抽必得视域符文",
            "概率详细", "%s 级符文 · %s%%（每种约 %s%%）", "每抽消耗 1 个%s · 单抽和十连均为 %s 秒" })
    @EN({ "Every 10th draw guarantees a tier IV rune", "Every 120th draw grants a Horizen Rune",
            "Probability details",
            "Tier %s · %s%% (~%s%% each)", "1 %s per wish · %s s for one or ten wishes" })
    public static Lang[] rules;

    WishPool(String id, int cycle, int[] weights, int[] tenth, List<List<Supplier<ItemStack>>> groups) {
        this.id = id;
        this.banner = CTNHMana.id("textures/gui/wishing/" + id + ".png");
        this.cycle = cycle;
        this.weights = weights;
        this.tenth = tenth;
        this.groups = groups;
    }

    public Component title() {
        return switch (this) {
            case RUNE_FEAST -> feast.translate();
            case ORE_MYSTERY -> ore.translate();
            case DEMON_FEAST -> demon.translate();
        };
    }

    public ItemStack extraCost() {
        return this == DEMON_FEAST ? new ItemStack(BloodMagicItems.HELLFORGED_BLOCK.get()) : ItemStack.EMPTY;
    }

    public Component guarantee(int index) {
        if (this == DEMON_FEAST) return demonRules[index].translate();
        return (this == ORE_MYSTERY ? minerals : rules)[index].translate();
    }

    public Component grandName() {
        var stack = groups.get(0).get(0).get();
        return Component.empty().append(stack.getHoverName()).append(stack.getCount() == 1 ? "" : " ×" + stack.getCount());
    }

    public static WishPool byId(String id) {
        for (var pool : values()) if (pool.id.equals(id)) return pool;
        return RUNE_FEAST;
    }

    /** 计数从 1 开始，提前出大奖不重置固定里程碑。 */
    int groupFor(int draw, int roll) {
        if (draw % cycle == 0) return this == DEMON_FEAST && roll < 100 ? PRISMATIC : 0;
        int[] rates = draw % 10 == 0 ? tenth : weights;
        for (int i = 0; i < rates.length; i++) {
            roll -= rates[i];
            if (roll < 0) return i;
        }
        throw new IllegalArgumentException("Invalid wish roll");
    }

    // 每颗星占三位，1～5 表示钻石到白色，6 表示棱彩，0 表示没有这一颗。十连共用一个整数同步和存档。
    int rollBatch(RandomSource random, int completed, int count) {
        int stars = 0;
        for (int i = 0; i < count; i++) {
            int group = groupFor(completed + i + 1, random.nextInt(this == DEMON_FEAST ? 1000 : 100));
            stars |= (group + 1) << (3 * i);
        }
        return stars;
    }

    public static int starGroup(int stars, int index) {
        return ((stars >>> (3 * index)) & 7) - 1;
    }

    List<ItemStack> reward(RandomSource random, int group) {
        var choices = groups.get(group);
        // 金色的全套只占一个选项。六件物品一起写入配方，输出模拟也会检查全套空间。
        boolean goldSet = this == DEMON_FEAST && group == 1;
        int index = random.nextInt(choices.size() + (goldSet ? 1 : 0));
        if (index == choices.size()) {
            return groups.get(2).subList(0, WILL_PARTS).stream().map(Supplier::get).toList();
        }
        return List.of(choices.get(index).get());
    }

    public List<ItemStack> rewards() {
        List<ItemStack> items = new ArrayList<>();
        if (this == DEMON_FEAST) items.add(groups.get(PRISMATIC).get(0).get());
        for (int i = 0; i < PRISMATIC; i++) {
            for (var stack : groups.get(i)) items.add(stack.get());
        }
        return items;
    }

    public List<Component> odds() {
        List<Component> lines = new ArrayList<>();
        lines.add(rules[2].translate().withStyle(ChatFormatting.GOLD));
        if (this == DEMON_FEAST) {
            for (int i = 2; i <= 8; i++) {
                lines.add(demonRules[i].translate().withStyle(switch (i) {
                    case 2 -> ChatFormatting.LIGHT_PURPLE;
                    case 3 -> ChatFormatting.AQUA;
                    case 4, 5 -> ChatFormatting.GOLD;
                    case 6 -> ChatFormatting.DARK_PURPLE;
                    case 7 -> ChatFormatting.BLUE;
                    default -> ChatFormatting.WHITE;
                }));
            }
            lines.add(demonRules[10].translate());
            lines.add(guarantee(1));
            lines.add(demonRules[9].translate());
            lines.add(reminder.translate().withStyle(ChatFormatting.GRAY));
            return lines;
        }
        lines.add(Component.empty().append(grandName()).append(" · " + weights[0] + "%").withStyle(ChatFormatting.AQUA));
        for (int i = 1; i < groups.size(); i++) {
            if (this == ORE_MYSTERY) {
                var choices = groups.get(i);
                lines.add(i == 1 ? minerals[3].translate(weights[i]) :
                        minerals[2 + i].translate(weights[i], choices.size(), choices.get(0).get().getCount()));
                continue;
            }
            double percent = weights[i];
            lines.add(rules[3].translate(groups.size() - i, percent,
                    String.format(Locale.ROOT, "%.3f", percent / groups.get(i).size())));
        }
        lines.add(guarantee(0).copy().withStyle(ChatFormatting.LIGHT_PURPLE));
        if (this == ORE_MYSTERY) lines.add(minerals[2].translate(tenth[2], tenth[1], tenth[0]));
        lines.add(guarantee(1).copy().withStyle(ChatFormatting.GOLD));
        lines.add(rules[4].translate(COST.get().getDescription(), DURATION / 20));
        lines.add(reminder.translate().withStyle(ChatFormatting.GRAY));
        return lines;
    }
}
