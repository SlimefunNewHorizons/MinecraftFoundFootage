package com.sp.world.levels;

import com.sp.init.BackroomsLevels;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The order the levels are crossed in. Level 0 always comes first; the other levels follow in an order shuffled by
 * the world seed, and no level is ever visited twice. The exits of the last one lead back to the overworld.
 * <p>
 * The route is shared by every player of a world: the first player to leave a level records where it leads in a
 * {@link RouteChain}, and everyone leaving that level later goes to the same place. Leaving FUN picks one of the
 * levels not on the route yet at random.
 */
public final class BackroomsRoute {
    public static final String START_ID = "level0";
    public static final String FUN_LEVEL_ID = "fun";
    public static final String HOME_ID = "overworld";
    /**
     * The levels shuffled by the seed, by {@link BackroomsLevel#getLevelId()}.
     */
    public static final List<String> ROUTE_LEVEL_IDS = List.of("level1", "level2", "poolrooms", "inf_grass", "level324", "level94", FUN_LEVEL_ID);

    private BackroomsRoute() {}

    /**
     * Where the exits of {@code from} lead, or null if {@code from} is not on the route (the overworld, the
     * nether...). A destination not recorded yet is picked and recorded in {@code chain}.
     */
    public static BackroomsLevel next(BackroomsLevel from, long seed, RouteChain chain, Random random) {
        String next = nextId(from.getLevelId(), seed, chain, random);
        return next == null ? null : BackroomsLevels.getById(next).orElse(null);
    }

    public static String nextId(String fromId, long seed, RouteChain chain, Random random) {
        if (!fromId.equals(START_ID) && !fromId.equals(FUN_LEVEL_ID) && !ROUTE_LEVEL_IDS.contains(fromId)) {
            return null;
        }

        String recorded = chain.next(fromId).orElse(null);
        if (recorded != null) {
            return recorded;
        }

        List<String> left = new ArrayList<>();
        int[] order = order(seed, ROUTE_LEVEL_IDS.size());
        for (int index : order) {
            String level = ROUTE_LEVEL_IDS.get(index);
            if (!level.equals(fromId) && !chain.contains(level)) {
                left.add(level);
            }
        }

        String next;
        if (left.isEmpty()) {
            next = HOME_ID;
        } else if (fromId.equals(FUN_LEVEL_ID)) {
            next = left.get(random.nextInt(left.size()));
        } else {
            next = left.get(0);
        }
        chain.record(fromId, next);
        return next;
    }

    /**
     * A permutation of 0..count-1 that only depends on the seed.
     */
    static int[] order(long seed, int count) {
        int[] order = new int[count];
        for (int i = 0; i < count; i++) {
            order[i] = i;
        }
        Random random = new Random(seed ^ 0x5DEECE66DL * 94);
        for (int i = count - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int swap = order[i];
            order[i] = order[j];
            order[j] = swap;
        }
        return order;
    }
}
