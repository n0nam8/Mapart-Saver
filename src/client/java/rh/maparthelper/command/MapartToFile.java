package rh.maparthelper.command;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import rh.maparthelper.MapartHelper;
import rh.maparthelper.maps.EmptyFill;
import rh.maparthelper.maps.ImageFromMapItems;
import rh.maparthelper.maps.InvalidMapsException;
import rh.maparthelper.maps.MapartImageData;
import rh.maparthelper.maps.SelectionIsEmptyException;
import rh.maparthelper.maps.SelectionNotFullException;
import rh.maparthelper.state.FramesAreaSelectionState;
import rh.maparthelper.state.InvalidMapsHighlight;
import rh.maparthelper.util.FileUtils;
import rh.maparthelper.util.Messages;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

public class MapartToFile {
    private final static Path SAVED_MAPS_DIR = FabricLoader.getInstance().getGameDir().resolve("saved_maps");
    // The name of the file when the player did not give one
    private static final String DEFAULT_NAME = "New map";

    public static void initializeSavesDir() {
        try {
            if (Files.exists(SAVED_MAPS_DIR)) return;

            Files.createDirectories(SAVED_MAPS_DIR);
            MapartHelper.LOGGER.info("Created a directory for saved maps: \"{}\"", SAVED_MAPS_DIR);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void saveMapart(Player player, String mapartName, MapartImageData imageData) {
        saveMapart(player, mapartName, imageData, null);
    }

    // The note (if any) is added to the message that the mapart is saved
    public static void saveMapart(Player player, String mapartName, MapartImageData imageData, Component note) {
        String baseName = FileUtils.sanitizeFilename(mapartName, DEFAULT_NAME);

        // A free file name is chosen on the thread that writes the file. It is the only thread that builds
        // the images one by one, so two saves in a row can't get the same name and overwrite each other
        imageData.buildNativeImage(image -> {
            try {
                String filename = FileUtils.makeUniqueFilename(SAVED_MAPS_DIR, baseName, "png");
                Path filePath = SAVED_MAPS_DIR.resolve(filename);

                image.writeToFile(filePath);
                Component mapartFile = Component.literal(filename)
                        .withStyle(style -> style
                                .withColor(ChatFormatting.GREEN)
                                .withClickEvent(new ClickEvent.OpenFile(filePath.toAbsolutePath().toString()))
                                .withHoverEvent(new HoverEvent.ShowText(Component.translatable("maparthelper.open_image_file")))
                                .withUnderlined(true)
                        );

                Messages.success(player, Component.translatable("maparthelper.mapart_saved", "saved_maps", mapartFile), note);
            } catch (InvalidPathException e) {
                Messages.error(player, Component.translatable("maparthelper.saving_path_error"));
                MapartHelper.LOGGER.error("Invalid path for saving the map", e);
            } catch (Exception e) {
                sendSavingError(player, e);
            }
        }, error -> sendSavingError(player, error));
    }

    private static void sendSavingError(Player player, Throwable error) {
        Messages.error(player, Component.translatable("maparthelper.saving_error"));
        MapartHelper.LOGGER.error("An error occurred during saving the map", error);
    }

    public static void saveMapImageFromHand(Player player, String mapartName) {
        ItemStack itemStack = player.getMainHandItem();

        if (!(itemStack.getItem() instanceof MapItem))
            itemStack = player.getOffhandItem();
        if (!(itemStack.getItem() instanceof MapItem)) {
            Messages.error(player, Component.translatable("map_frames_selection.is_holding_filled_map"));
            return;
        }

        MapartImageData mapData = ImageFromMapItems.getMapartFromItem(itemStack, player.level());
        if (mapData == MapartImageData.INVALID) {
            // There is nothing in the world to highlight for a map in the hand
            Messages.error(player, Component.translatable("maparthelper.invalid_filled_map"));
            return;
        }

        saveMapart(player, mapartName, mapData);
    }

    public static void saveMapImageFromItemFrame(Player player, String mapartName) {
        ItemFrame itemFrame = getLookedAtMapFrame();
        if (itemFrame == null) {
            Messages.error(player, Component.translatable("map_frames_selection.is_looking_at_frame_with_map"));
            return;
        }

        MapartImageData mapData = ImageFromMapItems.getMapartFromItemFrame(
                itemFrame,
                player.level(),
                Direction.fromYRot(player.getYHeadRot())
        );
        if (mapData == MapartImageData.INVALID) {
            InvalidMapsHighlight.getInstance().show(player.level(), List.of(itemFrame));
            Messages.error(player, Component.translatable("maparthelper.invalid_filled_map"));
            return;
        }

        InvalidMapsHighlight.getInstance().clear();
        saveMapart(player, mapartName, mapData);
    }

    public static void saveImageFromItemFramesArea(Player player, String mapartName, EmptyFill fill) {
        try {
            MapartImageData imageData = ImageFromMapItems.getMapartFromItemFramesArea(
                    player.level(), Direction.fromYRot(player.getYHeadRot()), fill
            );

            Component note = null;
            if (imageData.emptyPlaces() > 0) {
                note = Component.translatable("map_frames_selection.selection_filled",
                        imageData.emptyPlaces(), imageData.totalPlaces());
            }
            saveMapart(player, mapartName, imageData, note);
            // This also removes the red highlight of the invalid maps of the previous attempts
            FramesAreaSelectionState.getInstance().resetSelection();
        } catch (SelectionIsEmptyException e) {
            Messages.error(player, Component.translatable("map_frames_selection.selection_has_no_maps"));
        } catch (SelectionNotFullException e) {
            Messages.error(player,
                    Component.translatable("map_frames_selection.selection_has_empty_places"),
                    Component.translatable("map_frames_selection.selection_has_empty_places_hint"));
        } catch (InvalidMapsException e) {
            InvalidMapsHighlight.getInstance().show(player.level(), e.getFrames());
            Messages.error(player, Component.translatable("maparthelper.invalid_filled_maps", e.getFrames().size()));
        }
    }

    // The item frame with a filled map the player is looking at
    public static ItemFrame getLookedAtMapFrame() {
        HitResult target = Minecraft.getInstance().hitResult;
        if (target instanceof EntityHitResult result
                && result.getEntity() instanceof ItemFrame itemFrame
                && itemFrame.hasFramedMap())
            return itemFrame;

        return null;
    }
}
