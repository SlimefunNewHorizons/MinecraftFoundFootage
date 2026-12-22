package com.sp.world.fun;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * How the partygoers find their way: corridors always, open doors as shortcuts, a closed door only when trapped.
 */
public class FunMazeNavigatorTest {
    private static final Predicate<FunMazeLayout.Door> ALL_CLOSED = door -> false;
    private static final Predicate<FunMazeLayout.Door> ALL_OPEN = door -> true;

    private static List<CellPos> corridors(FunMazeLayout maze) {
        List<CellPos> cells = new ArrayList<>();
        for (int x = 0; x < maze.cellsPerSide(); x++) {
            for (int z = 0; z < maze.cellsPerSide(); z++) {
                if (maze.isCorridor(new CellPos(x, z))) cells.add(new CellPos(x, z));
            }
        }
        return cells;
    }

    @Test
    @DisplayName("Any two corridors are joined through corridors, even with every door closed")
    void pathUsesCorridors() {
        FunMazeLayout maze = FunMazeLayout.generate(11, 2);
        List<CellPos> cells = corridors(maze);
        Random random = new Random(1);
        for (int i = 0; i < 30; i++) {
            CellPos from = cells.get(random.nextInt(cells.size()));
            CellPos to = cells.get(random.nextInt(cells.size()));
            List<CellPos> path = FunMazeNavigator.path(maze, from, to, ALL_CLOSED).orElseThrow();
            assertEquals(from, path.get(0));
            assertEquals(to, path.get(path.size() - 1));
            for (int k = 1; k < path.size(); k++) {
                assertTrue(maze.corridorNeighbors(path.get(k - 1)).contains(path.get(k)), "step " + k);
            }
        }
    }

    @Test
    @DisplayName("Open doors are shortcuts: a path through a room is never longer than around it")
    void openDoorIsShortcut() {
        FunMazeLayout maze = FunMazeLayout.generate(12, 3);
        boolean shorter = false;
        Map<Integer, List<FunMazeLayout.Door>> byRoom = new HashMap<>();
        maze.doors().forEach(door -> byRoom.computeIfAbsent(door.room(), r -> new ArrayList<>()).add(door));
        for (List<FunMazeLayout.Door> doors : byRoom.values()) {
            if (doors.size() < 2) continue;
            CellPos a = doors.get(0).corridorSide();
            CellPos b = doors.get(1).corridorSide();
            int around = FunMazeNavigator.path(maze, a, b, ALL_CLOSED).orElseThrow().size();
            int through = FunMazeNavigator.path(maze, a, b, ALL_OPEN).orElseThrow().size();
            assertTrue(through <= around);
            shorter |= through < around;
        }
        assertTrue(shorter, "some room should be a shortcut");
    }

    @Test
    @DisplayName("Someone hiding in a room with every door closed can not be reached, until a door is opened")
    void closedRoomNeedsDoor() {
        FunMazeLayout maze = FunMazeLayout.generate(13, 2);
        FunMazeLayout.Door door = maze.doors().get(0);
        CellPos from = corridors(maze).get(0);
        assertTrue(FunMazeNavigator.path(maze, from, door.roomSide(), ALL_CLOSED).isEmpty());

        FunMazeLayout.Door toOpen = FunMazeNavigator.doorToOpen(maze, from, door.roomSide(), ALL_CLOSED).orElseThrow();
        assertEquals(door.room(), toOpen.room());
        assertTrue(FunMazeNavigator.path(maze, from, door.roomSide(), d -> d.equals(toOpen)).isPresent());
        assertTrue(FunMazeNavigator.doorToOpen(maze, from, door.roomSide(), ALL_OPEN).isEmpty(), "nothing to open when there is a way");
    }

    @Test
    @DisplayName("A partygoer goes for the nearest player it can reach, not for one hiding behind closed doors")
    void prefersReachablePlayers() {
        FunMazeLayout maze = FunMazeLayout.generate(14, 2);
        FunMazeLayout.Door door = maze.doors().get(0);
        CellPos from = corridors(maze).get(0);
        CellPos hiding = door.roomSide();
        CellPos far = corridors(maze).get(corridors(maze).size() - 1);
        assertEquals(Optional.of(far), FunMazeNavigator.nearestReachable(maze, from, List.of(hiding, far), ALL_CLOSED));
        assertTrue(FunMazeNavigator.nearestReachable(maze, from, List.of(hiding), ALL_CLOSED).isEmpty(), "nobody it can reach");
        assertEquals(Optional.of(hiding), FunMazeNavigator.nearestReachable(maze, door.corridorSide(), List.of(hiding, far), ALL_OPEN));
    }

    @Test
    @DisplayName("In the lobby a partygoer follows you but never comes closer than 3 blocks")
    void keepAwayNeverCloserThanThree() {
        Random random = new Random(5);
        for (int i = 0; i < 200; i++) {
            Vec3d player = new Vec3d(random.nextDouble() * 40 - 20, 41, random.nextDouble() * 40 - 20);
            Vec3d self = player.add(random.nextGaussian() * 6, 0, random.nextGaussian() * 6);
            Vec3d target = LobbyKeepAway.target(self, player, 3);
            assertTrue(target.distanceTo(player) >= 3, "target " + target + " player " + player);
        }
        Vec3d same = new Vec3d(1, 41, 1);
        assertTrue(LobbyKeepAway.target(same, same, 3).distanceTo(same) >= 3);
    }
}
