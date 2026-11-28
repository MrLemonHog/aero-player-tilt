package com.mlh.aero_player_tilt.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mlh.aero_player_tilt.tilt.DeckRider;
import com.mlh.aero_player_tilt.tilt.DeckRiderTilt;
import com.mlh.aero_player_tilt.tilt.PlayerTilt;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.mixinterface.EntityExtension;
import dev.ryanhcode.sable.mixinterface.entity.entity_sublevel_collision.EntityMovementExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

@Mixin(Boat.class)
public abstract class BoatTiltMixin implements DeckRider {
    @Shadow private Boat.Status status;
    @Shadow private float landFriction;

    @Unique private static final double AERO$PROBE_DEPTH = 0.25;

    @Unique private static final float AERO$EASE_STEP = 1f / 8f;

    @Unique private float aero$amount;
    @Unique private float aero$amountBefore;
    @Unique @Nullable private Quaterniond aero$lastTilt;

    @Unique private boolean aero$landed;

    @Unique private final Vector3d aero$deckVelocity = new Vector3d();

    @Inject(method = "tick", at = @At("TAIL"))
    private void aero$afterTick(CallbackInfo ci) {
        Boat self = (Boat) (Object) this;

        if (self.level().isClientSide && !self.isControlledByLocalInstance()) {
            SubLevel deck = Sable.HELPER.getContaining(self.level(), self.getPositionCodec().getBase());
            ((EntityMovementExtension) self).sable$setTrackingSubLevel(deck != null && deck.isRemoved() ? null : deck);
        }

        aero$amountBefore = aero$amount;

        Quaterniond live = DeckRiderTilt.deckTilt(self, 1.0f);
        if (live != null) {
            aero$lastTilt = live;
            aero$amount = Math.min(1f, aero$amount + AERO$EASE_STEP);
        } else {
            aero$amount = Math.max(0f, aero$amount - AERO$EASE_STEP);
            if (aero$amount == 0f && aero$amountBefore == 0f) aero$lastTilt = null;
        }
    }

    @Override
    @Nullable
    public Quaterniond aero$eased(@Nullable Quaterniond live, float partialTicks) {
        float t = Mth.clamp(partialTicks, 0f, 1f);
        float a = aero$amountBefore + (aero$amount - aero$amountBefore) * t;
        a = a * a * (3f - 2f * a);

        Quaterniond base = live != null ? live : aero$lastTilt;
        if (base == null || a <= 0f) return null;
        if (a >= 1f) return base;

        return new Quaterniond().slerp(base, a).normalize();
    }

    @Override
    public boolean aero$easing() {
        return aero$amount > 0f || aero$amountBefore > 0f;
    }

    @WrapOperation(method = "controlBoat",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 aero$paddleAlongDeck(Vec3 motion, double x, double y, double z, Operation<Vec3> original) {
        Quaterniond tilt = PlayerTilt.getRenderOrientation((Boat) (Object) this, 1.0f);
        if (tilt == null) return original.call(motion, x, y, z);

        Vector3d thrust = tilt.transform(new Vector3d(x, y, z));
        return original.call(motion, thrust.x, thrust.y, thrust.z);
    }

    @Inject(method = "floatBoat", at = @At("HEAD"))
    private void aero$deckFriction(CallbackInfo ci) {
        aero$landed = false;
        if (this.status != Boat.Status.IN_AIR) return;

        Boat self = (Boat) (Object) this;
        if (!self.onGround()) return;

        SubLevel deck = Sable.HELPER.getTrackingSubLevel(self);
        if (deck == null || deck.isRemoved()) return;

        float friction = aero$frictionOf(self, deck);
        if (friction <= 0f) return;

        this.landFriction = friction;
        this.status = Boat.Status.ON_LAND;
        aero$landed = true;
    }

    @Inject(method = "floatBoat", at = @At("TAIL"))
    private void aero$backInAir(CallbackInfo ci) {
        if (!aero$landed) return;

        this.status = Boat.Status.IN_AIR;
        aero$landed = false;
    }

    @Inject(method = "tick",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/vehicle/Boat;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V",
                    shift = At.Shift.AFTER))
    private void aero$rideDeck(CallbackInfo ci) {
        Boat self = (Boat) (Object) this;
        SubLevelEntityCollision.CollisionInfo info = ((EntityMovementExtension) self).sable$getCollisionInfo();
        Vec3 carried = info == null ? null : info.inheritedMotion;

        if (carried != null) {
            self.setPos(self.position().add(((EntityExtension) self).sable$vanillaCollide(carried)));
            aero$deckVelocity.set(carried.x, carried.y, carried.z);
            aero$turnWithDeck(self, info.trackingSubLevel);
            return;
        }

        if (aero$deckVelocity.lengthSquared() > 1.0e-7) {
            self.addDeltaMovement(new Vec3(aero$deckVelocity.x, aero$deckVelocity.y, aero$deckVelocity.z));
        }
        aero$deckVelocity.zero();
    }

    @Unique
    private static float aero$frictionOf(Boat boat, SubLevel deck) {
        Quaterniond tilt = PlayerTilt.getRenderOrientation(boat, 1.0f);
        Pose3dc pose = deck.logicalPose();
        Level level = boat.level();
        double half = boat.getBbWidth() * 0.5;

        float sum = 0f;
        int count = 0;
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();

        for (int i = 0; i < 5; i++) {
            double dx = i == 0 ? 0.0 : (i & 1) == 0 ? half : -half;
            double dz = i == 0 ? 0.0 : (i & 2) == 0 ? half : -half;

            Vector3d probe = new Vector3d(dx, -AERO$PROBE_DEPTH, dz);
            if (tilt != null) tilt.transform(probe);
            probe.add(boat.getX(), boat.getY(), boat.getZ());

            pose.transformPositionInverse(probe);
            cell.set(Mth.floor(probe.x), Mth.floor(probe.y), Mth.floor(probe.z));

            BlockState state = level.getBlockState(cell);
            if (state.isAir() || state.getCollisionShape(level, cell).isEmpty()) continue;

            sum += state.getFriction(level, cell, boat);
            count++;
        }

        return count == 0 ? 0f : sum / count;
    }

    @Unique
    private static void aero$turnWithDeck(Boat boat, @Nullable SubLevel deck) {
        if (deck == null || deck.isRemoved()) return;

        Quaterniond turn = new Quaterniond(deck.logicalPose().orientation())
                .mul(new Quaterniond(deck.lastPose().orientation()).conjugate());

        double yaw = Math.toRadians(boat.getYRot());
        Vector3d forward = turn.transform(new Vector3d(-Math.sin(yaw), 0.0, Math.cos(yaw)));
        if (forward.x * forward.x + forward.z * forward.z < 1.0e-6) return;

        float delta = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-forward.x, forward.z)) - boat.getYRot());
        if (Math.abs(delta) < 1.0e-4f) return;

        boat.setYRot(boat.getYRot() + delta);

        for (Entity passenger : boat.getPassengers()) {
            if (passenger.getType().is(EntityTypeTags.CAN_TURN_IN_BOATS)) continue;

            passenger.setYRot(passenger.getYRot() + delta);
            passenger.setYHeadRot(passenger.getYHeadRot() + delta);
        }
    }
}
