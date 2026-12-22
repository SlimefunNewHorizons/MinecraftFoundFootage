package com.sp.world.fun;

/**
 * A cell of the FUN maze grid.
 */
public record CellPos(int x, int z) {
    public int distance(CellPos other) {
        return Math.abs(this.x - other.x) + Math.abs(this.z - other.z);
    }
}
