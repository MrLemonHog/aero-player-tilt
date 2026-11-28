package com.mlh.aero_player_tilt.mixins;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.mixinterface.entity.entities_stick_sublevels.EntityStickExtension;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class RiddenDeckPlotMixin {
    @Inject(method = "aiStep", at = @At("TAIL"))
    private void aero$keepRiddenPlot(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.level().isClientSide || self instanceof Player || !self.isControlledByLocalInstance()) return;

        EntityStickExtension stick = (EntityStickExtension) self;
        Vec3 plot = stick.sable$getPlotPosition();
        if (plot == null) return;

        SubLevel deck = Sable.HELPER.getContaining(self.level(), plot);
        if (deck == null || deck.isRemoved()) return;

        stick.sable$setPlotPosition(deck.logicalPose().transformPositionInverse(self.position()));
    }
}
