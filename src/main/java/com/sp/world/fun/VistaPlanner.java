package com.sp.world.fun;

import com.sp.world.levels.BackroomsRoute;
import com.sp.world.levels.RouteChain;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * The views of the levels still to come along a FUN slide: which levels, and where each copy goes, beside the
 * windows of the tube, alternating sides.
 */
public final class VistaPlanner {
    // The tube heads +X, so a view is 32 along it and 48 deep, out to the side (±Z) where its window looks
    public static final int SIZE_X = 32;
    public static final int SIZE_Y = 24;
    public static final int SIZE_Z = 48;
    /**
     * At most one view per level still to come: the six levels of the route other than FUN.
     */
    public static final int MAX_STATIONS = 6;
    // The near side of a view is 5 blocks off the tube's line: the tube, 1.7 thick, never strays more than 2.5 from it
    private static final double OFFSET = 5 + SIZE_Z / 2.0;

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

    /**
     * The north west bottom corner of the view beside each stop of the ride with {@code stations} stops, in the
     * order of the stops. The copied level's floor, 4 up in the view, is 2 to 3
     * blocks under the rider's eyes, as if standing in it.
     */
    public static List<BlockPos> slots(SlideColor color, int stations) {
        SlidePath.Ride ride = SlidePath.ride(color, stations);
        List<BlockPos> slots = new ArrayList<>(stations);
        for (SlidePath.Stop stop : ride.stops()) {
            Vec3d mid = ride.points().get((stop.start() + stop.end()) / 2);
            Vec3d center = mid.add(stop.sideVector(ride).multiply(OFFSET));
            slots.add(BlockPos.ofFloored(center.x - SIZE_X / 2.0, mid.y - 6, center.z - SIZE_Z / 2.0));
        }
        return slots;
    }

    public static BlockBox box(BlockPos slot) {
        return new BlockBox(slot.getX(), slot.getY(), slot.getZ(), slot.getX() + SIZE_X - 1, slot.getY() + SIZE_Y - 1, slot.getZ() + SIZE_Z - 1);
    }
}
