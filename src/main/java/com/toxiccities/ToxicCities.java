package com.toxiccities;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import java.util.function.Function;

@Mod(ToxicCities.MODID)
public class ToxicCities {
    public static final String MODID = "toxiccities";

    public ToxicCities() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModEffects.EFFECTS.register(modBus);
        ModLootModifiers.MODIFIERS.register(modBus);
        modBus.addListener(this::enqueueIMC);
        modBus.addListener(this::addCreative);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ToxicConfig.SPEC);
        MinecraftForge.EVENT_BUS.register(GasTicker.class);
    }

    /** Asks Lost Cities for its API object. It answers during the next loading phase. */
    private void enqueueIMC(InterModEnqueueEvent event) {
        InterModComms.sendTo("lostcities", "getLostCities",
                () -> (Function<Object, Void>) api -> {
                    LostCitiesBridge.receive(api);
                    return null;
                });
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.GAS_DETECTOR);
        }
    }
}
