package com.magicbee.ctnhmana.registry;

import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import com.magicbee.ctnhmana.client.render.BeeNukeProjectileRenderer;
import com.magicbee.ctnhmana.client.render.CollapseRenderer;
import com.magicbee.ctnhmana.client.render.CollapserRenderer;
import com.magicbee.ctnhmana.client.render.CressonRenderer;
import com.magicbee.ctnhmana.client.render.DeltaSparkRenderer;
import com.magicbee.ctnhmana.client.render.GiantBeeRenderer;
import com.magicbee.ctnhmana.client.render.MaliciousThermalilyProjectileRenderer;
import com.magicbee.ctnhmana.client.render.ManaBeeRenderer;
import com.magicbee.ctnhmana.client.render.NullBodyRenderer;
import com.magicbee.ctnhmana.client.render.OmegaSparkRenderer;
import com.magicbee.ctnhmana.client.render.PixieRenderer;
import com.magicbee.ctnhmana.client.render.RainbowFishRenderer;
import com.magicbee.ctnhmana.client.render.RoyalServantBeeRenderer;
import com.magicbee.ctnhmana.client.render.TerraWaveRenderer;
import com.magicbee.ctnhmana.client.render.VoidBulletRenderer;
import com.magicbee.ctnhmana.client.render.WitherAconiteProjectileRenderer;
import com.magicbee.ctnhmana.client.render.WorldTreeHeartRenderer;
import com.magicbee.ctnhmana.common.entity.Collapse;
import com.magicbee.ctnhmana.common.entity.Collapser;
import com.magicbee.ctnhmana.common.entity.Cresson;
import com.magicbee.ctnhmana.common.entity.DeltaSpark;
import com.magicbee.ctnhmana.common.entity.GiantBee;
import com.magicbee.ctnhmana.common.entity.Kingdom;
import com.magicbee.ctnhmana.common.entity.ManaBee;
import com.magicbee.ctnhmana.common.entity.NullBody;
import com.magicbee.ctnhmana.common.entity.OmegaSpark;
import com.magicbee.ctnhmana.common.entity.Pixie;
import com.magicbee.ctnhmana.common.entity.RainbowFish;
import com.magicbee.ctnhmana.common.entity.RoyalServantBee;
import com.magicbee.ctnhmana.common.entity.WorldTreeHeart;
import com.magicbee.ctnhmana.common.entity.projectile.BeeNukeProjectile;
import com.magicbee.ctnhmana.common.entity.projectile.CressonMissile;
import com.magicbee.ctnhmana.common.entity.projectile.MaliciousThermalilyProjectile;
import com.magicbee.ctnhmana.common.entity.projectile.TerraWave;
import com.magicbee.ctnhmana.common.entity.projectile.VoidBullet;
import com.magicbee.ctnhmana.common.entity.projectile.WitherAconiteProjectile;
import com.tterrag.registrate.util.entry.EntityEntry;

import static com.magicbee.ctnhmana.CTNHMana.REGISTRATE;

public class CMEntities {

    public static final EntityEntry<WorldTreeHeart> WORLD_TREE_HEART = REGISTRATE
            .entity("world_tree_heart", WorldTreeHeart::new, MobCategory.MISC)
            .cnlang("世界树之心")
            .lang("Heart of the World Tree")
            .properties(props -> props.sized(1.6F, 1.6F).fireImmune().setTrackingRange(8).setUpdateInterval(20))
            .renderer(() -> WorldTreeHeartRenderer::new)
            .register();

    public static final EntityEntry<ManaBee> MANA_BEE = REGISTRATE
            .entity("mana_bee", ManaBee::new, MobCategory.CREATURE)
            .cnlang("魔力蜜蜂")
            .lang("Mana Bee")
            .properties(props -> props.sized(0.7F, 0.6F).setTrackingRange(8).setUpdateInterval(1))
            .attributes(ManaBee::createAttributes)
            .loot((tables, type) -> tables.add(type, LootTable.lootTable()))
            .renderer(() -> ManaBeeRenderer::new)
            .register();

    public static final EntityEntry<RainbowFish> RAINBOW_FISH = REGISTRATE
            .entity("rainbow_fish", RainbowFish::new, MobCategory.WATER_AMBIENT)
            .cnlang("彩虹鱼")
            .lang("Rainbow Fish")
            .properties(props -> props.sized(0.5F, 0.3F).setTrackingRange(6))
            .attributes(RainbowFish::createAttributes)
            .loot((tables, type) -> tables.add(type, LootTable.lootTable()))
            .renderer(() -> RainbowFishRenderer::new)
            .register();

    private static LootTable.Builder spiritFragmentLoot() {
        return LootTable.lootTable().withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(LootItem.lootTableItem(CMItems.SPIRIT_REALM_FRAGMENT.get())));
    }

    public static final EntityEntry<Cresson> CRESSON = REGISTRATE
            .entity("cresson", Cresson::new, MobCategory.MONSTER)
            .cnlang("无垠回荡克雷松")
            .lang("Cresson, the Boundless Echo")
            .properties(props -> props.sized(Cresson.SIZE, Cresson.SIZE).fireImmune().setTrackingRange(12)
                    .setUpdateInterval(1))
            .attributes(Cresson::createAttributes)
            .loot((tables, type) -> tables.add(type, LootTable.lootTable()))
            .renderer(() -> CressonRenderer::new)
            .register();

    public static final EntityEntry<CressonMissile> CRESSON_MISSILE = REGISTRATE
            .entity("cresson_missile", CressonMissile::new, MobCategory.MISC)
            .cnlang("克雷松追踪导弹")
            .lang("Cresson Missile")
            .properties(props -> props.sized(0.5F, 0.5F).noSave().setTrackingRange(10).setUpdateInterval(1))
            .renderer(() -> CressonRenderer.Missile::new)
            .register();

    public static final EntityEntry<Kingdom> KINGDOM = REGISTRATE
            .entity("kingdom", Kingdom::new, MobCategory.MISC)
            .cnlang("国度")
            .lang("Kingdom")
            .properties(props -> props.sized(0.1F, 0.1F).fireImmune().setTrackingRange(10))
            .renderer(() -> CressonRenderer.Field::new)
            .register();

    public static final EntityEntry<Pixie> PIXIE = REGISTRATE
            .entity("pixie", Pixie::new, MobCategory.CREATURE)
            .cnlang("小精灵")
            .lang("Pixie")
            .properties(props -> props.sized(0.35F, 0.6F).setTrackingRange(8))
            .attributes(Pixie::createAttributes)
            .loot((tables, type) -> tables.add(type, LootTable.lootTable()))
            .renderer(() -> PixieRenderer::new)
            .register();

    public static final EntityEntry<NullBody> NULL_BODY = REGISTRATE
            .entity("null_body", NullBody::new, MobCategory.MONSTER)
            .cnlang("空值体")
            .lang("Null Body")
            .properties(props -> props.sized(0.65F, 2.06F).fireImmune().setTrackingRange(10).setUpdateInterval(1))
            .attributes(NullBody::createAttributes)
            .loot((tables, type) -> tables.add(type, spiritFragmentLoot()))
            .renderer(() -> NullBodyRenderer::new)
            .register();

    public static final EntityEntry<Collapser> COLLAPSER = REGISTRATE
            .entity("collapser", Collapser::new, MobCategory.MONSTER)
            .cnlang("坍缩者")
            .lang("Collapser")
            .properties(props -> props.sized(0.6F, 2.1F).fireImmune().setTrackingRange(10).setUpdateInterval(1))
            .attributes(Collapser::createAttributes)
            .loot((tables, type) -> tables.add(type, spiritFragmentLoot()))
            .renderer(() -> CollapserRenderer::new)
            .register();

    public static final EntityEntry<Collapse> COLLAPSE = REGISTRATE
            .entity("collapse", Collapse::new, MobCategory.MONSTER)
            .cnlang("坍缩体")
            .lang("Collapse")
            .properties(props -> props.sized(1.65F, 1.3F).fireImmune().setTrackingRange(10).setUpdateInterval(1))
            .attributes(Collapse::createAttributes)
            .loot((tables, type) -> tables.add(type, spiritFragmentLoot()))
            .renderer(() -> CollapseRenderer::new)
            .register();

    public static final EntityEntry<TerraWave> TERRA_WAVE = REGISTRATE
            .entity("terra_wave", TerraWave::new, MobCategory.MISC)
            .cnlang("泰拉剑气")
            .lang("Terra Wave")
            .properties(props -> props.sized(1.4F, 0.6F).noSave().setTrackingRange(8).setUpdateInterval(1))
            .renderer(() -> TerraWaveRenderer::new)
            .register();

    public static final EntityEntry<VoidBullet> VOID_BULLET = REGISTRATE
            .entity("void_bullet", VoidBullet::new, MobCategory.MISC)
            .cnlang("虚无子弹")
            .lang("Void Bullet")
            .properties(props -> props.sized(0.25F, 0.25F).noSave().setTrackingRange(10).setUpdateInterval(1))
            .renderer(() -> VoidBulletRenderer::new)
            .register();

    public static EntityEntry<DeltaSpark> DELTA_SPARK = REGISTRATE
            .entity("delta_spark", DeltaSpark::new, MobCategory.MISC)
            .cnlang("德尔塔火花")
            .lang("Delta Spark")
            .properties(props -> props.sized(0.2F, 0.2F))
            .renderer(() -> DeltaSparkRenderer::new)
            .register();

    public static EntityEntry<OmegaSpark> OMEGA_SPARK = REGISTRATE
            .entity("omega_spark", OmegaSpark::new, MobCategory.MISC)
            .cnlang("欧米茄火花")
            .lang("Omega Spark")
            .properties(props -> props.sized(0.2F, 0.2F))
            .renderer(() -> OmegaSparkRenderer::new)
            .register();

    public static EntityEntry<GiantBee> GIANT_BEE = REGISTRATE
            .entity("giant_bee", GiantBee::new, MobCategory.MISC)
            .cnlang("超级无敌魔力大悲Bee")
            .lang("SuperUltraGaintManaBee")
            .properties(props -> props.sized(0.7F * GiantBee.SCALE, 0.91F * GiantBee.SCALE)
                    .setTrackingRange(16)
                    .setUpdateInterval(3)
                    .setShouldReceiveVelocityUpdates(true))
            .attributes(GiantBee::createAttributes)
            .renderer(() -> GiantBeeRenderer::new)
            .register();

    /** 皇家侍从Bee：模型与普通蜜蜂一致（原版 BeeRenderer），只能由巨蜂召唤 */
    public static EntityEntry<RoyalServantBee> ROYAL_SERVANT_BEE = REGISTRATE
            .entity("royal_servant_bee", RoyalServantBee::new, MobCategory.MISC)
            .cnlang("超级无敌皇家侍从Bee")
            .lang("RoyalServantBee")
            .properties(props -> props.sized(0.7F, 1.2F)
                    .setTrackingRange(16)
                    .setUpdateInterval(3)
                    .setShouldReceiveVelocityUpdates(true))
            .attributes(RoyalServantBee::createAttributes)
            .renderer(() -> RoyalServantBeeRenderer::new)
            .register();

    /** 凋灵兔葵投掷物（巨蜂巡空时丢下，落地生成凋灵云） */
    public static EntityEntry<WitherAconiteProjectile> WITHER_ACONITE_PROJECTILE = REGISTRATE
            .entity("wither_aconite_projectile", WitherAconiteProjectile::new, MobCategory.MISC)
            .cnlang("凋灵兔葵")
            .lang("Wither Aconite")
            .properties(props -> props.sized(0.25F, 0.25F)
                    .setTrackingRange(16)
                    .setUpdateInterval(3)
                    .setShouldReceiveVelocityUpdates(true))
            .renderer(() -> WitherAconiteProjectileRenderer::new)
            .register();

    /** 恶意热爆花投掷物（巨蜂二阶段八方向抛射，落地爆炸） */
    public static EntityEntry<MaliciousThermalilyProjectile> MALICIOUS_THERMALILY_PROJECTILE = REGISTRATE
            .entity("malicious_thermalily_projectile", MaliciousThermalilyProjectile::new, MobCategory.MISC)
            .cnlang("恶意热爆花")
            .lang("Malicious Thermalily")
            .properties(props -> props.sized(0.25F, 0.25F)
                    .setTrackingRange(16)
                    .setUpdateInterval(3)
                    .setShouldReceiveVelocityUpdates(true))
            .renderer(() -> MaliciousThermalilyProjectileRenderer::new)
            .register();

    /** 蜜蜂核弹投掷物（巨蜂第三阶段朝玩家抛射，命中 25 半径凋零伤害 + 蜜蜡实心块） */
    public static EntityEntry<BeeNukeProjectile> BEE_NUKE_PROJECTILE = REGISTRATE
            .entity("bee_nuke_projectile", BeeNukeProjectile::new, MobCategory.MISC)
            .cnlang("蜜蜂核弹")
            .lang("Bee Nuke")
            .properties(props -> props.sized(0.25F, 0.25F)
                    .setTrackingRange(16)
                    .setUpdateInterval(3)
                    .setShouldReceiveVelocityUpdates(true))
            .renderer(() -> BeeNukeProjectileRenderer::new)
            .register();

    public static void init() {}
}
