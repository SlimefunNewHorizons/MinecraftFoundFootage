package com.sp.world.fun;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Which catch animation plays: where the partygoer comes from, and whether the player was crouching.
 */
public class CatchPoseTest {

    @Test
    @DisplayName("Front, back and sides, from where the player looks (yaw 0 looks at +Z, its right is -X)")
    void sides() {
        Vec3d p = Vec3d.ZERO;
        assertEquals(CatchPose.Side.FRONT, CatchPose.classify(0, p, new Vec3d(0, 0, 2), false).side());
        assertEquals(CatchPose.Side.BACK, CatchPose.classify(0, p, new Vec3d(0, 0, -2), false).side());
        assertEquals(CatchPose.Side.RIGHT, CatchPose.classify(0, p, new Vec3d(-2, 0, 0), false).side());
        assertEquals(CatchPose.Side.LEFT, CatchPose.classify(0, p, new Vec3d(2, 0, 0), false).side());
        assertEquals(CatchPose.Side.FRONT, CatchPose.classify(90, p, new Vec3d(-2, 0, 0), false).side());
        assertEquals(CatchPose.Side.FRONT, CatchPose.classify(0, p, new Vec3d(1, 0, 2), false).side(), "within 45 degrees");
    }

    @Test
    @DisplayName("Being caught while crouching is its own variant, whatever the side")
    void crouching() {
        assertTrue(CatchPose.classify(0, Vec3d.ZERO, new Vec3d(0, 0, -2), true).crouching());
        assertFalse(CatchPose.classify(0, Vec3d.ZERO, new Vec3d(0, 0, -2), false).crouching());
        assertEquals(CatchPose.Side.BACK, CatchPose.classify(0, Vec3d.ZERO, new Vec3d(0, 0, -2), true).side());
    }
}
