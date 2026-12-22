package com.sp.world.fun;

import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * When the FUN maze plays happy music (the partygoers freeze) and when it cuts to the chase music (they run).
 * Phases take turns, starting happy at {@code startTick}, with lengths drawn from the seed: the server and every
 * client work out the same phase from the same two synced numbers, without a packet per change.
 */
public class FunMusicCycle {
    public enum Phase { HAPPY, CHASE }

    static final int HAPPY_MIN = 400;
    static final int HAPPY_MAX = 800;
    static final int CHASE_MIN = 160;
    static final int CHASE_MAX = 300;

    private final long seed;
    private final long startTick;
    private final Random random;
    // starts.get(i): the tick phase i begins; even phases are happy
    private final List<Long> starts = new ArrayList<>();

    public FunMusicCycle(long seed, long startTick) {
        this.seed = seed;
        this.startTick = startTick;
        this.random = new Random(seed);
        this.starts.add(startTick);
    }

    public long seed() {
        return this.seed;
    }

    public long startTick() {
        return this.startTick;
    }

    public Phase phaseAt(long worldTick) {
        return this.indexAt(worldTick) % 2 == 0 ? Phase.HAPPY : Phase.CHASE;
    }

    /**
     * The phase heard at {@code pos}: in the lobby the party never stops.
     */
    public Phase phaseAt(long worldTick, BlockPos pos) {
        return inLobby(pos) ? Phase.HAPPY : this.phaseAt(worldTick);
    }

    public long phaseStart(long worldTick) {
        return this.starts.get(this.indexAt(worldTick));
    }

    public static boolean inLobby(BlockPos pos) {
        return FunLobbyLayout.contains(pos);
    }

    private int indexAt(long worldTick) {
        if (worldTick < this.startTick) return 0;
        while (this.starts.get(this.starts.size() - 1) <= worldTick) {
            int index = this.starts.size() - 1;
            boolean happy = index % 2 == 0;
            int length = happy
                    ? HAPPY_MIN + this.random.nextInt(HAPPY_MAX - HAPPY_MIN + 1)
                    : CHASE_MIN + this.random.nextInt(CHASE_MAX - CHASE_MIN + 1);
            this.starts.add(this.starts.get(index) + length);
        }
        int low = 0;
        int high = this.starts.size() - 1;
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (this.starts.get(mid) <= worldTick) low = mid;
            else high = mid - 1;
        }
        return low;
    }
}
