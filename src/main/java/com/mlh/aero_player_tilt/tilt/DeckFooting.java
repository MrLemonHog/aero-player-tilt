package com.mlh.aero_player_tilt.tilt;

import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.companion.math.BoundingBox3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3d;
import org.joml.Vector3dc;

public final class DeckFooting {
    private DeckFooting() {}

    private static final double FOOT = 5.0 / 6.0;

    private static final double SEARCH_MARGIN = 1.0;

    public static boolean under(Entity entity, Vector3dc feet, Vector3dc up, double reach) {
        Level level = entity.level();
        double half = entity.getBbWidth() / 2.0 * FOOT;

        AABB ground = slab(feet, up, half, reach);
        if (!level.noCollision(entity, ground)) return true;

        BoundingBox3d around = new BoundingBox3d(ground.inflate(half + reach + SEARCH_MARGIN));
        for (SubLevel deck : Sable.HELPER.getAllIntersecting(level, around)) {
            if (deck.isRemoved()) continue;

            Pose3dc pose = deck.lastPose();
            double scale = Math.max(1.0e-3, pose.scale().x());
            Vector3d local = pose.transformPositionInverse(new Vector3d(feet));
            Vector3d localUp = pose.orientation().transformInverse(new Vector3d(up));

            if (touches(level, slab(local, localUp, half / scale, reach / scale))) return true;
        }

        return false;
    }

    private static AABB slab(Vector3dc feet, Vector3dc up, double half, double reach) {
        Direction top = Direction.getNearest(up.x(), up.y(), up.z());

        double[] min = {feet.x() - half, feet.y() - half, feet.z() - half};
        double[] max = {feet.x() + half, feet.y() + half, feet.z() + half};

        int axis = top.getAxis().ordinal();
        double base = feet.get(axis);
        boolean positive = top.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        min[axis] = positive ? base - reach : base;
        max[axis] = positive ? base : base + reach;

        return new AABB(min[0], min[1], min[2], max[0], max[1], max[2]);
    }

    private static boolean touches(Level level, AABB slab) {
        for (BlockPos pos : BlockPos.betweenClosed(
                BlockPos.containing(slab.minX, slab.minY - 1.0, slab.minZ),
                BlockPos.containing(slab.maxX, slab.maxY, slab.maxZ))) {
            VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
            if (shape.isEmpty()) continue;

            for (AABB part : shape.toAabbs()) {
                if (part.move(pos).intersects(slab)) return true;
            }
        }

        return false;
    }
}
