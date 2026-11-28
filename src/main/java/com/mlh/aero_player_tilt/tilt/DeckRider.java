package com.mlh.aero_player_tilt.tilt;

import org.joml.Quaterniond;

import javax.annotation.Nullable;

public interface DeckRider {
    @Nullable
    Object aero$heldRide();

    void aero$holdRide(@Nullable Object ride);

    @Nullable
    default Quaterniond aero$eased(@Nullable Quaterniond live, float partialTicks) {
        return live;
    }

    default boolean aero$easing() {
        return false;
    }
}
