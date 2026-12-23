package com.sp.world.fun;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The room partygoers leave between each other.
 */
public class PartygoerSpacingTest {
    @Test
    @DisplayName("Leaves them alone from two blocks on, and pushes them straight apart when closer")
    void pushesApart() {
        Vec3d self = new Vec3d(0, 40, 0);
        assertEquals(Vec3d.ZERO, PartygoerSpacing.push(self, List.of(new Vec3d(2.1, 40, 0)), 1));
        Vec3d push = PartygoerSpacing.push(self, List.of(new Vec3d(1, 40, 0)), 1);
        assertTrue(push.x < 0 && push.y == 0 && Math.abs(push.z) < 1e-9, "" + push);
        assertTrue(push.length() < PartygoerSpacing.push(self, List.of(new Vec3d(0.3, 40, 0)), 1).length(), "harder the closer");
    }

    // The way the game moves a mob standing on the ground: the push adds to its speed, which the floor brakes
    @Test
    @DisplayName("A pile of seven in the same spot ends up with at least 1.5 blocks between any two")
    void untanglesAPile() {
        List<Vec3d> at = new ArrayList<>(), speed = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            at.add(new Vec3d(5, 40, 5));
            speed.add(Vec3d.ZERO);
        }
        for (int tick = 0; tick < 100; tick++) {
            for (int i = 0; i < 7; i++) {
                List<Vec3d> others = new ArrayList<>(at);
                Vec3d self = others.remove(i);
                speed.set(i, speed.get(i).multiply(0.546).add(PartygoerSpacing.push(self, others, i)));
                at.set(i, self.add(speed.get(i)));
            }
        }
        for (int i = 0; i < 7; i++) {
            for (int j = 0; j < i; j++) {
                double distance = at.get(i).distanceTo(at.get(j));
                assertTrue(distance >= 1.5, i + " and " + j + " are " + distance + " apart");
            }
        }
    }
}
