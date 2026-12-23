package com.sp.world.fun;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

/**
 * A partygoer going through a door of the maze. It is taller than the door, so it slows down, bends its knees, leans its
 * free hand on the wall beside it and leaves a handprint there.
 *
 * @param door the lower half
 * @param way  where it is going
 */
public record DoorPass(BlockPos door, Direction way) {
    /**
     * Blocks along the way (see {@link #along}): where it starts to slow down, where its hand is on the wall, and where
     * it is through. It bends from 0 on, and is under the wall between 1 and the end.
     */
    public static final float SLOW = -1, TOUCH = 0.55F, UNDER = 1, LENGTH = 2.8F;
    private static final float MIDDLE = 2;

    /**
     * The way to the other side of a door that faces {@code facing} or its opposite.
     */
    public static DoorPass of(BlockPos door, Direction facing, Vec3d from) {
        DoorPass pass = new DoorPass(door, facing);
        return pass.along(from) <= MIDDLE ? pass : pass.back();
    }

    public DoorPass back() {
        return new DoorPass(this.door, this.way.getOpposite());
    }

    /**
     * How far it has come: 0 two blocks before the middle of the door, 2 in it.
     */
    public float along(Vec3d pos) {
        return MIDDLE + (float) pos.subtract(Vec3d.ofBottomCenter(this.door)).dotProduct(Vec3d.of(this.way.getVector()));
    }

    /**
     * The block in front of the wall that its left hand touches; the right one holds the balloon.
     */
    public BlockPos handprint() {
        return this.door.up().offset(this.way.getOpposite()).offset(this.way.rotateYCounterclockwise());
    }
}
