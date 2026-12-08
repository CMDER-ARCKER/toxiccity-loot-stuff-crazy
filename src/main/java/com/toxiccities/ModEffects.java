package com.toxiccities;

import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ToxicCities.MODID);

    public static final RegistryObject<MobEffect> TOXIC_AIR =
            EFFECTS.register("toxic_air", GasMarkerEffect::new);

    private ModEffects() {}
}
