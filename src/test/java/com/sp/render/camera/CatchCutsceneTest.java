package com.sp.render.camera;

import com.sp.world.fun.CatchPose;
import com.sp.world.fun.CatchPose.Side;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the victim sees when a partygoer catches them: one single movement of the head, never a cut.
 */
public class CatchCutsceneTest {
    private static final Vec3d FEET = new Vec3d(100, 41, -20);
    // A frame at 60 per second
    private static final float FRAME = 1000F / 60 / CatchCutscene.DURATION_MS;

    // A partygoer 1.2 blocks to one side of someone looking at yaw 30
    private static Vec3d partygoer(Side side) {
        float yaw = 30 + switch (side) { case FRONT -> 0; case RIGHT -> 90; case BACK -> 180; case LEFT -> 270; };
        return FEET.add(Vec3d.fromPolar(0, yaw).multiply(1.2));
    }

    private static CatchCutscene.View view(float progress, Side side, double eye) {
        return CatchCutscene.view(progress, side, FEET.add(0, eye, 0), 30, 10, partygoer(side));
    }

    @Test
    @DisplayName("It begins where the player was looking from and ends in front of the open mouth, looking at it")
    void fromTheEyesToTheMouth() {
        for (Side side : Side.values()) {
            for (double eye : new double[]{1.62, 1.27}) {
                CatchCutscene.View first = view(0, side, eye), last = view(1, side, eye);
                assertEquals(0, first.position().distanceTo(FEET.add(0, eye, 0)), 1e-6);
                assertEquals(30, first.yaw(), 1e-3);
                assertEquals(10, first.pitch(), 1e-3);

                Vec3d mouth = CatchCutscene.mouth(FEET, partygoer(side));
                assertTrue(last.position().distanceTo(mouth) < 0.3, side + " ends " + last.position().distanceTo(mouth) + " from the mouth");
                assertTrue(Vec3d.fromPolar(last.pitch(), last.yaw()).dotProduct(mouth.subtract(last.position()).normalize()) > 0.99, side + " looks away");
            }
        }
    }

    @Test
    @DisplayName("Never a jump from one frame to the next, nor into the wall behind the victim")
    void oneMovement() {
        for (Side side : Side.values()) {
            CatchCutscene.View before = view(0, side, 1.62);
            Vec3d partygoer = partygoer(side);
            for (float t = FRAME; t <= 1; t += FRAME) {
                CatchCutscene.View now = view(t, side, 1.62);
                assertTrue(now.position().distanceTo(before.position()) < 0.06, side + " jumps at " + t);
                assertTrue(Math.abs(MathHelper.wrapDegrees(now.yaw() - before.yaw())) < 20, side + " turns too fast at " + t);
                assertTrue(Math.abs(now.pitch() - before.pitch()) < 6, side + " nods too fast at " + t);
                assertTrue(Math.abs(now.roll() - before.roll()) < 3, side + " tilts too fast at " + t);
                assertTrue(now.position().subtract(partygoer).horizontalLength() < 1.21, side + " goes behind the victim at " + t);
                before = now;
            }
        }
    }

    @Test
    @DisplayName("The mouth it goes to is the one of the model while it grabs")
    void theMouthIsWhereTheModelHasIt() {
        Vec3d mouth = CatchCutscene.mouth(Vec3d.ZERO, new Vec3d(0, 0, 1.2));
        // PartygoerPoseTest#grabs measures the same place on the model
        assertEquals(new Vec3d(0, CatchCutscene.MOUTH_HEIGHT, 1.2 - CatchCutscene.MOUTH_FORWARD), mouth);
    }
}
