package com.sp.world.fun;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Whose eyes a caught player watches through.
 */
public class FunSpectateTest {
    private static final UUID A = new UUID(0, 1);
    private static final UUID B = new UUID(0, 2);
    private static final UUID C = new UUID(0, 3);
    private static final UUID DEAD = new UUID(0, 9);

    @Test
    @DisplayName("Keeps watching the same teammate while they are alive")
    void keepsCurrentIfAlive() {
        assertEquals(Optional.of(B), FunSpectate.pickTarget(List.of(A, B, C), DEAD, B));
    }

    @Test
    @DisplayName("When the watched teammate dies, moves on to the next one alive")
    void switchesWhenTargetDies() {
        assertEquals(Optional.of(C), FunSpectate.pickTarget(List.of(A, C), DEAD, B));
        assertEquals(Optional.of(A), FunSpectate.pickTarget(List.of(A, C), DEAD, null));
    }

    @Test
    @DisplayName("Never watches through their own eyes")
    void neverSelf() {
        assertEquals(Optional.of(A), FunSpectate.pickTarget(List.of(DEAD, A), DEAD, DEAD));
    }

    @Test
    @DisplayName("Nobody left alive, nobody to watch")
    void emptyWhenNobodyAlive() {
        assertTrue(FunSpectate.pickTarget(List.of(), DEAD, A).isEmpty());
        assertTrue(FunSpectate.pickTarget(List.of(DEAD), DEAD, null).isEmpty());
    }
}
