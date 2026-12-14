package rh.maparthelper.command;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds the whole wall of maps the player is looking at and makes it the current selection.
 * <p>
 * The wall is the set of item frames with maps that face the same way, hang in the same plane and are
 * connected with the looked at frame through side-adjacent frames. The selection is the rectangle that
 * contains all of them, so gaps inside it are possible (see {@link EmptyFill}).
 */
final class WallSelector {
    private WallSelector() {
    }

    enum Status {
        OK,
        NO_MAP_IN_SIGHT,
        TOO_MANY
    }

    /** @param found the number of item frames with maps in the wall */
    record Result(Status status, int found) {
    }

    // How far from the looked at frame (in blocks, along the wall) the other frames are searched for.
    // A row of the largest possible number of maps needs MAX_MAPS - 1 blocks, so this always covers it
    private static final double SEARCH_RADIUS = ClientCommandsContext.MAX_MAPS;

    static Result selectFromCrosshair(World world) {
        ItemFrameEntity start = MapartToFile.getLookedAtMapFrame();
        if (start == null)
            return new Result(Status.NO_MAP_IN_SIGHT, 0);

        Direction facing = start.getFacing();
        BlockPos startPos = start.getBlockPos();
        int plane = FramesGrid.planeCoord(facing, startPos.getX(), startPos.getY(), startPos.getZ());

        // A thin slab along the wall around the looked at frame
        Vec3d center = startPos.toCenterPos();
        double hx = facing.getAxis() == Direction.Axis.X ? 0.45 : SEARCH_RADIUS;
        double hy = facing.getAxis() == Direction.Axis.Y ? 0.45 : SEARCH_RADIUS;
        double hz = facing.getAxis() == Direction.Axis.Z ? 0.45 : SEARCH_RADIUS;
        Box area = new Box(
                new Vec3d(center.x - hx, center.y - hy, center.z - hz),
                new Vec3d(center.x + hx, center.y + hy, center.z + hz));

        List<ItemFrameEntity> candidates = world.getEntitiesByType(EntityType.ITEM_FRAME, area, ItemFrameEntity::containsMap);
        candidates.addAll(world.getEntitiesByType(EntityType.GLOW_ITEM_FRAME, area, ItemFrameEntity::containsMap));

        Map<Long, ItemFrameEntity> frames = new HashMap<>();
        for (ItemFrameEntity frame : candidates) {
            BlockPos p = frame.getBlockPos();
            if (frame.getFacing() != facing || FramesGrid.planeCoord(facing, p.getX(), p.getY(), p.getZ()) != plane)
                continue;
            frames.put(cellKeyOf(facing, p), frame);
        }

        Set<Long> wall = FramesGrid.connected(frames.keySet(), cellKeyOf(facing, startPos));
        if (wall.isEmpty())
            return new Result(Status.NO_MAP_IN_SIGHT, 0);

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (long key : wall) {
            BlockPos p = frames.get(key).getBlockPos();
            minX = Math.min(minX, p.getX());
            minY = Math.min(minY, p.getY());
            minZ = Math.min(minZ, p.getZ());
            maxX = Math.max(maxX, p.getX());
            maxY = Math.max(maxY, p.getY());
            maxZ = Math.max(maxZ, p.getZ());
        }

        // Make the selection the same way as it is made by clicking the item frames
        Vec3d pos1 = selectionPoint(new BlockPos(minX, minY, minZ), facing);
        Vec3d pos2 = selectionPoint(new BlockPos(maxX, maxY, maxZ), facing);

        ClientCommandsContext.resetSelection();
        ClientCommandsContext.setSelectedDirection(facing);
        ClientCommandsContext.setSelectedPos1(pos1);
        if (ClientCommandsContext.setSelectedPos2(pos2) < 0) {
            ClientCommandsContext.resetSelection();
            return new Result(Status.TOO_MANY, wall.size());
        }
        return new Result(Status.OK, wall.size());
    }

    private static long cellKeyOf(Direction facing, BlockPos p) {
        return FramesGrid.cellKey(
                FramesGrid.planeA(facing, p.getX(), p.getY(), p.getZ()),
                FramesGrid.planeB(facing, p.getX(), p.getY(), p.getZ()));
    }

    // The point on the item frame's side of the block the frame is attached to
    // (the same as MapartSelectionHandler makes for a clicked item frame)
    private static Vec3d selectionPoint(BlockPos framePos, Direction facing) {
        return framePos.offset(facing.getOpposite()).toCenterPos().offset(facing, 0.53);
    }
}
