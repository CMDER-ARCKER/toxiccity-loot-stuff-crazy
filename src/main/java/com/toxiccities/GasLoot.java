package com.toxiccities;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bonus loot for chests that sit in gas. The thicker the gas, the better the loot.
 * Item lists come from the config (see LootDefaults for the format).
 * Anything that can't be built (mod not installed, gun not in your packs, typo) is skipped
 * and mentioned once in the log.
 */
public final class GasLoot {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private record Entry(int weight, int min, int max, String spec) {}

    private record Kit(int weight, List<String> specs) {}

    private GasLoot() {}

    public static void addBonus(List<ItemStack> loot, int gas, RandomSource rnd) {
        double chance;
        int minRolls;
        int maxRolls;
        double kitChance;
        List<? extends String> items;
        List<? extends String> kits;

        switch (gas) {
            case GasZones.THIN -> {
                chance = ToxicConfig.LOOT_CHANCE_THIN.get();
                minRolls = ToxicConfig.LOOT_ROLLS_MIN_THIN.get();
                maxRolls = ToxicConfig.LOOT_ROLLS_MAX_THIN.get();
                kitChance = 0.0;
                items = ToxicConfig.LOOT_THIN.get();
                kits = List.of();
            }
            case GasZones.DENSE -> {
                chance = ToxicConfig.LOOT_CHANCE_DENSE.get();
                minRolls = ToxicConfig.LOOT_ROLLS_MIN_DENSE.get();
                maxRolls = ToxicConfig.LOOT_ROLLS_MAX_DENSE.get();
                kitChance = ToxicConfig.KIT_CHANCE_DENSE.get();
                items = ToxicConfig.LOOT_DENSE.get();
                kits = ToxicConfig.KITS_DENSE.get();
            }
            case GasZones.TOXIC -> {
                chance = ToxicConfig.LOOT_CHANCE_TOXIC.get();
                minRolls = ToxicConfig.LOOT_ROLLS_MIN_TOXIC.get();
                maxRolls = ToxicConfig.LOOT_ROLLS_MAX_TOXIC.get();
                kitChance = ToxicConfig.KIT_CHANCE_TOXIC.get();
                items = ToxicConfig.LOOT_TOXIC.get();
                kits = ToxicConfig.KITS_TOXIC.get();
            }
            default -> {
                return;
            }
        }

        if (rnd.nextDouble() < chance) {
            int rolls = minRolls + rnd.nextInt(Math.max(1, maxRolls - minRolls + 1));
            List<Entry> entries = parseEntries(items);
            for (int i = 0; i < rolls; i++) {
                Entry entry = pickEntry(entries, rnd);
                if (entry == null) {
                    break;
                }
                int count = entry.min() + rnd.nextInt(Math.max(1, entry.max() - entry.min() + 1));
                ItemStack stack = build(entry.spec(), count);
                if (stack != null) {
                    loot.add(stack);
                }
            }
        }

        if (kitChance > 0.0 && !kits.isEmpty() && rnd.nextDouble() < kitChance) {
            Kit kit = pickKit(parseKits(kits), rnd);
            if (kit != null) {
                for (String spec : kit.specs()) {
                    int count = 1;
                    String itemSpec = spec;
                    int star = spec.lastIndexOf('*');
                    if (star > spec.lastIndexOf('}') && star > spec.indexOf(':')) {
                        try {
                            count = Integer.parseInt(spec.substring(star + 1).trim());
                            itemSpec = spec.substring(0, star);
                        } catch (NumberFormatException e) {
                            warnOnce("bad kit count in: " + spec);
                        }
                    }
                    ItemStack stack = build(itemSpec, count);
                    if (stack != null) {
                        loot.add(stack);
                    }
                }
            }
        }
    }

    // ---------- parsing ----------

    private static List<Entry> parseEntries(List<? extends String> lines) {
        List<Entry> result = new ArrayList<>();
        for (String line : lines) {
            String[] p = line.split("\\|", 4);
            if (p.length < 4) {
                warnOnce("bad loot line (need weight|min|max|item): " + line);
                continue;
            }
            try {
                int weight = Integer.parseInt(p[0].trim());
                int min = Integer.parseInt(p[1].trim());
                int max = Integer.parseInt(p[2].trim());
                if (weight > 0) {
                    result.add(new Entry(weight, Math.max(1, min), Math.max(Math.max(1, min), max), p[3].trim()));
                }
            } catch (NumberFormatException e) {
                warnOnce("bad number in loot line: " + line);
            }
        }
        return result;
    }

    private static List<Kit> parseKits(List<? extends String> lines) {
        List<Kit> result = new ArrayList<>();
        for (String line : lines) {
            String[] p = line.split("\\|", 2);
            if (p.length < 2) {
                warnOnce("bad kit line (need weight|item&&item): " + line);
                continue;
            }
            try {
                int weight = Integer.parseInt(p[0].trim());
                if (weight > 0) {
                    List<String> specs = new ArrayList<>();
                    for (String part : p[1].split("&&")) {
                        if (!part.isBlank()) {
                            specs.add(part.trim());
                        }
                    }
                    result.add(new Kit(weight, specs));
                }
            } catch (NumberFormatException e) {
                warnOnce("bad number in kit line: " + line);
            }
        }
        return result;
    }

    private static Entry pickEntry(List<Entry> entries, RandomSource rnd) {
        int total = 0;
        for (Entry e : entries) {
            total += e.weight();
        }
        if (total <= 0) {
            return null;
        }
        int roll = rnd.nextInt(total);
        for (Entry e : entries) {
            roll -= e.weight();
            if (roll < 0) {
                return e;
            }
        }
        return null;
    }

    private static Kit pickKit(List<Kit> kits, RandomSource rnd) {
        int total = 0;
        for (Kit k : kits) {
            total += k.weight();
        }
        if (total <= 0) {
            return null;
        }
        int roll = rnd.nextInt(total);
        for (Kit k : kits) {
            roll -= k.weight();
            if (roll < 0) {
                return k;
            }
        }
        return null;
    }

    // ---------- building items ----------

    private static ItemStack build(String spec, int count) {
        String s = spec.trim();
        int brace = s.indexOf('{');
        String id = (brace < 0 ? s : s.substring(0, brace)).trim();

        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) {
            warnOnce("bad item id: " + id);
            return null;
        }
        Item item = ForgeRegistries.ITEMS.getValue(location);
        if (item == null || item == Items.AIR) {
            warnOnce("item not installed, skipped: " + id);
            return null;
        }

        ItemStack stack = new ItemStack(item, 1);
        if (brace >= 0) {
            try {
                stack.setTag(TagParser.parseTag(s.substring(brace)));
            } catch (CommandSyntaxException e) {
                warnOnce("bad NBT, skipped: " + s);
                return null;
            }
        }
        if (!TaczBridge.exists(stack)) {
            warnOnce("not in your TACZ gun packs, skipped: " + s);
            return null;
        }

        stack.setCount(Mth.clamp(count, 1, Math.max(1, stack.getMaxStackSize())));
        return stack;
    }

    private static void warnOnce(String message) {
        if (WARNED.add(message)) {
            LOGGER.warn("[ToxicCities] loot: {}", message);
        }
    }
}
