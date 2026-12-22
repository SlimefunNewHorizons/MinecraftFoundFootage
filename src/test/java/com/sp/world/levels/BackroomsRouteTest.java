package com.sp.world.levels;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Checks the order the levels are crossed in.
 */
public class BackroomsRouteTest {

    @Test
    @DisplayName("Every world visits each level exactly once")
    void permutation() {
        for (long seed = -500; seed < 500; seed++) {
            int[] order = BackroomsRoute.order(seed * 7919, 6);
            int[] sorted = order.clone();
            Arrays.sort(sorted);
            assertArrayEquals(new int[]{0, 1, 2, 3, 4, 5}, sorted, "seed " + seed);
        }
    }

    @Test
    @DisplayName("Same world same route, and different worlds get different routes")
    void seeded() {
        assertArrayEquals(BackroomsRoute.order(12345L, 6), BackroomsRoute.order(12345L, 6));

        Set<String> routes = new HashSet<>();
        Set<Integer> firstLevels = new HashSet<>();
        for (long seed = 0; seed < 200; seed++) {
            int[] order = BackroomsRoute.order(seed, 6);
            routes.add(Arrays.toString(order));
            firstLevels.add(order[0]);
        }
        assertTrue(routes.size() > 150, "routes should vary between worlds, got " + routes.size());
        assertEquals(6, firstLevels.size(), "any level can come right after Level 0");
    }

    @Test
    @DisplayName("A second player leaving a level goes where the first one went")
    void secondPlayerFollowsFirst() {
        RouteChain chain = new RouteChain();
        String first = BackroomsRoute.nextId("level0", 42L, chain, new Random(1));
        assertEquals(first, BackroomsRoute.nextId("level0", 42L, chain, new Random(999)));
        assertEquals(Optional.of(first), chain.next("level0"));
    }

    @Test
    @DisplayName("Walking the route visits every level once, then goes home")
    void everyLevelOnceThenHome() {
        for (long seed = 0; seed < 50; seed++) {
            RouteChain chain = new RouteChain();
            List<String> visited = new ArrayList<>();
            String level = "level0";
            for (int step = 0; step < BackroomsRoute.ROUTE_LEVEL_IDS.size(); step++) {
                level = BackroomsRoute.nextId(level, seed, chain, new Random(seed));
                visited.add(level);
            }
            assertEquals(new HashSet<>(BackroomsRoute.ROUTE_LEVEL_IDS), new HashSet<>(visited), "seed " + seed);
            assertEquals(BackroomsRoute.HOME_ID, BackroomsRoute.nextId(level, seed, chain, new Random(seed)), "seed " + seed);
        }
    }

    @Test
    @DisplayName("Leaving FUN goes to a level that is not already on the route, picked at random, and recorded")
    void funGoesToUnvisitedAtRandom() {
        Set<String> picks = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            RouteChain chain = new RouteChain();
            chain.record("level0", "level2");
            chain.record("level2", BackroomsRoute.FUN_LEVEL_ID);
            String pick = BackroomsRoute.nextId(BackroomsRoute.FUN_LEVEL_ID, 7L, chain, new Random(i));
            assertFalse(List.of("level0", "level2", BackroomsRoute.FUN_LEVEL_ID).contains(pick), pick);
            assertTrue(BackroomsRoute.ROUTE_LEVEL_IDS.contains(pick), pick);
            assertEquals(Optional.of(pick), chain.next(BackroomsRoute.FUN_LEVEL_ID));
            picks.add(pick);
        }
        assertTrue(picks.size() > 1, "the FUN exit should be random, got " + picks);
    }

    @Test
    @DisplayName("Levels off the route (the overworld) have no next level")
    void offRoute() {
        assertNull(BackroomsRoute.nextId(BackroomsRoute.HOME_ID, 1L, new RouteChain(), new Random()));
    }
}
