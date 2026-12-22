package com.sp.world.fun;

import com.sp.world.generation.chunk_generator.Level94Blueprint.Piece;
import com.sp.world.generation.chunk_generator.Level94Blueprint.Sink;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

/**
 * Blocks to place in the world a budget per tick, in the order they were queued. Big jobs (clearing a box,
 * writing a whole layout) are expanded lazily, a 16x16 column area at a time, so a maze of a million blocks never
 * sits in memory at once.
 */
public class FunBuildQueue {
    private static final int AREA = 16;

    private interface Job {
        /**
         * Places up to {@code budget} blocks and returns how many it placed. Done when it returns less.
         */
        int step(Sink sink, int budget);
    }

    private final Deque<Job> jobs = new ArrayDeque<>();

    public void add(int x, int y, int z, Piece piece) {
        this.jobs.add(new Job() {
            boolean done;

            @Override
            public int step(Sink sink, int budget) {
                if (this.done || budget <= 0) return 0;
                sink.set(x, y, z, piece);
                this.done = true;
                return 1;
            }
        });
    }

    /**
     * Fills the box (both corners included) with air.
     */
    public void clearBox(BlockPos min, BlockPos max) {
        this.jobs.add(new Job() {
            int x = min.getX();
            int y = min.getY();
            int z = min.getZ();

            @Override
            public int step(Sink sink, int budget) {
                int placed = 0;
                while (placed < budget && this.x <= max.getX()) {
                    sink.set(this.x, this.y, this.z, FunMazeLayout.AIR);
                    placed++;
                    if (++this.y > max.getY()) {
                        this.y = min.getY();
                        if (++this.z > max.getZ()) {
                            this.z = min.getZ();
                            this.x++;
                        }
                    }
                }
                return placed;
            }
        });
    }

    /**
     * Queues everything {@code writer} writes inside the columns from (minX, minZ) to (maxX, maxZ).
     */
    public void addLayout(Consumer<Sink> writer, int minX, int minZ, int maxX, int maxZ) {
        this.jobs.add(new Job() {
            int areaX = minX;
            int areaZ = minZ;
            final Deque<Placement> buffer = new ArrayDeque<>();

            @Override
            public int step(Sink sink, int budget) {
                int placed = 0;
                while (placed < budget) {
                    if (this.buffer.isEmpty() && !this.fill(writer)) break;
                    Placement next = this.buffer.poll();
                    sink.set(next.x, next.y, next.z, next.piece);
                    placed++;
                }
                return placed;
            }

            // Runs the writer for the next area and keeps what falls inside it
            private boolean fill(Consumer<Sink> writer) {
                while (this.buffer.isEmpty()) {
                    if (this.areaX > maxX) return false;
                    int x0 = this.areaX;
                    int z0 = this.areaZ;
                    writer.accept(new Sink() {
                        @Override
                        public boolean contains(int x, int z) {
                            return x >= x0 && x < x0 + AREA && z >= z0 && z < z0 + AREA && x <= maxX && z <= maxZ;
                        }

                        @Override
                        public void set(int x, int y, int z, Piece piece) {
                            if (this.contains(x, z)) buffer.add(new Placement(x, y, z, piece));
                        }
                    });
                    this.areaZ += AREA;
                    if (this.areaZ > maxZ) {
                        this.areaZ = minZ;
                        this.areaX += AREA;
                    }
                }
                return true;
            }
        });
    }

    /**
     * Places up to {@code budget} blocks into {@code sink}.
     *
     * @return how many were placed.
     */
    public int tick(Sink sink, int budget) {
        int placed = 0;
        while (placed < budget && !this.jobs.isEmpty()) {
            int left = budget - placed;
            int done = this.jobs.peek().step(sink, left);
            placed += done;
            if (done < left) {
                this.jobs.poll();
            }
        }
        return placed;
    }

    public boolean isDone() {
        return this.jobs.isEmpty();
    }

    public void clear() {
        this.jobs.clear();
    }

    private record Placement(int x, int y, int z, Piece piece) {}
}
