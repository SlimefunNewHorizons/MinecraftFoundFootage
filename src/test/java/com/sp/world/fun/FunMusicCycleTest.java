package com.sp.world.fun;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The happy music and the chase music of the FUN maze take turns.
 */
public class FunMusicCycleTest {

    @Test
    @DisplayName("Happy music 20 to 40 seconds, chase 8 to 15, always taking turns, starting happy")
    void durationsInRange() {
        FunMusicCycle cycle = new FunMusicCycle(7L, 1000L);
        long tick = 1000L;
        FunMusicCycle.Phase expected = FunMusicCycle.Phase.HAPPY;
        for (int i = 0; i < 200; i++) {
            assertEquals(expected, cycle.phaseAt(tick), "phase " + i);
            assertEquals(tick, cycle.phaseStart(tick));
            long next = tick;
            while (cycle.phaseAt(next) == expected) next++;
            long length = next - tick;
            if (expected == FunMusicCycle.Phase.HAPPY) {
                assertTrue(length >= 400 && length <= 800, "happy " + length);
            } else {
                assertTrue(length >= 160 && length <= 300, "chase " + length);
            }
            tick = next;
            expected = expected == FunMusicCycle.Phase.HAPPY ? FunMusicCycle.Phase.CHASE : FunMusicCycle.Phase.HAPPY;
        }
    }

    @Test
    @DisplayName("Server and client work out the same music from the same seed and start")
    void sameOnServerAndClient() {
        FunMusicCycle server = new FunMusicCycle(42L, 50L);
        FunMusicCycle client = new FunMusicCycle(42L, 50L);
        for (long tick = 9_000; tick >= 0; tick -= 7) {
            assertEquals(server.phaseAt(tick), client.phaseAt(tick), "tick " + tick);
        }
    }

    @Test
    @DisplayName("In the lobby the party never stops")
    void lobbyAlwaysHappy() {
        FunMusicCycle cycle = new FunMusicCycle(3L, 0L);
        for (long tick = 0; tick < 5_000; tick += 13) {
            assertEquals(FunMusicCycle.Phase.HAPPY, cycle.phaseAt(tick, FunLobbyLayout.spawn()));
        }
        assertTrue(FunMusicCycle.inLobby(FunLobbyLayout.center()));
        assertFalse(FunMusicCycle.inLobby(FunWorldBuilder.MAZE_ORIGIN.add(20, 1, 20)));
    }
}
