package com.toxiccities.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.toxiccities.ModEffects;
import com.toxiccities.ToxicCities;
import com.toxiccities.ToxicConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client only. Reads the invisible "toxic air" effect the server puts on you (amplifier 0, 1, 2 for
 * thin, dense, toxic) and fades a green fog in and out. Thicker gas means closer, greener fog.
 */
@Mod.EventBusSubscriber(modid = ToxicCities.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class GasFogClient {
    /** 0 = clear air, 1 = thin, 2 = dense, 3 = toxic. Eases toward the real value so fog fades in and out. */
    private static float smoothed = 0.0f;

    private GasFogClient() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float target = 0.0f;
        if (mc.player != null && ToxicConfig.FOG.get()) {
            MobEffectInstance gas = mc.player.getEffect(ModEffects.TOXIC_AIR.get());
            if (gas != null) {
                target = gas.getAmplifier() + 1;
            }
        }
        smoothed += (target - smoothed) * 0.04f;
        if (smoothed < 0.01f) {
            smoothed = 0.0f;
        }
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (smoothed <= 0.0f) {
            return;
        }
        float mix = Mth.clamp(smoothed / 3.0f, 0.0f, 1.0f) * 0.9f;
        float dark = 1.0f - 0.45f * Mth.clamp((smoothed - 1.0f) / 2.0f, 0.0f, 1.0f);
        event.setRed(Mth.lerp(mix, event.getRed(), 0.34f * dark));
        event.setGreen(Mth.lerp(mix, event.getGreen(), 0.52f * dark));
        event.setBlue(Mth.lerp(mix, event.getBlue(), 0.10f * dark));
    }

    @SubscribeEvent
    public static void onFogRender(ViewportEvent.RenderFog event) {
        if (smoothed <= 0.0f) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null
                || mc.player.isEyeInFluid(FluidTags.WATER)
                || mc.player.isEyeInFluid(FluidTags.LAVA)
                || mc.player.hasEffect(MobEffects.BLINDNESS)) {
            return; // let vanilla draw its own fog in those cases
        }

        float strength = Mth.clamp(smoothed / 3.0f, 0.0f, 1.0f);
        float far = Math.max(8.0f, event.getFarPlaneDistance() * (1.0f - 0.85f * strength));
        float near = far * (0.35f - 0.30f * strength);

        event.setNearPlaneDistance(near);
        event.setFarPlaneDistance(far);
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }
}
