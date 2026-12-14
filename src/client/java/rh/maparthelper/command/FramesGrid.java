package rh.maparthelper.command;

import net.minecraft.util.math.Direction;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Geometry of a flat wall of item frames. It works only with plain numbers (no world access).
 * <p>
 * A cell is a (column, row) place in the saved image: row 0 is the top row and column 0 is the left
 * column as seen by a player who looks at the wall. For a wall on the floor or on the ceiling
 * the rows go along the Z axis and the columns along the X axis.
 * <p>
 * "Facing" is the direction the item frames face, i.e. towards the player who looks at them.
 */
final class FramesGrid {
    private FramesGrid() {
    }

    /** Block bounds of a selected area (both ends inclusive) */
    record Bounds(int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        /** Bounds of the area between two opposite corners given as (any) points inside the corner blocks */
        static Bounds ofCorners(double x1, double y1, double z1, double x2, double y2, double z2) {
            return new Bounds(
                    floor(Math.min(x1, x2)), floor(Math.max(x1, x2)),
                    floor(Math.min(y1, y2)), floor(Math.max(y1, y2)),
                    floor(Math.min(z1, z2)), floor(Math.max(z1, z2)));
        }

        private static int floor(double v) {
            return (int) Math.floor(v);
        }
    }

    /** Column of the frame placed in the block (x, y, z) */
    static int column(Direction facing, int x, int y, int z, Bounds b) {
        return switch (facing) {
            case EAST -> b.maxZ() - z;
            case WEST -> z - b.minZ();
            case NORTH -> b.maxX() - x;
            case SOUTH, UP, DOWN -> x - b.minX();
        };
    }

    /** Row of the frame placed in the block (x, y, z) */
    static int row(Direction facing, int x, int y, int z, Bounds b) {
        return switch (facing) {
            case UP -> z - b.minZ();
            case DOWN -> b.maxZ() - z;
            case NORTH, SOUTH, WEST, EAST -> b.maxY() - y;
        };
    }

    /** The coordinate that is the same for all the frames of one flat wall */
    static int planeCoord(Direction facing, int x, int y, int z) {
        return switch (facing.getAxis()) {
            case X -> x;
            case Y -> y;
            case Z -> z;
        };
    }

    /** First of the two coordinates that vary along the wall */
    static int planeA(Direction facing, int x, int y, int z) {
        return facing.getAxis() == Direction.Axis.X ? z : x;
    }

    /** Second of the two coordinates that vary along the wall */
    static int planeB(Direction facing, int x, int y, int z) {
        return facing.getAxis() == Direction.Axis.Y ? z : y;
    }

    static long cellKey(int a, int b) {
        return ((long) a << 32) | (b & 0xFFFFFFFFL);
    }

    /** The cells that are connected with the start cell through side-adjacent cells (the start is included) */
    static Set<Long> connected(Set<Long> cells, long start) {
        Set<Long> seen = new HashSet<>();
        if (!cells.contains(start))
            return seen;

        ArrayDeque<Long> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            long current = queue.poll();
            int a = (int) (current >> 32);
            int b = (int) current;
            long[] neighbours = {cellKey(a + 1, b), cellKey(a - 1, b), cellKey(a, b + 1), cellKey(a, b - 1)};
            for (long next : neighbours) {
                if (cells.contains(next) && seen.add(next))
                    queue.add(next);
            }
        }
        return seen;
    }
}
