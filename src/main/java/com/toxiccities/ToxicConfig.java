package com.toxiccities;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

/**
 * Config file: config/toxiccities-common.toml (created the first time you start the game).
 */
public final class ToxicConfig {
    public static final ForgeConfigSpec SPEC;

    // zones
    public static final ForgeConfigSpec.DoubleValue CLEAN_CHANCE;
    public static final ForgeConfigSpec.DoubleValue THIN_CHANCE;
    public static final ForgeConfigSpec.DoubleValue DENSE_CHANCE;
    public static final ForgeConfigSpec.IntValue OPEN_SHIFT;
    public static final ForgeConfigSpec.IntValue CELLAR_SHIFT;
    public static final ForgeConfigSpec.IntValue SUBWAY_MIN;
    public static final ForgeConfigSpec.BooleanValue FLOOR_VARIATION;
    public static final ForgeConfigSpec.IntValue ENCLOSED_SKY_LIGHT;
    public static final ForgeConfigSpec.IntValue CELLAR_DEPTH;
    public static final ForgeConfigSpec.IntValue SEED_OFFSET;

    // filters
    public static final ForgeConfigSpec.IntValue CHECK_SECONDS;
    public static final ForgeConfigSpec.IntValue DRAIN_THIN;
    public static final ForgeConfigSpec.IntValue DRAIN_DENSE;
    public static final ForgeConfigSpec.IntValue DRAIN_TOXIC;

    // harm
    public static final ForgeConfigSpec.BooleanValue APPLY_EFFECTS;
    public static final ForgeConfigSpec.DoubleValue DAMAGE_THIN;
    public static final ForgeConfigSpec.DoubleValue DAMAGE_DENSE;
    public static final ForgeConfigSpec.DoubleValue DAMAGE_TOXIC;

    // visual
    public static final ForgeConfigSpec.BooleanValue PARTICLES;
    public static final ForgeConfigSpec.BooleanValue FOG;

    // zombies
    public static final ForgeConfigSpec.BooleanValue ZOMBIES_ENABLED;
    public static final ForgeConfigSpec.IntValue MAX_ZOMBIES;
    public static final ForgeConfigSpec.IntValue ZOMBIE_CHECK_SECONDS;
    public static final ForgeConfigSpec.DoubleValue ZOMBIE_CHANCE_THIN;
    public static final ForgeConfigSpec.DoubleValue ZOMBIE_CHANCE_DENSE;
    public static final ForgeConfigSpec.DoubleValue ZOMBIE_CHANCE_TOXIC;
    public static final ForgeConfigSpec.IntValue ZOMBIE_MIN_DISTANCE;
    public static final ForgeConfigSpec.IntValue ZOMBIE_MAX_DISTANCE;
    public static final ForgeConfigSpec.BooleanValue ZOMBIES_SUNPROOF;

    // loot
    public static final ForgeConfigSpec.BooleanValue LOOT_ENABLED;
    public static final ForgeConfigSpec.IntValue LOOT_MIN_GAS;
    public static final ForgeConfigSpec.DoubleValue LOOT_CHANCE_THIN;
    public static final ForgeConfigSpec.IntValue LOOT_ROLLS_MIN_THIN;
    public static final ForgeConfigSpec.IntValue LOOT_ROLLS_MAX_THIN;
    public static final ForgeConfigSpec.DoubleValue LOOT_CHANCE_DENSE;
    public static final ForgeConfigSpec.IntValue LOOT_ROLLS_MIN_DENSE;
    public static final ForgeConfigSpec.IntValue LOOT_ROLLS_MAX_DENSE;
    public static final ForgeConfigSpec.DoubleValue KIT_CHANCE_DENSE;
    public static final ForgeConfigSpec.DoubleValue LOOT_CHANCE_TOXIC;
    public static final ForgeConfigSpec.IntValue LOOT_ROLLS_MIN_TOXIC;
    public static final ForgeConfigSpec.IntValue LOOT_ROLLS_MAX_TOXIC;
    public static final ForgeConfigSpec.DoubleValue KIT_CHANCE_TOXIC;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> LOOT_THIN;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> LOOT_DENSE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> LOOT_TOXIC;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> KITS_DENSE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> KITS_TOXIC;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("Where the gas is. Gas only exists in Lost Cities city chunks.",
                "Every building, street chunk and floor rolls a random level, fixed by the world seed.").push("zones");
        CLEAN_CHANCE = b.comment("Chance a building or street has NO gas.")
                .defineInRange("cleanChance", 0.30, 0.0, 1.0);
        THIN_CHANCE = b.comment("Chance of THIN gas.")
                .defineInRange("thinChance", 0.30, 0.0, 1.0);
        DENSE_CHANCE = b.comment("Chance of DENSE gas. Whatever is left over (1 minus all three) is TOXIC.")
                .defineInRange("denseChance", 0.28, 0.0, 1.0);
        OPEN_SHIFT = b.comment("Added to the gas level on open streets and rooftops. -1 makes outdoors one step cleaner.")
                .defineInRange("openShift", -1, -3, 3);
        CELLAR_SHIFT = b.comment("Added to the gas level in cellars and subways. +1 makes underground one step worse.")
                .defineInRange("cellarShift", 1, -3, 3);
        SUBWAY_MIN = b.comment("Minimum gas level in subway and rail tunnels (0 to 3).")
                .defineInRange("subwayMinLevel", 2, 0, 3);
        FLOOR_VARIATION = b.comment("Each floor and cellar level of a building can be a step better or worse than the building.")
                .define("floorVariation", true);
        ENCLOSED_SKY_LIGHT = b.comment("Sky light at or below this counts as 'indoors'.")
                .defineInRange("enclosedSkyLight", 7, 0, 15);
        CELLAR_DEPTH = b.comment("Blocks below the street where 'underground' (cellars, subways) starts.")
                .defineInRange("cellarDepth", 3, 0, 64);
        SEED_OFFSET = b.comment("Change this number to re-roll which buildings are gassy.")
                .defineInRange("seedOffset", 0, Integer.MIN_VALUE, Integer.MAX_VALUE);
        b.pop();

        b.comment("How fast gas mask filters drain (Fieldframe filters hold 150 units each, 2 per mask)").push("filters");
        CHECK_SECONDS = b.comment("Seconds between gas checks. Drain and damage values apply once per check.")
                .defineInRange("checkSeconds", 5, 1, 60);
        DRAIN_THIN = b.comment("Filter units drained per check in THIN gas.")
                .defineInRange("drainThin", 1, 1, 1000);
        DRAIN_DENSE = b.comment("Filter units drained per check in DENSE gas.")
                .defineInRange("drainDense", 4, 1, 1000);
        DRAIN_TOXIC = b.comment("Filter units drained per check in TOXIC gas.")
                .defineInRange("drainToxic", 10, 1, 1000);
        b.pop();

        b.comment("What happens when you are not protected (no mask, or filters empty)").push("harm");
        APPLY_EFFECTS = b.comment("Apply potion effects (weakness, nausea, hunger, poison, blindness).")
                .define("applyEffects", true);
        DAMAGE_THIN = b.comment("Damage per check in THIN gas, in half hearts.")
                .defineInRange("damageThin", 0.0, 0.0, 100.0);
        DAMAGE_DENSE = b.comment("Damage per check in DENSE gas, in half hearts.")
                .defineInRange("damageDense", 1.0, 0.0, 100.0);
        DAMAGE_TOXIC = b.comment("Damage per check in TOXIC gas, in half hearts.")
                .defineInRange("damageToxic", 2.0, 0.0, 100.0);
        b.pop();

        b.comment("Visuals").push("visual");
        PARTICLES = b.comment("Green gas clouds (particles) around players. Thicker gas means more and darker clouds.")
                .define("particles", true);
        FOG = b.comment("Green fog on your screen that thickens with the gas (client side).")
                .define("fog", true);
        b.pop();

        b.comment("Zombies drawn by the gas").push("zombies");
        ZOMBIES_ENABLED = b.comment("Spawn extra zombies near players standing in gas.")
                .define("enabled", true);
        MAX_ZOMBIES = b.comment("Most gas zombies alive around one player at a time.")
                .defineInRange("maxZombies", 10, 1, 50);
        ZOMBIE_CHECK_SECONDS = b.comment("Seconds between spawn attempts.")
                .defineInRange("checkSeconds", 3, 1, 60);
        ZOMBIE_CHANCE_THIN = b.comment("Chance of a spawn attempt succeeding in THIN gas.")
                .defineInRange("chanceThin", 0.10, 0.0, 1.0);
        ZOMBIE_CHANCE_DENSE = b.comment("Chance of a spawn attempt succeeding in DENSE gas.")
                .defineInRange("chanceDense", 0.30, 0.0, 1.0);
        ZOMBIE_CHANCE_TOXIC = b.comment("Chance of a spawn attempt succeeding in TOXIC gas.")
                .defineInRange("chanceToxic", 0.55, 0.0, 1.0);
        ZOMBIE_MIN_DISTANCE = b.comment("Closest a gas zombie can spawn to you, in blocks.")
                .defineInRange("minDistance", 10, 4, 64);
        ZOMBIE_MAX_DISTANCE = b.comment("Farthest a gas zombie can spawn from you, in blocks.")
                .defineInRange("maxDistance", 22, 6, 96);
        ZOMBIES_SUNPROOF = b.comment("Gas zombies do not burn in sunlight (so they can chase you down open streets).")
                .define("sunproof", true);
        b.pop();

        b.comment("Bonus loot in chests that sit in gas. The thicker the gas, the better the loot.",
                "Lists use the format  weight|min|max|item  and kits use  weight|item&&item*count&&item",
                "Items can carry NBT in curly braces, using single quotes for text.",
                "Anything that is not installed, or not in your TACZ gun packs, is skipped (and logged once).").push("loot");
        LOOT_ENABLED = b.comment("Turn the bonus loot on or off.")
                .define("enabled", true);
        LOOT_MIN_GAS = b.comment("Lowest gas level that gives bonus loot (1 thin, 2 dense, 3 toxic).")
                .defineInRange("minGasLevel", 1, 1, 3);
        LOOT_CHANCE_THIN = b.comment("Chance a chest in THIN gas gets bonus loot.")
                .defineInRange("chanceThin", 0.30, 0.0, 1.0);
        LOOT_ROLLS_MIN_THIN = b.defineInRange("rollsMinThin", 1, 1, 10);
        LOOT_ROLLS_MAX_THIN = b.defineInRange("rollsMaxThin", 1, 1, 10);
        LOOT_CHANCE_DENSE = b.comment("Chance a chest in DENSE gas gets bonus loot.")
                .defineInRange("chanceDense", 0.70, 0.0, 1.0);
        LOOT_ROLLS_MIN_DENSE = b.defineInRange("rollsMinDense", 2, 1, 10);
        LOOT_ROLLS_MAX_DENSE = b.defineInRange("rollsMaxDense", 3, 1, 10);
        KIT_CHANCE_DENSE = b.comment("Extra chance of a whole kit (gun, ammo, armor) in DENSE gas.")
                .defineInRange("kitChanceDense", 0.12, 0.0, 1.0);
        LOOT_CHANCE_TOXIC = b.comment("Chance a chest in TOXIC gas gets bonus loot.")
                .defineInRange("chanceToxic", 1.0, 0.0, 1.0);
        LOOT_ROLLS_MIN_TOXIC = b.defineInRange("rollsMinToxic", 2, 1, 10);
        LOOT_ROLLS_MAX_TOXIC = b.defineInRange("rollsMaxToxic", 4, 1, 10);
        KIT_CHANCE_TOXIC = b.comment("Extra chance of a whole kit (best guns, Multicam carrier, plates, NODs) in TOXIC gas.")
                .defineInRange("kitChanceToxic", 0.40, 0.0, 1.0);
        LOOT_THIN = b.comment("THIN gas loot: pistols, SMGs, basic gear.")
                .defineListAllowEmpty("lootThin", LootDefaults.THIN, o -> o instanceof String);
        LOOT_DENSE = b.comment("DENSE gas loot: rifles, shotguns, plates, carriers, helmets, optics.")
                .defineListAllowEmpty("lootDense", LootDefaults.DENSE, o -> o instanceof String);
        LOOT_TOXIC = b.comment("TOXIC gas loot: best guns and ammo, Multicam gear, NODs, top optics.")
                .defineListAllowEmpty("lootToxic", LootDefaults.TOXIC, o -> o instanceof String);
        KITS_DENSE = b.comment("DENSE gas kits (dropped together).")
                .defineListAllowEmpty("kitsDense", LootDefaults.KITS_DENSE, o -> o instanceof String);
        KITS_TOXIC = b.comment("TOXIC gas kits (dropped together).")
                .defineListAllowEmpty("kitsToxic", LootDefaults.KITS_TOXIC, o -> o instanceof String);
        b.pop();

        SPEC = b.build();
    }

    private ToxicConfig() {}
}
