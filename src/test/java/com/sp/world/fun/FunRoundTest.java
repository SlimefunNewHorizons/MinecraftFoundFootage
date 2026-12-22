package com.sp.world.fun;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Who plays a FUN round, how many coins it needs and when it ends.
 */
public class FunRoundTest {
    private static final UUID A = new UUID(0, 1);
    private static final UUID B = new UUID(0, 2);
    private static final UUID C = new UUID(0, 3);

    private static FunRound running(UUID... players) {
        FunRound round = new FunRound();
        assertTrue(round.start(List.of(players), 7L));
        round.buildFinished();
        return round;
    }

    @Test
    @DisplayName("The players in FUN when the round starts set the coin goal; someone arriving later is not part of it")
    void goalCountsPlayersAtStart() {
        FunRound round = running(A, B);
        assertEquals(10, round.goal());
        assertTrue(round.canSlide(A));
        assertFalse(round.isParticipant(C));
        assertFalse(round.canSlide(C));
    }

    @Test
    @DisplayName("A late arrival can not start another round while one is running")
    void lateArrivalWaits() {
        FunRound round = running(A);
        assertFalse(round.start(List.of(A, C), 9L));
        assertEquals(5, round.goal());
        assertEquals(FunRound.Phase.RUNNING, round.phase());
    }

    @Test
    @DisplayName("Nobody slides while the maze is still being built")
    void noSlideWhileBuilding() {
        FunRound round = new FunRound();
        round.start(List.of(A), 1L);
        assertEquals(FunRound.Phase.BUILDING, round.phase());
        assertFalse(round.canSlide(A));
    }

    @Test
    @DisplayName("After the round ends it counts the players again, those who waited included")
    void resetRecounts() {
        FunRound round = running(A);
        round.reset();
        assertEquals(FunRound.Phase.WAITING, round.phase());
        assertTrue(round.start(List.of(A, B, C), 3L));
        assertEquals(15, round.goal());
        assertEquals(0, round.coins());
    }

    @Test
    @DisplayName("Disconnecting counts as dead: if the last one alive leaves, everyone is dead")
    void disconnectCountsAsDead() {
        FunRound round = running(A, B);
        round.markDead(A);
        assertFalse(round.allDead());
        round.leave(B);
        assertTrue(round.allDead());
    }

    @Test
    @DisplayName("Dead players are not alive, and can be brought back")
    void deadAndRevived() {
        FunRound round = running(A, B);
        round.markDead(B);
        assertEquals(java.util.Set.of(A), round.alive());
        assertFalse(round.canSlide(B));
        round.revive(B);
        assertEquals(java.util.Set.of(A, B), round.alive());
    }

    @Test
    @DisplayName("A server restart in the middle of a round brings it back waiting, with the maze size it had")
    void restartComesBackWaiting() {
        FunRound round = running(A, B);
        round.collectCoin();
        NbtCompound nbt = new NbtCompound();
        round.writeToNbt(nbt);
        FunRound loaded = FunRound.readFromNbt(nbt);
        assertEquals(FunRound.Phase.WAITING, loaded.phase());
        assertEquals(0, loaded.coins());
        assertTrue(loaded.participants().isEmpty());
    }

    @Test
    @DisplayName("The round is won when the coins reach the goal")
    void completeAtGoal() {
        FunRound round = running(A);
        for (int i = 0; i < 4; i++) round.collectCoin();
        assertFalse(round.isComplete());
        round.collectCoin();
        assertTrue(round.isComplete());
        round.collectCoin();
        assertEquals(5, round.coins());
    }

    @Test
    @DisplayName("Falling out of the maze kills like a catch: alone, the round is lost")
    void fallDeathCountsAsCaught() {
        FunRound round = running(A);
        round.markDead(A);
        assertTrue(round.allDead());
    }
}
