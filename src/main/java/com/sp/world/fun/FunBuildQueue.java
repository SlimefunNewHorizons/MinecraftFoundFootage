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
         * Places up to {@code budget} blocks and returns how many it placed. Done when it returns less, unless it is
         * {@link #waiting}.
         */
        int step(Sink sink, int budget);

        /**
         * Whether the last step stopped at chunks that are not loaded yet.
         */
        default boolean waiting() {
            return false;
        }
    }

    /**
     * Whether what a writer reads for the 16x16 area from (x, z) is loaded. Asked again every tick until it is.
     */
    public interface Source {
        boolean ready(int x, int z);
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
        this.addLayout(sink -> {
            for (int x = min.getX(); x <= max.getX(); x++) {
                for (int z = min.getZ(); z <= max.getZ(); z++) {
                    if (!sink.contains(x, z)) continue;
                    for (int y = min.getY(); y <= max.getY(); y++) sink.set(x, y, z, FunMazeLayout.AIR);
                }
            }
        }, min.getX(), min.getZ(), max.getX(), max.getZ());
    }

    /**
     * Queues everything {@code writer} writes inside the columns from (minX, minZ) to (maxX, maxZ).
     */
    public void addLayout(Consumer<Sink> writer, int minX, int minZ, int maxX, int maxZ) {
        this.addLayout(writer, minX, minZ, maxX, maxZ, (x, z) -> true);
    }

    /**
     * The same for a writer that copies from somewhere else: it only runs for an area once {@code source} is ready.
     */
    public void addLayout(Consumer<Sink> writer, int minX, int minZ, int maxX, int maxZ, Source source) {
        this.jobs.add(new Job() {
            int areaX = minX;
            int areaZ = minZ;
            boolean waiting;
            final Deque<Placement> buffer = new ArrayDeque<>();

            @Override
            public int step(Sink sink, int budget) {
                int placed = 0;
                while (placed < budget) {
                    if (this.buffer.isEmpty() && !this.fill(sink)) break;
                    Placement next = this.buffer.poll();
                    sink.set(next.x, next.y, next.z, next.piece);
                    placed++;
                }
                return placed;
            }

            @Override
            public boolean waiting() {
                return this.waiting;
            }

            // Runs the writer for the next area and keeps what falls inside it
            private boolean fill(Sink target) {
                while (this.buffer.isEmpty()) {
                    if (this.areaX > maxX) return false;
                    int x0 = this.areaX;
                    int z0 = this.areaZ;
                    this.waiting = !target.ready(x0, z0) | !source.ready(x0, z0);
                    if (this.waiting) {
                        // Ask for the rest too, so everything loads side by side
                        for (int x = x0; x <= maxX; x += AREA) {
                            for (int z = minZ; z <= maxZ; z += AREA) {
                                target.ready(x, z);
                                source.ready(x, z);
                            }
                        }
                        return false;
                    }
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
                if (this.jobs.peek().waiting()) break;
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
