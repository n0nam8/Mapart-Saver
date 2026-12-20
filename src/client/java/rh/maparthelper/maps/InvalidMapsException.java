package rh.maparthelper.maps;

import net.minecraft.world.entity.decoration.ItemFrame;

import java.util.List;

/** Some maps of the area have no data on the client */
public class InvalidMapsException extends RuntimeException {
    private final transient List<ItemFrame> frames;

    public InvalidMapsException(List<ItemFrame> frames) {
        super(frames.size() + " map(s) of the selection are invalid");
        this.frames = List.copyOf(frames);
    }

    public List<ItemFrame> getFrames() {
        return frames;
    }
}
