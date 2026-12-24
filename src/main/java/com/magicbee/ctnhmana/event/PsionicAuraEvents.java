package com.magicbee.ctnhmana.event;

import com.gregtechceu.gtceu.api.machine.IMachineBlockEntity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import com.magicbee.ctnhmana.CTNHMana;
import com.magicbee.ctnhmana.common.aura.PsionicAuraManager;
import com.magicbee.ctnhmana.common.multiblock.BaseManaMultiBlockMachine;
import com.magicbee.ctnhmana.registry.CMItems;

/** 只接收服务端事件，区块加载回调不读取方块，也不请求相邻区块。 */
@Mod.EventBusSubscriber(modid = CTNHMana.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PsionicAuraEvents {

    @SubscribeEvent
    public static void onLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) {
            PsionicAuraManager.get(level).onLoad(chunk.getPos());
        }
    }

    @SubscribeEvent
    public static void onUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) {
            PsionicAuraManager.get(level).onUnload(chunk.getPos());
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (!(event.level instanceof ServerLevel level)) return;
        var manager = PsionicAuraManager.get(level);
        if (event.phase == TickEvent.Phase.START) manager.tickDecay();
        else manager.flushChanges();
    }

    @SubscribeEvent
    public static void onAuraChanged(PsionicAuraManager.ChunkChanged event) {
        var chunk = event.level.getChunkSource().getChunkNow(event.pos.x, event.pos.z);
        if (chunk == null) return;
        for (var entity : chunk.getBlockEntities().values()) {
            if (!entity.isRemoved() && entity instanceof IMachineBlockEntity holder &&
                    holder.getMetaMachine() instanceof BaseManaMultiBlockMachine machine && machine.isFormed()) {
                machine.refreshAuraSpeed();
            }
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        var entity = event.getEntity();
        if (entity.level() instanceof ServerLevel level) {
            PsionicAuraManager.get(level).tickLiving(entity);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        var entity = event.getEntity();
        if (entity.level() instanceof ServerLevel level) {
            PsionicAuraManager.get(level).removeLiving(entity);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ItemEntity item &&
                item.getItem().is(CMItems.SPIRIT_REALM_FRAGMENT.get())) {
            PsionicAuraManager.get(level).trackFragment(item);
        }
    }

    /** 传送时按离开的维度清理，不能依赖实体当前所在的维度。 */
    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof ItemEntity item) {
            PsionicAuraManager.get(level).removeFragment(item);
        }
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof LivingEntity entity) {
            PsionicAuraManager.get(level).removeLiving(entity);
        }
    }

    /** 伤害可能发生在移动或注入之后、刻末刷新之前，因此直接查询双方当前位置。 */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        var target = event.getEntity();
        if (!(target.level() instanceof ServerLevel level)) return;
        var manager = PsionicAuraManager.get(level);
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker.level() == level) {
            var attack = manager.influenceAt(attacker.blockPosition());
            if (attack != null) attack.type().onAttack(event, attack.level());
        }
        if (event.isCanceled()) return;
        var defense = manager.influenceAt(target.blockPosition());
        if (defense != null) defense.type().onHurt(event, defense.level());
    }
}
