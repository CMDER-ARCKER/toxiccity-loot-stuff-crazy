package com.toxiccities;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;

import java.lang.reflect.Method;

/**
 * Reads city data from the Lost Cities mod through reflection, so this mod does not need
 * the Lost Cities jar to build and still loads if Lost Cities is missing.
 *
 * Lost Cities hands over its API object through a Forge inter-mod message (see ToxicCities.java).
 * From it we ask, for any chunk: is it a city, is there a building, where is the street,
 * is there a subway, and which big building does this chunk belong to.
 */
public final class LostCitiesBridge {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** Result for one chunk. 'city' false means the other fields are meaningless. */
    public record CityChunk(boolean city, boolean hasBuilding, String buildingId, int streetY,
                            int floors, int cellars, boolean rail, int originX, int originZ) {
        static final CityChunk NOT_A_CITY = new CityChunk(false, false, null, 0, 0, 0, false, 0, 0);
    }

    private static volatile Object api;
    private static boolean reflected;
    private static boolean broken;
    private static boolean errorLogged;

    private static Method getLostInfo;
    private static Method getChunkInfo;
    private static Method getRealHeight;
    private static Method isCity;
    private static Method getBuildingId;
    private static Method getCityLevel;
    private static Method getNumFloors;
    private static Method getNumCellars;
    private static Method getRailType;
    private static Method getMultiBuildingInfo;
    private static Method offsetX;
    private static Method offsetZ;

    private LostCitiesBridge() {}

    /** Called by Lost Cities once it has processed our inter-mod message. */
    public static void receive(Object lostCitiesApi) {
        api = lostCitiesApi;
        LOGGER.info("[ToxicCities] Connected to Lost Cities - gas will follow real city chunks.");
    }

    public static boolean isConnected() {
        return api != null && !broken;
    }

    private static synchronized void reflect() throws ReflectiveOperationException {
        if (reflected) {
            return;
        }
        ClassLoader cl = LostCitiesBridge.class.getClassLoader();
        Class<?> lostCities = Class.forName("mcjty.lostcities.api.ILostCities", true, cl);
        Class<?> information = Class.forName("mcjty.lostcities.api.ILostCityInformation", true, cl);
        Class<?> chunkInfo = Class.forName("mcjty.lostcities.api.ILostChunkInfo", true, cl);
        Class<?> multi = Class.forName("mcjty.lostcities.api.ILostChunkInfo$MultiBuildingInfo", true, cl);

        getLostInfo = lostCities.getMethod("getLostInfo", Level.class);
        getChunkInfo = information.getMethod("getChunkInfo", int.class, int.class);
        getRealHeight = information.getMethod("getRealHeight", int.class);
        isCity = chunkInfo.getMethod("isCity");
        getBuildingId = chunkInfo.getMethod("getBuildingId");
        getCityLevel = chunkInfo.getMethod("getCityLevel");
        getNumFloors = chunkInfo.getMethod("getNumFloors");
        getNumCellars = chunkInfo.getMethod("getNumCellars");
        getRailType = chunkInfo.getMethod("getRailType");
        getMultiBuildingInfo = chunkInfo.getMethod("getMultiBuildingInfo");
        offsetX = multi.getMethod("offsetX");
        offsetZ = multi.getMethod("offsetZ");
        reflected = true;
    }

    /**
     * City data for the chunk containing pos, or null if Lost Cities is not active in this
     * dimension (or not installed, or something went wrong).
     */
    public static CityChunk chunkAt(ServerLevel level, BlockPos pos) {
        Object lc = api;
        if (lc == null || broken) {
            return null;
        }
        try {
            reflect();
            Object info = getLostInfo.invoke(lc, level);
            if (info == null) {
                return null;
            }
            int cx = pos.getX() >> 4;
            int cz = pos.getZ() >> 4;
            Object chunk = getChunkInfo.invoke(info, cx, cz);
            if (chunk == null || !(Boolean) isCity.invoke(chunk)) {
                return CityChunk.NOT_A_CITY;
            }

            Object buildingId = getBuildingId.invoke(chunk);
            int cityLevel = (Integer) getCityLevel.invoke(chunk);
            int streetY = (Integer) getRealHeight.invoke(info, cityLevel);
            int floors = (Integer) getNumFloors.invoke(chunk);
            int cellars = (Integer) getNumCellars.invoke(chunk);

            boolean rail = false;
            try {
                Object railType = getRailType.invoke(chunk);
                rail = railType != null && !"NONE".equals(railType.toString());
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // no rail info for this chunk
            }

            int originX = cx;
            int originZ = cz;
            Object multi = getMultiBuildingInfo.invoke(chunk);
            if (multi != null) {
                originX = cx - (Integer) offsetX.invoke(multi);
                originZ = cz - (Integer) offsetZ.invoke(multi);
            }

            return new CityChunk(true, buildingId != null,
                    buildingId == null ? null : buildingId.toString(),
                    streetY, floors, cellars, rail, originX, originZ);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!errorLogged) {
                errorLogged = true;
                LOGGER.error("[ToxicCities] Could not read Lost Cities data - gas is switched off. Is this a different Lost Cities version?", e);
            }
            broken = true;
            return null;
        }
    }
}
