package com.mlh.aero_player_tilt.client.utils;

import dev.ryanhcode.sable.api.physics.mass.MassData;
import dev.ryanhcode.sable.api.physics.mass.MassTracker;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SubLevelMassProvider {
    private SubLevelMassProvider() {}

    private static final long BUILD_CACHE_MS = 5000;

    private record Built(double mass, long atMs) {}

    private static final Map<UUID, Built> BUILT = new HashMap<>();

    public static double getMass(ClientSubLevel sl, BoundingBox3ic bounds) {
        Double ready = readyServerMass(sl);
        if (ready != null) return ready;
        return builtMassCached(sl, bounds);
    }

    private static Double readyServerMass(ClientSubLevel sl) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.hasSingleplayerServer()) return null;
        try {
            MinecraftServer server = mc.getSingleplayerServer();
            if (server == null) return null;
            ServerLevel serverLevel = server.getLevel(sl.getLevel().dimension());
            if (serverLevel == null) return null;
            ServerSubLevelContainer container = SubLevelContainer.getContainer(serverLevel);
            if (container == null) return null;
            SubLevel ssl = container.getSubLevel(sl.getUniqueId());
            if (ssl instanceof ServerSubLevel serverSubLevel) {
                MassData md = serverSubLevel.getMassTracker();
                if (md != null) return md.getMass();
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static double builtMassCached(ClientSubLevel sl, BoundingBox3ic bounds) {
        UUID id = sl.getUniqueId();
        long now = System.currentTimeMillis();
        Built cached = BUILT.get(id);
        if (cached != null && now - cached.atMs() < BUILD_CACHE_MS) {
            return cached.mass();
        }
        double mass = MassTracker.build(sl.getLevel(), bounds).getMass();
        BUILT.values().removeIf(old -> now - old.atMs() >= BUILD_CACHE_MS);
        BUILT.put(id, new Built(mass, now));
        return mass;
    }
}
