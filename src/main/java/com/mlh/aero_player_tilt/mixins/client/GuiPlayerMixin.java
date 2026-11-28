package com.mlh.aero_player_tilt.mixins.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mlh.aero_player_tilt.client.tilt.GuiPlayer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;

import javax.annotation.Nullable;

@Mixin(InventoryScreen.class)
public class GuiPlayerMixin {
    @WrapMethod(method = "renderEntityInInventory")
    private static void aero$drawUpright(GuiGraphics guiGraphics, float x, float y, float scale,
                                         Vector3f translate, Quaternionf pose,
                                         @Nullable Quaternionf cameraOrientation, LivingEntity entity,
                                         Operation<Void> original) {
        GuiPlayer.draw(() -> original.call(guiGraphics, x, y, scale, translate, pose, cameraOrientation, entity));
    }
}
