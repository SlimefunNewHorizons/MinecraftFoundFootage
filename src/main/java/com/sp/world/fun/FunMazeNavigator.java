package com.sp.world.fun;

import java.util.*;
import java.util.function.Predicate;

/**
 * Finds the way through the FUN maze cell by cell, for the partygoers: vanilla pathfinding does not reach that far.
 * Corridors are always walkable, open doors are shortcuts into and through rooms, closed doors are walls.
 */
public final class FunMazeNavigator {
    private FunMazeNavigator() {}

    /**
     * The shortest list of cells from {@code from} to {@code to} (both included), or empty if there is no way with
     * the doors as they are.
     */
    public static Optional<List<CellPos>> path(FunMazeLayout layout, CellPos from, CellPos to, Predicate<FunMazeLayout.Door> isOpen) {
        Map<CellPos, List<CellPos>> doorLinks = new HashMap<>();
        for (FunMazeLayout.Door door : layout.doors()) {
            if (!isOpen.test(door)) continue;
            doorLinks.computeIfAbsent(door.corridorSide(), c -> new ArrayList<>()).add(door.roomSide());
            doorLinks.computeIfAbsent(door.roomSide(), c -> new ArrayList<>()).add(door.corridorSide());
        }

        Map<CellPos, CellPos> cameFrom = new HashMap<>();
        Deque<CellPos> queue = new ArrayDeque<>();
        queue.add(from);
        cameFrom.put(from, from);
        while (!queue.isEmpty()) {
            CellPos cell = queue.poll();
            if (cell.equals(to)) {
                LinkedList<CellPos> path = new LinkedList<>();
                for (CellPos at = to; ; at = cameFrom.get(at)) {
                    path.addFirst(at);
                    if (at.equals(from)) break;
                }
                return Optional.of(path);
            }
            List<CellPos> next = new ArrayList<>(layout.openNeighbors(cell));
            next.addAll(doorLinks.getOrDefault(cell, List.of()));
            for (CellPos n : next) {
                if (cameFrom.putIfAbsent(n, cell) == null) queue.add(n);
            }
        }
        return Optional.empty();
    }

    /**
     * Of {@code targets}, the one with the shortest way from {@code from} with the doors as they are, or empty if none
     * can be reached. Someone hiding behind closed doors is only gone after when nobody else can be reached.
     */
    public static Optional<CellPos> nearestReachable(FunMazeLayout layout, CellPos from, List<CellPos> targets, Predicate<FunMazeLayout.Door> isOpen) {
        CellPos best = null;
        int bestLength = Integer.MAX_VALUE;
        for (CellPos target : targets) {
            Optional<List<CellPos>> path = path(layout, from, target, isOpen);
            if (path.isPresent() && path.get().size() < bestLength) {
                bestLength = path.get().size();
                best = target;
            }
        }
        return Optional.ofNullable(best);
    }

    /**
     * When there is no way to {@code to}: the first closed door on the shortest way counting every door as open.
     * Empty if there already is a way (nothing needs opening) or not even that helps.
     */
    public static Optional<FunMazeLayout.Door> doorToOpen(FunMazeLayout layout, CellPos from, CellPos to, Predicate<FunMazeLayout.Door> isOpen) {
        if (path(layout, from, to, isOpen).isPresent()) return Optional.empty();

        // The way that goes through the fewest closed doors (each one costs more than any walk), then the shortest:
        // its first closed door is one that has to be opened, never a detour through some other room
        Map<CellPos, List<FunMazeLayout.Door>> doorsAt = new HashMap<>();
        for (FunMazeLayout.Door door : layout.doors()) {
            doorsAt.computeIfAbsent(door.corridorSide(), c -> new ArrayList<>()).add(door);
            doorsAt.computeIfAbsent(door.roomSide(), c -> new ArrayList<>()).add(door);
        }
        int closedCost = layout.cellsPerSide() * layout.cellsPerSide() + 1;
        Map<CellPos, Integer> cost = new HashMap<>();
        Map<CellPos, CellPos> cameFrom = new HashMap<>();
        Map<CellPos, FunMazeLayout.Door> cameThrough = new HashMap<>();
        PriorityQueue<Map.Entry<CellPos, Integer>> queue = new PriorityQueue<>(Map.Entry.comparingByValue());
        cost.put(from, 0);
        queue.add(Map.entry(from, 0));
        while (!queue.isEmpty()) {
            Map.Entry<CellPos, Integer> entry = queue.poll();
            CellPos cell = entry.getKey();
            if (entry.getValue() > cost.get(cell)) continue;
            if (cell.equals(to)) break;
            List<Map.Entry<CellPos, FunMazeLayout.Door>> steps = new ArrayList<>();
            for (CellPos next : layout.openNeighbors(cell)) steps.add(new AbstractMap.SimpleEntry<>(next, null));
            for (FunMazeLayout.Door door : doorsAt.getOrDefault(cell, List.of())) {
                steps.add(new AbstractMap.SimpleEntry<>(door.corridorSide().equals(cell) ? door.roomSide() : door.corridorSide(), door));
            }
            for (Map.Entry<CellPos, FunMazeLayout.Door> step : steps) {
                FunMazeLayout.Door door = step.getValue();
                int next = cost.get(cell) + (door != null && !isOpen.test(door) ? closedCost : 1);
                if (next < cost.getOrDefault(step.getKey(), Integer.MAX_VALUE)) {
                    cost.put(step.getKey(), next);
                    cameFrom.put(step.getKey(), cell);
                    if (door != null) cameThrough.put(step.getKey(), door);
                    else cameThrough.remove(step.getKey());
                    queue.add(Map.entry(step.getKey(), next));
                }
            }
        }
        if (!cost.containsKey(to)) return Optional.empty();

        FunMazeLayout.Door first = null;
        for (CellPos at = to; !at.equals(from); at = cameFrom.get(at)) {
            FunMazeLayout.Door door = cameThrough.get(at);
            if (door != null && !isOpen.test(door)) first = door;
        }
        return Optional.ofNullable(first);
    }
}
