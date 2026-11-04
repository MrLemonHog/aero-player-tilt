package com.mlh.aero_player_tilt.mixins;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mlh.aero_player_tilt.tilt.PlayerTilt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class EyeFluidTiltMixin {
    @ModifyExpressionValue(method = "updateFluidOnEyes",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyeY()D"))
    private double aero$tiltedEyeY(double eyeY) {
        Vec3 eye = PlayerTilt.eyePosition((Entity) (Object) this);
        return eye == null ? eyeY : eye.y;
    }

    @WrapOperation(method = "updateFluidOnEyes",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;containing(DDD)Lnet/minecraft/core/BlockPos;"))
    private BlockPos aero$tiltedEyeBlock(double x, double y, double z, Operation<BlockPos> original) {
        Vec3 eye = PlayerTilt.eyePosition((Entity) (Object) this);
        return eye == null ? original.call(x, y, z) : original.call(eye.x, y, eye.z);
    }
}
