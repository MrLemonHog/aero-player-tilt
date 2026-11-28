package com.mlh.aero_player_tilt.client.tilt;

import com.mlh.aero_player_tilt.client.config.Config;
import com.mlh.aero_player_tilt.tilt.PlayerTilt;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class BodyTiltController {
    private BodyTiltController() {}

    private static final Vector3f UP = new Vector3f(0f, 1f, 0f);

    private static final Quaternionf bodyTilt = new Quaternionf();
    private static boolean wasComputingTilt = false;

    private static final Quaternionf lastSeat = new Quaternionf();

    private static float holdTicks = 0f;


    private static final Quaternionf lastShipRotation = new Quaternionf();
    private static boolean hasLastShipRotation = false;

    @javax.annotation.Nullable
    private static java.util.UUID lastShipId = null;

    private static final Quaternionf carrierRotation = new Quaternionf();
    @javax.annotation.Nullable
    private static java.util.UUID carrierId = null;

    private static boolean releasing = false;

    private static final Vector3f spin = new Vector3f();

    private static final Vector3f deckSpin = new Vector3f();

    private static boolean wasLive = false;

    private static final float SPRING_TIME = 1.7f;

    private static final float MAX_SPIN = (float) Math.toRadians(25.0);

    private static final float ACCEL_REACH = (float) Math.toRadians(7.2);

    private static final float MAX_INHERIT = (float) Math.toRadians(4.0);

    private static final float BRAKE_BOOST = 3.0f;

    private static final float SETTLED_SPIN = (float) Math.toRadians(0.5);

    private static final Quaternionf lastAim = new Quaternionf();

    private static boolean hasLastAim = false;

    private static final float SOFT_LIMIT = (float) Math.toRadians(6.0);

    private static final float COAST_TICKS = 2.0f;

    private static final float CARRY_RAMP_TICKS = 2.0f;

    private static float carryRamp = 0f;

    private static void stopSpin() {
        spin.zero();
        deckSpin.zero();
        wasLive = false;
        carryRamp = 0f;
        hasLastAim = false;
    }

    public static boolean shouldComputeTilt(Player player) {
        if (player == null) return false;
        if (!Config.isLoaded() || !Config.MOD_ENABLED.get()) return false;
        if (com.mlh.aero_player_tilt.client.compat.ReplayCompat.inReplay()) return false;
        if (!com.mlh.aero_player_tilt.SideManager.isClientServer()) return false;
        return player.getVehicle() == null;
    }

    public static void tickApplyState() {
        Minecraft mc = Minecraft.getInstance();
        boolean computing = shouldComputeTilt(mc.player);
        if (!computing) {
            org.joml.Quaterniond seat = com.mlh.aero_player_tilt.tilt.PlayerTilt.seatTilt(mc.player, 1.0f);
            if (seat != null) lastSeat.set(seat);
            else lastSeat.identity();
        }
        if (computing && !wasComputingTilt) {
            bodyTilt.set(lastSeat);
            lastSeat.identity();
            hasLastShipRotation = false;
            lastShipId = null;
            carrierId = null;
            holdTicks = 0f;
            releasing = false;
            stopSpin();
        }
        wasComputingTilt = computing;
    }

    public static void driveFromBoots(Quaternionf frame,
                                      Quaternionf deckOrientation,
                                      java.util.UUID deckId) {
        bodyTilt.set(frame);

        carrierRotation.set(deckOrientation);
        carrierId = deckId;

        lastShipRotation.set(deckOrientation);
        lastShipId = deckId;
        hasLastShipRotation = true;

        holdTicks = 0f;
        releasing = false;
        stopSpin();
    }

    public static void bootsReleased() {
        payTwistIntoYaw(Minecraft.getInstance().player);

        stopSpin();
        releasing = true;
        holdTicks = 0f;
        hasLastShipRotation = false;
        lastShipId = null;
    }

    private static void payTwistIntoYaw(@javax.annotation.Nullable Player player) {
        if (player == null) return;

        Quaterniond steady = com.mlh.aero_player_tilt.client.compat.PhysicsModCompat.steadyTilt(
                new Quaterniond(bodyTilt));

        double length = Math.sqrt(steady.y * steady.y + steady.w * steady.w);
        if (!(length > 1.0e-6)) return;

        Quaterniond twist = new Quaterniond(0.0, steady.y / length, 0.0, steady.w / length);
        if (twist.w < 0.0) twist.set(0.0, -twist.y, 0.0, -twist.w);

        float degrees = (float) Math.toDegrees(2.0 * Math.atan2(twist.y, twist.w));
        if (!Float.isFinite(degrees) || degrees == 0f) return;

        bodyTilt.mul(new Quaternionf(twist).conjugate()).normalize();

        player.yBodyRot -= degrees;
        player.yBodyRotO -= degrees;
        player.yHeadRot -= degrees;
        player.yHeadRotO -= degrees;
        player.setYRot(player.getYRot() - degrees);
        player.yRotO -= degrees;
    }

    public static void updateBodyTilt(@javax.annotation.Nullable Vector3f surfaceNormal,
                                       float deltaTime,
                                       boolean hold,
                                       @javax.annotation.Nullable Quaternionf shipRotation,
                                       @javax.annotation.Nullable java.util.UUID shipId) {
        updateBodyTilt(surfaceNormal, deltaTime, hold, shipRotation, shipId, null, false);
    }

    public static void updateBodyTilt(@javax.annotation.Nullable Vector3f surfaceNormal,
                                       float deltaTime,
                                       boolean hold,
                                       @javax.annotation.Nullable Quaternionf shipRotation,
                                       @javax.annotation.Nullable java.util.UUID shipId,
                                       @javax.annotation.Nullable TiltPrediction.Landing landing,
                                       boolean airborneOverDeck) {
        Quaternionf before = new Quaternionf(bodyTilt);
        advance(surfaceNormal, deltaTime, hold, shipRotation, shipId, landing, airborneOverDeck);
        keepHeadClear(before);
    }

    private static void keepHeadClear(Quaternionf before) {
        Player player = Minecraft.getInstance().player;
        if (player == null || BootsController.attached() || ClientPlayerTilt.apiDrivesBody()) return;
        if (bodyTilt.equals(before, 1.0e-6f) || tiltAngle(bodyTilt) < tiltAngle(before)) return;

        double was = com.mlh.aero_player_tilt.tilt.TiltedPlayerBox.headDepth(player, leaned(before));
        Quaternionf wanted = new Quaternionf(bodyTilt);
        if (com.mlh.aero_player_tilt.tilt.TiltedPlayerBox.headDepth(player, leaned(wanted)) <= was + 1.0e-4) return;

        float low = 0f;
        float high = 1f;
        for (int i = 0; i < 5; i++) {
            float mid = (low + high) / 2f;
            Quaternionf tried = new Quaternionf(before).slerp(wanted, mid).normalize();
            if (com.mlh.aero_player_tilt.tilt.TiltedPlayerBox.headDepth(player, leaned(tried)) <= was + 1.0e-4) low = mid;
            else high = mid;
        }

        bodyTilt.set(before).slerp(wanted, low).normalize();
        spin.zero();
    }

    private static Quaterniond leaned(Quaternionf raw) {
        return PlayerTilt.leanPartially(
                com.mlh.aero_player_tilt.client.compat.PhysicsModCompat.steadyLean(new Quaterniond(raw)));
    }

    private static void advance(@javax.annotation.Nullable Vector3f surfaceNormal,
                                float deltaTime,
                                boolean hold,
                                @javax.annotation.Nullable Quaternionf shipRotation,
                                @javax.annotation.Nullable java.util.UUID shipId,
                                @javax.annotation.Nullable TiltPrediction.Landing landing,
                                boolean airborneOverDeck) {
        if (hold) holdTicks += deltaTime;
        else holdTicks = 0f;

        float budget = (float) (airborneOverDeck
                ? ClientPlayerTilt.settings().airborneHoldTicks()
                : ClientPlayerTilt.settings().holdTicks());

        boolean holding = hold && holdTicks <= budget;

        boolean sameShip = hasLastShipRotation
                && shipId != null && shipId.equals(lastShipId);

        Quaternionf carried = new Quaternionf(bodyTilt);
        Quaternionf shipDelta = null;
        if (shipRotation != null && sameShip) {
            shipDelta = new Quaternionf(shipRotation)
                    .mul(new Quaternionf(lastShipRotation).conjugate()).normalize();
            carried.premul(shipDelta);
            carried.normalize();

            PlayerTilt.dropTwist(carried);

            float ramp = Math.min(1f, carryRamp + deltaTime / CARRY_RAMP_TICKS);
            if (ramp < 1f) carried.set(new Quaternionf(bodyTilt).slerp(carried, ramp)).normalize();

            if (!releasing) easeIntoLimit(carried);
        }

        if (shipRotation != null) {
            lastShipRotation.set(shipRotation);
            lastShipId = shipId;
            hasLastShipRotation = true;
        } else {
            hasLastShipRotation = false;
            lastShipId = null;
        }

        float maxAngle = maxTiltAngle();
        boolean tooSteep = tiltAngle(carried) > maxAngle + (float) PlayerTilt.FLOOR_FADE;
        if (!tooSteep && !releasing) clampTilt(carried, maxAngle);

        boolean predicting = landing != null && !tooSteep;

        boolean live = !tooSteep && (holding || surfaceNormal != null || predicting);
        if (live) {
            if (shipDelta != null) {
                shipDelta.transform(spin);
                if (hasLastAim) PlayerTilt.dropTwist(lastAim.premul(shipDelta).normalize());
                deckSpin.set(arc(up(bodyTilt), up(carried))).div(Math.max(deltaTime, 1.0e-3f));
            } else {
                deckSpin.zero();
            }
            bodyTilt.set(carried);
        } else if (wasLive) {
            if (deckSpin.length() > MAX_INHERIT) deckSpin.normalize(MAX_INHERIT);
            spin.add(deckSpin);
            deckSpin.zero();
        }
        wasLive = live;
        carryRamp = live && shipDelta != null ? Math.min(1f, carryRamp + deltaTime / CARRY_RAMP_TICKS) : 0f;

        if (live && shipRotation != null && shipId != null) {
            carrierRotation.set(shipRotation);
            carrierId = shipId;
        } else {
            carrierId = null;
        }

        if (predicting) {
            Quaternionf aim = new Quaternionf().rotationTo(UP, landing.normal());
            clampTilt(aim, maxAngle);

            // TODO: возможно стоит сделать чтобы при прыжке с сублевела на мировые блоки тоже выпрямляться через smoothOut
            float smoothIn = (float) ClientPlayerTilt.settings().smoothIn();
            float remaining = Math.max(landing.ticks() - TiltPrediction.settleLeadTicks(), 0f);
            float halfLife = smoothIn <= 0f ? 0f
                    : Math.max(smoothIn * 0.5f, Math.min(remaining / (2f * SPRING_TIME), smoothIn * 3f));

            spring(aim, deltaTime, halfLife);
            settleClamp();
            holdTicks = 0f;
            return;
        }

        if (holding && !tooSteep) {
            if (hasLastAim) {
                Quaternionf aim = new Quaternionf(lastAim);
                clampTilt(aim, maxAngle);
                spring(aim, deltaTime, (float) ClientPlayerTilt.settings().smoothIn());
            } else {
                coast(deltaTime);
            }
            settleClamp();
            return;
        }

        Quaternionf target = (surfaceNormal != null)
                ? new Quaternionf().rotationTo(UP, surfaceNormal)
                : new Quaternionf();
        clampTilt(target, maxAngle);

        float halfLife = (surfaceNormal != null)
                ? (float) ClientPlayerTilt.settings().smoothIn()
                : (float) ClientPlayerTilt.settings().smoothOut();

        float before = angleTo(bodyTilt, target);
        spring(target, deltaTime, halfLife);
        if (surfaceNormal == null && before <= TAIL_ANGLE) finishTail(target, before, deltaTime, halfLife);

        settleClamp();

        if (!PlayerTilt.isMeaningful(target.w())
                && !com.mlh.aero_player_tilt.client.compat.PhysicsModCompat.rocking()) {
            settleUpright();
        }

        if (angleTo(bodyTilt, target) < 1.0e-4f && spin.length() < SETTLED_SPIN) spin.zero();
    }

    private static void spring(Quaternionf target, float deltaTime, float halfLife) {
        Vector3f gap = arc(up(bodyTilt), up(target));
        lastAim.set(target);
        hasLastAim = true;

        if (halfLife <= 0f) {
            turnUp(gap);
            spin.zero();
            return;
        }

        float time = halfLife * SPRING_TIME;
        float accel = ACCEL_REACH / time;
        float distance = gap.length();

        Vector3f wanted = new Vector3f();
        if (distance > 1.0e-7f) {
            float speed = Math.min(Math.min(distance / time, (float) Math.sqrt(2f * accel * distance)), MAX_SPIN);
            wanted.set(gap).mul(speed / distance);
        }

        float brake = accel;
        if (distance > 1.0e-7f) {
            float closing = spin.dot(gap) / distance;
            float need = closing * closing / (2f * distance);
            if (closing > 0f && need > accel) brake = Math.min(need, accel * BRAKE_BOOST);
        }

        Vector3f push = new Vector3f(wanted).sub(spin);
        float most = brake * deltaTime;
        if (push.length() > most) push.normalize(most);
        spin.add(push);

        Vector3f step = new Vector3f(spin).mul(deltaTime);
        float ahead = distance > 1.0e-7f ? step.dot(gap) / distance : 0f;
        if (ahead > distance && spin.length() <= accel * deltaTime) {
            step.set(gap);
            spin.zero();
        }

        turnUp(step);
    }

    private static void coast(float deltaTime) {
        if (spin.lengthSquared() < 1.0e-12f) return;

        turnUp(new Vector3f(spin).mul(deltaTime));
        spin.mul((float) Math.exp(-deltaTime / COAST_TICKS));
    }

    private static void easeIntoLimit(Quaternionf carried) {
        float max = maxTiltAngle();
        if (max >= (float) Math.PI) return;

        float now = tiltAngle(bodyTilt);
        if (tiltAngle(carried) <= now) return;

        float room = max - now;
        if (room >= SOFT_LIMIT) return;

        float share = Math.max(0f, room / SOFT_LIMIT);
        carried.set(new Quaternionf(bodyTilt).slerp(carried, share)).normalize();
    }

    private static Vector3f up(Quaternionf q) {
        return q.transform(new Vector3f(UP)).normalize();
    }

    private static void turnUp(Vector3f rotation) {
        float angle = rotation.length();
        if (angle < 1.0e-7f) return;

        Vector3f up = new Quaternionf().fromAxisAngleRad(
                rotation.x / angle, rotation.y / angle, rotation.z / angle, angle).transform(up(bodyTilt));
        bodyTilt.rotationTo(UP, up.normalize());
    }

    private static Vector3f arc(Vector3f from, Vector3f to) {
        Vector3f axis = new Vector3f(from).cross(to);
        float sin = axis.length();
        float cos = from.dot(to);

        if (sin < 1.0e-7f) {
            if (cos > 0f) return new Vector3f();
            Vector3f side = Math.abs(from.x) < 0.9f ? new Vector3f(1f, 0f, 0f) : new Vector3f(0f, 0f, 1f);
            return side.cross(from).normalize((float) Math.PI);
        }

        return axis.normalize((float) Math.atan2(sin, cos));
    }

    private static final double TAIL_ANGLE = Math.toRadians(2.0);

    private static final double TAIL_FLOOR = Math.toRadians(0.3);

    private static void finishTail(Quaternionf target, float before, float deltaTime, float halfLife) {
        if (halfLife <= 0f || before <= 0f) return;

        double speed = Math.max(TAIL_FLOOR, Math.log(2.0) / halfLife * Math.sqrt(TAIL_ANGLE * before));
        double wanted = Math.max(0.0, before - speed * deltaTime);

        float left = angleTo(bodyTilt, target);
        if (left <= wanted) return;

        if (wanted <= 0.0) {
            bodyTilt.set(target);
            return;
        }

        bodyTilt.slerp(target, (float) ((left - wanted) / left)).normalize();
    }

    private static float angleTo(Quaternionf from, Quaternionf to) {
        float dot = Math.abs(from.dot(to)) / (float) Math.sqrt(from.lengthSquared() * to.lengthSquared());
        return 2f * (float) Math.acos(Math.min(1f, dot));
    }

    private static void settleClamp() {
        float max = maxTiltAngle();

        if (releasing) {
            if (tiltAngle(bodyTilt) > max) return;
            releasing = false;
        }

        clampTilt(bodyTilt, max);
    }

    private static void settleUpright() {
        if (PlayerTilt.isVisible(bodyTilt.w())) return;

        bodyTilt.identity();
    }

    public static Quaternionf getRawTilt() {
        return new Quaternionf(bodyTilt);
    }

    public static float getRawTiltW() {
        return bodyTilt.w();
    }

    public static float holdTicksSpent() {
        return holdTicks;
    }

    @javax.annotation.Nullable
    public static Quaternionf getCarrierRotation() {
        return carrierId == null ? null : new Quaternionf(carrierRotation);
    }

    @javax.annotation.Nullable
    public static java.util.UUID getCarrierId() {
        return carrierId;
    }

    public static void resetTilt() {
        bodyTilt.identity();
        releasing = false;
        hasLastShipRotation = false;
        lastShipId = null;
        carrierId = null;
        holdTicks = 0f;
        stopSpin();
    }

    private static float maxTiltAngle() {
        return (float) PlayerTilt.maxTiltAngle();
    }

    private static float tiltAngle(Quaternionf q) {
        return 2f * (float) Math.acos(Math.min(1.0f, Math.abs(q.w())));
    }

    private static void clampTilt(Quaternionf q, float maxAngle) {
        if (q.w() < 0f) q.set(-q.x(), -q.y(), -q.z(), -q.w());

        float angle = tiltAngle(q);
        if (angle <= maxAngle || angle < 1.0e-6f) return;

        q.set(new Quaternionf().slerp(q, maxAngle / angle));
    }
}
