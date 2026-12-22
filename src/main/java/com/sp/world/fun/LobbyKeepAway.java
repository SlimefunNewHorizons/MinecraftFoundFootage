package com.sp.world.fun;

import net.minecraft.util.math.Vec3d;

/**
 * Where a partygoer of the lobby walks to: towards the player it watches, but it stops short, and steps back when
 * the player comes too close.
 */
public final class LobbyKeepAway {
    private static final double MARGIN = 0.5;

    private LobbyKeepAway() {}

    public static Vec3d target(Vec3d self, Vec3d player, double minDistance) {
        Vec3d away = new Vec3d(self.x - player.x, 0, self.z - player.z);
        if (away.lengthSquared() < 1e-6) {
            away = new Vec3d(1, 0, 0);
        }
        Vec3d spot = player.add(away.normalize().multiply(minDistance + MARGIN));
        return new Vec3d(spot.x, self.y, spot.z);
    }
}
