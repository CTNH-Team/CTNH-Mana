package com.magicbee.ctnhmana.common.event;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.ctnhlang.Key;
import com.magicbee.ctnhmana.CTNHMana;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

@Mod.EventBusSubscriber(modid = CTNHMana.MODID)
public final class BeeAdvancements {

    private static final ResourceLocation ROOT = CTNHMana.id("bee/root");

    private BeeAdvancements() {}

    // 发现任意一条分支时静默点亮页签。探索和战斗互不要求对方先完成。
    @SubscribeEvent
    public static void discover(AdvancementEvent.AdvancementEarnEvent event) {
        var advancement = event.getAdvancement();
        if (advancement.getParent() == null || !(event.getEntity() instanceof ServerPlayer player)) return;
        var root = advancement.getRoot();
        if (ROOT.equals(root.getId())) player.getAdvancements().award(root, "discover");
    }

    @Key("advancements.ctnhmana.bee.root.title")
    @CN("蜜蜂的视野")
    @EN("A Bee’s View")
    public static Lang rootTitle;

    @Key("advancements.ctnhmana.bee.root.description")
    @CN("从蜜蜂的眼中，看见这个世界。")
    @EN("See the world through the eyes of a bee.")
    public static Lang rootDescription;

    @Key("advancements.ctnhmana.bee.picnic.title")
    @CN("贴贴~")
    @EN("Snuggle Up~")
    public static Lang picnicTitle;

    @Key("advancements.ctnhmana.bee.picnic.description")
    @CN("到达觉恋野餐。")
    @EN("Visit the Satori and Koishi picnic.")
    public static Lang picnicDescription;

    @Key("advancements.ctnhmana.bee.past.title")
    @CN("蜜蜂的旧日")
    @EN("Days of Bees Gone By")
    public static Lang pastTitle;

    @Key("advancements.ctnhmana.bee.past.description")
    @CN("探索 CTNHMana 的全部三座结构。")
    @EN("Explore all three CTNH Mana structures.")
    public static Lang pastDescription;

    @Key("advancements.ctnhmana.bee.return.title")
    @CN("蜜蜂归来！")
    @EN("The Bee Returns!")
    public static Lang returnTitle;

    @Key("advancements.ctnhmana.bee.return.description")
    @CN("召唤出究极无敌魔力大悲Bee。")
    @EN("Summon the Ultimate Invincible Mana Bee.")
    public static Lang returnDescription;

    @Key("advancements.ctnhmana.bee.farewell.title")
    @CN("蜜蜂的离去")
    @EN("The Bee’s Farewell")
    public static Lang farewellTitle;

    @Key("advancements.ctnhmana.bee.farewell.description")
    @CN("击败究极无敌魔力大悲Bee。怎么可能，你是不是作弊了？")
    @EN("Defeat the Ultimate Invincible Mana Bee. How is that possible? Did you cheat?")
    public static Lang farewellDescription;
}
