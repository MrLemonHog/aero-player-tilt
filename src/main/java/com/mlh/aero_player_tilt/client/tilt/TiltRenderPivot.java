package com.mlh.aero_player_tilt.client.tilt;

import com.mlh.aero_player_tilt.client.compat.PhysicsModCompat;
import com.mlh.aero_player_tilt.tilt.PlayerTilt;
import dev.ryanhcode.sable.api.entity.EntitySubLevelUtil;
import dev.ryanhcode.sable.mixinhelpers.camera.camera_rotation.EntitySubLevelRotationHelper;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import javax.annotation.Nullable;

public final class TiltRenderPivot {
    private TiltRenderPivot() {}

    private static final double MAX_DRIFT = 0.5;

    public static Vec3 arcDrift(Entity entity, float partialTick) {
        if (!(dev.ryanhcode.sable.Sable.HELPER.getTrackingOrVehicleSubLevel(entity) instanceof ClientSubLevel deck)
                || deck.isRemoved()) {
            return Vec3.ZERO;
        }

        Vector3d from = deck.lastPose().transformPositionInverse(new Vector3d(entity.xo, entity.yo, entity.zo));
        Vector3d to = deck.logicalPose().transformPositionInverse(
                new Vector3d(entity.getX(), entity.getY(), entity.getZ()));
        Vector3d arc = deck.renderPose(partialTick).transformPosition(from.lerp(to, partialTick));

        Vec3 drift = new Vec3(
                arc.x - net.minecraft.util.Mth.lerp(partialTick, entity.xOld, entity.getX()),
                arc.y - net.minecraft.util.Mth.lerp(partialTick, entity.yOld, entity.getY()),
                arc.z - net.minecraft.util.Mth.lerp(partialTick, entity.zOld, entity.getZ()));

        return drift.lengthSqr() > MAX_DRIFT * MAX_DRIFT ? Vec3.ZERO : drift;
    }

    @Nullable
    public static Quaterniond seatTilt(Entity passenger, float partialTick) {
        Entity vehicle = passenger.getVehicle();
        if (vehicle == null || vehicle instanceof Player || !PlayerTilt.isRenderTilted(vehicle)) return null;

        return PhysicsModCompat.apply(vehicle, partialTick, PlayerTilt.getModelOrientation(vehicle, partialTick));
    }

    @Nullable
    public static Vec3 anchor(Entity entity, float partialTick) {
        Quaterniond seat = seatTilt(entity, partialTick);
        if (seat != null) {
            Entity vehicle = entity.getVehicle();
            Vec3 base = vehicle.getPosition(partialTick);
            Vec3 offset = entity.getPosition(partialTick).subtract(base);
            Quaterniond steady = PlayerTilt.getModelOrientation(vehicle, partialTick);
            Vector3d turned = new Vector3d(offset.x, offset.y, offset.z);
            if (steady != null) steady.transformInverse(turned);
            seat.transform(turned);
            return base.add(arcDrift(vehicle, partialTick)).add(turned.x, turned.y, turned.z);
        }

        Vec3 drift = arcDrift(entity, partialTick);
        return drift == Vec3.ZERO ? null : entity.getPosition(partialTick).add(drift);
    }

    @Nullable
    public static Vector3d correction(Entity entity, float partialTick, Vector3d dest) {
        if (!EntitySubLevelUtil.shouldKick(entity)) return null;

        if (EntitySubLevelRotationHelper.getSubLevelInheritedOrientation(
                entity,
                subLevel -> ((ClientSubLevel) subLevel).renderPose(),
                EntitySubLevelRotationHelper.Type.ENTITY) != null) {
            return null;
        }

        Quaterniond seat = seatTilt(entity, partialTick);
        Quaterniond tilt = seat != null ? seat : PhysicsModCompat.apply(entity, partialTick,
                PlayerTilt.getModelOrientation(entity, partialTick));
        Vec3 shift = seat != null ? Vec3.ZERO : PhysicsModCompat.untrackedShift(entity, partialTick);

        if (tilt == null) {
            if (shift == Vec3.ZERO) return null;
            return dest.set(shift.x, shift.y, shift.z);
        }

        double eyeHeight = entity.getEyeHeight();
        double arm = seat != null ? eyeHeight
                : eyeHeight - Math.min(PlayerTilt.modelPivot(entity, partialTick), eyeHeight);
        Vector3d pivot = tilt.transformInverse(dest.set(0.0, arm, 0.0));
        dest.set(-pivot.x, arm - pivot.y, -pivot.z);

        Vec3 move = seat != null ? Vec3.ZERO
                : PhysicsModCompat.tracked(entity)
                ? PhysicsModCompat.drift(entity, partialTick, eyeHeight).scale(-1.0)
                : shift;
        if (move.lengthSqr() > 0.0) {
            dest.add(tilt.transformInverse(new Vector3d(move.x, move.y, move.z)));
        }

        return dest.lengthSquared() < 1.0e-12 ? null : dest;
    }
}
