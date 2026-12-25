package com.sp.world.fun;

import com.sp.world.levels.RouteChain;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Which levels the slide goes through.
 */
public class VistaPlannerTest {
    private static final List<String> ROUTE = List.of("level1", "level2", "poolrooms", "inf_grass", "level324", "level94", "fun");

    @Test
    @DisplayName("Shows the levels still to come, in route order, never Level 0, FUN or one already crossed")
    void showsRemainingInOrder() {
        RouteChain chain = new RouteChain();
        chain.record("level0", "level2");
        chain.record("level2", "fun");
        assertEquals(List.of("level1", "poolrooms", "inf_grass", "level324", "level94"), VistaPlanner.levelsToShow(chain, ROUTE));
    }

    @Test
    @DisplayName("A level already chosen as the way out of FUN comes first")
    void afterFunFirst() {
        RouteChain chain = new RouteChain();
        chain.record("level0", "fun");
        chain.record("fun", "level94");
        List<String> shown = VistaPlanner.levelsToShow(chain, ROUTE);
        assertEquals("level94", shown.get(0));
        assertEquals(6, shown.size());
        assertFalse(shown.contains("fun"));
    }
}
