package com.toxiccities;

import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ToxicCities.MODID);

    public static final RegistryObject<Item> GAS_DETECTOR =
            ITEMS.register("gas_detector", () -> new GasDetectorItem(new Item.Properties().stacksTo(1)));

    private ModItems() {}
}
