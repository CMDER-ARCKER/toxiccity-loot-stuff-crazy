package com.toxiccities;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;

/**
 * Decides how thick the gas is at a position.
 *
 * Gas only exists inside Lost Cities city chunks. Every building, every street chunk, every
 * cellar floor and every upstairs floor gets its own random roll, fixed by the world seed, so a
 * given building is always the same: some are clean, some are thin, some are deadly.
 */
public final class GasZones {
    public static final int NONE = 0;
    public static final int THIN = 1;
    public static final int DENSE = 2;
    public static final int TOXIC = 3;

    public enum Zone { OUTSIDE, STREET, ROOFTOP, INDOOR, CELLAR, SUBWAY }

    public record Reading(int level, Zone zone, String buildingId) {}

    private static final Reading NOTHING = new Reading(NONE, Zone.OUTSIDE, null);

    public static int levelAt(ServerLevel level, BlockPos pos) {
        return read(level, pos).level();
    }

    public static Reading read(ServerLevel level, BlockPos pos) {
        LostCitiesBridge.CityChunk c = LostCitiesBridge.chunkAt(level, pos);
        if (c == null || !c.city()) {
            return NOTHING;
        }

        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        int rel = pos.getY() - c.streetY();               // negative = below the street
        boolean underground = rel < -ToxicConfig.CELLAR_DEPTH.get();
        boolean openSky = level.getBrightness(LightLayer.SKY, pos) > ToxicConfig.ENCLOSED_SKY_LIGHT.get();

        Zone zone;
        if (underground) {
            zone = c.rail() ? Zone.SUBWAY : Zone.CELLAR;
        } else if (c.hasBuilding()) {
            zone = openSky ? Zone.ROOFTOP : Zone.INDOOR;
        } else {
            zone = Zone.STREET;
        }

        long seed = level.getSeed() + ToxicConfig.SEED_OFFSET.get();

        // Buildings share one roll across all their chunks. Street chunks roll on their own.
        double chunkRoll = c.hasBuilding()
                ? roll(seed, c.originX(), c.originZ(), 1)
                : roll(seed, cx, cz, 2);

        int gas = baseLevel(chunkRoll);

        switch (zone) {
            case STREET, ROOFTOP -> gas += ToxicConfig.OPEN_SHIFT.get();
            case CELLAR -> gas += ToxicConfig.CELLAR_SHIFT.get();
            case SUBWAY -> gas = Math.max(ToxicConfig.SUBWAY_MIN.get(), gas + ToxicConfig.CELLAR_SHIFT.get());
            default -> { }
        }

        // Every floor of a building (and every cellar level) can be a little better or worse.
        if (ToxicConfig.FLOOR_VARIATION.get() && (zone == Zone.INDOOR || zone == Zone.CELLAR)) {
            int floor = Math.floorDiv(rel, 6);
            double floorRoll = roll(seed, c.originX(), c.originZ(), 100 + floor);
            if (floorRoll < 0.20) {
                gas--;
            } else if (floorRoll > 0.80) {
                gas++;
            }
        }

        return new Reading(Mth.clamp(gas, NONE, TOXIC), zone, c.buildingId());
    }

    private static int baseLevel(double r) {
        double clean = ToxicConfig.CLEAN_CHANCE.get();
        double thin = clean + ToxicConfig.THIN_CHANCE.get();
        double dense = thin + ToxicConfig.DENSE_CHANCE.get();
        if (r < clean) {
            return NONE;
        }
        if (r < thin) {
            return THIN;
        }
        if (r < dense) {
            return DENSE;
        }
        return TOXIC;
    }

    /** Repeatable pseudo-random number in [0,1) for a place. Same inputs always give the same output. */
    private static double roll(long seed, int x, int z, int salt) {
        long h = seed ^ (x * 341873128712L) ^ (z * 132897987541L) ^ (salt * 0x9E3779B97F4A7C15L);
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return (h >>> 11) * (1.0 / (1L << 53));
    }

    public static int drainFor(int level) {
        return switch (level) {
            case THIN -> ToxicConfig.DRAIN_THIN.get();
            case DENSE -> ToxicConfig.DRAIN_DENSE.get();
            case TOXIC -> ToxicConfig.DRAIN_TOXIC.get();
            default -> 0;
        };
    }

    public static double damageFor(int level) {
        return switch (level) {
            case THIN -> ToxicConfig.DAMAGE_THIN.get();
            case DENSE -> ToxicConfig.DAMAGE_DENSE.get();
            case TOXIC -> ToxicConfig.DAMAGE_TOXIC.get();
            default -> 0.0;
        };
    }

    private GasZones() {}
}
