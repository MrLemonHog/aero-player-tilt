package com.mlh.aero_player_tilt.mixins;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mlh.aero_player_tilt.tilt.Boots;
import com.mlh.aero_player_tilt.tilt.DeckFooting;
import com.mlh.aero_player_tilt.tilt.DeckFrame;
import com.mlh.aero_player_tilt.tilt.PlayerTilt;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Player.class)
public abstract class SneakEdgeTiltMixin {
    @Unique private static final double AERO$STEP = 0.05;

    @WrapMethod(method = "maybeBackOffFromEdge")
    private Vec3 aero$deckEdge(Vec3 movement, MoverType type, Operation<Vec3> original) {
        Player self = (Player) (Object) this;
        if (PlayerTilt.getRenderOrientation(self, 1.0f) == null) return original.call(movement, type);
        if (Boots.wraps(self)) return movement;

        SubLevel deck = PlayerTilt.isRenderTilted(self)
                ? DeckFrame.of(self)
                : Sable.HELPER.getTrackingSubLevel(self);
        Vector3d up = Boots.support(self, new Vector3d());
        if (deck == null || up == null) return original.call(movement, type);

        if (self.getAbilities().flying || !self.isShiftKeyDown()) return movement;
        if (type != MoverType.SELF && type != MoverType.PLAYER) return movement;
        if (movement.x * up.x + movement.y * up.y + movement.z * up.z > 0.0) return movement;

        double reach = self.maxUpStep();
        if (!self.onGround()) {
            double left = reach - self.fallDistance;
            if (left <= 0.0 || !aero$footed(self, up, up, up, 0.0, 0.0, left)) return movement;
        }

        Quaterniondc turn = deck.lastPose().orientation();
        Vector3d local = turn.transformInverse(new Vector3d(up));
        Direction.Axis top = Direction.getNearest(local.x, local.y, local.z).getAxis();

        Vector3d right = turn.transform(top == Direction.Axis.X
                ? new Vector3d(0.0, 1.0, 0.0) : new Vector3d(1.0, 0.0, 0.0));
        Vector3d forward = turn.transform(top == Direction.Axis.Z
                ? new Vector3d(0.0, 1.0, 0.0) : new Vector3d(0.0, 0.0, 1.0));

        Vector3d step = aero$settled(self, movement, up, new Vector3d(right).cross(forward).normalize());
        double wantedA = step.dot(right);
        double wantedB = step.dot(forward);
        double a = wantedA;
        double b = wantedB;

        while (a != 0.0 && !aero$footed(self, up, right, forward, a, 0.0, reach)) a = aero$shrink(a);
        while (b != 0.0 && !aero$footed(self, up, right, forward, 0.0, b, reach)) b = aero$shrink(b);
        while (a != 0.0 && b != 0.0 && !aero$footed(self, up, right, forward, a, b, reach)) {
            a = aero$shrink(a);
            b = aero$shrink(b);
        }

        a -= wantedA;
        b -= wantedB;
        if (a == 0.0 && b == 0.0) return movement;

        return movement.add(
                right.x * a + forward.x * b,
                right.y * a + forward.y * b,
                right.z * a + forward.z * b);
    }

    @Unique
    private static Vector3d aero$settled(Player player, Vec3 movement, Vector3d up, Vector3d normal) {
        Vector3d step = new Vector3d(movement.x, movement.y, movement.z);
        if (normal.dot(up) < 0.0) normal.negate();

        double into = step.dot(normal);
        if (into >= 0.0) return step;

        Vector3d push = !Boots.holding(player) && normal.y >= PlayerTilt.floorNormalY()
                ? new Vector3d(0.0, 1.0, 0.0) : up;
        double along = push.dot(normal);
        return along < 0.5 ? step.fma(-into, normal) : step.fma(-into / along, push);
    }

    @Unique
    private static double aero$shrink(double value) {
        return Math.abs(value) < AERO$STEP ? 0.0 : value - Math.copySign(AERO$STEP, value);
    }

    @Unique
    private static boolean aero$footed(Player player, Vector3d up, Vector3d right, Vector3d forward,
                                       double a, double b, double reach) {
        Vector3d feet = new Vector3d(player.getX(), player.getY(), player.getZ()).fma(a, right).fma(b, forward);
        return DeckFooting.under(player, feet, up, reach);
    }
}
