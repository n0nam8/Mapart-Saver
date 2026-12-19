package rh.maparthelper.maps;

import com.google.common.util.concurrent.ThreadFactoryBuilder;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.world.level.material.MapColor;
import rh.maparthelper.MapartHelper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class MapartImageData {
    private static final ExecutorService imageBuilder = Executors.newSingleThreadExecutor(
            new ThreadFactoryBuilder().setNameFormat("Mapart Gallery/Image Builder").build()
    );

    public static final MapartImageData INVALID = new MapartImageData(null);
    public final int imageWidth;
    public final int imageHeight;
    public byte[] colors;
    // Places of the image (128x128 cells, row by row) where there was no map. null if there are none
    private final boolean[] emptyCells;
    private final int emptyArgb;

    public MapartImageData(int imageWidth, int imageHeight, byte[] colors, boolean[] emptyCells, int emptyArgb) {
        this.colors = colors;
        this.imageWidth = imageWidth;
        this.imageHeight = imageHeight;
        this.emptyCells = emptyCells;
        this.emptyArgb = emptyArgb;
    }

    public MapartImageData(int imageWidth, int imageHeight, byte[] colors) {
        this(imageWidth, imageHeight, colors, null, 0);
    }

    public MapartImageData(byte[] colors) {
        this(128, 128, colors);
    }

    // ARGB colour of the pixel (x, y) of the image
    public int pixelColor(int x, int y) {
        boolean isEmptyPlace = emptyCells != null && emptyCells[(y / 128) * (imageWidth / 128) + x / 128];
        return isEmptyPlace ? emptyArgb : MapColor.getColorFromPackedId(colors[y * imageWidth + x]);
    }

    public int emptyPlaces() {
        if (emptyCells == null) return 0;
        int count = 0;
        for (boolean empty : emptyCells)
            if (empty) count++;
        return count;
    }

    public int totalPlaces() {
        return emptyCells == null ? 1 : emptyCells.length;
    }

    /**
     * Builds the image on the image builder thread (one image at a time) and gives it to the consumer.
     * The image is closed after that. If anything goes wrong (a huge image may not fit into the memory),
     * the error goes to onError and is logged.
     */
    public void buildNativeImage(Consumer<NativeImage> imageConsumer, Consumer<Throwable> onError) {
        imageBuilder.execute(() -> {
            NativeImage image = null;
            try {
                image = new NativeImage(imageWidth, imageHeight, false);
                for (int i = 0; i < colors.length; i++) {
                    int x = i % imageWidth;
                    int y = i / imageWidth;
                    image.setPixel(x, y, pixelColor(x, y));
                }
                imageConsumer.accept(image);
            } catch (Throwable e) {
                MapartHelper.LOGGER.error("An error occurred during execution on the mapart image", e);
                onError.accept(e);
            } finally {
                if (image != null)
                    image.close();
            }
        });
    }
}
