package com.scp173;

import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Кто видит SCP-173 (или точку, где он собирается появиться). */
public final class Vision {
    private static final double RANGE = 64;
    /** Косинус половины угла обзора: 0.45 это примерно 63 градуса в каждую сторону. */
    private static final double VIEW_COS = 0.45;

    public static boolean anyoneSees(ServerWorld world, Vec3d feet, Entity self) {
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.isSpectator() || !player.isAlive() || Scp173Manager.isBlinking(player)) continue;
            if (sees(world, player, feet, self)) return true;
        }
        return false;
    }

    private static boolean sees(ServerWorld world, ServerPlayerEntity player, Vec3d feet, Entity self) {
        Vec3d eye = player.getEyePos();
        if (eye.squaredDistanceTo(feet) > RANGE * RANGE) return false;
        Vec3d look = player.getRotationVec(1.0f);
        // Боковое смещение, чтобы замечать статую, выглядывающую из-за угла
        Vec3d side = new Vec3d(-(feet.z - eye.z), 0, feet.x - eye.x).normalize().multiply(0.35);
        for (double y : new double[]{0.2, 1.0, 1.85}) {
            for (int s = -1; s <= 1; s++) {
                Vec3d point = feet.add(side.multiply(s)).add(0, y, 0);
                if (point.subtract(eye).normalize().dotProduct(look) < VIEW_COS) continue;
                HitResult hit = world.raycast(new RaycastContext(eye, point,
                        RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, self != null ? self : player));
                if (hit.getType() == HitResult.Type.MISS) return true;
            }
        }
        return false;
    }
}
