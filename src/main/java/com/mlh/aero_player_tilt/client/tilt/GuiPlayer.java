package com.mlh.aero_player_tilt.client.tilt;

import net.minecraft.world.entity.Entity;

public final class GuiPlayer {
    private GuiPlayer() {}

    private static int depth;

    public static void draw(Runnable draw) {
        depth++;
        try {
            draw.run();
        } finally {
            depth--;
        }
    }

    public static boolean upright(Entity entity) {
        return depth > 0 && entity != null && entity.level().isClientSide;
    }
}
