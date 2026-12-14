package rh.maparthelper.command;

/**
 * What to put in the places of a selected area where there is no item frame with a filled map.
 */
public enum EmptyFill {
    /** Do not save anything if the area has empty places */
    NONE(0x00000000),
    /** Fully transparent pixels (the same ARGB value as the "clear" pixels of a map) */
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
