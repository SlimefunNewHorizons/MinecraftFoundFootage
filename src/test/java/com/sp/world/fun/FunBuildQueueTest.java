package com.sp.world.fun;

import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Sink;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Building the maze a few blocks per tick, so the server does not freeze.
 */
public class FunBuildQueueTest {
    private static final Piece STONE = Piece.of("minecraft:stone");

    private static final class MapSink implements Sink {
        final Map<BlockPos, Piece> blocks = new HashMap<>();

        @Override
        public boolean contains(int x, int z) {
            return true;
        }

        @Override
        public void set(int x, int y, int z, Piece piece) {
            this.blocks.put(new BlockPos(x, y, z), piece);
        }
    }

    @Test
    @DisplayName("Never places more blocks in a tick than its budget")
    void respectsBudget() {
        FunBuildQueue queue = new FunBuildQueue();
        for (int i = 0; i < 50; i++) queue.add(i, 0, 0, STONE);
        MapSink sink = new MapSink();
        assertEquals(20, queue.tick(sink, 20));
        assertEquals(20, queue.tick(sink, 20));
        assertFalse(queue.isDone());
        assertEquals(10, queue.tick(sink, 20));
        assertTrue(queue.isDone());
        assertEquals(50, sink.blocks.size());
    }

    @Test
    @DisplayName("Clearing the old maze happens before building the new one in the same place")
    void clearBeforeBuild() {
        FunBuildQueue queue = new FunBuildQueue();
        queue.clearBox(new BlockPos(0, 0, 0), new BlockPos(3, 3, 3));
        queue.add(1, 1, 1, STONE);
        MapSink sink = new MapSink();
        while (!queue.isDone()) queue.tick(sink, 7);
        assertEquals(STONE, sink.blocks.get(new BlockPos(1, 1, 1)));
        assertEquals(FunMazeLayout.AIR, sink.blocks.get(new BlockPos(2, 2, 2)));
        assertEquals(4 * 4 * 4, sink.blocks.size());
    }

    @Test
    @DisplayName("A whole maze goes through the queue block by block, the same as writing it at once")
    void layoutThroughQueue() {
        FunMazeLayout maze = FunMazeLayout.generate(4, 1);
        BlockPos origin = new BlockPos(100, 40, -50);
        MapSink direct = new MapSink();
        maze.write(direct, origin);

        FunBuildQueue queue = new FunBuildQueue();
        queue.addLayout(sink -> maze.write(sink, origin), origin.getX(), origin.getZ(),
                origin.getX() + maze.blockSize() - 1, origin.getZ() + maze.blockSize() - 1);
        MapSink queued = new MapSink();
        while (!queue.isDone()) assertTrue(queue.tick(queued, 5000) <= 5000);
        // Name the first difference: the whole maps are far too big to read in a failure
        for (var e : direct.blocks.entrySet()) {
            assertEquals(e.getValue(), queued.blocks.get(e.getKey()), "at " + e.getKey());
        }
        assertEquals(direct.blocks.size(), queued.blocks.size());
    }

    @Test
    @DisplayName("Players inside the old maze are found, so they are moved out before it is cleared")
    void playersOutBeforeClear() {
        int size = FunMazeLayout.sizeForPlayers(2);
        BlockPos origin = FunWorldBuilder.MAZE_ORIGIN;
        assertTrue(FunWorldBuilder.insideMaze(origin.add(size / 2, 2, size / 2), 2));
        assertFalse(FunWorldBuilder.insideMaze(FunLobbyLayout.spawn(), 2));
        assertFalse(FunWorldBuilder.insideMaze(origin.add(size + 10, 2, 0), 2));
    }
}
