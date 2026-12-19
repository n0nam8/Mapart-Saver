package rh.maparthelper.state;

import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.Level;
import rh.maparthelper.maps.ImageFromMapItems;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * The item frames whose maps could not be saved because they are invalid (see {@link rh.maparthelper.maps.InvalidMapsException}).
 * They are highlighted with red particles (see {@link rh.maparthelper.event.InvalidMapsHandler}) until
 * <ul>
 *     <li>the map of the frame becomes valid (its data arrived) or the frame is gone, or</li>
 *     <li>a save of this frame or area succeeds, or the area selection is reset, or</li>
 *     <li>the player leaves the world, or {@link #LIFETIME_TICKS} pass.</li>
 * </ul>
 */
public final class InvalidMapsHighlight {
    /** At most this many frames are highlighted: every one of them costs a few dozen particles per second */
    public static final int MAX_FRAMES = 64;
    /** The highlight disappears by itself after this time (one minute) */
    public static final int LIFETIME_TICKS = 20 * 60;
    /** The particles are spawned once in this many ticks */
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

    /**
     * Called every client tick while the highlight is active.
     *
     * @return true if the particles should be spawned on this tick
     */
    public boolean tick(Level currentLevel) {
        if (currentLevel != level || --ticksLeft <= 0) {
            clear();
            return false;
        }

        // Checking the maps is cheap but there is no need to do it every tick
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
