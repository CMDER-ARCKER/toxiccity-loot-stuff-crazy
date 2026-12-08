package com.toxiccities;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import org.joml.Vector3f;

/**
 * Twice a second: read the gas level where each player stands and draw the gas clouds.
 * Once a second: refresh the marker effect that makes the client draw green fog.
 * Every 'checkSeconds': drain mask filters, and hurt anyone who is not (fully) protected.
 * Every zombie 'checkSeconds': maybe spawn a zombie.
 */
public final class GasTicker {
    private static final DustParticleOptions THIN_DUST =
            new DustParticleOptions(new Vector3f(0.72f, 0.80f, 0.28f), 2.4f);
    private static final DustParticleOptions DENSE_DUST =
            new DustParticleOptions(new Vector3f(0.45f, 0.72f, 0.16f), 3.0f);
    private static final DustParticleOptions TOXIC_DUST =
            new DustParticleOptions(new Vector3f(0.22f, 0.52f, 0.08f), 3.8f);

    private GasTicker() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side != LogicalSide.SERVER) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % 10 != 0) {
            return;
        }
        if (!player.isAlive() || player.isCreative() || player.isSpectator()) {
            return;
        }

        ServerLevel level = player.serverLevel();
        int gas = GasZones.levelAt(level, BlockPos.containing(player.getEyePosition()));
        if (gas == GasZones.NONE) {
            return;
        }

        if (ToxicConfig.PARTICLES.get()) {
            drawCloud(level, player, gas);
        }

        boolean wholeSecond = player.tickCount % 20 == 0;
        if (!wholeSecond) {
            return;
        }

        markGas(player, gas);

        int zombieInterval = ToxicConfig.ZOMBIE_CHECK_SECONDS.get() * 20;
        if (player.tickCount % zombieInterval == 0) {
            GasZombies.trySpawn(player, level, gas);
        }

        int intervalTicks = ToxicConfig.CHECK_SECONDS.get() * 20;
        if (player.tickCount % intervalTicks != 0) {
            return;
        }

        int units = GasZones.drainFor(gas);
        int unprotected = FieldframeBridge.protect(player, units);

        if (unprotected > 0) {
            double fraction = Math.min(1.0, unprotected / (double) units);
            hurt(player, gas, fraction, intervalTicks);
            player.displayClientMessage(
                    Component.translatable("message.toxiccities.unprotected",
                            Component.translatable("level.toxiccities." + gas))
                            .withStyle(ChatFormatting.RED),
                    true);
        } else {
            int left = FieldframeBridge.remaining(player);
            if (left >= 0 && left <= 30) {
                player.displayClientMessage(
                        Component.translatable("message.toxiccities.filter_low").withStyle(ChatFormatting.YELLOW),
                        true);
            }
        }
    }

    /** Tells the client how thick the gas is, so it can tint and thicken the fog. */
    private static void markGas(ServerPlayer player, int gas) {
        MobEffectInstance existing = player.getEffect(ModEffects.TOXIC_AIR.get());
        if (existing != null && existing.getAmplifier() != gas - 1) {
            player.removeEffect(ModEffects.TOXIC_AIR.get());
        }
        player.addEffect(new MobEffectInstance(ModEffects.TOXIC_AIR.get(), 50, gas - 1, false, false, false));
    }

    /** Green clouds floating around the player. Denser gas means more, bigger, darker clouds. */
    private static void drawCloud(ServerLevel level, ServerPlayer player, int gas) {
        RandomSource rnd = level.random;
        int clusters;
        int perCluster;
        DustParticleOptions dust;
        switch (gas) {
            case GasZones.THIN -> { clusters = 2; perCluster = 5; dust = THIN_DUST; }
            case GasZones.DENSE -> { clusters = 4; perCluster = 9; dust = DENSE_DUST; }
            default -> { clusters = 7; perCluster = 14; dust = TOXIC_DUST; }
        }

        for (int i = 0; i < clusters; i++) {
            double x = player.getX() + (rnd.nextDouble() - 0.5) * 14.0;
            double y = player.getY() + rnd.nextDouble() * 3.0;
            double z = player.getZ() + (rnd.nextDouble() - 0.5) * 14.0;
            if (!level.getBlockState(BlockPos.containing(x, y, z)).isAir()) {
                continue;
            }
            level.sendParticles(dust, x, y, z, perCluster, 1.6, 0.9, 1.6, 0.0);
        }
    }

    private static void hurt(ServerPlayer player, int gas, double fraction, int intervalTicks) {
        int duration = intervalTicks + 60;

        if (ToxicConfig.APPLY_EFFECTS.get()) {
            switch (gas) {
                case GasZones.THIN -> {
                    effect(player, MobEffects.WEAKNESS, duration, 0);
                }
                case GasZones.DENSE -> {
                    effect(player, MobEffects.WEAKNESS, duration, 0);
                    effect(player, MobEffects.CONFUSION, duration, 0);
                    effect(player, MobEffects.HUNGER, duration, 0);
                }
                case GasZones.TOXIC -> {
                    effect(player, MobEffects.WEAKNESS, duration, 1);
                    effect(player, MobEffects.CONFUSION, duration, 0);
                    effect(player, MobEffects.HUNGER, duration, 1);
                    effect(player, MobEffects.POISON, duration, 0);
                    effect(player, MobEffects.BLINDNESS, 60, 0);
                }
                default -> { }
            }
        }

        double damage = GasZones.damageFor(gas) * fraction;
        if (damage > 0.0) {
            player.hurt(player.level().damageSources().magic(), (float) damage);
        }
    }

    private static void effect(ServerPlayer player, MobEffect effect, int duration, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, duration, amplifier, false, false, true));
    }
}
