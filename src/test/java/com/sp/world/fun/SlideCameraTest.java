package com.sp.world.fun;

import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The camera on the way down a FUN slide: banking into the curves, and turning to each window at the stops.
 */
public class SlideCameraTest {

    @Test
    @DisplayName("Roll stays within 12 degrees and changes at most 1.5 degrees per tick")
    void rollIsSmooth() {
        for (SlideColor c : SlideColor.values()) {
            SlidePath.Ride ride = SlidePath.ride(c, 6);
            float last = 0;
            for (int i = 0; i < ride.points().size(); i++) {
                float roll = SlideCamera.at(ride, i).roll();
                assertTrue(Math.abs(roll) <= 12.0001F, c + " " + i + ": " + roll);
                assertTrue(Math.abs(roll - last) <= 1.5001F, c + " jump at " + i + ": " + last + " -> " + roll);
                last = roll;
            }
        }
    }

    @Test
    @DisplayName("At each stop the view turns smoothly to the window, and lets go before leaving")
    void looksAtTheWindow() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.BLUE, 4);
        List<BlockPos> slots = VistaPlanner.slots(SlideColor.BLUE, 4);
        for (int k = 0; k < ride.stops().size(); k++) {
            SlidePath.Stop s = ride.stops().get(k);
            assertEquals(0, SlideCamera.at(ride, s.start()).lookWeight(), 1e-4);
            assertEquals(0, SlideCamera.at(ride, s.end()).lookWeight(), 1e-4);
            SlideCamera.View mid = SlideCamera.at(ride, (s.start() + s.end()) / 2.0);
            assertEquals(1, mid.lookWeight(), 1e-4);
            assertEquals(k, mid.stop());
            Vec3d look = new Vec3d(-Math.sin(Math.toRadians(mid.lookYaw())), 0, Math.cos(Math.toRadians(mid.lookYaw())));
            BlockBox box = VistaPlanner.box(slots.get(k));
            Vec3d at = ride.points().get((s.start() + s.end()) / 2);
            Vec3d toView = new Vec3d(box.getCenter().getX() - at.x, 0, box.getCenter().getZ() - at.z).normalize();
            assertTrue(look.dotProduct(toView) >= Math.cos(Math.toRadians(10)), "looks at view " + k);
            for (double t = s.start(); t < s.end(); t += 1) {
                assertTrue(Math.abs(SlideCamera.at(ride, t + 1).lookWeight() - SlideCamera.at(ride, t).lookWeight()) <= 0.15001);
            }
        }
    }

    @Test
    @DisplayName("After a stop the rider looks where they did before it, moved by their own mouse only, at any frame rate")
    void looksBackAfterStop() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.RED, 3);
        for (double frame : new double[]{0.05, 0.37, 1}) {
            for (SlidePath.Stop s : ride.stops()) {
                SlideLook look = new SlideLook();
                float yaw = -90, pitch = 19, mouse = 0;
                for (double t = s.start() - 5; t < s.end() + 5; t += frame) {
                    if (mouse < 12) {
                        mouse++;
                        yaw++;
                    }
                    SlideCamera.View view = SlideCamera.at(ride, t);
                    yaw += look.turnYaw(yaw, view);
                    pitch += look.turnPitch(pitch, view);
                    if (view.lookWeight() == 1) assertEquals(0, MathHelper.wrapDegrees(yaw - view.lookYaw()), 1e-3);
                }
                assertEquals(-78, yaw, 0.01);
                assertEquals(19, pitch, 0.01);
            }
        }
    }

    @Test
    @DisplayName("Before and after the ride the camera is left alone")
    void neutralOutsideRide() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.RED, 2);
        for (double t : new double[]{-5, -0.5, ride.points().size(), ride.points().size() + 5}) {
            SlideCamera.View v = SlideCamera.at(ride, t);
            assertEquals(0, v.roll());
            assertEquals(0, v.bump());
            assertEquals(0, v.lookWeight());
            assertEquals(-1, v.stop());
        }
    }
}
