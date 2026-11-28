package com.mlh.aero_player_tilt.mixins;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mlh.aero_player_tilt.tilt.DeckRider;
import com.mlh.aero_player_tilt.tilt.PlayerTilt;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaterniond;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import javax.annotation.Nullable;

@Mixin(Entity.class)
public abstract class EntityDeckMixin implements DeckRider {
    @Unique
    @Nullable
    private volatile Object aero$ride;

    @Override
    @Nullable
    public Object aero$heldRide() {
        return this.aero$ride;
    }

    @Override
    public void aero$holdRide(@Nullable Object ride) {
        this.aero$ride = ride;
    }

    @WrapOperation(method = "positionRider(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity$MoveFunction;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity$MoveFunction;accept(Lnet/minecraft/world/entity/Entity;DDD)V"))
    private void aero$seatFollowsTilt(Entity.MoveFunction move, Entity passenger, double x, double y, double z,
                                      Operation<Void> original) {
        Entity self = (Entity) (Object) this;
        Quaterniond tilt = self instanceof Player ? null : PlayerTilt.getRenderOrientation(self, 1.0f);
        if (tilt == null) {
            original.call(move, passenger, x, y, z);
            return;
        }

        Vector3d seat = tilt.transform(new Vector3d(x - self.getX(), y - self.getY(), z - self.getZ()));
        original.call(move, passenger, self.getX() + seat.x, self.getY() + seat.y, self.getZ() + seat.z);
    }
}
