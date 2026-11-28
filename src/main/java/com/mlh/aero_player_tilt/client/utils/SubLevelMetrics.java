package com.mlh.aero_player_tilt.client.utils;

import com.mlh.aero_player_tilt.client.config.Config;
import dev.ryanhcode.sable.companion.math.BoundingBox3ic;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SubLevelMetrics {
    private SubLevelMetrics() {}

    public record Metrics(double mass, int blocks, int length, int height, int width) {}

    private static final long BLOCKS_CACHE_MS = 5000;

    private record Counted(int blocks, long atMs) {}

    private static final Map<UUID, Counted> BLOCKS = new HashMap<>();

    public static Metrics get(ClientSubLevel sl) {
        BoundingBox3ic b = sl.getPlot().getBoundingBox();
        int length = b.maxX() - b.minX() + 1;
        int height = b.maxY() - b.minY() + 1;
        int width  = b.maxZ() - b.minZ() + 1;

        double mass = Config.GATE_MASS_ENABLED.get()
                ? SubLevelMassProvider.getMass(sl, b)
                : 0.0;

        int blocks = Config.GATE_BLOCKS_ENABLED.get()
                ? countBlocksCached(sl, b)
                : 0;

        return new Metrics(mass, blocks, length, height, width);
    }

    private static int countBlocksCached(ClientSubLevel sl, BoundingBox3ic b) {
        UUID id = sl.getUniqueId();
        long now = System.currentTimeMillis();
        Counted cached = BLOCKS.get(id);
        if (cached != null && now - cached.atMs() < BLOCKS_CACHE_MS) {
            return cached.blocks();
        }

        Level level = sl.getLevel();
        int count = 0;
        // TODO Я АРХИТЕКТОР
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = b.minX(); x <= b.maxX(); x++)
            for (int y = b.minY(); y <= b.maxY(); y++)
                for (int z = b.minZ(); z <= b.maxZ(); z++)
                    if (!level.getBlockState(p.set(x, y, z)).isAir()) count++;

        BLOCKS.values().removeIf(old -> now - old.atMs() >= BLOCKS_CACHE_MS);
        BLOCKS.put(id, new Counted(count, now));
        return count;
    }
}
