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
 * Finds the whole wall of maps the player is looking at and makes it the current selection.
 * <p>
 * The wall is the set of item frames with maps that face the same way, hang in the same plane and are
 * connected with the looked at frame through side-adjacent frames. The selection is the smallest rectangle that
 * contains all of them, so gaps inside it are possible (see {@link rh.maparthelper.maps.EmptyFill}). Frames
 * with maps that are inside the rectangle belong to the saved image even if they are not connected to the wall.
 */
final class WallSelector {
    private WallSelector() {
    }

    enum Status {
        OK,
        NO_MAP_IN_SIGHT,
        TOO_MANY
    }

    /**
     * @param found  the number of item frames with maps inside the selected area
     * @param width  width of the selected area in maps (the same as in the saved image)
     * @param height height of the selected area in maps (the same as in the saved image)
     */
    record Result(Status status, int found, int width, int height) {
        static Result failure(Status status, int found) {
            return new Result(status, found, 0, 0);
        }
    }

    // How far from the looked at frame (in blocks, along the wall) the other frames are searched for.
    // A row of the largest possible number of maps needs MAX_MAPS - 1 blocks, so this always covers it
    private static final double SEARCH_RADIUS = FramesAreaSelectionState.MAX_MAPS;

    /**
     * @param viewDirection the horizontal direction the player looks in. It is needed for the walls on a ceiling
     *                      or a floor: the saved image is turned according to it, so it decides what the width
     *                      and the height are
     */
    static Result selectFromCrosshair(Level level, Direction viewDirection) {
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

        // The same width and height as the saved image will have. The size is checked before the selection
        // is touched, so a wall that is too big does not drop the selection the player already has
        FramesGrid.Bounds bounds = new FramesGrid.Bounds(minX, maxX, minY, maxY, minZ, maxZ);
        Direction down = FramesGrid.down(facing, viewDirection);
        Direction right = FramesGrid.right(facing, down);
        int width = bounds.size(right.getAxis());
        int height = bounds.size(down.getAxis());

        // All the frames of the plane inside the rectangle are saved, not only the connected ones
        int found = 0;
        for (ItemFrame frame : frames.values()) {
            BlockPos p = frame.blockPosition();
            if (p.getX() >= minX && p.getX() <= maxX
                    && p.getY() >= minY && p.getY() <= maxY
                    && p.getZ() >= minZ && p.getZ() <= maxZ)
                found++;
        }

        if ((long) width * height > FramesAreaSelectionState.MAX_MAPS)
            return Result.failure(Status.TOO_MANY, found);

        // Make the selection the same way as it is made by clicking the item frames
        Vec3 pos1 = selectionPoint(new BlockPos(minX, minY, minZ), facing);
        Vec3 pos2 = selectionPoint(new BlockPos(maxX, maxY, maxZ), facing);

        FramesAreaSelectionState selectionState = FramesAreaSelectionState.getInstance();
        selectionState.resetSelection();
        selectionState.setSelectedDirection(facing);
        selectionState.setSelectedPos1(pos1);
        if (selectionState.setSelectedPos2(pos2) < 0) {
            // Not expected: the size has just been checked
            selectionState.resetSelection();
            return Result.failure(Status.TOO_MANY, found);
        }

        return new Result(Status.OK, found, width, height);
    }

    private static long cellKeyOf(Direction facing, BlockPos p) {
        return FramesGrid.cellKey(
                FramesGrid.planeA(facing, p.getX(), p.getY(), p.getZ()),
                FramesGrid.planeB(facing, p.getX(), p.getY(), p.getZ()));
    }

    // The point on the item frame's side of the block the frame is attached to
    // (the same as MapartSelectionHandler makes for a clicked item frame)
    private static Vec3 selectionPoint(BlockPos framePos, Direction facing) {
        return Vec3.atCenterOf(framePos.relative(facing.getOpposite())).relative(facing, 0.53);
    }
}
