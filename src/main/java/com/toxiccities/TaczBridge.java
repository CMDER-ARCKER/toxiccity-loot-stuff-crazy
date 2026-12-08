package com.toxiccities;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Asks TACZ whether a gun, ammo or attachment id really exists in the installed gun packs,
 * through reflection (no TACZ jar needed to build). If TACZ's API can't be reached we assume
 * everything exists.
 */
public final class TaczBridge {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static boolean initialised;
    private static boolean usable;
    private static Method gunIndex;
    private static Method ammoIndex;
    private static Method attachmentIndex;

    private TaczBridge() {}

    private static synchronized void init() {
        if (initialised) {
            return;
        }
        initialised = true;
        try {
            Class<?> api = Class.forName("com.tacz.guns.api.TimelessAPI", true, TaczBridge.class.getClassLoader());
            gunIndex = api.getMethod("getCommonGunIndex", ResourceLocation.class);
            ammoIndex = api.getMethod("getCommonAmmoIndex", ResourceLocation.class);
            attachmentIndex = api.getMethod("getCommonAttachmentIndex", ResourceLocation.class);
            usable = true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("[ToxicCities] Could not reach TACZ's API to validate loot ids - assuming all ids are valid.");
        }
    }

    /** False only when TACZ is reachable and says this gun/ammo/attachment id is not installed. */
    public static boolean exists(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return true;
        }
        init();
        if (!usable) {
            return true;
        }
        try {
            if (tag.contains("GunId")) {
                return present(gunIndex, tag.getString("GunId"));
            }
            if (tag.contains("AmmoId")) {
                return present(ammoIndex, tag.getString("AmmoId"));
            }
            if (tag.contains("AttachmentId")) {
                return present(attachmentIndex, tag.getString("AttachmentId"));
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            return true;
        }
        return true;
    }

    private static boolean present(Method method, String id) throws ReflectiveOperationException {
        ResourceLocation location = ResourceLocation.tryParse(id);
        if (location == null) {
            return false;
        }
        Object result = method.invoke(null, location);
        return result instanceof Optional<?> optional && optional.isPresent();
    }
}
