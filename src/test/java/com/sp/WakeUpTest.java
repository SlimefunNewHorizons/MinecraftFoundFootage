package com.sp;

import com.sp.render.camera.WakeUpAnimation;
import com.sp.world.levels.BackroomsLevel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Getting up from the floor when a level change leaves the player lying there.
 */
public class WakeUpTest {

    @Test
    @DisplayName("Only the levels that leave you on the floor play the wake up (not Level 94 nor FUN)")
    void wakeUpLevels() {
        assertEquals(Set.of("level1", "level2", "poolrooms", "inf_grass", "level324"), BackroomsLevel.WAKE_UP_LEVEL_IDS);
    }

    @Test
    @DisplayName("The camera starts lying on the floor and ends at eye height looking ahead")
    void startsLyingEndsStanding() {
        WakeUpAnimation.Pose start = WakeUpAnimation.pose(0, 1.62F, 10);
        assertEquals(0.25, start.height(), 1e-6);
        assertEquals(83, start.pitch(), 1e-4);
        assertEquals(100, start.roll(), 1e-4);

        WakeUpAnimation.Pose end = WakeUpAnimation.pose(1, 1.62F, 10);
        assertEquals(1.62, end.height(), 1e-4);
        assertEquals(10, end.pitch(), 1e-4);
        assertEquals(0, end.roll(), 1e-4);
    }

    @Test
    @DisplayName("Getting up never sinks back towards the floor")
    void heightNeverDrops() {
        double previous = -1;
        for (int i = 0; i <= 40; i++) {
            double height = WakeUpAnimation.pose(i / 40F, 1.62F, 0).height();
            assertTrue(height >= previous, "step " + i);
            previous = height;
        }
    }
}
