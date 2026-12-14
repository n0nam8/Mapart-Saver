package rh.maparthelper.command;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.MapColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.FilledMapItem;
import net.minecraft.item.map.MapState;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import rh.maparthelper.MapartHelper;
import rh.maparthelper.util.Utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

public class MapartToFile {
    private final static Path SAVE_MAPS_DIR = FabricLoader.getInstance().getGameDir().resolve("saved_maps");

    public static void initializeSavesDir() {
        try {
            if (Files.exists(SAVE_MAPS_DIR)) return;

            Files.createDirectories(SAVE_MAPS_DIR);
            MapartHelper.LOGGER.info("Created a directory for saved maps: \"{}\"", SAVE_MAPS_DIR);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void saveImageFromItemFramesArea(PlayerEntity player, World world, String filename, EmptyFill fill) {
        Vec3d pos1 = ClientCommandsContext.selectedPos1;
        Vec3d pos2 = ClientCommandsContext.selectedPos2;
        Direction direction = ClientCommandsContext.selectedDirection;

        int width = ClientCommandsContext.selectionWidth;
        int height = ClientCommandsContext.selectionHeight;
        int size = width * height;

        Box area = new Box(pos1, pos2);

        List<ItemFrameEntity> itemFrames = world.getEntitiesByType(EntityType.ITEM_FRAME, area, ItemFrameEntity::containsMap);
        itemFrames.addAll(world.getEntitiesByType(EntityType.GLOW_ITEM_FRAME, area, ItemFrameEntity::containsMap));
        // Frames that hang on the other sides of the blocks do not belong to the selected wall
        itemFrames.removeIf(frame -> frame.getFacing() != direction);

        // Every frame goes to the cell that matches its position in the wall,
        // so the gaps do not shift the other maps
        FramesGrid.Bounds bounds = FramesGrid.Bounds.ofCorners(pos1.x, pos1.y, pos1.z, pos2.x, pos2.y, pos2.z);
        ItemFrameEntity[] cells = new ItemFrameEntity[size];
        int found = 0;
        for (ItemFrameEntity frame : itemFrames) {
            BlockPos p = frame.getBlockPos();
            int col = FramesGrid.column(direction, p.getX(), p.getY(), p.getZ(), bounds);
            int row = FramesGrid.row(direction, p.getX(), p.getY(), p.getZ(), bounds);
            if (col < 0 || col >= width || row < 0 || row >= height)
                continue;
            if (cells[row * width + col] == null) {
                cells[row * width + col] = frame;
                found++;
            }
        }

        if (found == 0) {
            player.sendMessage(Text.translatable("maparthelper.selection_has_no_maps").formatted(Formatting.RED), true);
            return;
        }
        int empty = size - found;
        if (empty > 0 && fill == EmptyFill.NONE) {
            player.sendMessage(Text.translatable("maparthelper.selection_has_empty_places").formatted(Formatting.RED), true);
            return;
        }

        int mapartWidth = width * 128;
        int mapartHeight = height * 128;
        try (NativeImage mapart = new NativeImage(mapartWidth, mapartHeight, false)) {
            for (int cell = 0; cell < size; cell++) {
                ItemFrameEntity frame = cells[cell];
                byte[] map = (frame != null) ? getMapColorsFromItemFrame(frame) : null;

                int mapX = cell % width;
                int mapY = cell / width;

                for (int j = 0; j < 128 * 128; j++) {
                    int localX = j % 128;
                    int localY = j / 128;

                    int resultX = mapX * 128 + localX;
                    int resultY = mapY * 128 + localY;

                    int color = (map != null) ? MapColor.getRenderColor(map[j]) : fill.argb();
                    mapart.setColorArgb(resultX, resultY, color);
                }
            }

            ClientCommandsContext.resetSelection();
            saveMapartFile(player, filename, mapart);

            if (empty > 0)
                player.sendMessage(Text.translatable("maparthelper.selection_filled", empty, size).formatted(Formatting.GRAY), false);

        } catch (InvalidPathException e) {
            player.sendMessage(Text.translatable("maparthelper.saving_path_error").formatted(Formatting.RED), false);
            MapartHelper.LOGGER.error("Invalid path for saving the map:\n{}", e.toString());
        }
        catch (Exception e) {
            player.sendMessage(Text.translatable("maparthelper.saving_error").formatted(Formatting.RED), false);
            MapartHelper.LOGGER.error("An error occurred during saving the map:\n{}", e.toString());
        }

    }

    public static void saveImageFromMapColors(PlayerEntity player, byte[] mapColors, String filename) {
        try (NativeImage image = new NativeImage(128, 128, false)) {

            for (int i = 0; i < mapColors.length; i++)
                image.setColorArgb(i % 128, i / 128, MapColor.getRenderColor(mapColors[i]));

            saveMapartFile(player, filename, image);

        } catch (Exception e) {
            MapartHelper.LOGGER.error("An error occurred during saving the map:\n{}", e.toString());
            throw new RuntimeException(e);
        }
    }

    private static void saveMapartFile(PlayerEntity player, String filename, NativeImage image) throws IOException {
        filename = Utils.makeUniqueFilename(SAVE_MAPS_DIR, filename, "png");

        Path filePath = SAVE_MAPS_DIR.resolve(filename);
        image.writeTo(filePath);

        Text mapartFile = Text.literal(filename)
                .styled(style -> style
                        .withColor(Formatting.GREEN)
                        .withClickEvent(new ClickEvent.OpenFile(filePath.toAbsolutePath().toString()))
                        .withHoverEvent(new HoverEvent.ShowText(Text.translatable("maparthelper.open_image_file")))
                        .withUnderline(true)
                );

        player.sendMessage(Text.translatable("maparthelper.mapart_saved", mapartFile).formatted(Formatting.GREEN), false);
    }

    public static void saveImageFromMapColors(PlayerEntity player, byte[] mapColors) {
        saveImageFromMapColors(player, mapColors, "New map");
    }

    public static byte[] getMapColorsFromItemFrame(ItemFrameEntity itemFrame) {
        if (!itemFrame.containsMap())
            return null;
        MapState mapState = FilledMapItem.getMapState(itemFrame.getHeldItemStack(), itemFrame.getEntityWorld());
        assert mapState != null;
        return rotateMap(mapState.colors.clone(), itemFrame.getRotation());
    }

    // The item frame with a filled map the player is looking at
    public static ItemFrameEntity getLookedAtMapFrame() {
        HitResult target = MinecraftClient.getInstance().crosshairTarget;

        if (target instanceof EntityHitResult entity
                && entity.getEntity() instanceof ItemFrameEntity itemFrame
                && itemFrame.containsMap())
            return itemFrame;

        return null;
    }

    public static byte[] getMapColorsFromItemFrame() {
        HitResult target = MinecraftClient.getInstance().crosshairTarget;

        if (!(target instanceof EntityHitResult entity))
            return null;

        if (entity.getEntity() instanceof ItemFrameEntity itemFrame) {
            if (!itemFrame.containsMap())
                return null;
            MapState mapState = FilledMapItem.getMapState(itemFrame.getHeldItemStack(), itemFrame.getEntityWorld());
            assert mapState != null;
            return rotateMap(mapState.colors.clone(), itemFrame.getRotation());
        }

        return null;
    }

    private static byte[] rotateMap(byte[] input, int rotation) {
        byte[] output = new byte[128 * 128];

        for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
                int fromIndex = y * 128 + x;
                int toIndex;

                switch (rotation % 4) {
                    case 0 ->
                            toIndex = y * 128 + x;
                    case 1 ->
                            toIndex = x * 128 + (127 - y);
                    case 2 ->
                            toIndex = (127 - y) * 128 + (127 - x);
                    case 3 ->
                            toIndex = (127 - x) * 128 + y;
                    default -> throw new IllegalArgumentException("Invalid rotation");
                }

                output[toIndex] = input[fromIndex];
            }
        }

        return output;
    }
}
