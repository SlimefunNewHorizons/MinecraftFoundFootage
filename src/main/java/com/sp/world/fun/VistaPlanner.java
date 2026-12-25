package com.sp.world.fun;

import com.sp.world.levels.BackroomsRoute;
import com.sp.world.levels.RouteChain;

import java.util.ArrayList;
import java.util.List;

/**
 * Which levels still to come a FUN slide goes through.
 */
public final class VistaPlanner {
    /**
     * At most one piece per level still to come: the six levels of the route other than FUN.
     */
    public static final int MAX_STATIONS = 6;

    private VistaPlanner() {}

    /**
     * The levels after FUN on the shared route first, then the ones not on it yet in route order. Never Level 0, FUN
     * or a level crossed before FUN.
     */
    public static List<String> levelsToShow(RouteChain chain, List<String> routeLevelIds) {
        List<String> beforeFun = new ArrayList<>();
        for (String level : chain.fromStart(BackroomsRoute.START_ID)) {
            if (level.equals(BackroomsRoute.FUN_LEVEL_ID)) break;
            beforeFun.add(level);
        }
        List<String> shown = new ArrayList<>();
        for (String level : chain.fromStart(BackroomsRoute.FUN_LEVEL_ID)) {
            if (!level.equals(BackroomsRoute.FUN_LEVEL_ID) && !level.equals(BackroomsRoute.HOME_ID)) shown.add(level);
        }
        for (String level : routeLevelIds) {
            if (level.equals(BackroomsRoute.FUN_LEVEL_ID) || level.equals(BackroomsRoute.START_ID)) continue;
            if (!beforeFun.contains(level) && !shown.contains(level)) shown.add(level);
        }
        return shown;
    }
}
