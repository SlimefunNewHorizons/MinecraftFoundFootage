package com.sp.world.fun;

import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Sink;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The maze of Level FUN, generated again from scratch every round.
 */
public class FunMazeLayoutTest {

    private static List<CellPos> corridorCells(FunMazeLayout maze) {
        List<CellPos> cells = new ArrayList<>();
        for (int x = 0; x < maze.cellsPerSide(); x++) {
            for (int z = 0; z < maze.cellsPerSide(); z++) {
                if (maze.isCorridor(new CellPos(x, z))) cells.add(new CellPos(x, z));
            }
        }
        return cells;
    }

    @Test
    @DisplayName("Size, coins and partygoers grow with the players of the round")
    void sizesAndCounts() {
        assertEquals(144, FunMazeLayout.sizeForPlayers(1));
        assertEquals(204, FunMazeLayout.sizeForPlayers(2));
        assertEquals(564, FunMazeLayout.sizeForPlayers(8));
        assertEquals(564, FunMazeLayout.sizeForPlayers(12));
        assertEquals(5, FunMazeLayout.coinsForPlayers(1));
        assertEquals(15, FunMazeLayout.coinsForPlayers(3));
        assertEquals(1, FunMazeLayout.entitiesForPlayers(1));
        assertEquals(2, FunMazeLayout.entitiesForPlayers(3));
        assertEquals(4, FunMazeLayout.entitiesForPlayers(8));
    }

    @Test
    @DisplayName("Open party halls, one more per player, with no walls inside")
    void halls() {
        for (int players : new int[]{1, 4, 8}) {
            FunMazeLayout maze = FunMazeLayout.generate(11, players);
            assertTrue(maze.hallCount() >= 1 + players, players + ": " + maze.hallCount());
            for (int x = 0; x < maze.cellsPerSide(); x++) {
                for (int z = 0; z < maze.cellsPerSide(); z++) {
                    CellPos c = new CellPos(x, z);
                    if (!maze.isHall(c)) continue;
                    assertTrue(maze.isCorridor(c), "a hall is reached without doors");
                    for (CellPos n : List.of(new CellPos(x + 1, z), new CellPos(x, z + 1))) {
                        if (maze.isHall(n)) assertTrue(maze.openNeighbors(c).contains(n), "wall inside a hall at " + c);
                    }
                }
            }
        }
    }

    @Test
    @DisplayName("Few dead ends: at most 10% of the corridors")
    void fewDeadEnds() {
        for (int players = 1; players <= 8; players++) {
            for (long seed = 1; seed <= 5; seed++) {
                FunMazeLayout maze = FunMazeLayout.generate(seed, players);
                List<CellPos> corridors = corridorCells(maze);
                long deadEnds = corridors.stream().filter(c -> maze.corridorNeighbors(c).size() == 1).count();
                assertTrue(deadEnds <= corridors.size() / 10, players + "/" + seed + ": " + deadEnds + " of " + corridors.size());
            }
        }
    }

    @Test
    @DisplayName("Many safe rooms, each with 2 to 4 doors")
    void plentyOfDoors() {
        for (int players : new int[]{1, 4, 8}) {
            FunMazeLayout maze = FunMazeLayout.generate(3, players);
            int cells = maze.cellsPerSide();
            assertTrue(maze.roomCount() >= cells * cells / 30, players + ": " + maze.roomCount() + " rooms");
            int[] perRoom = new int[maze.roomCount()];
            for (FunMazeLayout.Door door : maze.doors()) perRoom[door.room()]++;
            for (int count : perRoom) assertTrue(count >= 2 && count <= 4, "doors per room: " + count);
        }
    }

    @Test
    @DisplayName("Corridors are 5 wide and 6 high, halls 10 high, with a wainscot")
    void roomyCorridors() {
        FunMazeLayout maze = FunMazeLayout.generate(7, 1);
        Map<BlockPos, Piece> blocks = new HashMap<>();
        BlockPos origin = BlockPos.ORIGIN;
        maze.write(new Sink() {
            @Override
            public boolean contains(int x, int z) {
                return true;
            }

            @Override
            public void set(int x, int y, int z, Piece p) {
                blocks.put(new BlockPos(x, y, z), p);
            }
        }, origin);
        boolean sawHall = false, sawCorridor = false;
        for (int x = 0; x < maze.cellsPerSide(); x++) {
            for (int z = 0; z < maze.cellsPerSide(); z++) {
                CellPos c = new CellPos(x, z);
                if (!maze.isCorridor(c)) continue;
                BlockPos center = FunMazeLayout.blockCenter(c, origin);
                int height = maze.isHall(c) ? FunMazeLayout.HALL_HEIGHT : FunMazeLayout.CORRIDOR_HEIGHT;
                for (int dx = -2; dx <= 2; dx++) {
                    Piece at = blocks.get(center.add(dx, 4, 0));
                    assertTrue(at == null || at.equals(FunMazeLayout.AIR), "corridor narrower than 5 at " + c);
                }
                assertNotEquals(FunMazeLayout.AIR, blocks.getOrDefault(center.up(height), FunMazeLayout.AIR), "ceiling at " + c);
                sawHall |= maze.isHall(c);
                sawCorridor |= !maze.isHall(c);
            }
        }
        assertTrue(sawHall && sawCorridor);
        assertEquals(Piece.of("spb-revamped:fun_wainscot"), blocks.get(origin.add(0, 1, 3)));
        // Tiles in the halls, carpet in the corridors, a post where the walls meet, and nothing in the middle of a cell
        // but the snacks
        for (int x = 0; x < maze.cellsPerSide(); x++) {
            for (int z = 0; z < maze.cellsPerSide(); z++) {
                CellPos c = new CellPos(x, z);
                if (!maze.isCorridor(c)) continue;
                BlockPos center = FunMazeLayout.blockCenter(c, origin);
                assertEquals(!maze.isHall(c), Piece.of("spb-revamped:fun_carpet").equals(blocks.get(center.down())), "floor at " + c);
                Piece middle = blocks.getOrDefault(center, FunMazeLayout.AIR);
                assertTrue(middle.equals(FunMazeLayout.AIR) || middle.equals(FunLobbyLayout.CONFETTI), middle + " in the middle of " + c);
            }
        }
        assertEquals(Piece.of("spb-revamped:fun_post"), blocks.get(origin.add(6, 1, 6)));
    }

    @Test
    @DisplayName("Every corridor can be reached through corridors only, without going through a door")
    void corridorsAreConnectedWithoutDoors() {
        for (int players = 1; players <= 4; players++) {
            for (long seed = 0; seed < 50; seed++) {
                FunMazeLayout maze = FunMazeLayout.generate(seed, players);
                List<CellPos> corridors = corridorCells(maze);
                Set<CellPos> seen = new HashSet<>();
                Deque<CellPos> queue = new ArrayDeque<>(List.of(corridors.get(0)));
                seen.add(corridors.get(0));
                while (!queue.isEmpty()) {
                    for (CellPos next : maze.corridorNeighbors(queue.poll())) {
                        if (seen.add(next)) queue.add(next);
                    }
                }
                assertEquals(corridors.size(), seen.size(), "seed " + seed + ", players " + players);
            }
        }
    }

    @Test
    @DisplayName("Doors only lead from a corridor into a safe room")
    void doorsOnlyLeadToRooms() {
        for (long seed = 0; seed < 20; seed++) {
            FunMazeLayout maze = FunMazeLayout.generate(seed, 2);
            assertFalse(maze.doors().isEmpty());
            for (FunMazeLayout.Door door : maze.doors()) {
                assertTrue(maze.isCorridor(door.corridorSide()), door.toString());
                assertEquals(OptionalInt.of(door.room()), maze.roomAt(door.roomSide()), door.toString());
                assertEquals(1, Math.abs(door.corridorSide().x() - door.roomSide().x()) + Math.abs(door.corridorSide().z() - door.roomSide().z()));
            }
        }
    }

    @Test
    @DisplayName("Every safe room has at least one door and some food")
    void everyRoomHasADoorAndFood() {
        for (long seed = 0; seed < 20; seed++) {
            FunMazeLayout maze = FunMazeLayout.generate(seed, 3);
            assertTrue(maze.roomCount() > 0);
            Set<Integer> withDoor = new HashSet<>();
            maze.doors().forEach(door -> withDoor.add(door.room()));
            Set<Integer> withFood = new HashSet<>();
            maze.snackSpots().forEach(spot -> withFood.add(maze.roomAt(spot).orElseThrow()));
            for (int room = 0; room < maze.roomCount(); room++) {
                assertTrue(withDoor.contains(room), "room " + room + " seed " + seed);
                assertTrue(withFood.contains(room), "room " + room + " seed " + seed);
            }
        }
    }

    @Test
    @DisplayName("There are exactly enough coins, all in corridors, never two in the same place")
    void coinsInCorridorsAndEnough() {
        for (int players = 1; players <= 4; players++) {
            FunMazeLayout maze = FunMazeLayout.generate(players * 31L, players);
            List<CellPos> coins = maze.coinSpots();
            assertEquals(FunMazeLayout.coinsForPlayers(players), coins.size());
            assertEquals(coins.size(), new HashSet<>(coins).size());
            coins.forEach(coin -> assertTrue(maze.isCorridor(coin), coin.toString()));
        }
    }

    @Test
    @DisplayName("The same round seed gives the same maze, another seed a different one")
    void sameSeedSameMazeOtherSeedOther() {
        FunMazeLayout a = FunMazeLayout.generate(1, 2);
        FunMazeLayout b = FunMazeLayout.generate(1, 2);
        FunMazeLayout c = FunMazeLayout.generate(2, 2);
        boolean differs = false;
        for (int x = 0; x < a.cellsPerSide(); x++) {
            for (int z = 0; z < a.cellsPerSide(); z++) {
                CellPos cell = new CellPos(x, z);
                assertEquals(a.roomAt(cell), b.roomAt(cell));
                assertEquals(a.corridorNeighbors(cell), b.corridorNeighbors(cell));
                differs |= !a.roomAt(cell).equals(c.roomAt(cell)) || !a.corridorNeighbors(cell).equals(c.corridorNeighbors(cell));
            }
        }
        assertEquals(a.doors(), b.doors());
        assertTrue(differs);
    }

    @Test
    @DisplayName("More players, bigger maze, up to 8 players")
    void growsWithPlayers() {
        for (int players = 1; players < 8; players++) {
            assertTrue(FunMazeLayout.generate(5, players + 1).cellsPerSide() > FunMazeLayout.generate(5, players).cellsPerSide());
        }
    }

    @Test
    @DisplayName("Players never spawn on a coin, and cells map to blocks and back")
    void spawnAndBlocks() {
        FunMazeLayout maze = FunMazeLayout.generate(9, 2);
        Random random = new Random(3);
        BlockPos origin = new BlockPos(2000, 40, 2000);
        for (int i = 0; i < 100; i++) {
            CellPos spawn = maze.randomSpawn(random);
            assertTrue(maze.isCorridor(spawn));
            assertFalse(maze.coinSpots().contains(spawn));
            assertEquals(spawn, FunMazeLayout.cellAt(FunMazeLayout.blockCenter(spawn, origin), origin));
        }
    }
}
