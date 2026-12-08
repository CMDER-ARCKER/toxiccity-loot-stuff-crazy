package com.toxiccities;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.function.Supplier;

/**
 * Runs on every loot roll. If it is a chest, and the chest sits in gas, the chest also gets
 * bonus loot from GasLoot. Everything else (mobs, blocks, chests outside the gas) is untouched.
 */
public class GasLootModifier extends LootModifier {
    public static final Supplier<Codec<GasLootModifier>> CODEC = Suppliers.memoize(() ->
            RecordCodecBuilder.create(inst -> codecStart(inst).apply(inst, GasLootModifier::new)));

    public GasLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (!ToxicConfig.LOOT_ENABLED.get()) {
            return generatedLoot;
        }
        ResourceLocation table = context.getQueriedLootTableId();
        if (table == null || !table.getPath().startsWith("chests/")) {
            return generatedLoot;
        }
        Vec3 origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null) {
            return generatedLoot;
        }

        ServerLevel level = context.getLevel();
        int gas;
        try {
            gas = GasZones.levelAt(level, BlockPos.containing(origin));
        } catch (RuntimeException e) {
            return generatedLoot;
        }
        if (gas < ToxicConfig.LOOT_MIN_GAS.get()) {
            return generatedLoot;
        }

        GasLoot.addBonus(generatedLoot, gas, context.getRandom());
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC.get();
    }
}
