package com.toxiccities;

import com.mojang.serialization.Codec;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModLootModifiers {
    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ToxicCities.MODID);

    public static final RegistryObject<Codec<GasLootModifier>> GAS_LOOT =
            MODIFIERS.register("gas_loot", GasLootModifier.CODEC);

    private ModLootModifiers() {}
}
