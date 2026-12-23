package com.sp.world.fun;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A partygoer going through a door of the maze, bent down, its free hand on the wall beside it.
 */
public class DoorPassTest {
    private static final BlockPos DOOR = new BlockPos(2103, 41, 2106);

    @Test
    @DisplayName("It goes away from the side it is on, and counts the blocks from 2 before the middle of the door")
    void theWayThrough() {
        Vec3d middle = Vec3d.ofBottomCenter(DOOR);
        for (Direction way : Direction.Type.HORIZONTAL) {
            Vec3d ahead = Vec3d.of(way.getVector());
            // The door may face either way
            for (Direction facing : new Direction[]{way, way.getOpposite()}) {
                assertEquals(new DoorPass(DOOR, way), DoorPass.of(DOOR, facing, middle.subtract(ahead.multiply(1.7))));
            }
            DoorPass pass = new DoorPass(DOOR, way);
            assertEquals(0, pass.along(middle.subtract(ahead.multiply(2))), 1e-4);
            assertEquals(2, pass.along(middle), 1e-4);
            assertEquals(2.8F, pass.along(middle.add(ahead.multiply(0.8))), 1e-4);
            assertEquals(2.5F, pass.back().along(middle.subtract(ahead.multiply(0.5))), 1e-4);
        }
    }

    @Test
    @DisplayName("The handprint is on the near side of the wall, at the height of its hand, to its left: the right holds the balloon")
    void handprintBesideTheDoor() {
        // Facing south, the left is east
        assertEquals(new BlockPos(2104, 42, 2105), new DoorPass(DOOR, Direction.SOUTH).handprint());
        assertEquals(new BlockPos(2102, 42, 2107), new DoorPass(DOOR, Direction.NORTH).handprint());
        assertEquals(new BlockPos(2102, 42, 2105), new DoorPass(DOOR, Direction.EAST).handprint());
        assertEquals(new BlockPos(2104, 42, 2107), new DoorPass(DOOR, Direction.WEST).handprint());
    }
}
