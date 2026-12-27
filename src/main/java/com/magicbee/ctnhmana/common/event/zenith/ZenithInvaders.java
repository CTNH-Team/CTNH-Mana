package com.magicbee.ctnhmana.common.event.zenith;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;

import com.ctnhlang.CN;
import com.ctnhlang.EN;
import com.magicbee.ctnhmana.common.entity.Cresson;
import com.magicbee.ctnhmana.event.ShroudEntityEvents;
import com.magicbee.ctnhmana.registry.CMEntities;
import tech.vixhentx.mcmod.ctnhlib.langprovider.Lang;

import java.util.List;

public final class ZenithInvaders {

    @CN("群星垂视 · 头顶传来低语，群星睁开了眼睛。")
    @EN("Watching Stars · A whisper overhead. The stars open their eyes.")
    public static Lang watchingStars;

    @CN("断层突击 · 错位的影子正从地面逼近。")
    @EN("Faultline Assault · Fractured shadows close in across the ground.")
    public static Lang faultline;

    @CN("失真回声 · 虚假的生命信号混入了现实。")
    @EN("Distorted Echo · False signs of life bleed into reality.")
    public static Lang distortedEcho;

    private static final int LOCAL_LIMIT = 16;

    private ZenithInvaders() {}

    /** 首领仅调用大型生物阵型，不触发随机扣血、清空电量等其他重度事件。 */
    public static boolean summonWave(ServerLevel level, ServerPlayer player, Cresson boss) {
        return spawn(level, player, 1 + level.random.nextInt(3), boss.remainingGuards());
    }

    /** 仅在抽中生物事件时查询附近数量，伪装宿主也占用名额。 */
    static boolean spawn(ServerLevel level, ServerPlayer player, int formation) {
        return spawn(level, player, formation, -1);
    }

    private static boolean spawn(ServerLevel level, ServerPlayer player, int formation, int guardSlots) {
        boolean bossWave = guardSlots >= 0;
        if (!player.isAlive() || player.isCreative() || player.isSpectator() ||
                level.getDifficulty() == Difficulty.PEACEFUL ||
                (!bossWave && !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)))
            return false;
        int available = bossWave ? 8 :
                LOCAL_LIMIT - level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32),
                        mob -> mob.isAlive() && ShroudEntityEvents.isShroud(mob)).size();
        if (available <= 0) return false;

        var eye = CMEntities.COLLAPSE.get();
        var striker = CMEntities.COLLAPSER.get();
        var mimic = CMEntities.NULL_BODY.get();
        List<EntityType<? extends Mob>> group;
        Lang warning;
        switch (formation) {
            case 1 -> {
                group = List.of(eye, eye, eye, eye, eye, eye, eye, eye);
                warning = watchingStars;
            }
            case 2 -> {
                group = List.of(striker, eye, striker, striker, striker, eye, striker, striker);
                warning = faultline;
            }
            case 3 -> {
                group = List.of(mimic, striker, eye, striker, mimic, eye, striker, eye);
                warning = distortedEcho;
            }
            default -> {
                group = List.of(List.<EntityType<? extends Mob>>of(eye, striker, mimic).get(level.random.nextInt(3)));
                warning = null;
            }
        }

        double start = level.random.nextDouble() * Math.PI * 2;
        int spawned = 0;
        for (int i = 0; i < group.size() && spawned < available; i++) {
            double angle = start + i * Math.PI * 2 / group.size();
            var type = group.get(i);
            if (bossWave && type == eye && guardSlots == 0) type = striker;
            if (place(level, player, type, angle, type == eye)) {
                spawned++;
                if (bossWave && type == eye) guardSlots--;
            }
        }
        if (spawned == 0) return false;
        if (warning != null) {
            player.displayClientMessage(warning.translate().withStyle(ChatFormatting.LIGHT_PURPLE), true);
            level.playSound(null, player.blockPosition(), SoundEvents.END_PORTAL_SPAWN,
                    SoundSource.HOSTILE, 0.55F, 0.75F);
        }
        return true;
    }

    private static boolean place(ServerLevel level, ServerPlayer player, EntityType<? extends Mob> type,
                                 double angle, boolean flying) {
        Mob mob = type.create(level);
        if (mob == null) return false;
        for (int attempt = 0; attempt < 12; attempt++) {
            // 优先保持阵型。狭窄地形下放宽角度，仍找不到安全落点就跳过这一只。
            double direction = angle + (level.random.nextDouble() - 0.5) * (attempt < 6 ? 0.8 : Math.PI * 2);
            int radius = 9 + level.random.nextInt(7);
            int y = flying && attempt < 8 ? 5 + level.random.nextInt(4) : 0;
            var base = BlockPos.containing(player.getX() + Math.cos(direction) * radius,
                    player.getY() + y, player.getZ() + Math.sin(direction) * radius);
            if (level.getChunkSource().getChunkNow(base.getX() >> 4, base.getZ() >> 4) == null) continue;
            for (int step = 0; step <= 8; step++) {
                var pos = base.above(step % 2 == 0 ? -step / 2 : (step + 1) / 2);
                if (!level.getWorldBorder().isWithinBounds(pos) || level.isOutsideBuildHeight(pos.below()) ||
                        level.isOutsideBuildHeight(pos.above(2)))
                    continue;
                if (!flying && !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP))
                    continue;
                mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
                var box = mob.getBoundingBox();
                if (!level.noCollision(box) || level.containsAnyLiquid(box) ||
                        !level.getEntities(mob, box, entity -> entity.isAlive()).isEmpty())
                    continue;
                mob.setTarget(player);
                if (!level.addFreshEntity(mob)) return false;
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, mob.getX(), mob.getY(0.5), mob.getZ(),
                        25, 0.45, 0.8, 0.45, 0.04);
                return true;
            }
        }
        return false;
    }
}
