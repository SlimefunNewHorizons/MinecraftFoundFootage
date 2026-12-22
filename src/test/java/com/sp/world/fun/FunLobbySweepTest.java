package com.sp.world.fun;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Who has no business outside the lobby and gets sent back to it.
 */
public class FunLobbySweepTest {

    @Test
    @DisplayName("Someone coming back after a disconnect or a restart, outside the lobby and not playing, goes to the lobby")
    void returningPlayerGoesToLobby() {
        assertTrue(FunLobbySweep.sendToLobby(false, false, false, false, false));
    }

    @Test
    @DisplayName("A player of the round in the maze, on a slide, or anyone already in the lobby stays where they are")
    void playersOfTheRoundStay() {
        assertFalse(FunLobbySweep.sendToLobby(false, false, true, false, false), "alive in the maze");
        assertFalse(FunLobbySweep.sendToLobby(false, false, true, true, false), "on a slide");
        assertFalse(FunLobbySweep.sendToLobby(false, false, false, false, true), "already in the lobby");
    }

    @Test
    @DisplayName("The dead keep watching, and spectators or creative players are left alone")
    void deadAndSpectatorsStay() {
        assertFalse(FunLobbySweep.sendToLobby(false, true, false, false, false), "dead, watching a teammate");
        assertFalse(FunLobbySweep.sendToLobby(true, false, false, false, false), "spectator or creative");
    }
}
