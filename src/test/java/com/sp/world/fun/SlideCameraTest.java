package com.sp.world.fun;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The camera on the way down a FUN slide: banking into the curves, and the name of each level for a while in it.
 */
public class SlideCameraTest {

    @Test
    @DisplayName("Roll stays within 16 degrees and changes at most 2 degrees per tick")
    void rollIsSmooth() {
        for (SlideColor c : SlideColor.values()) {
            SlidePath.Ride ride = SlidePath.ride(c, SlideSceneTest.LEVELS);
            float last = 0;
            for (int i = 0; i < ride.points().size(); i++) {
                float roll = SlideCamera.at(ride, i).roll();
                assertTrue(Math.abs(roll) <= 16.0001F, c + " " + i + ": " + roll);
                assertTrue(Math.abs(roll - last) <= 2.0001F, c + " jump at " + i + ": " + last + " -> " + roll);
                last = roll;
            }
        }
    }

    @Test
    @DisplayName("In each level its name fades in, stays a while and fades out, and the camera is steady")
    void namesTheLevels() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.BLUE, SlideSceneTest.LEVELS);
        for (int k = 0; k < ride.levels().size(); k++) {
            SlidePath.Stretch level = ride.levels().get(k);
            assertEquals(0, SlideCamera.at(ride, level.start()).title(), 1e-4);
            assertEquals(1, SlideCamera.at(ride, level.start() + 28).title(), 1e-4);
            assertEquals(0, SlideCamera.at(ride, level.end() - 1).title(), 1e-4);
            for (double t = level.start(); t < level.end() - 1; t += 1) {
                SlideCamera.View view = SlideCamera.at(ride, t);
                assertEquals(k, view.level());
                assertEquals(0, view.bump());
                assertTrue(Math.abs(SlideCamera.at(ride, t + 1).title() - view.title()) <= 0.15001);
            }
            assertEquals(-1, SlideCamera.at(ride, level.start() - 1).level());
        }
    }

    @Test
    @DisplayName("Before and after the ride the camera is left alone")
    void neutralOutsideRide() {
        SlidePath.Ride ride = SlidePath.ride(SlideColor.RED, SlideSceneTest.LEVELS.subList(0, 2));
        for (double t : new double[]{-5, -0.5, ride.points().size(), ride.points().size() + 5}) {
            SlideCamera.View v = SlideCamera.at(ride, t);
            assertEquals(0, v.roll());
            assertEquals(0, v.bump());
            assertEquals(0, v.title());
            assertEquals(-1, v.level());
        }
    }
}
