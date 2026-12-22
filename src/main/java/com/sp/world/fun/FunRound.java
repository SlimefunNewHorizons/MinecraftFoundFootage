package com.sp.world.fun;

import net.minecraft.nbt.NbtCompound;

import java.util.*;

/**
 * One round of Level FUN. The players in the level when it starts are its participants: they set the maze size and
 * the coin goal, and only they can go down the slides. Anyone arriving later waits in the lobby for the next round.
 * The round ends when the coins reach the goal or every participant is dead.
 */
public class FunRound {
    public enum Phase { WAITING, BUILDING, RUNNING }

    private Phase phase = Phase.WAITING;
    private final Set<UUID> participants = new LinkedHashSet<>();
    private final Set<UUID> dead = new HashSet<>();
    private int coins;
    private int goal;
    private long seed;

    /**
     * Starts a round with these players, only if none is going on.
     */
    public boolean start(Collection<UUID> playersInLevel, long seed) {
        if (this.phase != Phase.WAITING || playersInLevel.isEmpty()) {
            return false;
        }
        this.participants.clear();
        this.participants.addAll(playersInLevel);
        this.dead.clear();
        this.coins = 0;
        this.goal = FunMazeLayout.coinsForPlayers(this.participants.size());
        this.seed = seed;
        this.phase = Phase.BUILDING;
        return true;
    }

    public void buildFinished() {
        if (this.phase == Phase.BUILDING) {
            this.phase = Phase.RUNNING;
        }
    }

    public boolean canSlide(UUID player) {
        return this.phase == Phase.RUNNING && this.isParticipant(player) && !this.dead.contains(player);
    }

    public boolean isParticipant(UUID player) {
        return this.participants.contains(player);
    }

    public void collectCoin() {
        if (this.coins < this.goal) {
            this.coins++;
        }
    }

    public int coins() {
        return this.coins;
    }

    public int goal() {
        return this.goal;
    }

    public boolean isComplete() {
        return this.phase == Phase.RUNNING && this.coins >= this.goal;
    }

    public void markDead(UUID player) {
        if (this.isParticipant(player)) {
            this.dead.add(player);
        }
    }

    public void revive(UUID player) {
        this.dead.remove(player);
    }

    public boolean isDead(UUID player) {
        return this.dead.contains(player);
    }

    /**
     * A participant left the level (disconnected): for the round they are dead.
     */
    public void leave(UUID player) {
        this.markDead(player);
    }

    public boolean allDead() {
        return !this.participants.isEmpty() && this.dead.containsAll(this.participants);
    }

    public Set<UUID> alive() {
        Set<UUID> alive = new LinkedHashSet<>(this.participants);
        alive.removeAll(this.dead);
        return alive;
    }

    public Set<UUID> participants() {
        return Collections.unmodifiableSet(this.participants);
    }

    public Phase phase() {
        return this.phase;
    }

    public long seed() {
        return this.seed;
    }

    public void reset() {
        this.phase = Phase.WAITING;
        this.participants.clear();
        this.dead.clear();
        this.coins = 0;
        this.goal = 0;
    }

    /**
     * Saves what the clients show (coins, goal, phase). A round never survives a restart: the maze is rebuilt.
     */
    public void writeToNbt(NbtCompound nbt) {
        nbt.putString("funPhase", this.phase.name());
        nbt.putInt("funCoins", this.coins);
        nbt.putInt("funGoal", this.goal);
    }

    public static FunRound readFromNbt(NbtCompound nbt) {
        return new FunRound();
    }

    /**
     * What a client needs to draw the coin counter, from the synced NBT.
     */
    public record View(Phase phase, int coins, int goal) {
        public static View of(NbtCompound nbt) {
            Phase phase = nbt.contains("funPhase") ? Phase.valueOf(nbt.getString("funPhase")) : Phase.WAITING;
            return new View(phase, nbt.getInt("funCoins"), nbt.getInt("funGoal"));
        }
    }
}
