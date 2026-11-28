package com.mlh.aero_player_tilt.tilt;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.entity.Entity;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;

import javax.annotation.Nullable;

public final class DeckRiderTilt {
    private DeckRiderTilt() {}

    private static final double UP_Y_LIMIT = 2.0 * PlayerTilt.IDENTITY_COS * PlayerTilt.IDENTITY_COS - 1.0;

    private static final int NO_AXIS = -1;

    private static final int NEGATIVE = 4;

    private static final int HOLD_TICKS = 10;

    private record Ride(SubLevel deck, int tick) {}

    @Nullable
    public static Quaterniond orientation(@Nullable Entity entity, float partialTicks) {
        if (com.mlh.aero_player_tilt.apiimpl.ApiRegistry.excluded(entity)) return null;

        Quaterniond synced = com.mlh.aero_player_tilt.apiimpl.ApiRegistry.syncedEntityTilt(entity);
        if (synced != null) return synced;

        Quaterniond api = com.mlh.aero_player_tilt.apiimpl.ApiRegistry.entityTilt(entity, partialTicks);
        if (api != null) return api;

        if (entity != null && entity.getVehicle() != null) return PlayerTilt.seatTilt(entity, partialTicks);

        Quaterniond live = deckTilt(entity, partialTicks);
        return entity instanceof DeckRider rider ? rider.aero$eased(live, partialTicks) : live;
    }

    @Nullable
    public static Quaterniond deckTilt(@Nullable Entity entity, float partialTicks) {
        SubLevel deck = tiltingDeck(entity);
        if (deck == null) return null;

        int axis = supportAxis(deck.logicalPose().orientation());
        if (axis == NO_AXIS) return null;

        Vector3d normal = DeckFrame.orientationAt(deck, partialTicks, new Quaterniond())
                .transform(axisVector(axis, new Vector3d()));

        return new Quaterniond().rotationTo(0.0, 1.0, 0.0, normal.x, normal.y, normal.z);
    }

    public static boolean isTilted(@Nullable Entity entity) {
        if (com.mlh.aero_player_tilt.apiimpl.ApiRegistry.excluded(entity)) return false;

        return com.mlh.aero_player_tilt.apiimpl.ApiRegistry.syncedEntityTilt(entity) != null
                || com.mlh.aero_player_tilt.apiimpl.ApiRegistry.entityTilt(entity, 1.0f) != null
                || PlayerTilt.isSeated(entity)
                || tiltingDeck(entity) != null
                || (entity instanceof DeckRider rider && rider.aero$easing());
    }

    @Nullable
    public static java.util.UUID deckId(@Nullable Entity entity) {
        SubLevel deck = tiltingDeck(entity);
        return deck == null ? null : deck.getUniqueId();
    }

    @Nullable
    private static SubLevel tiltingDeck(@Nullable Entity entity) {
        if (entity == null) return null;
        if (!EntityFilter.allows(entity)) return null;

        if (entity.getVehicle() != null) {
            if (held(entity) != null) hold(entity, null);
            return null;
        }

        SubLevel live = Sable.HELPER.getTrackingSubLevel(entity);
        if (tilting(live)) {
            remember(entity, live);
            return live;
        }

        return heldDeck(entity);
    }

    private static void remember(Entity entity, SubLevel deck) {
        Ride ride = held(entity);
        if (ride != null && ride.deck() == deck && ride.tick() == entity.tickCount) return;

        hold(entity, new Ride(deck, entity.tickCount));
    }

    @Nullable
    private static Ride held(Entity entity) {
        return ((DeckRider) entity).aero$heldRide() instanceof Ride ride ? ride : null;
    }

    private static void hold(Entity entity, @Nullable Ride ride) {
        ((DeckRider) entity).aero$holdRide(ride);
    }

    private static boolean tilting(@Nullable SubLevel deck) {
        return deck != null
                && !deck.isRemoved()
                && supportAxis(deck.logicalPose().orientation()) != NO_AXIS;
    }

    @Nullable
    private static SubLevel heldDeck(Entity entity) {
        Ride ride = held(entity);
        if (ride == null) return null;

        int age = entity.tickCount - ride.tick();
        if (age >= 0 && age <= HOLD_TICKS && tilting(ride.deck())) return ride.deck();

        hold(entity, null);
        return null;
    }

    private static int supportAxis(Quaterniondc rotation) {
        double x = rotation.x();
        double y = rotation.y();
        double z = rotation.z();
        double w = rotation.w();

        double alongX = 2.0 * (x * y + w * z);
        double alongY = 1.0 - 2.0 * (x * x + z * z);
        double alongZ = 2.0 * (y * z - w * x);

        double upX = Math.abs(alongX);
        double upY = Math.abs(alongY);
        double upZ = Math.abs(alongZ);

        int axis;
        double up;
        double signed;
        if (upY >= upX && upY >= upZ) {
            axis = 1; up = upY; signed = alongY;
        } else if (upX >= upZ) {
            axis = 0; up = upX; signed = alongX;
        } else {
            axis = 2; up = upZ; signed = alongZ;
        }

        if (up < TiltPolicy.entityMinNormalY()) return NO_AXIS;

        if (up > UP_Y_LIMIT) return NO_AXIS;

        return signed < 0.0 ? (axis | NEGATIVE) : axis;
    }

    private static Vector3d axisVector(int axis, Vector3d dest) {
        double sign = (axis & NEGATIVE) != 0 ? -1.0 : 1.0;
        int index = axis & 3;
        return dest.set(index == 0 ? sign : 0.0,
                        index == 1 ? sign : 0.0,
                        index == 2 ? sign : 0.0);
    }
}
