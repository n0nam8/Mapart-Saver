package rh.maparthelper.state;

import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.Level;
import rh.maparthelper.maps.ImageFromMapItems;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * The item frames whose maps could not be saved because the maps are invalid. They are outlined with red
 * particles until the map becomes valid or the frame is gone, the selection is reset or saved,
 * the player leaves the world, or a minute passes.
 */
public final class InvalidMapsHighlight {
    public static final int MAX_FRAMES = 64;
    public static final int LIFETIME_TICKS = 20 * 60;
    public static final int DRAW_INTERVAL_TICKS = 5;

    private static final InvalidMapsHighlight INSTANCE = new InvalidMapsHighlight();

    private final List<ItemFrame> frames = new ArrayList<>();
    private Level level;
    private int ticksLeft;

    private InvalidMapsHighlight() {
    }

    public static InvalidMapsHighlight getInstance() {
        return INSTANCE;
    }

    public void show(Level level, Collection<ItemFrame> invalidFrames) {
        clear();
        for (ItemFrame frame : invalidFrames) {
            if (frames.size() >= MAX_FRAMES)
                break;
            frames.add(frame);
        }
        this.level = level;
        this.ticksLeft = LIFETIME_TICKS;
    }

    public void clear() {
        frames.clear();
        level = null;
        ticksLeft = 0;
    }

    public boolean isActive() {
        return !frames.isEmpty();
    }

    public List<ItemFrame> getFrames() {
        return frames;
    }

    /** Called every client tick while the highlight is active. Returns true if the particles are to be spawned now */
    public boolean tick(Level currentLevel) {
        if (currentLevel != level || --ticksLeft <= 0) {
            clear();
            return false;
        }

        if (ticksLeft % DRAW_INTERVAL_TICKS != 0)
            return false;

        frames.removeIf(frame -> frame.isRemoved() || !frame.hasFramedMap()
                || ImageFromMapItems.hasValidMapData(frame, level));
        if (frames.isEmpty()) {
            clear();
            return false;
        }
        return true;
    }
}
