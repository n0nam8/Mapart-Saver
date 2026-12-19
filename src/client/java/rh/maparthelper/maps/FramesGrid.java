package rh.maparthelper.maps;

import net.minecraft.core.Direction;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Geometry of a flat wall of item frames. It works only with plain numbers (no world access).
 * <p>
 * A cell is a (column, row) place in the saved image. Columns are counted from the start of the area
 * along the "right" direction and rows along the "down" direction.
 */
public final class FramesGrid {
    private FramesGrid() {
    }

    /** Block bounds of a selected area (both ends inclusive) */
    public record Bounds(int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        /** Bounds of the area between two opposite corners given as (any) points inside the corner blocks */
        public static Bounds ofCorners(double x1, double y1, double z1, double x2, double y2, double z2) {
            return new Bounds(
                    floor(Math.min(x1, x2)), floor(Math.max(x1, x2)),
                    floor(Math.min(y1, y2)), floor(Math.max(y1, y2)),
                    floor(Math.min(z1, z2)), floor(Math.max(z1, z2)));
        }

        private static int floor(double v) {
            return (int) Math.floor(v);
        }

        /** How many blocks the area takes along the axis */
        public int size(Direction.Axis axis) {
            return max(axis) - min(axis) + 1;
        }

        int min(Direction.Axis axis) {
            return switch (axis) {
                case X -> minX;
                case Y -> minY;
                case Z -> minZ;
            };
        }

        int max(Direction.Axis axis) {
            return switch (axis) {
                case X -> maxX;
                case Y -> maxY;
                case Z -> maxZ;
            };
        }
    }

    /**
     * The direction rows of the saved image go in (from the top of the image to its bottom) for an area
     * of frames that face the given way. For a ceiling or a floor it depends on where the player looks.
     */
    public static Direction down(Direction areaDirection, Direction viewDirection) {
        return switch (areaDirection) {
            case DOWN -> viewDirection;
            case UP -> viewDirection.getOpposite();
            default -> Direction.DOWN;
        };
    }

    /** The direction columns of the saved image go in (from the left of the image to its right) */
    public static Direction right(Direction areaDirection, Direction down) {
        Direction right = down.getCounterClockWise(areaDirection.getAxis());
        return areaDirection.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? right.getOpposite() : right;
    }

    /** Column of the frame placed in the block (x, y, z) */
    public static int column(Direction right, int x, int y, int z, Bounds bounds) {
        return distanceFromStart(right, x, y, z, bounds);
    }

    /** Row of the frame placed in the block (x, y, z) */
    public static int row(Direction down, int x, int y, int z, Bounds bounds) {
        return distanceFromStart(down, x, y, z, bounds);
    }

    // How many blocks the position is from the start of the area when going in the direction
    private static int distanceFromStart(Direction direction, int x, int y, int z, Bounds bounds) {
        Direction.Axis axis = direction.getAxis();
        int value = switch (axis) {
            case X -> x;
            case Y -> y;
            case Z -> z;
        };
        return direction.getAxisDirection() == Direction.AxisDirection.POSITIVE
                ? value - bounds.min(axis)
                : bounds.max(axis) - value;
    }

    /** The coordinate that is the same for all the frames of one flat wall */
    public static int planeCoord(Direction facing, int x, int y, int z) {
        return switch (facing.getAxis()) {
            case X -> x;
            case Y -> y;
            case Z -> z;
        };
    }

    /** First of the two coordinates that vary along the wall */
    public static int planeA(Direction facing, int x, int y, int z) {
        return facing.getAxis() == Direction.Axis.X ? z : x;
    }

    /** Second of the two coordinates that vary along the wall */
    public static int planeB(Direction facing, int x, int y, int z) {
        return facing.getAxis() == Direction.Axis.Y ? z : y;
    }

    public static long cellKey(int a, int b) {
        return ((long) a << 32) | (b & 0xFFFFFFFFL);
    }

    /** The cells that are connected with the start cell through side-adjacent cells (the start is included) */
    public static Set<Long> connected(Set<Long> cells, long start) {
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
