package com.toxiccities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Zombie;

import java.util.List;

/** Spawns extra zombies around players who stand in gas, never more than the configured cap. */
public final class GasZombies {
    public static final String TAG = "toxiccities_gas_zombie";

    private GasZombies() {}

    public static void trySpawn(ServerPlayer player, ServerLevel level, int gas) {
        if (!ToxicConfig.ZOMBIES_ENABLED.get() || gas <= GasZones.NONE) {
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }

        double chance = switch (gas) {
            case GasZones.THIN -> ToxicConfig.ZOMBIE_CHANCE_THIN.get();
            case GasZones.DENSE -> ToxicConfig.ZOMBIE_CHANCE_DENSE.get();
            default -> ToxicConfig.ZOMBIE_CHANCE_TOXIC.get();
        };
        RandomSource rnd = player.getRandom();
        if (rnd.nextDouble() >= chance) {
            return;
        }

        List<Zombie> nearby = level.getEntitiesOfClass(Zombie.class,
                player.getBoundingBox().inflate(48.0),
                z -> z.isAlive() && z.getTags().contains(TAG));
        if (nearby.size() >= ToxicConfig.MAX_ZOMBIES.get()) {
            return;
        }

        int minDist = ToxicConfig.ZOMBIE_MIN_DISTANCE.get();
        int maxDist = Math.max(minDist + 1, ToxicConfig.ZOMBIE_MAX_DISTANCE.get());

        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = rnd.nextDouble() * Math.PI * 2.0;
            double dist = minDist + rnd.nextDouble() * (maxDist - minDist);
            int x = Mth.floor(player.getX() + Math.cos(angle) * dist);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * dist);

            BlockPos feet = findStandingSpot(level, x, player.getBlockY(), z);
            if (feet == null) {
                continue;
            }
            if (GasZones.levelAt(level, feet) <= GasZones.NONE) {
                continue;
            }

            Zombie zombie = EntityType.ZOMBIE.create(level);
            if (zombie == null) {
                return;
            }
            zombie.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, rnd.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(zombie)) {
                continue;
            }

            zombie.finalizeSpawn(level, level.getCurrentDifficultyAt(feet), MobSpawnType.EVENT, null, null);
            zombie.addTag(TAG);
            if (ToxicConfig.ZOMBIES_SUNPROOF.get()) {
                zombie.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 24000, 0, false, false));
            }
            zombie.setTarget(player);
            level.addFreshEntity(zombie);
            return;
        }
    }

    /** A spot with solid floor and two blocks of air, near the player's height. Never loads new chunks. */
    private static BlockPos findStandingSpot(ServerLevel level, int x, int aroundY, int z) {
        for (int dy = 4; dy >= -8; dy--) {
            BlockPos feet = new BlockPos(x, aroundY + dy, z);
            if (!level.isLoaded(feet)) {
                return null;
            }
            BlockPos below = feet.below();
            if (level.getBlockState(feet).isAir()
                    && level.getBlockState(feet.above()).isAir()
                    && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                return feet;
            }
        }
        return null;
    }
}
