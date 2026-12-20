package rh.maparthelper.command;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import rh.maparthelper.maps.FramesGrid;
import rh.maparthelper.maps.ImageFromMapItems;
import rh.maparthelper.state.FramesAreaSelectionState;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Selects the wall of maps the player is looking at: the item frames with maps that face the same way,
 * hang in one plane and touch each other by their sides. The selection is the smallest rectangle around them,
 * and every frame with a map inside the rectangle belongs to the saved image, connected or not.
 */
final class WallSelector {
    private WallSelector() {
    }

    enum Status {
        /** The wall is selected */
        OK,
        /** The wall is already the selected area, so there is nothing to change */
        UNCHANGED,
        /** The player does not look at a map */
        NO_MAP_IN_SIGHT,
        TOO_MANY
    }

    /** Width and height are in maps, the same as in the saved image; found is the number of maps inside the area */
    record Result(Status status, int found, int width, int height) {
        static Result failure(Status status, int found) {
            return new Result(status, found, 0, 0);
        }
    }

    // The farthest frame of a row of MAX_MAPS maps is MAX_MAPS - 1 blocks away, so the whole row is within this radius
    private static final double SEARCH_RADIUS = FramesAreaSelectionState.MAX_MAPS;

    /**
     * @param viewDirection the horizontal direction the player looks in. On a ceiling or a floor
     *                      it decides which side of the area is the width and which is the height
     */
    static Result selectFromCrosshair(Level level, Direction viewDirection) {
        FramesAreaSelectionState selectionState = FramesAreaSelectionState.getInstance();

        ItemFrame start = MapartToFile.getLookedAtMapFrame();
        if (start == null)
            return Result.failure(Status.NO_MAP_IN_SIGHT, 0);

        Direction facing = start.getNearestViewDirection();
        BlockPos startPos = start.blockPosition();
        int plane = FramesGrid.planeCoord(facing, startPos.getX(), startPos.getY(), startPos.getZ());

        // A thin slab along the wall around the looked at frame
        Vec3 center = Vec3.atCenterOf(startPos);
        double hx = facing.getAxis() == Direction.Axis.X ? 0.45 : SEARCH_RADIUS;
        double hy = facing.getAxis() == Direction.Axis.Y ? 0.45 : SEARCH_RADIUS;
        double hz = facing.getAxis() == Direction.Axis.Z ? 0.45 : SEARCH_RADIUS;
        AABB area = new AABB(
                new Vec3(center.x - hx, center.y - hy, center.z - hz),
                new Vec3(center.x + hx, center.y + hy, center.z + hz));

        Map<Long, ItemFrame> frames = new HashMap<>();
        for (ItemFrame frame : ImageFromMapItems.getFramesWithMaps(level, area)) {
            BlockPos p = frame.blockPosition();
            if (frame.getNearestViewDirection() != facing
                    || FramesGrid.planeCoord(facing, p.getX(), p.getY(), p.getZ()) != plane)
                continue;
            frames.put(cellKeyOf(facing, p), frame);
        }

        Set<Long> wall = FramesGrid.connected(frames.keySet(), cellKeyOf(facing, startPos));
        if (wall.isEmpty())
            return Result.failure(Status.NO_MAP_IN_SIGHT, 0);

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (long key : wall) {
            BlockPos p = frames.get(key).blockPosition();
            minX = Math.min(minX, p.getX());
            minY = Math.min(minY, p.getY());
            minZ = Math.min(minZ, p.getZ());
            maxX = Math.max(maxX, p.getX());
            maxY = Math.max(maxY, p.getY());
            maxZ = Math.max(maxZ, p.getZ());
        }

        FramesGrid.Bounds bounds = new FramesGrid.Bounds(minX, maxX, minY, maxY, minZ, maxZ);
        Direction down = FramesGrid.down(facing, viewDirection);
        Direction right = FramesGrid.right(facing, down);
        int width = bounds.size(right.getAxis());
        int height = bounds.size(down.getAxis());

        int found = 0;
        for (ItemFrame frame : frames.values()) {
            BlockPos p = frame.blockPosition();
            if (p.getX() >= minX && p.getX() <= maxX
                    && p.getY() >= minY && p.getY() <= maxY
                    && p.getZ() >= minZ && p.getZ() <= maxZ)
                found++;
        }

        // Checked before the selection is touched: a wall that is too big must not drop the current selection
        if ((long) width * height > FramesAreaSelectionState.MAX_MAPS)
            return Result.failure(Status.TOO_MANY, found);

        if (isSelected(selectionState, facing, bounds))
            return new Result(Status.UNCHANGED, found, width, height);

        selectionState.resetSelection();
        selectionState.setSelectedDirection(facing);
        selectionState.setSelectedPos1(selectionPoint(new BlockPos(minX, minY, minZ), facing));
        selectionState.setSelectedPos2(selectionPoint(new BlockPos(maxX, maxY, maxZ), facing));

        return new Result(Status.OK, found, width, height);
    }

    private static boolean isSelected(FramesAreaSelectionState state, Direction facing, FramesGrid.Bounds bounds) {
        Vec3 pos1 = state.getSelectedPos1();
        Vec3 pos2 = state.getSelectedPos2();
        return pos1 != null && pos2 != null
                && state.getSelectedDirection() == facing
                && FramesGrid.Bounds.ofCorners(pos1.x, pos1.y, pos1.z, pos2.x, pos2.y, pos2.z).equals(bounds);
    }

    private static long cellKeyOf(Direction facing, BlockPos p) {
        return FramesGrid.cellKey(
                FramesGrid.planeA(facing, p.getX(), p.getY(), p.getZ()),
                FramesGrid.planeB(facing, p.getX(), p.getY(), p.getZ()));
    }

    // The same point that MapartSelectionHandler makes for a clicked item frame
    private static Vec3 selectionPoint(BlockPos framePos, Direction facing) {
        return Vec3.atCenterOf(framePos.relative(facing.getOpposite())).relative(facing, 0.53);
    }
}
