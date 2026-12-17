package rh.maparthelper.maps;

/**
 * What to put in the places of a selected area where there is no item frame with a filled map.
 */
public enum EmptyFill {
    /** Do not save anything if the area has empty places */
    NONE(0x00000000),
    /** Fully transparent pixels (the same as the pixels of a map that are not painted) */
    TRANSPARENT(0x00000000),
    /** Opaque #000000 */
    BLACK(0xFF000000);

    private final int argb;

    EmptyFill(int argb) {
        this.argb = argb;
    }

    public int argb() {
        return argb;
    }
}
