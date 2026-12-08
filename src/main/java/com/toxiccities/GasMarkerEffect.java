package com.toxiccities;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * An effect that does nothing by itself. The server applies it to players standing in gas, with the
 * amplifier set to (gas level - 1). Minecraft already syncs effects to the client, so the client
 * reads it to draw the green fog without needing any custom network code.
 */
public class GasMarkerEffect extends MobEffect {
    public GasMarkerEffect() {
        super(MobEffectCategory.NEUTRAL, 0x6FA82A);
    }
}
