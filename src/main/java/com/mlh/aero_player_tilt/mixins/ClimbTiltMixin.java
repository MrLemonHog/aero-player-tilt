package com.mlh.aero_player_tilt.mixins;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mlh.aero_player_tilt.tilt.PlayerTilt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import javax.annotation.Nullable;

@Mixin(LivingEntity.class)
public abstract class ClimbTiltMixin {
    @Shadow protected boolean jumping;

    @Unique
    private static final double AERO$CLIMB_RISE = 0.2;

    @WrapMethod(method = "handleOnClimbable")
    private Vec3 aero$clampAlongDeck(Vec3 deltaMovement, Operation<Vec3> original) {
        Quaterniond tilt = aero$climbTilt((LivingEntity) (Object) this);
        if (tilt == null) return original.call(deltaMovement);

        Vector3d step = tilt.transformInverse(
                new Vector3d(deltaMovement.x, deltaMovement.y, deltaMovement.z));

        Vec3 clamped = original.call(new Vec3(step.x, step.y, step.z));

        tilt.transform(step.set(clamped.x, clamped.y, clamped.z));
        return new Vec3(step.x, step.y, step.z);
    }

    @ModifyReturnValue(method = "handleRelativeFrictionAndCalculateMovement", at = @At("RETURN"))
    private Vec3 aero$riseAlongDeck(Vec3 climbed) {
        LivingEntity self = (LivingEntity) (Object) this;

        if (!self.horizontalCollision && !this.jumping) return climbed;

        Quaterniond tilt = aero$climbTilt(self);
        if (tilt == null) return climbed;

        boolean pushing = Math.abs(self.xxa) > 1.0E-5F || Math.abs(self.zza) > 1.0E-5F;
        boolean asked = this.jumping || (self.horizontalCollision && pushing);

        if (self.level().isClientSide) {
            com.mlh.aero_player_tilt.client.tilt.TiltDiagnostics.recordClimb(
                    self, asked, self.horizontalCollision, this.jumping, self.xxa, self.zza);
        }

        Vec3 moved = self.getDeltaMovement();
        if (!asked) return moved;

        Vector3d step = tilt.transformInverse(new Vector3d(moved.x, moved.y, moved.z));
        step.y = climbed != moved ? climbed.y : AERO$CLIMB_RISE;
        tilt.transform(step);

        return new Vec3(step.x, step.y, step.z);
    }

    @Unique
    @Nullable
    private static Quaterniond aero$climbTilt(LivingEntity self) {
        Quaterniond tilt = PlayerTilt.getRenderOrientation(self, 1.0f);
        if (tilt == null || !PlayerTilt.isVisible(tilt.w)) return null;

        return self.onClimbable() ? tilt : null;
    }
}
