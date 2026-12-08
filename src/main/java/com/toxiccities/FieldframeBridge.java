package com.toxiccities;

import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.LivingEntity;
import org.slf4j.Logger;

import java.lang.reflect.Method;

/**
 * Talks to the Fieldframe mod (mod id "locknar_armor") through reflection, so this mod
 * does not need the Fieldframe jar to build, and still loads if Fieldframe is missing.
 *
 * Uses Fieldframe's own API: RespiratorProtection.protect(entity, "gas", units) and
 * RespiratorProtection.remaining(entity).
 */
public final class FieldframeBridge {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String CLASS_NAME = "com.locknar.armor.respirator.RespiratorProtection";

    /** Two filters per mask, 150 units each. */
    public static final int MAX_FILTER_UNITS = 300;

    private static boolean initialised;
    private static boolean available;
    private static boolean errorLogged;
    private static Method protectMethod;
    private static Method remainingMethod;
    private static Method unprotectedMethod;

    private FieldframeBridge() {}

    private static synchronized void init() {
        if (initialised) {
            return;
        }
        initialised = true;
        try {
            Class<?> api = Class.forName(CLASS_NAME, true, FieldframeBridge.class.getClassLoader());
            protectMethod = api.getMethod("protect", LivingEntity.class, String.class, int.class);
            remainingMethod = api.getMethod("remaining", LivingEntity.class);
            unprotectedMethod = protectMethod.getReturnType().getMethod("unprotected");
            available = true;
            LOGGER.info("[ToxicCities] Fieldframe found - gas masks will use their filters.");
        } catch (ClassNotFoundException e) {
            LOGGER.warn("[ToxicCities] Fieldframe not found - nobody can be protected from the gas.");
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("[ToxicCities] Could not hook into Fieldframe's API - gas will not hurt anyone. Is this a different Fieldframe version?", e);
            available = true; // 'available' with null methods => treated as protected, see below
            protectMethod = null;
        }
    }

    /**
     * Drains the player's filters by 'units' and returns how many units were NOT blocked.
     * 0 means fully protected. Must be called on the server thread.
     */
    public static int protect(LivingEntity entity, int units) {
        init();
        if (!available) {
            return units; // Fieldframe not installed: no protection exists
        }
        if (protectMethod == null) {
            return 0; // API changed: fail safe, never punish the player for a bug
        }
        try {
            Object result = protectMethod.invoke(null, entity, "gas", units);
            return (Integer) unprotectedMethod.invoke(result);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!errorLogged) {
                errorLogged = true;
                LOGGER.error("[ToxicCities] Fieldframe protect() call failed - treating player as protected.", e);
            }
            return 0;
        }
    }

    /** Filter units left on the worn mask (0 to 300), or -1 if Fieldframe is unavailable. */
    public static int remaining(LivingEntity entity) {
        init();
        if (!available || remainingMethod == null) {
            return -1;
        }
        try {
            return (Integer) remainingMethod.invoke(null, entity);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return -1;
        }
    }

    public static boolean isInstalled() {
        init();
        return available;
    }
}
